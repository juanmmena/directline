package com.directline.widget

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.directline.MainActivity
import com.directline.R
import com.directline.core.designsystem.CountryPickerBottomSheet
import com.directline.core.designsystem.DirectlineMonoText
import com.directline.core.designsystem.DirectlineTheme
import com.directline.core.designsystem.resolveDarkTheme
import com.directline.core.ui.PlatformActions
import com.directline.core.ui.asString
import com.directline.core.ui.resolve
import com.directline.core.whatsapp.PhoneNumberValidationResult
import com.directline.domain.model.AppLanguage
import com.directline.domain.model.WhatsAppClient
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.Locale

/**
 * Transparent, undimmed host Activity launched from the Home Screen Widget to dock a slim
 * single-line phone input bar directly above Android's native keyboard with zero modal chrome.
 */
@AndroidEntryPoint
class WidgetQuickDialActivity : ComponentActivity() {

  private val pendingAutoPasteText = MutableStateFlow<String?>(null)
  private val openCountryPickerSignal = MutableStateFlow(false)
  private var awaitingClipboardPaste = false

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    handleIntent(intent)
    enableEdgeToEdge()

    setContent {
      val viewModel: WidgetQuickDialViewModel = hiltViewModel()
      val state by viewModel.uiState.collectAsStateWithLifecycle()
      val autoPasteText by pendingAutoPasteText.collectAsStateWithLifecycle()
      val openCountryPicker by openCountryPickerSignal.collectAsStateWithLifecycle()
      val darkTheme = resolveDarkTheme(state.themeMode)

      DisposableEffect(darkTheme) {
        enableEdgeToEdge(
          statusBarStyle = if (darkTheme) {
            SystemBarStyle.dark(Color.TRANSPARENT)
          } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
          },
          navigationBarStyle = if (darkTheme) {
            SystemBarStyle.dark(Color.TRANSPARENT)
          } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
          },
        )
        onDispose {}
      }

      val baseContext = LocalContext.current
      val baseConfig = LocalConfiguration.current
      val (localizedContext, localizedConfig) = remember(state.appLanguage, baseConfig) {
        if (state.appLanguage == AppLanguage.SYSTEM) {
          baseContext to baseConfig
        } else {
          val locale = Locale.forLanguageTag(state.appLanguage.tag)
          val updatedConfig = Configuration(baseConfig).apply {
            setLocale(locale)
            setLayoutDirection(locale)
          }
          val localizedResources = baseContext.createConfigurationContext(updatedConfig).resources
          val wrappedContext: Context = object : ContextWrapper(baseContext) {
            override fun getResources(): Resources = localizedResources
          }
          wrappedContext to updatedConfig
        }
      }

      LaunchedEffect(autoPasteText) {
        val text = autoPasteText ?: return@LaunchedEffect
        viewModel.onAction(WidgetQuickDialAction.ApplyPastedText(text))
        pendingAutoPasteText.value = null
      }

      LaunchedEffect(viewModel, localizedContext) {
        viewModel.effects.collect { effect ->
          when (effect) {
            WidgetQuickDialEffect.CloseOverlay -> finish()
            is WidgetQuickDialEffect.ShowToast -> {
              Toast.makeText(
                localizedContext,
                effect.message.resolve(localizedContext),
                Toast.LENGTH_SHORT,
              ).show()
            }
          }
        }
      }

      CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalResources provides localizedContext.resources,
        LocalConfiguration provides localizedConfig,
      ) {
        DirectlineTheme(themeMode = state.themeMode) {
          WidgetKeyboardDockedBar(
            state = state,
            validationMessage = viewModel.validationErrorText(state.validationResult).asString(),
            openCountryPickerInitially = openCountryPicker,
            onConsumeOpenCountryPicker = { openCountryPickerSignal.value = false },
            onAction = viewModel::onAction,
            onPasteClick = {
              val clipText = PlatformActions.readClipboardText(localizedContext).orEmpty()
              if (clipText.isNotBlank()) {
                viewModel.onAction(WidgetQuickDialAction.ApplyPastedText(clipText))
              }
            },
            onOpenAppClick = {
              openMainApp(state.phoneInput)
            },
            onDismiss = { finish() },
          )
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    handleIntent(intent)
  }

  override fun onWindowFocusChanged(hasFocus: Boolean) {
    super.onWindowFocusChanged(hasFocus)
    if (hasFocus && awaitingClipboardPaste) {
      consumeClipboardPaste()
    }
  }

  private fun handleIntent(intent: Intent?) {
    if (intent?.getBooleanExtra(EXTRA_AUTO_PASTE, false) == true) {
      intent.removeExtra(EXTRA_AUTO_PASTE)
      awaitingClipboardPaste = true
      if (hasWindowFocus()) {
        consumeClipboardPaste()
      }
    }
    if (intent?.getBooleanExtra(EXTRA_OPEN_COUNTRY_PICKER, false) == true) {
      intent.removeExtra(EXTRA_OPEN_COUNTRY_PICKER)
      openCountryPickerSignal.value = true
    }
  }

  private fun openMainApp(typedPhone: String) {
    val openIntent = Intent(this, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra(DirectlineWidgetProvider.EXTRA_WIDGET_ACTION, DirectlineWidgetProvider.ACTION_NEW_CHAT)
      val trimmed = typedPhone.trim()
      if (trimmed.isNotEmpty()) {
        putExtra(DirectlineWidgetProvider.EXTRA_PHONE_NUMBER, trimmed)
      }
    }
    startActivity(openIntent)
    finish()
  }

  private fun consumeClipboardPaste() {
    awaitingClipboardPaste = false
    val text = PlatformActions.readClipboardText(this)?.trim().orEmpty()
    if (text.isNotEmpty()) {
      pendingAutoPasteText.value = text
    }
  }

  companion object {
    const val EXTRA_AUTO_PASTE = "com.directline.extra.QUICK_DIAL_AUTO_PASTE"
    const val EXTRA_OPEN_COUNTRY_PICKER = "com.directline.extra.QUICK_DIAL_OPEN_COUNTRY_PICKER"
  }
}

@Composable
private fun WidgetKeyboardDockedBar(
  state: WidgetQuickDialUiState,
  validationMessage: String,
  openCountryPickerInitially: Boolean,
  onConsumeOpenCountryPicker: () -> Unit,
  onAction: (WidgetQuickDialAction) -> Unit,
  onPasteClick: () -> Unit,
  onOpenAppClick: () -> Unit,
  onDismiss: () -> Unit,
) {
  val focusRequester = remember { FocusRequester() }
  val keyboardController = LocalSoftwareKeyboardController.current
  var showCountryPicker by rememberSaveable { mutableStateOf(false) }

  val isValid = state.validationResult is PhoneNumberValidationResult.Valid
  val isPhoneError = state.phoneInput.isNotBlank() && !isValid

  LaunchedEffect(openCountryPickerInitially) {
    if (openCountryPickerInitially) {
      showCountryPicker = true
      onConsumeOpenCountryPicker()
    }
  }

  LaunchedEffect(Unit) {
    if (!openCountryPickerInitially) {
      focusRequester.requestFocus()
      keyboardController?.show()
    }
  }

  Box(
    modifier = Modifier
      .fillMaxSize()
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onDismiss,
      ),
    contentAlignment = Alignment.BottomCenter,
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .imePadding()
        .navigationBarsPadding()
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = {},
        ),
      shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
      tonalElevation = 4.dp,
      shadowElevation = 8.dp,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        // Compact status line shown only while typing
        if (state.phoneInput.isNotBlank()) {
          val validResult = state.validationResult as? PhoneNumberValidationResult.Valid
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 4.dp)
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
                  imageVector = Icons.Default.CheckCircle,
                  contentDescription = stringResource(R.string.home_valid),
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
            } else {
              Text(
                text = validationMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
              )
            }

            Surface(
              modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .clickable { onAction(WidgetQuickDialAction.ToggleClient) },
              shape = RoundedCornerShape(999.dp),
              color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
              Text(
                text = "${state.selectedClient.displayName} ⇄",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
              )
            }
          }
        }

        // Single-line keyboard-docked bar: Country Pill + Phone Input + Send
        val selectCountryLabel = stringResource(R.string.home_select_country)
        val countryLabel = stringResource(R.string.home_country)
        val countrySemantics = state.selectedCountry?.let {
          "$countryLabel ${it.name}, ${it.formattedCallingCode}. $selectCountryLabel"
        } ?: selectCountryLabel

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          IconButton(
            onClick = onOpenAppClick,
            modifier = Modifier.size(40.dp),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.OpenInNew,
              contentDescription = stringResource(R.string.widget_open_app),
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(20.dp),
            )
          }

          Surface(
            modifier = Modifier
              .height(52.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable { showCountryPicker = true }
              .semantics { contentDescription = countrySemantics },
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              val label = state.selectedCountry?.let {
                val flag = it.flagEmoji.takeIf { f -> f.isNotEmpty() }?.let { f -> "$f " }.orEmpty()
                "$flag${it.formattedCallingCode}"
              } ?: countryLabel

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
                modifier = Modifier.size(18.dp),
              )
            }
          }

          OutlinedTextField(
            value = state.phoneInput,
            onValueChange = { onAction(WidgetQuickDialAction.PhoneChanged(it)) },
            placeholder = {
              Text(
                text = stringResource(R.string.widget_keypad_hint),
                style = DirectlineMonoText.labelCode,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            },
            textStyle = DirectlineMonoText.labelCode,
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
              focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
              unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
              unfocusedBorderColor = androidx.compose.ui.graphics.Color.Transparent,
              focusedBorderColor = MaterialTheme.colorScheme.primary,
              errorBorderColor = MaterialTheme.colorScheme.error,
            ),
            keyboardOptions = KeyboardOptions(
              keyboardType = KeyboardType.Phone,
              imeAction = ImeAction.Go,
            ),
            keyboardActions = KeyboardActions(
              onGo = {
                if (isValid) {
                  onAction(WidgetQuickDialAction.LaunchWhatsApp)
                }
              },
            ),
            trailingIcon = {
              if (state.phoneInput.isNotEmpty()) {
                IconButton(onClick = { onAction(WidgetQuickDialAction.ClearInput) }) {
                  Icon(
                    imageVector = Icons.Default.Clear,
                    contentDescription = stringResource(R.string.action_clear),
                    modifier = Modifier.size(18.dp),
                  )
                }
              } else {
                IconButton(onClick = onPasteClick) {
                  Icon(
                    imageVector = Icons.Default.ContentPaste,
                    contentDescription = stringResource(R.string.action_paste),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            },
            isError = isPhoneError,
            modifier = Modifier
              .weight(1f)
              .focusRequester(focusRequester),
          )

          val launchDescription = stringResource(
            if (state.selectedClient == WhatsAppClient.WHATSAPP_BUSINESS) {
              R.string.home_open_wa_business
            } else {
              R.string.home_open_whatsapp
            },
          )

          FilledIconButton(
            onClick = { onAction(WidgetQuickDialAction.LaunchWhatsApp) },
            enabled = isValid,
            shape = CircleShape,
            colors = IconButtonDefaults.filledIconButtonColors(
              containerColor = MaterialTheme.colorScheme.primary,
              contentColor = MaterialTheme.colorScheme.onPrimary,
              disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
              disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            modifier = Modifier.size(48.dp),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.Send,
              contentDescription = launchDescription,
              modifier = Modifier.size(20.dp),
            )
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
      onSelect = { onAction(WidgetQuickDialAction.SelectCountry(it)) },
      onDismiss = { showCountryPicker = false },
    )
  }
}
