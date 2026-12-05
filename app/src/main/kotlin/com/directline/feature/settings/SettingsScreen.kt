package com.directline.feature.settings

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.directline.BuildConfig
import com.directline.R
import com.directline.core.designsystem.CountryPickerBottomSheet
import com.directline.core.designsystem.DirectlineLogoMark
import com.directline.core.designsystem.DirectlineSpacing
import com.directline.core.designsystem.DirectlineTopBar
import com.directline.core.designsystem.ReadableWidthContainer
import com.directline.core.security.AppLockAuthenticator
import com.directline.core.security.findFragmentActivity
import com.directline.domain.model.AppLanguage
import com.directline.domain.model.ThemeMode
import com.directline.domain.model.WhatsAppClient

private const val SUPPORT_EMAIL = "juanmamena2005@gmail.com"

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
  val context = LocalContext.current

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
      DirectlineTopBar(subtitle = stringResource(R.string.nav_settings))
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
        // 1. Appearance & Language Card
        item(key = "appearance_card") {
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
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                  text = stringResource(R.string.settings_appearance),
                  style = MaterialTheme.typography.titleMedium,
                  modifier = Modifier.semantics { heading() },
                )
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(DirectlineSpacing.sm),
                  verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.xs),
                ) {
                  val chipColors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                  )
                  ThemeMode.entries.forEach { mode ->
                    FilterChip(
                      selected = state.preferences.themeMode == mode,
                      onClick = { viewModel.setThemeMode(mode) },
                      colors = chipColors,
                      label = {
                        Text(
                          stringResource(
                            when (mode) {
                              ThemeMode.SYSTEM -> R.string.settings_theme_system
                              ThemeMode.LIGHT -> R.string.settings_theme_light
                              ThemeMode.DARK -> R.string.settings_theme_dark
                            },
                          ),
                        )
                      },
                    )
                  }
                }
              }

              HorizontalDivider()

              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Default.Language,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                  )
                  Text(
                    text = stringResource(R.string.settings_language),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.semantics { heading() },
                  )
                }
                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(DirectlineSpacing.sm),
                  verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.xs),
                ) {
                  val chipColors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                  )
                  AppLanguage.entries.forEach { language ->
                    FilterChip(
                      selected = state.preferences.appLanguage == language,
                      onClick = { viewModel.setAppLanguage(language) },
                      colors = chipColors,
                      label = {
                        Text(
                          if (language == AppLanguage.SYSTEM) {
                            stringResource(R.string.settings_theme_system)
                          } else {
                            language.nativeLabel
                          },
                        )
                      },
                    )
                  }
                }
              }
            }
          }
        }

        // 2. Defaults Card
        item(key = "defaults_card") {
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
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.Tune,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
                Text(
                  text = stringResource(R.string.settings_defaults),
                  style = MaterialTheme.typography.titleMedium,
                  modifier = Modifier.semantics { heading() },
                )
              }

              // Default App
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
              ) {
                Column(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = stringResource(R.string.settings_default_app),
                    style = MaterialTheme.typography.labelLarge,
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(DirectlineSpacing.sm),
                  ) {
                    WhatsAppClient.entries.forEach { client ->
                      val selected = state.preferences.defaultClient == client
                      Surface(
                        modifier = Modifier
                          .weight(1f)
                          .heightIn(min = 44.dp)
                          .clip(RoundedCornerShape(10.dp))
                          .selectable(
                            selected = selected,
                            role = Role.RadioButton,
                            onClick = { viewModel.setDefaultClient(client) },
                          ),
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) {
                          MaterialTheme.colorScheme.primary
                        } else {
                          MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                      ) {
                        Row(
                          modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.Center,
                        ) {
                          Icon(
                            imageVector = if (client == WhatsAppClient.WHATSAPP) {
                              Icons.AutoMirrored.Filled.Chat
                            } else {
                              Icons.Default.Storefront
                            },
                            contentDescription = null,
                            tint = if (selected) {
                              MaterialTheme.colorScheme.onPrimary
                            } else {
                              MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(16.dp),
                          )
                          Spacer(modifier = Modifier.width(6.dp))
                          Text(
                            text = client.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) {
                              MaterialTheme.colorScheme.onPrimary
                            } else {
                              MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                      }
                    }
                  }
                }
              }

              // Default Country Row
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = stringResource(R.string.settings_default_country),
                      style = MaterialTheme.typography.labelSmall,
                      color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                      text = state.defaultCountry?.let {
                        val flag = it.flagEmoji.takeIf { f -> f.isNotEmpty() }?.let { f -> "$f " }.orEmpty()
                        "$flag${it.name} (${it.formattedCallingCode})"
                      } ?: stringResource(R.string.label_none),
                      style = MaterialTheme.typography.bodyMedium,
                      fontWeight = FontWeight.Medium,
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                  }
                  Spacer(modifier = Modifier.width(DirectlineSpacing.sm))
                  Surface(
                    modifier = Modifier
                      .heightIn(min = 40.dp)
                      .clip(RoundedCornerShape(999.dp))
                      .clickable { showCountryPicker = true },
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                  ) {
                    Box(
                      modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                      contentAlignment = Alignment.Center,
                    ) {
                      Text(
                        text = stringResource(R.string.action_change),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                      )
                    }
                  }
                }
              }

              // Default Message Draft
              OutlinedTextField(
                value = defaultMessageDraft,
                onValueChange = { defaultMessageDraft = it },
                label = { Text(stringResource(R.string.settings_default_message)) },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                  focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                  unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                  unfocusedBorderColor = Color.Transparent,
                  focusedBorderColor = MaterialTheme.colorScheme.primary,
                ),
                modifier = Modifier.fillMaxWidth(),
              )
              Button(
                onClick = { viewModel.setDefaultMessagePrefix(defaultMessageDraft) },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier.heightIn(min = 48.dp),
              ) {
                Text(stringResource(R.string.settings_save_default_message))
              }
            }
          }
        }

        // 3. Security (App Lock) Card
        item(key = "security_card") {
          val lockPromptTitle = stringResource(R.string.app_lock_prompt_title)
          val enableSubtitle = stringResource(R.string.app_lock_verify_enable_subtitle)
          val disableSubtitle = stringResource(R.string.app_lock_verify_disable_subtitle)
          val lockEnabledMessage = stringResource(R.string.settings_app_lock_enabled)
          val lockDisabledMessage = stringResource(R.string.settings_app_lock_disabled)
          val lockUnavailableMessage = stringResource(R.string.settings_app_lock_unavailable)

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
              verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.sm),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Default.Lock,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(20.dp),
                )
                Text(
                  text = stringResource(R.string.settings_security),
                  style = MaterialTheme.typography.titleMedium,
                  modifier = Modifier.semantics { heading() },
                )
              }
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 56.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = stringResource(R.string.settings_app_lock_title),
                    style = MaterialTheme.typography.bodyLarge,
                  )
                  Text(
                    text = stringResource(R.string.settings_app_lock_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Spacer(modifier = Modifier.width(DirectlineSpacing.sm))
                Switch(
                  checked = state.preferences.appLockEnabled,
                  onCheckedChange = { targetEnabled ->
                    val activity = context.findFragmentActivity()
                    if (activity == null || !AppLockAuthenticator.canAuthenticate(activity)) {
                      viewModel.showFeedback(lockUnavailableMessage, isError = true)
                      return@Switch
                    }
                    AppLockAuthenticator.authenticate(
                      activity = activity,
                      title = lockPromptTitle,
                      subtitle = if (targetEnabled) enableSubtitle else disableSubtitle,
                      onSuccess = {
                        viewModel.setAppLockEnabled(
                          enabled = targetEnabled,
                          feedbackMessage = if (targetEnabled) {
                            lockEnabledMessage
                          } else {
                            lockDisabledMessage
                          },
                        )
                      },
                      onError = { errorMsg ->
                        if (!errorMsg.isNullOrBlank()) {
                          viewModel.showFeedback(errorMsg, isError = true)
                        }
                      },
                    )
                  },
                  colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                  ),
                )
              }
            }
          }
        }

        // 4. Local Data Card
        item(key = "privacy_card") {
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
              verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.sm),
            ) {
              Text(
                text = stringResource(R.string.settings_local_data),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
              )
              Text(
                text = stringResource(R.string.settings_local_data_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Spacer(modifier = Modifier.height(4.dp))
              Button(
                onClick = { showDeleteAllConfirm = true },
                shape = RoundedCornerShape(999.dp),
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
                Text(stringResource(R.string.settings_delete_all_data))
              }
            }
          }
        }

        // 5. Feedback & Suggestions Card
        item(key = "feedback_card") {
          val feedbackSubject = stringResource(
            R.string.settings_feedback_email_subject,
            BuildConfig.VERSION_NAME,
          )
          val feedbackBody = stringResource(R.string.settings_feedback_email_body)
          val noEmailAppMessage = stringResource(R.string.settings_feedback_no_email_app)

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
              verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.xs),
            ) {
              Text(
                text = stringResource(R.string.settings_feedback_section),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
              )
              Spacer(modifier = Modifier.height(DirectlineSpacing.xs))
              SettingsNavigationRow(
                icon = Icons.Default.Email,
                title = stringResource(R.string.settings_feedback_title),
                subtitle = stringResource(R.string.settings_feedback_subtitle),
                onClick = {
                  val mailtoUri = Uri.parse(
                    "mailto:$SUPPORT_EMAIL?subject=${Uri.encode(feedbackSubject)}&body=${Uri.encode(feedbackBody)}",
                  )
                  val emailIntent = Intent(Intent.ACTION_SENDTO, mailtoUri)
                  try {
                    context.startActivity(emailIntent)
                  } catch (_: ActivityNotFoundException) {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipboard?.setPrimaryClip(ClipData.newPlainText("Directline Email", SUPPORT_EMAIL))
                    viewModel.showFeedback(noEmailAppMessage)
                  }
                },
              )
            }
          }
        }

        // 6. About & Legal Card
        item(key = "about_legal_card") {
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
              verticalArrangement = Arrangement.spacedBy(DirectlineSpacing.xs),
            ) {
              Text(
                text = stringResource(R.string.settings_about_legal),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.semantics { heading() },
              )
              Spacer(modifier = Modifier.height(DirectlineSpacing.xs))
              SettingsNavigationRow(
                icon = Icons.Default.Info,
                title = stringResource(R.string.settings_about_title),
                subtitle = stringResource(
                  R.string.settings_version_format,
                  BuildConfig.VERSION_NAME,
                  BuildConfig.VERSION_CODE,
                ),
                onClick = { activeLegalSheet = LegalSheet.ABOUT },
              )
              HorizontalDivider()
              SettingsNavigationRow(
                icon = Icons.Default.PrivacyTip,
                title = stringResource(R.string.settings_privacy_title),
                subtitle = stringResource(R.string.settings_privacy_subtitle),
                onClick = { activeLegalSheet = LegalSheet.PRIVACY },
              )
              HorizontalDivider()
              SettingsNavigationRow(
                icon = Icons.Default.Description,
                title = stringResource(R.string.settings_terms_title),
                subtitle = stringResource(R.string.settings_terms_subtitle),
                onClick = { activeLegalSheet = LegalSheet.TERMS },
              )
            }
          }
        }
      }
    }
  }

  if (showCountryPicker) {
    CountryPickerBottomSheet(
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
      title = { Text(stringResource(R.string.settings_delete_all_title)) },
      text = {
        Text(stringResource(R.string.settings_delete_all_body))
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
          Text(stringResource(R.string.settings_delete_all_confirm))
        }
      },
      dismissButton = {
        TextButton(onClick = { showDeleteAllConfirm = false }) {
          Text(stringResource(R.string.action_cancel))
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
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
              )
              Text(
                text = stringResource(
                  R.string.settings_version_format,
                  BuildConfig.VERSION_NAME,
                  BuildConfig.VERSION_CODE,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
          LegalSection(
            title = stringResource(R.string.legal_about_what_title),
            body = stringResource(R.string.legal_about_what_body),
          )
          LegalSection(
            title = stringResource(R.string.legal_about_features_title),
            body = stringResource(R.string.legal_about_features_body),
          )
          LegalSection(
            title = stringResource(R.string.legal_about_independence_title),
            body = stringResource(R.string.legal_about_independence_body),
          )
          LegalSection(
            title = stringResource(R.string.legal_about_contact_title),
            body = stringResource(R.string.legal_about_contact_body),
          )
        }

        LegalSheet.PRIVACY -> {
          Text(
            text = stringResource(R.string.settings_privacy_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
          )
          LegalSection(
            title = stringResource(R.string.legal_privacy_storage_title),
            body = stringResource(R.string.legal_privacy_storage_body),
          )
          LegalSection(
            title = stringResource(R.string.legal_privacy_permissions_title),
            body = stringResource(R.string.legal_privacy_permissions_body),
          )
          LegalSection(
            title = stringResource(R.string.legal_privacy_ads_title),
            body = stringResource(R.string.legal_privacy_ads_body),
          )
          LegalSection(
            title = stringResource(R.string.legal_privacy_controls_title),
            body = stringResource(R.string.legal_privacy_controls_body),
          )
        }

        LegalSheet.TERMS -> {
          Text(
            text = stringResource(R.string.settings_terms_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.semantics { heading() },
          )
          LegalSection(
            title = stringResource(R.string.legal_terms_use_title),
            body = stringResource(R.string.legal_terms_use_body),
          )
          LegalSection(
            title = stringResource(R.string.legal_terms_action_title),
            body = stringResource(R.string.legal_terms_action_body),
          )
          LegalSection(
            title = stringResource(R.string.legal_terms_guarantee_title),
            body = stringResource(R.string.legal_terms_guarantee_body),
          )
          LegalSection(
            title = stringResource(R.string.legal_terms_liability_title),
            body = stringResource(R.string.legal_terms_liability_body),
          )
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
      ) {
        Button(
          onClick = onDismiss,
          shape = RoundedCornerShape(999.dp),
          modifier = Modifier.heightIn(min = 48.dp),
        ) {
          Text(stringResource(R.string.action_close))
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
