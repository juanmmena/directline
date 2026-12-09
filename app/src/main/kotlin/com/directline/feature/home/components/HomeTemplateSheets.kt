package com.directline.feature.home.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.directline.R
import com.directline.core.designsystem.DirectlineSpacing
import com.directline.core.template.TemplateProcessResult
import com.directline.domain.model.MessageTemplate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeTemplatePickerSheet(
  templates: List<MessageTemplate>,
  onSelectTemplate: (MessageTemplate) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = DirectlineSpacing.md)
        .padding(bottom = DirectlineSpacing.lg),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.home_choose_template),
          style = MaterialTheme.typography.titleLarge,
          modifier = Modifier.semantics { heading() },
        )
        IconButton(onClick = onDismiss) {
          Icon(
            imageVector = Icons.Default.Close,
            contentDescription = stringResource(R.string.action_close),
          )
        }
      }
      Spacer(modifier = Modifier.height(DirectlineSpacing.sm))
      if (templates.isEmpty()) {
        Text(
          text = stringResource(R.string.home_no_templates_yet),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(vertical = DirectlineSpacing.md),
        )
      } else {
        val useLabel = stringResource(R.string.action_use)
        LazyColumn(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 420.dp),
        ) {
          items(templates, key = { it.id }) { template ->
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clickable(onClickLabel = "$useLabel ${template.title}") {
                  onSelectTemplate(template)
                }
                .padding(vertical = 10.dp),
            ) {
              Text(
                text = template.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
              Text(
                text = template.content,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
            HorizontalDivider()
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeTemplateFillSheet(
  template: MessageTemplate,
  prefillPhone: String,
  extractVariables: (String) -> List<String>,
  processTemplate: (String, Map<String, String>) -> TemplateProcessResult,
  onApply: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  val keys = remember(template.id) { extractVariables(template.content) }
  val values = remember(template.id) {
    mutableStateMapOf<String, String>().apply {
      if ("phone" in keys && prefillPhone.isNotBlank()) {
        put("phone", prefillPhone)
      }
    }
  }
  val valuesSnapshot = values.toMap()
  val processResult = remember(template.id, valuesSnapshot) {
    processTemplate(template.content, valuesSnapshot)
  }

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
      Text(
        text = stringResource(R.string.templates_preview),
        style = MaterialTheme.typography.labelLarge,
      )
      val previewText = when (processResult) {
        is TemplateProcessResult.Success -> processResult.renderedMessage
        is TemplateProcessResult.MissingVariables -> processResult.partialPreview
      }
      Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
          containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
      ) {
        Text(
          text = previewText,
          style = MaterialTheme.typography.bodyMedium,
          modifier = Modifier.padding(12.dp),
        )
      }
      if (processResult is TemplateProcessResult.MissingVariables) {
        Text(
          text = stringResource(
            R.string.templates_missing_vars,
            processResult.missingKeys.joinToString(", "),
          ),
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.error,
        )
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
          onClick = {
            if (processResult is TemplateProcessResult.Success) {
              onApply(processResult.renderedMessage)
            }
          },
          enabled = processResult is TemplateProcessResult.Success,
        ) {
          Text(stringResource(R.string.action_apply))
        }
      }
    }
  }
}
