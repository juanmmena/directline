package com.directline.feature.history

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Notes
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.directline.R
import com.directline.core.designsystem.DirectlineMonoText
import com.directline.core.designsystem.DirectlineSpacing
import com.directline.core.designsystem.DirectlineTopBar
import com.directline.core.designsystem.EmptyStateCard
import com.directline.core.designsystem.ReadableWidthContainer
import com.directline.core.ui.PlatformActions
import com.directline.core.ui.resolve
import com.directline.domain.model.InteractionHistory
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
  onBeforeWhatsAppLaunch: (proceed: () -> Unit) -> Unit,
  onShowSnackbar: (String) -> Unit,
  viewModel: HistoryViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current

  var showClearConfirm by rememberSaveable { mutableStateOf(false) }
  var pendingDeleteItemId by rememberSaveable { mutableStateOf<String?>(null) }
  val pendingDeleteItem = remember(pendingDeleteItemId, state.items) {
    pendingDeleteItemId?.let { id -> state.items.firstOrNull { it.id == id } }
  }

  val todayLabel = stringResource(R.string.history_today)
  val yesterdayLabel = stringResource(R.string.history_yesterday)
  val groupedItems = remember(state.items, todayLabel, yesterdayLabel) {
    groupHistoryByDay(state.items, todayLabel, yesterdayLabel)
  }

  LaunchedEffect(viewModel) {
    viewModel.effects.collect { effect ->
      when (effect) {
        is HistoryUiEffect.ShowSnackbar -> onShowSnackbar(effect.message.resolve(context))
      }
    }
  }

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      DirectlineTopBar(
        subtitle = stringResource(R.string.nav_history),
        actions = {
          if (state.totalCount > 0) {
            IconButton(onClick = { showClearConfirm = true }) {
              Icon(
                imageVector = Icons.Default.DeleteSweep,
                contentDescription = stringResource(R.string.history_clear_all),
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        },
      )
    },
  ) { innerPadding ->
    ReadableWidthContainer(modifier = Modifier.padding(innerPadding)) {
      LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(DirectlineSpacing.md),
        verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.md),
      ) {
        // 1. Compact History Summary Row
        item(key = "history_summary") {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "${state.totalCount}",
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.semantics { heading() },
              )
              Text(
                text = stringResource(R.string.history_stored_local),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (state.totalCount > 0) {
              TextButton(
                onClick = { showClearConfirm = true },
                colors = ButtonDefaults.textButtonColors(
                  contentColor = MaterialTheme.colorScheme.error,
                ),
              ) {
                Icon(
                  imageVector = Icons.Default.DeleteSweep,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(stringResource(R.string.history_clear_all))
              }
            }
          }
        }

        // 2. Search Bar
        if (state.totalCount > 0 || state.searchQuery.isNotEmpty()) {
          item(key = "history_search") {
            OutlinedTextField(
              value = state.searchQuery,
              onValueChange = { viewModel.onAction(HistoryUiAction.SearchQueryChanged(it)) },
              placeholder = { Text(stringResource(R.string.history_search_placeholder)) },
              leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
              trailingIcon = {
                if (state.searchQuery.isNotEmpty()) {
                  IconButton(onClick = { viewModel.onAction(HistoryUiAction.SearchQueryChanged("")) }) {
                    Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.action_clear))
                  }
                }
              },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
              ),
              modifier = Modifier.fillMaxWidth(),
            )
          }
        }

        // 3. Grouped Timeline Feed
        if (state.items.isEmpty()) {
          item(key = "history_empty") {
            EmptyStateCard(
              icon = Icons.Default.History,
              title = stringResource(
                if (state.searchQuery.isNotBlank()) {
                  R.string.history_no_match_title
                } else {
                  R.string.history_empty_title
                },
              ),
              description = stringResource(
                if (state.searchQuery.isNotBlank()) {
                  R.string.history_no_match_desc
                } else {
                  R.string.history_empty_desc
                },
              ),
            )
          }
        } else {
          groupedItems.forEach { group ->
            item(key = "header_${group.label}_${group.dateText}") {
              Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = group.label,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                  )
                  Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                  ) {
                    Text(
                      text = "${group.items.size} ${if (group.items.size == 1) "entry" else "entries"}",
                      style = DirectlineMonoText.labelCodeSm,
                      color = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                  }
                }
                Text(
                  text = group.dateText,
                  style = DirectlineMonoText.labelCodeSm,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }

            items(group.items, key = { it.id }) { item ->
              val flag = remember(item.phoneNumberSnapshot) {
                viewModel.flagForPhone(item.phoneNumberSnapshot)
              }
              val linkCopiedText = stringResource(R.string.msg_link_copied)
              HistoryEntryCard(
                item = item,
                flagEmoji = flag,
                onCopyLink = {
                  val url = viewModel.buildDestinationUrl(item)
                  if (url != null) {
                    PlatformActions.copyToClipboard(context, "WhatsApp Link", url)
                    onShowSnackbar(linkCopiedText)
                  }
                },
                onDelete = { pendingDeleteItemId = item.id },
                onQuickReopen = {
                  onBeforeWhatsAppLaunch { viewModel.onAction(HistoryUiAction.ReopenDestination(item)) }
                },
              )
            }
          }
        }
      }
    }
  }

  if (showClearConfirm) {
    AlertDialog(
      onDismissRequest = { showClearConfirm = false },
      title = { Text(stringResource(R.string.history_clear_confirm_title)) },
      text = { Text(stringResource(R.string.history_clear_confirm_body)) },
      confirmButton = {
        Button(
          onClick = {
            viewModel.onAction(HistoryUiAction.ClearHistory)
            showClearConfirm = false
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
          ),
        ) {
          Text(stringResource(R.string.action_clear))
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearConfirm = false }) {
          Text(stringResource(R.string.action_cancel))
        }
      },
    )
  }

  pendingDeleteItem?.let { item ->
    AlertDialog(
      onDismissRequest = { pendingDeleteItemId = null },
      title = { Text(stringResource(R.string.history_delete_title)) },
      text = { Text(stringResource(R.string.history_delete_body, item.phoneNumberSnapshot)) },
      confirmButton = {
        Button(
          onClick = {
            viewModel.onAction(HistoryUiAction.DeleteItem(item.id))
            pendingDeleteItemId = null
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
        TextButton(onClick = { pendingDeleteItemId = null }) {
          Text(stringResource(R.string.action_cancel))
        }
      },
    )
  }
}

@Composable
private fun HistoryEntryCard(
  item: InteractionHistory,
  flagEmoji: String,
  onCopyLink: () -> Unit,
  onDelete: () -> Unit,
  onQuickReopen: () -> Unit,
) {
  val formattedTime = remember(item.createdAt) {
    DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(item.createdAt))
  }
  val hasMessage = !item.messagePreview.isNullOrBlank()

  Card(
    modifier = Modifier.fillMaxWidth(),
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
            .size(40.dp)
            .clip(CircleShape)
            .background(
              if (hasMessage) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
              } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
              },
            ),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = if (hasMessage) Icons.AutoMirrored.Filled.Chat else Icons.Default.Dialpad,
            contentDescription = null,
            tint = if (hasMessage) {
              MaterialTheme.colorScheme.onSecondaryContainer
            } else {
              MaterialTheme.colorScheme.primary
            },
            modifier = Modifier.size(20.dp),
          )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
          val prefix = flagEmoji.takeIf { it.isNotEmpty() }?.let { "$it " }.orEmpty()
          Text(
            text = "$prefix${item.phoneNumberSnapshot}",
            style = DirectlineMonoText.labelCode,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = formattedTime,
            style = DirectlineMonoText.labelCodeSm,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Spacer(modifier = Modifier.width(DirectlineSpacing.sm))
        IconButton(onClick = onCopyLink) {
          Icon(
            imageVector = Icons.Default.Link,
            contentDescription = "Copy WhatsApp link for ${item.phoneNumberSnapshot}",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Spacer(modifier = Modifier.width(DirectlineSpacing.sm))
        IconButton(onClick = onDelete) {
          Icon(
            imageVector = Icons.Default.DeleteOutline,
            contentDescription = "Delete history record for ${item.phoneNumberSnapshot}",
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Message snippet box
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
          verticalAlignment = Alignment.Top,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = if (hasMessage) Icons.AutoMirrored.Filled.Chat else Icons.AutoMirrored.Filled.Notes,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier
              .padding(top = 2.dp)
              .size(15.dp),
          )
          Text(
            text = if (hasMessage) "\"${item.messagePreview}\"" else stringResource(R.string.history_no_message),
            style = MaterialTheme.typography.bodySmall,
            fontStyle = if (hasMessage) FontStyle.Normal else FontStyle.Italic,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
      ) {
        Button(
          onClick = onQuickReopen,
          shape = RoundedCornerShape(10.dp),
          contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
          modifier = Modifier.heightIn(min = 40.dp),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(stringResource(R.string.action_open))
        }
      }
    }
  }
}

private data class HistoryDayGroup(
  val label: String,
  val dateText: String,
  val items: List<InteractionHistory>,
)

private fun groupHistoryByDay(
  items: List<InteractionHistory>,
  todayLabel: String,
  yesterdayLabel: String,
): List<HistoryDayGroup> {
  if (items.isEmpty()) return emptyList()
  val nowCal = Calendar.getInstance()
  val todayYear = nowCal.get(Calendar.YEAR)
  val todayDay = nowCal.get(Calendar.DAY_OF_YEAR)
  val shortDateFormat = DateFormat.getDateInstance(DateFormat.MEDIUM)

  return items.groupBy { item ->
    val cal = Calendar.getInstance().apply { timeInMillis = item.createdAt }
    val year = cal.get(Calendar.YEAR)
    val day = cal.get(Calendar.DAY_OF_YEAR)
    val label = when {
      year == todayYear && day == todayDay -> todayLabel
      year == todayYear && day == todayDay - 1 -> yesterdayLabel
      else -> shortDateFormat.format(Date(item.createdAt))
    }
    label to shortDateFormat.format(Date(item.createdAt))
  }.map { (key, grouped) ->
    HistoryDayGroup(
      label = key.first,
      dateText = key.second,
      items = grouped,
    )
  }
}
