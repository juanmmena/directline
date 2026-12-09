package com.directline.feature.templates

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.directline.R
import com.directline.core.designsystem.DirectlineSpacing
import com.directline.core.designsystem.DirectlineTopBar
import com.directline.core.designsystem.EmptyStateCard
import com.directline.core.designsystem.ReadableWidthContainer
import com.directline.core.template.TemplateProcessResult
import com.directline.core.template.TemplateVariable
import com.directline.core.ui.PlatformActions
import com.directline.core.ui.resolve
import com.directline.domain.model.MessageTemplate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TemplatesScreen(
  onUseTemplateInLauncher: (String) -> Unit,
  onShowSnackbar: (String) -> Unit,
  viewModel: TemplatesViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current

  var editingTemplateId by rememberSaveable { mutableStateOf<String?>(null) }
  var showEditorSheet by rememberSaveable { mutableStateOf(false) }
  var templateToFillId by rememberSaveable { mutableStateOf<String?>(null) }
  var pendingDeleteTemplateId by rememberSaveable { mutableStateOf<String?>(null) }

  val editingTemplate = remember(editingTemplateId, state.templates) {
    editingTemplateId?.let { id -> state.templates.firstOrNull { it.id == id } }
  }
  val templateToFill = remember(templateToFillId, state.templates) {
    templateToFillId?.let { id -> state.templates.firstOrNull { it.id == id } }
  }
  val pendingDeleteTemplate = remember(pendingDeleteTemplateId, state.templates) {
    pendingDeleteTemplateId?.let { id -> state.templates.firstOrNull { it.id == id } }
  }

  LaunchedEffect(viewModel) {
    viewModel.effects.collect { effect ->
      when (effect) {
        is TemplatesUiEffect.ShowSnackbar -> onShowSnackbar(effect.message.resolve(context))
      }
    }
  }

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      DirectlineTopBar(subtitle = stringResource(R.string.nav_templates))
    },
    floatingActionButton = {
      ExtendedFloatingActionButton(
        onClick = {
          editingTemplateId = null
          showEditorSheet = true
        },
        shape = RoundedCornerShape(999.dp),
        containerColor = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        icon = { Icon(Icons.Default.Add, contentDescription = null) },
        text = { Text(stringResource(R.string.templates_new), style = MaterialTheme.typography.titleSmall) },
      )
    },
  ) { innerPadding ->
    ReadableWidthContainer(modifier = Modifier.padding(innerPadding)) {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .imePadding(),
        contentPadding = PaddingValues(
          start = DirectlineSpacing.md,
          end = DirectlineSpacing.md,
          top = DirectlineSpacing.sm,
          bottom = 96.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.sm),
      ) {
        // 1. Search Bar
        item(key = "search_templates") {
          OutlinedTextField(
            value = state.searchQuery,
            onValueChange = { viewModel.onAction(TemplatesUiAction.SearchQueryChanged(it)) },
            placeholder = { Text(stringResource(R.string.templates_search_placeholder)) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
              if (state.searchQuery.isNotEmpty()) {
                IconButton(onClick = { viewModel.onAction(TemplatesUiAction.SearchQueryChanged("")) }) {
                  Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.action_clear))
                }
              }
            },
            singleLine = true,
            shape = RoundedCornerShape(999.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
              unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
              unfocusedBorderColor = Color.Transparent,
              focusedBorderColor = MaterialTheme.colorScheme.primary,
            ),
            modifier = Modifier.fillMaxWidth(),
          )
        }

        // 2. Templates List (or Empty State with 1-tap restore)
        if (state.templates.isEmpty()) {
          item(key = "templates_empty") {
            Column(
              modifier = Modifier.fillMaxWidth(),
              verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.sm),
              horizontalAlignment = Alignment.CenterHorizontally,
            ) {
              EmptyStateCard(
                icon = Icons.Default.Description,
                title = stringResource(R.string.templates_empty_title),
                description = stringResource(R.string.templates_empty_desc),
              )
              if (state.allTemplatesCount == 0) {
                OutlinedButton(
                  onClick = { viewModel.onAction(TemplatesUiAction.RestoreDefaultTemplates) },
                  shape = RoundedCornerShape(999.dp),
                  modifier = Modifier.heightIn(min = 48.dp),
                ) {
                  Text(stringResource(R.string.templates_restore_defaults))
                }
              }
            }
          }
        } else {
          items(state.templates, key = { it.id }) { template ->
            val vars = remember(template.id, template.content) {
              viewModel.extractVariables(template.content)
            }
            val copiedLabel = stringResource(R.string.action_copy)
            SimpleTemplateCard(
              template = template,
              onCopy = {
                PlatformActions.copyToClipboard(context, template.title, template.content)
                onShowSnackbar(copiedLabel)
              },
              onEdit = {
                editingTemplateId = template.id
                showEditorSheet = true
              },
              onUse = {
                if (vars.isEmpty()) {
                  onUseTemplateInLauncher(template.content)
                } else {
                  templateToFillId = template.id
                }
              },
              onDuplicate = { viewModel.onAction(TemplatesUiAction.DuplicateTemplate(template.id)) },
              onDelete = { pendingDeleteTemplateId = template.id },
            )
          }
        }
      }
    }
  }

  if (showEditorSheet) {
    TemplateEditorSheet(
      existing = editingTemplate,
      onDismiss = { showEditorSheet = false },
      onSave = { title, content, onError ->
        viewModel.saveTemplate(
          id = editingTemplate?.id,
          title = title,
          content = content,
          categoryName = null,
          onSuccess = { showEditorSheet = false },
          onError = { uiText -> onError(uiText.resolve(context)) },
        )
      },
    )
  }

  templateToFill?.let { template ->
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val keys = remember(template.id, template.content) {
      viewModel.extractVariables(template.content)
    }
    val values = remember(template.id) { mutableStateMapOf<String, String>() }
    val valuesSnapshot = values.toMap()
    val result = remember(template.id, template.content, valuesSnapshot) {
      viewModel.processTemplate(template.content, valuesSnapshot)
    }

    ModalBottomSheet(
      onDismissRequest = { templateToFillId = null },
      sheetState = sheetState,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .imePadding()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = DirectlineSpacing.md)
          .padding(bottom = DirectlineSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.sm),
      ) {
        Text(
          text = stringResource(R.string.templates_fill_title, template.title),
          style = MaterialTheme.typography.titleLarge,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        keys.forEach { key ->
          OutlinedTextField(
            value = values[key].orEmpty(),
            onValueChange = { values[key] = it },
            label = { Text(key.replaceFirstChar { it.uppercase() }) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(stringResource(R.string.templates_preview), style = MaterialTheme.typography.labelLarge)
        Card(
          modifier = Modifier.fillMaxWidth(),
          colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          ),
        ) {
          Text(
            text = when (result) {
              is TemplateProcessResult.Success -> result.renderedMessage
              is TemplateProcessResult.MissingVariables -> result.partialPreview
            },
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(12.dp),
          )
        }
        if (result is TemplateProcessResult.MissingVariables) {
          Text(
            text = stringResource(
              R.string.templates_missing_vars,
              result.missingKeys.joinToString(", "),
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.error,
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.End,
        ) {
          TextButton(onClick = { templateToFillId = null }) {
            Text(stringResource(R.string.action_cancel))
          }
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = {
              if (result is TemplateProcessResult.Success) {
                onUseTemplateInLauncher(result.renderedMessage)
                templateToFillId = null
              }
            },
            enabled = result is TemplateProcessResult.Success,
            shape = RoundedCornerShape(999.dp),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Send,
              contentDescription = null,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(R.string.templates_use_in_chat))
          }
        }
      }
    }
  }

  pendingDeleteTemplate?.let { template ->
    AlertDialog(
      onDismissRequest = { pendingDeleteTemplateId = null },
      title = { Text(stringResource(R.string.templates_delete_title)) },
      text = { Text(stringResource(R.string.templates_delete_body, template.title)) },
      confirmButton = {
        Button(
          onClick = {
            viewModel.onAction(TemplatesUiAction.DeleteTemplate(template.id))
            pendingDeleteTemplateId = null
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
          ),
        ) {
          Text(stringResource(R.string.action_delete))
        }
      },
      dismissButton = {
        TextButton(onClick = { pendingDeleteTemplateId = null }) {
          Text(stringResource(R.string.action_cancel))
        }
      },
    )
  }
}

@Composable
private fun SimpleTemplateCard(
  template: MessageTemplate,
  onCopy: () -> Unit,
  onEdit: () -> Unit,
  onUse: () -> Unit,
  onDuplicate: () -> Unit,
  onDelete: () -> Unit,
) {
  var showActionsMenu by remember { mutableStateOf(false) }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onUse),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(DirectlineSpacing.md),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Box(
          modifier = Modifier
            .size(36.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Default.Description,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(18.dp),
          )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = template.title,
          style = MaterialTheme.typography.titleMedium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(DirectlineSpacing.sm))
        Box {
          IconButton(onClick = { showActionsMenu = true }) {
            Icon(Icons.Default.MoreVert, contentDescription = template.title)
          }
          DropdownMenu(
            expanded = showActionsMenu,
            onDismissRequest = { showActionsMenu = false },
          ) {
            DropdownMenuItem(
              text = { Text(stringResource(R.string.action_edit)) },
              leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
              onClick = {
                showActionsMenu = false
                onEdit()
              },
            )
            DropdownMenuItem(
              text = { Text(stringResource(R.string.action_duplicate)) },
              leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
              onClick = {
                showActionsMenu = false
                onDuplicate()
              },
            )
            DropdownMenuItem(
              text = { Text(stringResource(R.string.action_delete), color = MaterialTheme.colorScheme.error) },
              leadingIcon = {
                Icon(
                  Icons.Default.Delete,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.error,
                )
              },
              onClick = {
                showActionsMenu = false
                onDelete()
              },
            )
          }
        }
      }

      Text(
        text = buildHighlightedTemplateBody(
          content = template.content,
          highlightColor = MaterialTheme.colorScheme.primary,
        ),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          modifier = Modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onCopy),
          shape = RoundedCornerShape(999.dp),
          color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Default.ContentCopy,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.size(15.dp),
            )
            Text(stringResource(R.string.action_copy), style = MaterialTheme.typography.labelLarge)
          }
        }
        Spacer(modifier = Modifier.width(DirectlineSpacing.sm))
        Button(
          onClick = onUse,
          shape = RoundedCornerShape(999.dp),
          contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
          modifier = Modifier.heightIn(min = 40.dp),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.Send,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(stringResource(R.string.action_use))
        }
      }
    }
  }
}

private val PlaceholderRegex = Regex("\\{\\{\\s*([a-zA-Z0-9_]+)\\s*\\}\\}")

private fun buildHighlightedTemplateBody(
  content: String,
  highlightColor: Color,
): AnnotatedString = buildAnnotatedString {
  var lastIndex = 0
  PlaceholderRegex.findAll(content).forEach { match ->
    if (match.range.first > lastIndex) {
      append(content.substring(lastIndex, match.range.first))
    }
    withStyle(SpanStyle(color = highlightColor, fontWeight = FontWeight.SemiBold)) {
      append(match.value)
    }
    lastIndex = match.range.last + 1
  }
  if (lastIndex < content.length) {
    append(content.substring(lastIndex))
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TemplateEditorSheet(
  existing: MessageTemplate?,
  onDismiss: () -> Unit,
  onSave: (title: String, content: String, onError: (String) -> Unit) -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var title by rememberSaveable(existing?.id) { mutableStateOf(existing?.title.orEmpty()) }
  var content by rememberSaveable(existing?.id) { mutableStateOf(existing?.content.orEmpty()) }
  var errorText by rememberSaveable(existing?.id) { mutableStateOf<String?>(null) }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .imePadding()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = DirectlineSpacing.md)
        .padding(bottom = DirectlineSpacing.lg),
      verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.sm),
    ) {
      Text(
        text = stringResource(if (existing == null) R.string.templates_new else R.string.templates_edit),
        style = MaterialTheme.typography.titleLarge,
      )
      OutlinedTextField(
        value = title,
        onValueChange = { title = it; errorText = null },
        label = { Text(stringResource(R.string.templates_field_title)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
      )
      Text(
        text = stringResource(R.string.templates_insert_variable),
        style = MaterialTheme.typography.labelLarge,
      )
      LazyRow(horizontalArrangement = Arrangement.spacedBy(DirectlineSpacing.sm)) {
        items(TemplateVariable.entries, key = { it.key }) { variable ->
          AssistChip(
            onClick = {
              content = if (content.isEmpty() || content.endsWith(" ") || content.endsWith("\n")) {
                content + variable.placeholder
              } else {
                "$content ${variable.placeholder}"
              }
            },
            label = { Text(variable.placeholder) },
          )
        }
      }
      OutlinedTextField(
        value = content,
        onValueChange = { content = it; errorText = null },
        label = { Text(stringResource(R.string.templates_field_content)) },
        placeholder = { Text(stringResource(R.string.templates_field_content_hint)) },
        minLines = 4,
        maxLines = 8,
        modifier = Modifier.fillMaxWidth(),
      )
      errorText?.let { err ->
        Text(err, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
      }
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
      ) {
        TextButton(onClick = onDismiss) {
          Text(stringResource(R.string.action_cancel))
        }
        Spacer(modifier = Modifier.width(8.dp))
        Button(
          onClick = { onSave(title, content) { errorText = it } },
          shape = RoundedCornerShape(999.dp),
        ) {
          Text(stringResource(R.string.action_save))
        }
      }
    }
  }
}
