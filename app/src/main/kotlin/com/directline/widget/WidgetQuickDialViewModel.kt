package com.directline.widget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.directline.R
import com.directline.core.share.SharedTextPhoneExtractor
import com.directline.core.ui.UiText
import com.directline.core.whatsapp.CountryCodeProvider
import com.directline.core.whatsapp.CountryInfo
import com.directline.core.whatsapp.PhoneNumberValidationResult
import com.directline.core.whatsapp.PhoneNumberValidator
import com.directline.core.whatsapp.PhoneValidationError
import com.directline.core.whatsapp.WhatsAppLaunchResult
import com.directline.domain.model.AppLanguage
import com.directline.domain.model.ThemeMode
import com.directline.domain.model.WhatsAppClient
import com.directline.domain.repository.PreferencesRepository
import com.directline.domain.usecase.LaunchWhatsAppUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WidgetQuickDialUiState(
  val phoneInput: String = "",
  val countries: List<CountryInfo> = emptyList(),
  val selectedCountry: CountryInfo? = null,
  val selectedClient: WhatsAppClient = WhatsAppClient.WHATSAPP,
  val validationResult: PhoneNumberValidationResult = PhoneNumberValidationResult.Empty,
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val appLanguage: AppLanguage = AppLanguage.SYSTEM,
  val isPreferencesLoaded: Boolean = false,
)

sealed interface WidgetQuickDialAction {
  data class PhoneChanged(val value: String) : WidgetQuickDialAction
  data class SelectCountry(val country: CountryInfo?) : WidgetQuickDialAction
  data object ToggleClient : WidgetQuickDialAction
  data class ApplyPastedText(val rawClipboard: String) : WidgetQuickDialAction
  data object ClearInput : WidgetQuickDialAction
  data object LaunchWhatsApp : WidgetQuickDialAction
}

sealed interface WidgetQuickDialEffect {
  data object CloseOverlay : WidgetQuickDialEffect
  data class ShowToast(val message: UiText) : WidgetQuickDialEffect
}

@HiltViewModel
class WidgetQuickDialViewModel @Inject constructor(
  private val preferencesRepository: PreferencesRepository,
  private val countryCodeProvider: CountryCodeProvider,
  private val phoneNumberValidator: PhoneNumberValidator,
  private val sharedTextPhoneExtractor: SharedTextPhoneExtractor,
  private val launchWhatsAppUseCase: LaunchWhatsAppUseCase,
) : ViewModel() {

  private val _uiState = MutableStateFlow(WidgetQuickDialUiState())
  val uiState: StateFlow<WidgetQuickDialUiState> = _uiState.asStateFlow()

  private val _effects = MutableSharedFlow<WidgetQuickDialEffect>()
  val effects: SharedFlow<WidgetQuickDialEffect> = _effects.asSharedFlow()

  private var userSelectedCountryManually = false

  init {
    viewModelScope.launch {
      val countries = countryCodeProvider.getAllCountries()
      _uiState.update { current ->
        val resolvedCountry = current.selectedCountry
          ?: countryCodeProvider.detectCountryFromInternationalInput(
            rawInput = current.phoneInput,
            currentCountry = null,
            countries = countries,
          )
        current.copy(
          countries = countries,
          selectedCountry = resolvedCountry,
          validationResult = validatePhone(current.phoneInput, resolvedCountry),
        )
      }
    }

    viewModelScope.launch {
      preferencesRepository.observePreferences().collect { prefs ->
        val loadedCountries = _uiState.value.countries.ifEmpty { countryCodeProvider.getAllCountries() }
        val defaultCountry = prefs.defaultCountryIso
          .takeIf { it.isNotBlank() }
          ?.let { iso -> loadedCountries.firstOrNull { it.isoCode.equals(iso, ignoreCase = true) } }

        _uiState.update { current ->
          val resolvedCountry = when {
            userSelectedCountryManually -> current.selectedCountry
            current.selectedCountry != null -> current.selectedCountry
            else -> defaultCountry
          }
          current.copy(
            countries = loadedCountries,
            selectedCountry = resolvedCountry,
            selectedClient = prefs.defaultClient,
            validationResult = validatePhone(current.phoneInput, resolvedCountry),
            themeMode = prefs.themeMode,
            appLanguage = prefs.appLanguage,
            isPreferencesLoaded = true,
          )
        }
      }
    }
  }

  fun onAction(action: WidgetQuickDialAction) {
    when (action) {
      is WidgetQuickDialAction.PhoneChanged -> updatePhoneInput(action.value)
      is WidgetQuickDialAction.SelectCountry -> {
        userSelectedCountryManually = true
        _uiState.update { current ->
          current.copy(
            selectedCountry = action.country,
            validationResult = validatePhone(current.phoneInput, action.country),
          )
        }
      }

      WidgetQuickDialAction.ToggleClient -> {
        val next = if (_uiState.value.selectedClient == WhatsAppClient.WHATSAPP) {
          WhatsAppClient.WHATSAPP_BUSINESS
        } else {
          WhatsAppClient.WHATSAPP
        }
        _uiState.update { it.copy(selectedClient = next) }
        viewModelScope.launch {
          preferencesRepository.setDefaultClient(next)
        }
      }

      is WidgetQuickDialAction.ApplyPastedText -> {
        val trimmed = action.rawClipboard.trim()
        if (trimmed.isEmpty()) return
        val extracted = sharedTextPhoneExtractor.extract(trimmed).extractedPhoneNumber ?: trimmed
        updatePhoneInput(extracted)
      }

      WidgetQuickDialAction.ClearInput -> {
        _uiState.update { current ->
          current.copy(
            phoneInput = "",
            validationResult = PhoneNumberValidationResult.Empty,
          )
        }
      }

      WidgetQuickDialAction.LaunchWhatsApp -> launchWhatsApp()
    }
  }

  fun validationErrorText(result: PhoneNumberValidationResult): UiText = when (result) {
    is PhoneNumberValidationResult.Valid -> UiText.Resource(R.string.msg_validation_valid_e164, listOf(result.normalizedE164))
    PhoneNumberValidationResult.Empty -> UiText.Resource(R.string.msg_validation_empty)
    PhoneNumberValidationResult.CountryRequired -> UiText.Resource(R.string.msg_validation_country_required)
    is PhoneNumberValidationResult.Invalid -> when (result.reason) {
      PhoneValidationError.TOO_SHORT -> UiText.Resource(R.string.msg_validation_too_short)
      PhoneValidationError.TOO_LONG -> UiText.Resource(R.string.msg_validation_too_long)
      PhoneValidationError.INVALID_COUNTRY_CODE -> UiText.Resource(R.string.msg_validation_invalid_country_code)
      PhoneValidationError.NOT_A_NUMBER -> UiText.Resource(R.string.msg_validation_not_a_number)
      PhoneValidationError.INVALID_FORMAT -> UiText.Resource(R.string.msg_validation_invalid_format)
    }
  }

  private fun updatePhoneInput(value: String) {
    _uiState.update { current ->
      val countries = current.countries.ifEmpty { countryCodeProvider.allCountries }
      val detected = countryCodeProvider.detectCountryFromInternationalInput(
        rawInput = value,
        currentCountry = current.selectedCountry,
        countries = countries,
      )
      val resolvedCountry = detected ?: current.selectedCountry
      current.copy(
        phoneInput = value,
        selectedCountry = resolvedCountry,
        validationResult = validatePhone(value, resolvedCountry),
      )
    }
  }

  private fun validatePhone(rawInput: String, country: CountryInfo?): PhoneNumberValidationResult =
    phoneNumberValidator.validate(
      rawInput = rawInput,
      selectedCountryIso = country?.isoCode,
    )

  private fun launchWhatsApp() {
    val current = _uiState.value
    viewModelScope.launch {
      val result = launchWhatsAppUseCase(
        rawPhoneNumber = current.phoneInput,
        selectedCountryIso = current.selectedCountry?.isoCode,
        message = null,
        targetClient = current.selectedClient,
      )

      when (result) {
        is WhatsAppLaunchResult.LaunchInitiated -> {
          _effects.emit(WidgetQuickDialEffect.CloseOverlay)
        }

        is WhatsAppLaunchResult.InvalidPhoneNumber -> {
          _effects.emit(WidgetQuickDialEffect.ShowToast(validationErrorText(result.validationResult)))
        }

        WhatsAppLaunchResult.ApplicationUnavailable -> {
          _effects.emit(WidgetQuickDialEffect.ShowToast(UiText.Resource(R.string.msg_no_compatible_app)))
        }

        is WhatsAppLaunchResult.InvalidDestination -> {
          _effects.emit(WidgetQuickDialEffect.ShowToast(UiText.Dynamic(result.reason)))
        }

        is WhatsAppLaunchResult.LaunchFailed -> {
          _effects.emit(WidgetQuickDialEffect.ShowToast(UiText.Dynamic(result.reason)))
        }
      }
    }
  }
}
