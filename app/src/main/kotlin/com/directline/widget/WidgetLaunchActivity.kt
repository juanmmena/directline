package com.directline.widget

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.directline.R
import com.directline.core.whatsapp.PhoneNumberValidationResult
import com.directline.core.whatsapp.PhoneValidationError
import com.directline.core.whatsapp.WhatsAppLaunchResult
import com.directline.domain.model.AppLanguage
import com.directline.domain.repository.PreferencesRepository
import com.directline.domain.usecase.LaunchWhatsAppUseCase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

/**
 * Transparent, no-history trampoline Activity launched via PendingIntent.getActivity()
 * from the Directline Home Screen Widget so explicit 1-tap WhatsApp launches are
 * exempt from Android 12+ Background Activity Launch restrictions and go through
 * LaunchWhatsAppUseCase.
 */
@AndroidEntryPoint
class WidgetLaunchActivity : ComponentActivity() {

  @Inject
  lateinit var launchWhatsAppUseCase: LaunchWhatsAppUseCase

  @Inject
  lateinit var preferencesRepository: PreferencesRepository

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    val useKeypad = intent.getBooleanExtra(EXTRA_USE_KEYPAD, false)
    val explicitPhone = intent.getStringExtra(DirectlineWidgetProvider.EXTRA_PHONE_NUMBER)

    lifecycleScope.launch {
      try {
        val prefs = preferencesRepository.observePreferences().first()
        val localizedContext = createLocalizedContext(prefs.appLanguage)
        val stateStore = DirectlineWidgetStateStore(this@WidgetLaunchActivity)

        val result = if (useKeypad) {
          val rawInput = stateStore.getKeypadInput()
          launchWhatsAppUseCase(
            rawPhoneNumber = rawInput,
            selectedCountryIso = prefs.defaultCountryIso.ifBlank { null },
            message = null,
            targetClient = prefs.defaultClient,
          )
        } else if (!explicitPhone.isNullOrBlank()) {
          launchWhatsAppUseCase.launchNormalized(
            normalizedE164 = explicitPhone,
            message = null,
            targetClient = prefs.defaultClient,
          )
        } else {
          null
        }

        when (result) {
          is WhatsAppLaunchResult.LaunchInitiated -> {
            if (useKeypad) {
              stateStore.clearKeypad()
              DirectlineWidgetProvider.requestUpdate(this@WidgetLaunchActivity)
            }
          }

          is WhatsAppLaunchResult.InvalidPhoneNumber -> {
            val msg = resolveValidationMessage(localizedContext, result.validationResult)
            Toast.makeText(localizedContext, msg, Toast.LENGTH_SHORT).show()
          }

          WhatsAppLaunchResult.ApplicationUnavailable -> {
            Toast.makeText(
              localizedContext,
              localizedContext.getString(R.string.msg_no_compatible_app),
              Toast.LENGTH_SHORT,
            ).show()
          }

          is WhatsAppLaunchResult.InvalidDestination -> {
            Toast.makeText(localizedContext, result.reason, Toast.LENGTH_SHORT).show()
          }

          is WhatsAppLaunchResult.LaunchFailed -> {
            Toast.makeText(localizedContext, result.reason, Toast.LENGTH_SHORT).show()
          }

          null -> Unit
        }
      } finally {
        finish()
      }
    }
  }

  private fun resolveValidationMessage(
    context: Context,
    result: PhoneNumberValidationResult,
  ): String = when (result) {
    is PhoneNumberValidationResult.Valid -> context.getString(R.string.msg_validation_valid_e164, result.normalizedE164)
    PhoneNumberValidationResult.Empty -> context.getString(R.string.msg_validation_empty)
    PhoneNumberValidationResult.CountryRequired -> context.getString(R.string.msg_validation_country_required)
    is PhoneNumberValidationResult.Invalid -> when (result.reason) {
      PhoneValidationError.TOO_SHORT -> context.getString(R.string.msg_validation_too_short)
      PhoneValidationError.TOO_LONG -> context.getString(R.string.msg_validation_too_long)
      PhoneValidationError.INVALID_COUNTRY_CODE -> context.getString(R.string.msg_validation_invalid_country_code)
      PhoneValidationError.NOT_A_NUMBER -> context.getString(R.string.msg_validation_not_a_number)
      PhoneValidationError.INVALID_FORMAT -> context.getString(R.string.msg_validation_invalid_format)
    }
  }

  private fun Context.createLocalizedContext(appLanguage: AppLanguage): Context {
    if (appLanguage == AppLanguage.SYSTEM) return this
    val locale = Locale.forLanguageTag(appLanguage.tag)
    val config = Configuration(resources.configuration).apply {
      setLocale(locale)
      setLayoutDirection(locale)
    }
    return createConfigurationContext(config)
  }

  companion object {
    const val EXTRA_USE_KEYPAD = "com.directline.extra.USE_KEYPAD"
  }
}
