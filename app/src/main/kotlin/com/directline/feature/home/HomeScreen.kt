package com.directline.feature.home

import android.content.Intent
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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Dialpad
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import com.directline.core.designsystem.SectionHeader
import com.directline.core.designsystem.StatusBanner
import com.directline.core.template.TemplateProcessResult
import com.directline.core.whatsapp.PhoneNumberValidationResult
import com.directline.core.whatsapp.WhatsAppDestinationBuilder
import com.directline.domain.model.InteractionHistory
import com.directline.domain.model.WhatsAppClient
import java.text.DateFormat
import java.util.Date

private val QuickPayloadPresets = listOf(
  R.string.home_preset_greeting_label to R.string.home_preset_greeting_text,
  R.string.home_preset_on_way_label to R.string.home_preset_on_way_text,
  R.string.home_preset_location_label to R.string.home_preset_location_text,
)

@OptIn(ExperimentalMaterial3Api::class)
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
  val clipboardManager = LocalClipboardManager.current
  val context = LocalContext.current

  var showCountryPicker by rememberSaveable { mutableStateOf(false) }
  var showTemplatePicker by rememberSaveable { mutableStateOf(false) }
  var templateToFillId by rememberSaveable { mutableStateOf<String?>(null) }
  val templateToFill = remember(templateToFillId, state.templates) {
    templateToFillId?.let { id -> state.templates.firstOrNull { it.id == id } }
  }

  LaunchedEffect(incomingSharedText) {
    if (!incomingSharedText.isNullOrBlank()) {
      viewModel.applyIncomingSharedText(incomingSharedText)
      onConsumeSharedText()
    }
  }

  LaunchedEffect(pendingTemplateMessage) {
    if (!pendingTemplateMessage.isNullOrBlank()) {
      viewModel.applyRenderedTemplate(pendingTemplateMessage)
      onConsumePendingTemplate()
    }
  }

  LaunchedEffect(state.feedbackMessage) {
    state.feedbackMessage?.let { msg ->
      onShowSnackbar(msg)
      viewModel.dismissFeedback()
    }
  }

  val copyLinkAction: () -> Unit = {
    val url = state.previewUrl
    if (url != null) {
      clipboardManager.setText(AnnotatedString(url))
      onShowSnackbar("WhatsApp link copied to clipboard.")
    } else {
      onShowSnackbar("Enter a valid phone number first.")
    }
  }

  val shareLinkAction: () -> Unit = {
    val url = state.previewUrl
    if (url != null) {
      val shareIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, url)
      }
      context.startActivity(Intent.createChooser(shareIntent, "Share WhatsApp link"))
    } else {
      onShowSnackbar("Enter a valid phone number first.")
    }
  }

  val pastePhoneAction: () -> Unit = {
    val clipText = clipboardManager.getText()?.text?.trim().orEmpty()
    if (clipText.isNotEmpty()) {
      viewModel.onPhoneInputChanged(clipText)
      onShowSnackbar("Pasted from clipboard.")
    } else {
      onShowSnackbar("Clipboard is empty.")
    }
  }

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
                message = notice,
                isError = false,
                onDismiss = viewModel::dismissSharedNotice,
              )
            }
            DirectChatContent(
              state = state,
              validationMessage = viewModel.validationErrorMessage(state.validationResult),
              onSelectClient = viewModel::onClientSelected,
              onOpenCountryPicker = { showCountryPicker = true },
              onPastePhone = pastePhoneAction,
              onPhoneChanged = viewModel::onPhoneInputChanged,
              onMessageChanged = viewModel::onMessageInputChanged,
              onOpenTemplatePicker = { showTemplatePicker = true },
              onClearForm = viewModel::clearForm,
              onCopyLink = copyLinkAction,
              onShareLink = shareLinkAction,
              onLaunchWhatsApp = { onBeforeWhatsAppLaunch(viewModel::launchWhatsApp) },
            )
          }

          LazyColumn(
            modifier = Modifier.weight(0.85f),
            verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.sm),
          ) {
            item(key = "recent_header") {
              SectionHeader(
                title = stringResource(R.string.home_recent_destinations),
                actionLabel = if (state.recentHistory.isNotEmpty()) stringResource(R.string.action_see_all) else null,
                onActionClick = if (state.recentHistory.isNotEmpty()) onNavigateToHistory else null,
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
                    viewModel.prefillFromHistory(
                      phoneE164 = item.phoneNumberSnapshot,
                      message = item.messagePreview,
                    )
                  },
                  onLaunch = {
                    onBeforeWhatsAppLaunch {
                      viewModel.launchNormalizedNumber(item.phoneNumberSnapshot)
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
                  message = notice,
                  isError = false,
                  onDismiss = viewModel::dismissSharedNotice,
                )
              }
            }

            item(key = "direct_chat_content") {
              DirectChatContent(
                state = state,
                validationMessage = viewModel.validationErrorMessage(state.validationResult),
                onSelectClient = viewModel::onClientSelected,
                onOpenCountryPicker = { showCountryPicker = true },
                onPastePhone = pastePhoneAction,
                onPhoneChanged = viewModel::onPhoneInputChanged,
                onMessageChanged = viewModel::onMessageInputChanged,
                onOpenTemplatePicker = { showTemplatePicker = true },
                onClearForm = viewModel::clearForm,
                onCopyLink = copyLinkAction,
                onShareLink = shareLinkAction,
                onLaunchWhatsApp = { onBeforeWhatsAppLaunch(viewModel::launchWhatsApp) },
              )
            }

            item(key = "recent_header") {
              SectionHeader(
                title = stringResource(R.string.home_recent_destinations),
                actionLabel = if (state.recentHistory.isNotEmpty()) stringResource(R.string.action_see_all) else null,
                onActionClick = if (state.recentHistory.isNotEmpty()) onNavigateToHistory else null,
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
                    viewModel.prefillFromHistory(
                      phoneE164 = item.phoneNumberSnapshot,
                      message = item.messagePreview,
                    )
                  },
                  onLaunch = {
                    onBeforeWhatsAppLaunch {
                      viewModel.launchNormalizedNumber(item.phoneNumberSnapshot)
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
      onSelect = viewModel::onCountrySelected,
      onDismiss = { showCountryPicker = false },
    )
  }

  if (showTemplatePicker) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
      onDismissRequest = { showTemplatePicker = false },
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
          IconButton(onClick = { showTemplatePicker = false }) {
            Icon(
              imageVector = Icons.Default.Close,
              contentDescription = stringResource(R.string.action_close),
            )
          }
        }
        Spacer(modifier = Modifier.height(DirectlineSpacing.sm))
        if (state.templates.isEmpty()) {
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
            items(state.templates, key = { it.id }) { template ->
              Column(
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 48.dp)
                  .clickable(onClickLabel = "$useLabel ${template.title}") {
                    showTemplatePicker = false
                    val vars = viewModel.extractTemplateVariables(template.content)
                    if (vars.isEmpty()) {
                      viewModel.applyRenderedTemplate(template.content)
                    } else {
                      templateToFillId = template.id
                    }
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

  templateToFill?.let { template ->
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val keys = remember(template.id) { viewModel.extractTemplateVariables(template.content) }
    val values = remember(template.id) {
      mutableStateMapOf<String, String>().apply {
        val currentPhone = (state.validationResult as? PhoneNumberValidationResult.Valid)
          ?.normalizedE164 ?: state.phoneInput
        if ("phone" in keys && currentPhone.isNotBlank()) {
          put("phone", currentPhone)
        }
      }
    }
    val valuesSnapshot = values.toMap()
    val processResult = remember(template.id, valuesSnapshot) {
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
          TextButton(onClick = { templateToFillId = null }) {
            Text(stringResource(R.string.action_cancel))
          }
          Spacer(modifier = Modifier.width(8.dp))
          Button(
            onClick = {
              if (processResult is TemplateProcessResult.Success) {
                viewModel.applyRenderedTemplate(processResult.renderedMessage)
                templateToFillId = null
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
}

@Composable
private fun DirectChatContent(
  state: HomeUiState,
  validationMessage: String,
  onSelectClient: (WhatsAppClient) -> Unit,
  onOpenCountryPicker: () -> Unit,
  onPastePhone: () -> Unit,
  onPhoneChanged: (String) -> Unit,
  onMessageChanged: (String) -> Unit,
  onOpenTemplatePicker: () -> Unit,
  onClearForm: () -> Unit,
  onCopyLink: () -> Unit,
  onShareLink: () -> Unit,
  onLaunchWhatsApp: () -> Unit,
) {
  val isValid = state.validationResult is PhoneNumberValidationResult.Valid

  Column(
    modifier = Modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.md),
  ) {
    // 1. WhatsApp vs WA Business Segmented Pill
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(999.dp),
      color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        WhatsAppClient.entries.forEach { client ->
          val selected = state.selectedClient == client
          Surface(
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(999.dp))
              .selectable(
                selected = selected,
                role = Role.RadioButton,
                onClick = { onSelectClient(client) },
              ),
            shape = RoundedCornerShape(999.dp),
            color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
            shadowElevation = if (selected) 2.dp else 0.dp,
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              if (client == WhatsAppClient.WHATSAPP) {
                Box(
                  modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(
                      if (selected) {
                        MaterialTheme.colorScheme.onPrimary
                      } else {
                        MaterialTheme.colorScheme.secondary
                      },
                    ),
                )
              } else {
                Icon(
                  imageVector = Icons.Default.Store,
                  contentDescription = null,
                  tint = if (selected) {
                    MaterialTheme.colorScheme.onPrimary
                  } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                  },
                  modifier = Modifier.size(18.dp),
                )
              }
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = client.displayName,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) {
                  MaterialTheme.colorScheme.onPrimary
                } else {
                  MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    // 2. Phone Number Card
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
      ),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(DirectlineSpacing.md),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Default.Dialpad,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = stringResource(R.string.home_phone_number),
              style = MaterialTheme.typography.titleMedium,
              modifier = Modifier.semantics { heading() },
            )
          }
          Surface(
            modifier = Modifier
              .clip(RoundedCornerShape(999.dp))
              .clickable(onClick = onPastePhone),
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
          ) {
            Row(
              modifier = Modifier
                .heightIn(min = 36.dp)
                .padding(horizontal = 12.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
              Icon(
                imageVector = Icons.Default.ContentPaste,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp),
              )
              Text(
                text = stringResource(R.string.action_paste),
                style = DirectlineMonoText.labelCodeSm,
                color = MaterialTheme.colorScheme.onSurface,
              )
            }
          }
        }

        val countrySemantics = state.selectedCountry?.let {
          "Country ${it.name}, ${it.formattedCallingCode}. Select country"
        } ?: "Select country calling code"
        val isPhoneError = state.phoneInput.isNotBlank() && !isValid
        val fontScale = LocalDensity.current.fontScale

        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
          val stackPhoneInputs = maxWidth < 320.dp || fontScale >= 1.3f
          if (stackPhoneInputs) {
            Column(verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.sm)) {
              CountryPickerPill(
                state = state,
                countrySemantics = countrySemantics,
                showFullName = true,
                onClick = onOpenCountryPicker,
                modifier = Modifier.fillMaxWidth(),
              )
              PhoneNumberField(
                value = state.phoneInput,
                isError = isPhoneError,
                isValid = isValid,
                onValueChange = onPhoneChanged,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          } else {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(DirectlineSpacing.sm),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              CountryPickerPill(
                state = state,
                countrySemantics = countrySemantics,
                showFullName = false,
                onClick = onOpenCountryPicker,
              )
              PhoneNumberField(
                value = state.phoneInput,
                isError = isPhoneError,
                isValid = isValid,
                onValueChange = onPhoneChanged,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }

        // Live Canonical E.164 Verification Row
        if (state.phoneInput.isNotBlank()) {
          val validResult = state.validationResult as? PhoneNumberValidationResult.Valid
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            if (validResult != null) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f),
              ) {
                Icon(
                  imageVector = Icons.Default.Lock,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.secondary,
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = validResult.normalizedE164,
                  style = DirectlineMonoText.labelCodeSm,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.primary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              Text(
                text = stringResource(R.string.home_valid),
                style = DirectlineMonoText.labelCodeSm,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.secondary,
              )
            } else {
              Text(
                text = validationMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.weight(1f),
              )
            }
          }
        }
      }
    }

    // 4. Initial Payload Card
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
      colors = CardDefaults.cardColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
      ),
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
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Chat,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = stringResource(R.string.home_message),
              style = MaterialTheme.typography.titleMedium,
              modifier = Modifier.semantics { heading() },
            )
          }
          Text(
            text = "${state.messageInput.length} / ${WhatsAppDestinationBuilder.MAX_MESSAGE_LENGTH}",
            style = DirectlineMonoText.labelCodeSm,
            color = if (state.messageInput.length >= WhatsAppDestinationBuilder.MAX_MESSAGE_LENGTH) {
              MaterialTheme.colorScheme.error
            } else {
              MaterialTheme.colorScheme.onSurfaceVariant
            },
          )
        }

        // Quick Template Insertion Chips
        LazyRow(
          horizontalArrangement = Arrangement.spacedBy(DirectlineSpacing.sm),
        ) {
          items(QuickPayloadPresets, key = { it.first }) { (labelRes, presetTextRes) ->
            val label = stringResource(labelRes)
            val presetText = stringResource(presetTextRes)
            Surface(
              modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable { onMessageChanged(presetText) },
              shape = RoundedCornerShape(999.dp),
              color = MaterialTheme.colorScheme.surface,
              shadowElevation = 1.dp,
            ) {
              Row(
                modifier = Modifier
                  .heightIn(min = 36.dp)
                  .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.Add,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(15.dp),
                )
                Text(
                  text = label,
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
            }
          }
          item(key = "all_templates_chip") {
            Surface(
              modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable(onClick = onOpenTemplatePicker),
              shape = RoundedCornerShape(999.dp),
              color = MaterialTheme.colorScheme.surfaceContainerHighest,
            ) {
              Row(
                modifier = Modifier
                  .heightIn(min = 36.dp)
                  .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = stringResource(R.string.nav_templates),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }

        OutlinedTextField(
          value = state.messageInput,
          onValueChange = onMessageChanged,
          placeholder = { Text(stringResource(R.string.home_message_placeholder)) },
          minLines = 3,
          maxLines = 6,
          shape = RoundedCornerShape(12.dp),
          colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedBorderColor = Color.Transparent,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
          ),
          modifier = Modifier.fillMaxWidth(),
        )

        // Direct Deep Link Preview Pill
        state.previewUrl?.let { url ->
          Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(10.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Icon(
                imageVector = Icons.Default.Link,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp),
              )
              Text(
                text = url.removePrefix("https://"),
                style = DirectlineMonoText.labelCodeSm,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
              Row(
                modifier = Modifier
                  .clip(RoundedCornerShape(8.dp))
                  .clickable(onClick = onCopyLink)
                  .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.ContentCopy,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(14.dp),
                )
                Text(
                  text = stringResource(R.string.action_copy),
                  style = MaterialTheme.typography.labelMedium,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }

        if (state.phoneInput.isNotBlank() || state.messageInput.isNotBlank()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
          ) {
            TextButton(onClick = onClearForm) {
              Text(stringResource(R.string.home_clear_draft))
            }
          }
        }
      }
    }

    // 5. Primary Action Stack
    Column(verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.sm)) {
      Button(
        onClick = onLaunchWhatsApp,
        enabled = isValid,
        shape = RoundedCornerShape(999.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
          contentColor = MaterialTheme.colorScheme.onPrimary,
          disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
          disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 52.dp),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Filled.Send,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = stringResource(
            if (state.selectedClient == WhatsAppClient.WHATSAPP_BUSINESS) {
              R.string.home_open_wa_business
            } else {
              R.string.home_open_whatsapp
            },
          ),
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
          imageVector = Icons.AutoMirrored.Filled.ArrowForward,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(DirectlineSpacing.sm),
      ) {
        Surface(
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(enabled = isValid, onClick = onCopyLink),
          shape = RoundedCornerShape(999.dp),
          color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = Icons.Default.Link,
              contentDescription = null,
              tint = if (isValid) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
              },
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.home_copy_link),
              style = MaterialTheme.typography.labelLarge,
              color = if (isValid) {
                MaterialTheme.colorScheme.primary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
              },
            )
          }
        }

        Surface(
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(999.dp))
            .clickable(enabled = isValid, onClick = onShareLink),
          shape = RoundedCornerShape(999.dp),
          color = MaterialTheme.colorScheme.surfaceContainer,
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
          ) {
            Icon(
              imageVector = Icons.Default.Share,
              contentDescription = null,
              tint = if (isValid) {
                MaterialTheme.colorScheme.onSurface
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
              },
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = stringResource(R.string.action_share),
              style = MaterialTheme.typography.labelLarge,
              color = if (isValid) {
                MaterialTheme.colorScheme.onSurface
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
              },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CountryPickerPill(
  state: HomeUiState,
  countrySemantics: String,
  showFullName: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier
      .heightIn(min = 56.dp)
      .clip(RoundedCornerShape(12.dp))
      .clickable(onClick = onClick)
      .semantics { contentDescription = countrySemantics },
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceContainer,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      val label = state.selectedCountry?.let {
        val flag = it.flagEmoji.takeIf { f -> f.isNotEmpty() }?.let { f -> "$f " }.orEmpty()
        if (showFullName) "$flag${it.name} (${it.formattedCallingCode})" else "$flag${it.formattedCallingCode}"
      } ?: if (showFullName) "Select country" else "Country"

      Text(
        text = label,
        style = DirectlineMonoText.labelCode,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Icon(
        imageVector = Icons.Default.ArrowDropDown,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun PhoneNumberField(
  value: String,
  isError: Boolean,
  isValid: Boolean,
  onValueChange: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  OutlinedTextField(
    value = value,
    onValueChange = onValueChange,
    placeholder = { Text("+57 300 123 4567", style = DirectlineMonoText.labelCode) },
    textStyle = DirectlineMonoText.labelCode,
    singleLine = true,
    shape = RoundedCornerShape(12.dp),
    colors = OutlinedTextFieldDefaults.colors(
      focusedContainerColor = MaterialTheme.colorScheme.surface,
      unfocusedContainerColor = MaterialTheme.colorScheme.surface,
      unfocusedBorderColor = Color.Transparent,
      focusedBorderColor = MaterialTheme.colorScheme.primary,
      errorBorderColor = MaterialTheme.colorScheme.error,
    ),
    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
    trailingIcon = {
      Row(verticalAlignment = Alignment.CenterVertically) {
        if (isValid) {
          Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = "Valid phone number",
            tint = MaterialTheme.colorScheme.secondary,
            modifier = Modifier.size(20.dp),
          )
        }
        if (value.isNotEmpty()) {
          IconButton(onClick = { onValueChange("") }) {
            Icon(Icons.Default.Clear, contentDescription = "Clear phone number")
          }
        }
      }
    },
    isError = isError,
    modifier = modifier,
  )
}

@Composable
private fun RecentHistoryCard(
  item: InteractionHistory,
  onPrefill: () -> Unit,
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
