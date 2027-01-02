package com.directline.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.directline.R
import com.directline.core.designsystem.CountryPickerBottomSheet
import com.directline.core.designsystem.DirectlineMonoText
import com.directline.core.designsystem.DirectlineSpacing
import com.directline.core.designsystem.DirectlineTopBar
import com.directline.core.designsystem.EmptyStateCard
import com.directline.core.designsystem.ReadableWidthContainer
import com.directline.core.designsystem.StatusBanner
import com.directline.core.ui.PlatformActions
import com.directline.core.ui.asString
import com.directline.core.ui.resolve
import com.directline.core.whatsapp.PhoneNumberValidationResult
import com.directline.domain.model.InteractionHistory
import com.directline.feature.home.components.HomeActionStack
import com.directline.feature.home.components.HomeClientSelector
import com.directline.feature.home.components.HomeMessageCard
import com.directline.feature.home.components.HomePhoneCard
import com.directline.feature.home.components.HomeTemplateFillSheet
import com.directline.feature.home.components.HomeTemplatePickerSheet
import java.text.DateFormat
import java.util.Date

@Composable
fun HomeScreen(
  incomingSharedText: String?,
  onConsumeSharedText: () -> Unit,
  pendingTemplateMessage: String?,
  onConsumePendingTemplate: () -> Unit,
  onNavigateToHistory: () -> Unit,
  onBeforeWhatsAppLaunch: (proceed: () -> Unit) -> Unit,
  onShowSnackbar: (String) -> Unit,
  viewModel: HomeViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val context = LocalContext.current

  var showCountryPicker by rememberSaveable { mutableStateOf(false) }
  var showTemplatePicker by rememberSaveable { mutableStateOf(false) }
  var templateToFillId by rememberSaveable { mutableStateOf<String?>(null) }
  var pendingDeleteRecentPhone by rememberSaveable { mutableStateOf<String?>(null) }
  var showClearHistoryConfirm by rememberSaveable { mutableStateOf(false) }
  val templateToFill = remember(templateToFillId, state.templates) {
    templateToFillId?.let { id -> state.templates.firstOrNull { it.id == id } }
  }

  LaunchedEffect(incomingSharedText) {
    if (!incomingSharedText.isNullOrBlank()) {
      viewModel.onAction(HomeUiAction.ApplySharedText(incomingSharedText))
      onConsumeSharedText()
    }
  }

  LaunchedEffect(pendingTemplateMessage) {
    if (!pendingTemplateMessage.isNullOrBlank()) {
      viewModel.onAction(HomeUiAction.ApplyRenderedTemplate(pendingTemplateMessage))
      onConsumePendingTemplate()
    }
  }

  LaunchedEffect(viewModel) {
    viewModel.effects.collect { effect ->
      when (effect) {
        is HomeUiEffect.ShowSnackbar -> onShowSnackbar(effect.message.resolve(context))
        is HomeUiEffect.CopyToClipboard -> {
          PlatformActions.copyToClipboard(context, "WhatsApp Link", effect.text)
          onShowSnackbar(effect.confirmation.resolve(context))
        }
        is HomeUiEffect.ShareText -> {
          PlatformActions.shareText(
            context = context,
            text = effect.text,
            chooserTitle = context.getString(R.string.action_share),
          )
        }
      }
    }
  }

  val pastePhoneAction: () -> Unit = {
    val clipText = PlatformActions.readClipboardText(context)?.trim().orEmpty()
    if (clipText.isNotEmpty()) {
      viewModel.onAction(HomeUiAction.PhoneChanged(clipText))
    }
  }

  val validationMessage = viewModel.validationErrorText(state.validationResult).asString()

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      DirectlineTopBar(subtitle = stringResource(R.string.nav_direct_chat))
    },
  ) { innerPadding ->
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding)
        .imePadding(),
    ) {
      val isTwoPane = maxWidth >= 600.dp

      if (isTwoPane) {
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(DirectlineSpacing.md),
          horizontalArrangement = Arrangement.spacedBy(DirectlineSpacing.lg),
        ) {
          Column(
            modifier = Modifier
              .weight(1.15f)
              .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.md),
          ) {
            state.incomingSharedNotice?.let { notice ->
              StatusBanner(
                message = notice.asString(),
                isError = false,
                onDismiss = { viewModel.onAction(HomeUiAction.DismissSharedNotice) },
              )
            }
            DirectChatContent(
              state = state,
              validationMessage = validationMessage,
              onAction = viewModel::onAction,
              onOpenCountryPicker = { showCountryPicker = true },
              onPastePhone = pastePhoneAction,
              onOpenTemplatePicker = { showTemplatePicker = true },
              onLaunchWhatsApp = {
                onBeforeWhatsAppLaunch { viewModel.onAction(HomeUiAction.LaunchWhatsApp) }
              },
            )
          }

          LazyColumn(
            modifier = Modifier.weight(0.85f),
            verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.sm),
          ) {
            item(key = "recent_header") {
              RecentDestinationsHeader(
                hasItems = state.recentHistory.isNotEmpty(),
                onClearAll = { showClearHistoryConfirm = true },
                onSeeAll = onNavigateToHistory,
              )
            }

            if (state.recentHistory.isEmpty()) {
              item(key = "recent_empty") {
                EmptyStateCard(
                  icon = Icons.Default.History,
                  title = stringResource(R.string.home_no_recent_title),
                  description = stringResource(R.string.home_no_recent_desc),
                )
              }
            } else {
              items(state.recentHistory, key = { it.id }) { item ->
                RecentHistoryCard(
                  item = item,
                  onPrefill = {
                    viewModel.onAction(
                      HomeUiAction.PrefillFromHistory(
                        phoneE164 = item.phoneNumberSnapshot,
                        message = item.messagePreview,
                      ),
                    )
                  },
                  onDelete = { pendingDeleteRecentPhone = item.phoneNumberSnapshot },
                  onLaunch = {
                    onBeforeWhatsAppLaunch {
                      viewModel.onAction(HomeUiAction.LaunchNormalized(item.phoneNumberSnapshot))
                    }
                  },
                )
              }
            }
          }
        }
      } else {
        ReadableWidthContainer {
          LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(DirectlineSpacing.md),
            verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.md),
          ) {
            state.incomingSharedNotice?.let { notice ->
              item(key = "shared_notice") {
                StatusBanner(
                  message = notice.asString(),
                  isError = false,
                  onDismiss = { viewModel.onAction(HomeUiAction.DismissSharedNotice) },
                )
              }
            }

            item(key = "direct_chat_content") {
              DirectChatContent(
                state = state,
                validationMessage = validationMessage,
                onAction = viewModel::onAction,
                onOpenCountryPicker = { showCountryPicker = true },
                onPastePhone = pastePhoneAction,
                onOpenTemplatePicker = { showTemplatePicker = true },
                onLaunchWhatsApp = {
                  onBeforeWhatsAppLaunch { viewModel.onAction(HomeUiAction.LaunchWhatsApp) }
                },
              )
            }

            item(key = "recent_header") {
              RecentDestinationsHeader(
                hasItems = state.recentHistory.isNotEmpty(),
                onClearAll = { showClearHistoryConfirm = true },
                onSeeAll = onNavigateToHistory,
              )
            }

            if (state.recentHistory.isEmpty()) {
              item(key = "recent_empty") {
                EmptyStateCard(
                  icon = Icons.Default.History,
                  title = stringResource(R.string.home_no_recent_title),
                  description = stringResource(R.string.home_no_recent_desc),
                )
              }
            } else {
              items(state.recentHistory, key = { it.id }) { item ->
                RecentHistoryCard(
                  item = item,
                  onPrefill = {
                    viewModel.onAction(
                      HomeUiAction.PrefillFromHistory(
                        phoneE164 = item.phoneNumberSnapshot,
                        message = item.messagePreview,
                      ),
                    )
                  },
                  onDelete = { pendingDeleteRecentPhone = item.phoneNumberSnapshot },
                  onLaunch = {
                    onBeforeWhatsAppLaunch {
                      viewModel.onAction(HomeUiAction.LaunchNormalized(item.phoneNumberSnapshot))
                    }
                  },
                )
              }
            }
          }
        }
      }
    }
  }

  if (showCountryPicker) {
    CountryPickerBottomSheet(
      countries = state.countries,
      selectedIso = state.selectedCountry?.isoCode,
      allowClear = true,
      onSelect = { viewModel.onAction(HomeUiAction.SelectCountry(it)) },
      onDismiss = { showCountryPicker = false },
    )
  }

  if (showTemplatePicker) {
    HomeTemplatePickerSheet(
      templates = state.templates,
      onSelectTemplate = { template ->
        showTemplatePicker = false
        val vars = viewModel.extractTemplateVariables(template.content)
        if (vars.isEmpty()) {
          viewModel.onAction(HomeUiAction.ApplyRenderedTemplate(template.content))
        } else {
          templateToFillId = template.id
        }
      },
      onDismiss = { showTemplatePicker = false },
    )
  }

  templateToFill?.let { template ->
    val prefillPhone = (state.validationResult as? PhoneNumberValidationResult.Valid)
      ?.normalizedE164 ?: state.phoneInput
    HomeTemplateFillSheet(
      template = template,
      prefillPhone = prefillPhone,
      extractVariables = viewModel::extractTemplateVariables,
      processTemplate = viewModel::processTemplate,
      onApply = { rendered ->
        viewModel.onAction(HomeUiAction.ApplyRenderedTemplate(rendered))
        templateToFillId = null
      },
      onDismiss = { templateToFillId = null },
    )
  }

  pendingDeleteRecentPhone?.let { phone ->
    AlertDialog(
      onDismissRequest = { pendingDeleteRecentPhone = null },
      title = { Text(stringResource(R.string.history_delete_title)) },
      text = { Text(stringResource(R.string.history_delete_body, phone)) },
      confirmButton = {
        Button(
          onClick = {
            viewModel.onAction(HomeUiAction.DeleteRecentContact(phone))
            pendingDeleteRecentPhone = null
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
        TextButton(onClick = { pendingDeleteRecentPhone = null }) {
          Text(stringResource(R.string.action_cancel))
        }
      },
    )
  }

  if (showClearHistoryConfirm) {
    AlertDialog(
      onDismissRequest = { showClearHistoryConfirm = false },
      title = { Text(stringResource(R.string.history_clear_confirm_title)) },
      text = { Text(stringResource(R.string.history_clear_confirm_body)) },
      confirmButton = {
        Button(
          onClick = {
            viewModel.onAction(HomeUiAction.ClearAllHistory)
            showClearHistoryConfirm = false
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
          ),
        ) {
          Text(stringResource(R.string.history_clear_all))
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearHistoryConfirm = false }) {
          Text(stringResource(R.string.action_cancel))
        }
      },
    )
  }
}

@Composable
private fun RecentDestinationsHeader(
  hasItems: Boolean,
  onClearAll: () -> Unit,
  onSeeAll: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = stringResource(R.string.home_recent_destinations),
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onSurface,
      modifier = Modifier
        .weight(1f)
        .semantics { heading() },
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
    if (hasItems) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onClearAll) {
          Icon(
            imageVector = Icons.Default.DeleteSweep,
            contentDescription = stringResource(R.string.history_clear_all),
            tint = MaterialTheme.colorScheme.error,
          )
        }
        TextButton(onClick = onSeeAll) {
          Text(text = stringResource(R.string.action_see_all))
        }
      }
    }
  }
}

@Composable
private fun DirectChatContent(
  state: HomeUiState,
  validationMessage: String,
  onAction: (HomeUiAction) -> Unit,
  onOpenCountryPicker: () -> Unit,
  onPastePhone: () -> Unit,
  onOpenTemplatePicker: () -> Unit,
  onLaunchWhatsApp: () -> Unit,
) {
  val isValid = state.validationResult is PhoneNumberValidationResult.Valid

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.md),
  ) {
    HomeClientSelector(
      selectedClient = state.selectedClient,
      onSelectClient = { onAction(HomeUiAction.SelectClient(it)) },
    )

    HomePhoneCard(
      phoneInput = state.phoneInput,
      selectedCountry = state.selectedCountry,
      validationResult = state.validationResult,
      validationMessage = validationMessage,
      onOpenCountryPicker = onOpenCountryPicker,
      onPastePhone = onPastePhone,
      onPhoneChanged = { onAction(HomeUiAction.PhoneChanged(it)) },
    )

    HomeMessageCard(
      phoneInput = state.phoneInput,
      messageInput = state.messageInput,
      previewUrl = state.previewUrl,
      onMessageChanged = { onAction(HomeUiAction.MessageChanged(it)) },
      onOpenTemplatePicker = onOpenTemplatePicker,
      onCopyLink = { onAction(HomeUiAction.CopyLink) },
      onClearForm = { onAction(HomeUiAction.ClearForm) },
    )

    HomeActionStack(
      isValid = isValid,
      selectedClient = state.selectedClient,
      onLaunchWhatsApp = onLaunchWhatsApp,
      onCopyLink = { onAction(HomeUiAction.CopyLink) },
      onShareLink = { onAction(HomeUiAction.ShareLink) },
    )
  }
}

@Composable
private fun RecentHistoryCard(
  item: InteractionHistory,
  onPrefill: () -> Unit,
  onDelete: () -> Unit,
  onLaunch: () -> Unit,
) {
  val label = item.phoneNumberSnapshot
  val formattedTime = remember(item.createdAt) {
    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)
      .format(Date(item.createdAt))
  }
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(
        onClickLabel = "Prefill $label in launcher",
        onClick = onPrefill,
      ),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(
      containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
    ),
    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        modifier = Modifier
          .size(36.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.surfaceContainer),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Default.Phone,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(18.dp),
        )
      }
      Spacer(modifier = Modifier.width(12.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = label,
          style = DirectlineMonoText.labelCode,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = formattedTime,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      IconButton(onClick = onDelete) {
        Icon(
          imageVector = Icons.Default.DeleteOutline,
          contentDescription = stringResource(R.string.history_delete_body, label),
          tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      IconButton(onClick = onLaunch) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.Send,
          contentDescription = "Open $label in WhatsApp",
          tint = MaterialTheme.colorScheme.primary,
        )
      }
    }
  }
}
