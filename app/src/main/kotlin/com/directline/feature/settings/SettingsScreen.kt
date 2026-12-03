package com.directline.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.directline.BuildConfig
import com.directline.core.designsystem.CountryPickerDialog
import com.directline.core.designsystem.DirectlineLogoMark
import com.directline.core.designsystem.DirectlineSpacing
import com.directline.core.designsystem.ReadableWidthContainer
import com.directline.domain.model.ThemeMode

private enum class LegalSheet {
  ABOUT,
  PRIVACY,
  TERMS,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  onShowSnackbar: (String) -> Unit,
  viewModel: SettingsViewModel = hiltViewModel(),
) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()

  var showCountryPicker by rememberSaveable { mutableStateOf(false) }
  var showDeleteAllConfirm by rememberSaveable { mutableStateOf(false) }
  var activeLegalSheet by rememberSaveable { mutableStateOf<LegalSheet?>(null) }
  var defaultMessageDraft by rememberSaveable { mutableStateOf(state.preferences.defaultMessagePrefix) }

  LaunchedEffect(state.preferences.defaultMessagePrefix) {
    defaultMessageDraft = state.preferences.defaultMessagePrefix
  }

  LaunchedEffect(state.feedbackMessage) {
    state.feedbackMessage?.let { msg ->
      onShowSnackbar(msg)
      viewModel.dismissFeedback()
    }
  }

  Scaffold(
    contentWindowInsets = WindowInsets(0, 0, 0, 0),
    topBar = {
      TopAppBar(
        title = { Text("Settings") },
      )
    },
  ) { innerPadding ->
    ReadableWidthContainer(modifier = Modifier.padding(innerPadding)) {
      LazyColumn(
        modifier = Modifier
          .fillMaxSize()
          .imePadding(),
        contentPadding = PaddingValues(DirectlineSpacing.md),
        verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.md),
      ) {
        item(key = "appearance_card") {
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(DirectlineSpacing.md),
              verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.sm),
            ) {
              Text(
                text = "Appearance",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
              )
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(DirectlineSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.xs),
              ) {
                ThemeMode.entries.forEach { mode ->
                  FilterChip(
                    selected = state.preferences.themeMode == mode,
                    onClick = { viewModel.setThemeMode(mode) },
                    label = {
                      Text(
                        when (mode) {
                          ThemeMode.SYSTEM -> "System"
                          ThemeMode.LIGHT -> "Light"
                          ThemeMode.DARK -> "Dark"
                        },
                      )
                    },
                  )
                }
              }
            }
          }
        }

        item(key = "defaults_card") {
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(DirectlineSpacing.md),
              verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.sm),
            ) {
              Text(
                text = "Launcher Defaults",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
              )
              OutlinedButton(
                onClick = { showCountryPicker = true },
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 48.dp),
              ) {
                Text(
                  text = state.defaultCountry?.let {
                    val flag = it.flagEmoji.takeIf { f -> f.isNotEmpty() }?.let { f -> "$f " }.orEmpty()
                    "Default Country: $flag${it.name} (${it.formattedCallingCode})"
                  } ?: "Default Country: None (always choose explicitly)",
                )
              }
              OutlinedTextField(
                value = defaultMessageDraft,
                onValueChange = { defaultMessageDraft = it },
                label = { Text("Default message draft (optional)") },
                modifier = Modifier.fillMaxWidth(),
              )
              Button(
                onClick = { viewModel.setDefaultMessagePrefix(defaultMessageDraft) },
                modifier = Modifier.heightIn(min = 48.dp),
              ) {
                Text("Save Default Message")
              }
            }
          }
        }

        item(key = "privacy_card") {
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(DirectlineSpacing.md),
              verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.sm),
            ) {
              Text(
                text = "Privacy & Local Data",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
              )
              Text(
                text = "• Local-first storage for templates, history, and preferences (no account or backend).\n" +
                  "• Does not access Android Contacts or read WhatsApp conversations.\n" +
                  "• Uses official WhatsApp Click to Chat (https://wa.me) links via Android Intents.\n" +
                  "• Automatic Android cloud backup is disabled.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Button(
                onClick = { showDeleteAllConfirm = true },
                colors = ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.error,
                  contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 48.dp),
              ) {
                Icon(Icons.Default.DeleteForever, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Delete All Local Data")
              }
            }
          }
        }

        item(key = "about_legal_card") {
          Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
          ) {
            Column(
              modifier = Modifier
                .fillMaxWidth()
                .padding(DirectlineSpacing.md),
              verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.xs),
            ) {
              Text(
                text = "About & Legal",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
              )
              Spacer(modifier = Modifier.height(DirectlineSpacing.xs))
              SettingsNavigationRow(
                icon = Icons.Default.Info,
                title = "About Directline",
                subtitle = "Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                onClick = { activeLegalSheet = LegalSheet.ABOUT },
              )
              HorizontalDivider()
              SettingsNavigationRow(
                icon = Icons.Default.PrivacyTip,
                title = "Privacy Policy",
                subtitle = "Local-first storage, permissions, and ads",
                onClick = { activeLegalSheet = LegalSheet.PRIVACY },
              )
              HorizontalDivider()
              SettingsNavigationRow(
                icon = Icons.Default.Description,
                title = "Terms of Use",
                subtitle = "Usage terms, WhatsApp disclaimer, and liability",
                onClick = { activeLegalSheet = LegalSheet.TERMS },
              )
            }
          }
        }
      }
    }
  }

  if (showCountryPicker) {
    CountryPickerDialog(
      countries = state.countries,
      selectedIso = state.defaultCountry?.isoCode,
      allowClear = true,
      onSelect = viewModel::setDefaultCountry,
      onDismiss = { showCountryPicker = false },
    )
  }

  if (showDeleteAllConfirm) {
    AlertDialog(
      onDismissRequest = { showDeleteAllConfirm = false },
      title = { Text("Delete all local data?") },
      text = {
        Text("This permanently deletes all templates, history, and preferences stored on this device.")
      },
      confirmButton = {
        Button(
          onClick = {
            viewModel.deleteAllLocalData()
            showDeleteAllConfirm = false
          },
          colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.error,
            contentColor = MaterialTheme.colorScheme.onError,
          ),
        ) {
          Text("Delete All")
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteAllConfirm = false }) {
          Text("Cancel")
        }
      },
    )
  }

  activeLegalSheet?.let { sheet ->
    LegalInfoBottomSheet(
      sheet = sheet,
      onDismiss = { activeLegalSheet = null },
    )
  }
}

@Composable
private fun SettingsNavigationRow(
  icon: ImageVector,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
) {
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 56.dp)
      .clickable(onClick = onClick)
      .padding(vertical = DirectlineSpacing.sm),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.primary,
    )
    Spacer(modifier = Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Spacer(modifier = Modifier.width(DirectlineSpacing.sm))
    Icon(
      imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LegalInfoBottomSheet(
  sheet: LegalSheet,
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
        .verticalScroll(rememberScrollState())
        .padding(horizontal = DirectlineSpacing.md)
        .padding(bottom = DirectlineSpacing.lg),
      verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.md),
    ) {
      when (sheet) {
        LegalSheet.ABOUT -> {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            DirectlineLogoMark(size = 44.dp)
            Column {
              Text(
                text = "Directline",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
              )
              Text(
                text = "Version ${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          LegalSection(
            title = "What Directline does",
            body = "Directline is a local-first Android utility that helps you start WhatsApp and WhatsApp Business conversations using official Click to Chat links (https://wa.me) without saving phone numbers to your Android Contacts.",
          )
          LegalSection(
            title = "Key features",
            body = "• International phone number validation and E.164 normalization.\n" +
              "• Reusable message templates with variable placeholders.\n" +
              "• Local history of launch attempts stored only on your device.\n" +
              "• Incoming Android Share support for quick number review.",
          )
          LegalSection(
            title = "Independence notice",
            body = "Directline is an independent application and is not affiliated with, endorsed by, or sponsored by WhatsApp LLC or Meta Platforms, Inc.",
          )
        }

        LegalSheet.PRIVACY -> {
          Text(
            text = "Privacy Policy",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
          )
          LegalSection(
            title = "Local-first data storage",
            body = "Directline requires no account or sign-in and operates without a backend server. Your message templates, categories, launch history snapshots, and preferences are stored locally on your device.",
          )
          LegalSection(
            title = "Permissions & device access",
            body = "Directline does not request access to your Android Contacts, SMS, call logs, or WhatsApp conversations. Automatic Android cloud backup is disabled so local numbers and drafts are not uploaded to cloud backups.",
          )
          LegalSection(
            title = "Advertising (Google AdMob)",
            body = "Directline uses Google Mobile Ads (AdMob) to display banner and frequency-capped interstitial ads, which require INTERNET and ACCESS_NETWORK_STATE permissions. Google AdMob may collect device and ad interaction signals in accordance with Google's Privacy Policy. Core WhatsApp launch features never block when offline.",
          )
          LegalSection(
            title = "Your data controls",
            body = "You can delete individual templates or history items at any time, or permanently erase all locally stored data via Settings → Delete All Local Data.",
          )
        }

        LegalSheet.TERMS -> {
          Text(
            text = "Terms of Use",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
          )
          LegalSection(
            title = "Use of the app",
            body = "Directline formats phone numbers and message drafts into official WhatsApp Click to Chat links (https://wa.me) and hands them off to WhatsApp, WhatsApp Business, or your browser via standard Android Intents.",
          )
          LegalSection(
            title = "Explicit user action",
            body = "Directline never sends messages automatically. You are responsible for reviewing every phone number and message draft inside WhatsApp before sending, and for complying with applicable laws and WhatsApp's Terms of Service.",
          )
          LegalSection(
            title = "No delivery or account guarantee",
            body = "Directline cannot verify whether a phone number has an active WhatsApp account and cannot confirm message delivery or read status. Local history records represent launch attempts only.",
          )
          LegalSection(
            title = "Disclaimer & liability",
            body = "Directline is provided \"as is\" without warranties of any kind. Directline is not affiliated with WhatsApp LLC or Meta Platforms, Inc., and is not responsible for third-party services, messaging availability, or actions taken inside external apps.",
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
      ) {
        Button(
          onClick = onDismiss,
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Text("Close")
        }
      }
    }
  }
}

@Composable
private fun LegalSection(
  title: String,
  body: String,
) {
  Column(verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.xs)) {
    Text(
      text = title,
      style = MaterialTheme.typography.titleSmall,
      modifier = Modifier.semantics { heading() },
    )
    Text(
      text = body,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}
