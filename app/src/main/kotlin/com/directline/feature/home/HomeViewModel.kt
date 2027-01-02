package com.directline.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.directline.R
import com.directline.core.share.SharedTextPhoneExtractor
import com.directline.core.template.TemplateProcessResult
import com.directline.core.template.TemplateProcessor
import com.directline.core.ui.UiText
import com.directline.core.whatsapp.CountryCodeProvider
import com.directline.core.whatsapp.CountryInfo
import com.directline.core.whatsapp.DestinationValidationResult
import com.directline.core.whatsapp.PhoneNumberValidationResult
import com.directline.core.whatsapp.PhoneNumberValidator
import com.directline.core.whatsapp.PhoneValidationError
import com.directline.core.whatsapp.WhatsAppDestinationBuilder
import com.directline.core.whatsapp.WhatsAppLaunchResult
import com.directline.domain.model.InteractionHistory
import com.directline.domain.model.MessageTemplate
import com.directline.domain.model.WhatsAppClient
import com.directline.domain.repository.HistoryRepository
import com.directline.domain.repository.PreferencesRepository
import com.directline.domain.repository.TemplateRepository
import com.directline.domain.usecase.LaunchWhatsAppUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HomeUiState(
  val phoneInput: String = "",
  val selectedCountry: CountryInfo? = null,
  val selectedClient: WhatsAppClient = WhatsAppClient.WHATSAPP,
  val defaultClient: WhatsAppClient = WhatsAppClient.WHATSAPP,
  val messageInput: String = "",
  val validationResult: PhoneNumberValidationResult = PhoneNumberValidationResult.Empty,
  val previewUrl: String? = null,
  val incomingSharedNotice: UiText? = null,
  val recentHistory: List<InteractionHistory> = emptyList(),
  val templates: List<MessageTemplate> = emptyList(),
  val countries: List<CountryInfo> = emptyList(),
)

sealed interface HomeUiAction {
  data class SelectClient(val client: WhatsAppClient) : HomeUiAction
  data class PhoneChanged(val value: String) : HomeUiAction
  data class SelectCountry(val country: CountryInfo?) : HomeUiAction
  data class MessageChanged(val value: String) : HomeUiAction
  data object ClearForm : HomeUiAction
  data object DismissSharedNotice : HomeUiAction
  data class ApplySharedText(val sharedText: String) : HomeUiAction
  data class PrefillFromHistory(val phoneE164: String, val message: String? = null) : HomeUiAction
  data class ApplyRenderedTemplate(val renderedMessage: String) : HomeUiAction
  data object LaunchWhatsApp : HomeUiAction
  data class LaunchNormalized(val normalizedE164: String) : HomeUiAction
  data class DeleteRecentContact(val phoneNumberSnapshot: String) : HomeUiAction
  data object ClearAllHistory : HomeUiAction
  data object CopyLink : HomeUiAction
  data object ShareLink : HomeUiAction
}

sealed interface HomeUiEffect {
  data class ShowSnackbar(val message: UiText, val isError: Boolean = false) : HomeUiEffect
  data class CopyToClipboard(val text: String, val confirmation: UiText) : HomeUiEffect
  data class ShareText(val text: String) : HomeUiEffect
}

private data class HomeFormState(
  val phoneInput: String = "",
  val selectedCountry: CountryInfo? = null,
  val selectedClient: WhatsAppClient = WhatsAppClient.WHATSAPP,
  val defaultClient: WhatsAppClient = WhatsAppClient.WHATSAPP,
  val validationResult: PhoneNumberValidationResult = PhoneNumberValidationResult.Empty,
  val messageInput: String = "",
  val incomingSharedNotice: UiText? = null,
)

@HiltViewModel
class HomeViewModel @Inject constructor(
  private val countryCodeProvider: CountryCodeProvider,
  private val phoneNumberValidator: PhoneNumberValidator,
  private val destinationBuilder: WhatsAppDestinationBuilder,
  private val templateProcessor: TemplateProcessor,
  private val sharedTextPhoneExtractor: SharedTextPhoneExtractor,
  private val launchWhatsAppUseCase: LaunchWhatsAppUseCase,
  private val historyRepository: HistoryRepository,
  private val templateRepository: TemplateRepository,
  private val preferencesRepository: PreferencesRepository,
) : ViewModel() {

  private val countriesState = MutableStateFlow<List<CountryInfo>>(emptyList())
  private val formState = MutableStateFlow(HomeFormState())
  private val effectsChannel = Channel<HomeUiEffect>(Channel.BUFFERED)
  val effects: Flow<HomeUiEffect> = effectsChannel.receiveAsFlow()

  val uiState: StateFlow<HomeUiState> = combine(
    formState,
    historyRepository.observeRecentHistory(limit = 5),
    templateRepository.observeTemplates(),
    countriesState,
  ) { form, recent, templates, countries ->
    val previewUrl = (form.validationResult as? PhoneNumberValidationResult.Valid)?.let { valid ->
      (destinationBuilder.build(valid.normalizedE164, form.messageInput) as? DestinationValidationResult.Valid)
        ?.destination?.url
    }
    HomeUiState(
      phoneInput = form.phoneInput,
      selectedCountry = form.selectedCountry,
      selectedClient = form.selectedClient,
      defaultClient = form.defaultClient,
      messageInput = form.messageInput,
      validationResult = form.validationResult,
      previewUrl = previewUrl,
      incomingSharedNotice = form.incomingSharedNotice,
      recentHistory = recent,
      templates = templates,
      countries = countries,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = HomeUiState(),
  )

  init {
    viewModelScope.launch {
      templateRepository.seedPredefinedTemplatesIfNeeded()
      val loadedCountries = countryCodeProvider.getAllCountries()
      countriesState.value = loadedCountries

      val prefs = preferencesRepository.observePreferences().first()
      val defaultCountry = prefs.defaultCountryIso
        .takeIf { it.isNotBlank() }
        ?.let { iso -> loadedCountries.firstOrNull { it.isoCode.equals(iso, ignoreCase = true) } }
      formState.update { current ->
        val resolvedCountry = current.selectedCountry ?: defaultCountry
        current.copy(
          selectedCountry = resolvedCountry,
          selectedClient = prefs.defaultClient,
          defaultClient = prefs.defaultClient,
          validationResult = validatePhone(current.phoneInput, resolvedCountry),
          messageInput = current.messageInput.ifBlank { prefs.defaultMessagePrefix },
        )
      }
    }
  }

  fun onAction(action: HomeUiAction) {
    when (action) {
      is HomeUiAction.SelectClient -> formState.update { it.copy(selectedClient = action.client) }
      is HomeUiAction.PhoneChanged -> onPhoneInputChanged(action.value)
      is HomeUiAction.SelectCountry -> onCountrySelected(action.country)
      is HomeUiAction.MessageChanged -> onMessageInputChanged(action.value)
      HomeUiAction.ClearForm -> clearForm()
      HomeUiAction.DismissSharedNotice -> formState.update { it.copy(incomingSharedNotice = null) }
      is HomeUiAction.ApplySharedText -> applyIncomingSharedText(action.sharedText)
      is HomeUiAction.PrefillFromHistory -> prefillFromHistory(action.phoneE164, action.message)
      is HomeUiAction.ApplyRenderedTemplate -> applyRenderedTemplate(action.renderedMessage)
      HomeUiAction.LaunchWhatsApp -> launchWhatsApp()
      is HomeUiAction.LaunchNormalized -> launchNormalizedNumber(action.normalizedE164)
      is HomeUiAction.DeleteRecentContact -> deleteRecentContact(action.phoneNumberSnapshot)
      HomeUiAction.ClearAllHistory -> clearAllHistory()
      HomeUiAction.CopyLink -> copyCurrentLink()
      HomeUiAction.ShareLink -> shareCurrentLink()
    }
  }

  private fun validatePhone(rawInput: String, country: CountryInfo?): PhoneNumberValidationResult =
    phoneNumberValidator.validate(
      rawInput = rawInput,
      selectedCountryIso = country?.isoCode,
    )

  private fun resolveCountryForInput(
    rawInput: String,
    currentCountry: CountryInfo?,
  ): CountryInfo? {
    val countries = countriesState.value.ifEmpty { countryCodeProvider.allCountries }
    return countryCodeProvider.detectCountryFromInternationalInput(
      rawInput = rawInput,
      currentCountry = currentCountry,
      countries = countries,
    ) ?: currentCountry
  }

  private fun onPhoneInputChanged(value: String) {
    formState.update {
      val resolvedCountry = resolveCountryForInput(value, it.selectedCountry)
      it.copy(
        phoneInput = value,
        selectedCountry = resolvedCountry,
        validationResult = validatePhone(value, resolvedCountry),
      )
    }
  }

  private fun onCountrySelected(country: CountryInfo?) {
    formState.update {
      it.copy(
        selectedCountry = country,
        validationResult = validatePhone(it.phoneInput, country),
      )
    }
  }

  private fun onMessageInputChanged(value: String) {
    formState.update {
      it.copy(messageInput = value.take(WhatsAppDestinationBuilder.MAX_MESSAGE_LENGTH))
    }
  }

  private fun clearForm() {
    formState.update {
      it.copy(
        phoneInput = "",
        validationResult = PhoneNumberValidationResult.Empty,
        messageInput = "",
        incomingSharedNotice = null,
      )
    }
  }

  private fun applyIncomingSharedText(sharedText: String) {
    val extracted = sharedTextPhoneExtractor.extract(sharedText)
    if (extracted.extractedPhoneNumber != null) {
      formState.update {
        val resolvedCountry = resolveCountryForInput(extracted.extractedPhoneNumber, it.selectedCountry)
        it.copy(
          phoneInput = extracted.extractedPhoneNumber,
          selectedCountry = resolvedCountry,
          validationResult = validatePhone(extracted.extractedPhoneNumber, resolvedCountry),
          incomingSharedNotice = UiText.Resource(R.string.msg_shared_number_loaded),
        )
      }
    } else {
      formState.update {
        it.copy(incomingSharedNotice = UiText.Resource(R.string.msg_shared_number_not_found))
      }
    }
  }

  private fun prefillFromHistory(phoneE164: String, message: String?) {
    formState.update {
      val resolvedCountry = resolveCountryForInput(phoneE164, it.selectedCountry)
      it.copy(
        phoneInput = phoneE164,
        selectedCountry = resolvedCountry,
        validationResult = validatePhone(phoneE164, resolvedCountry),
        messageInput = message ?: it.messageInput,
      )
    }
  }

  private fun applyRenderedTemplate(renderedMessage: String) {
    formState.update {
      it.copy(messageInput = renderedMessage.take(WhatsAppDestinationBuilder.MAX_MESSAGE_LENGTH))
    }
    effectsChannel.trySend(HomeUiEffect.ShowSnackbar(UiText.Resource(R.string.msg_template_applied)))
  }

  private fun copyCurrentLink() {
    val url = currentPreviewUrl()
    if (url != null) {
      effectsChannel.trySend(
        HomeUiEffect.CopyToClipboard(
          text = url,
          confirmation = UiText.Resource(R.string.msg_link_copied),
        ),
      )
    } else {
      effectsChannel.trySend(
        HomeUiEffect.ShowSnackbar(UiText.Resource(R.string.msg_enter_valid_phone_first), isError = true),
      )
    }
  }

  private fun shareCurrentLink() {
    val url = currentPreviewUrl()
    if (url != null) {
      effectsChannel.trySend(HomeUiEffect.ShareText(url))
    } else {
      effectsChannel.trySend(
        HomeUiEffect.ShowSnackbar(UiText.Resource(R.string.msg_enter_valid_phone_first), isError = true),
      )
    }
  }

  private fun currentPreviewUrl(): String? {
    val form = formState.value
    val valid = form.validationResult as? PhoneNumberValidationResult.Valid ?: return null
    return (destinationBuilder.build(valid.normalizedE164, form.messageInput) as? DestinationValidationResult.Valid)
      ?.destination?.url
  }

  fun extractTemplateVariables(content: String): List<String> =
    templateProcessor.extractVariableKeys(content)

  fun processTemplate(content: String, values: Map<String, String>): TemplateProcessResult =
    templateProcessor.process(content, values)

  private fun launchWhatsApp() {
    val current = formState.value
    viewModelScope.launch {
      val result = launchWhatsAppUseCase(
        rawPhoneNumber = current.phoneInput,
        selectedCountryIso = current.selectedCountry?.isoCode,
        message = current.messageInput,
        targetClient = current.selectedClient,
      )
      handleLaunchResult(result)
    }
  }

  private fun launchNormalizedNumber(normalizedE164: String) {
    val current = formState.value
    viewModelScope.launch {
      val result = launchWhatsAppUseCase.launchNormalized(
        normalizedE164 = normalizedE164,
        message = current.messageInput,
        targetClient = current.selectedClient,
      )
      handleLaunchResult(result)
    }
  }

  private fun deleteRecentContact(phoneNumberSnapshot: String) {
    viewModelScope.launch {
      historyRepository.deleteHistoryByPhone(phoneNumberSnapshot)
      effectsChannel.trySend(
        HomeUiEffect.ShowSnackbar(UiText.Resource(R.string.msg_history_item_deleted)),
      )
    }
  }

  private fun clearAllHistory() {
    viewModelScope.launch {
      historyRepository.clearHistory()
      effectsChannel.trySend(
        HomeUiEffect.ShowSnackbar(UiText.Resource(R.string.msg_history_cleared)),
      )
    }
  }

  private fun handleLaunchResult(result: WhatsAppLaunchResult) {
    val (msg, isError) = when (result) {
      is WhatsAppLaunchResult.LaunchInitiated -> {
        val resId = if (result.fellBackToSystemChooser) {
          R.string.msg_opening_client_fallback
        } else {
          R.string.msg_opening_client
        }
        UiText.Resource(
          resId,
          result.targetClient.displayName,
          result.destination.normalizedPhoneE164,
        ) to false
      }
      is WhatsAppLaunchResult.InvalidPhoneNumber -> {
        validationErrorText(result.validationResult) to true
      }
      is WhatsAppLaunchResult.ApplicationUnavailable -> {
        UiText.Resource(R.string.msg_no_compatible_app) to true
      }
      is WhatsAppLaunchResult.InvalidDestination -> {
        UiText.Dynamic(result.reason) to true
      }
      is WhatsAppLaunchResult.LaunchFailed -> {
        UiText.Dynamic(result.reason) to true
      }
    }
    effectsChannel.trySend(HomeUiEffect.ShowSnackbar(msg, isError))
  }

  fun validationErrorText(result: PhoneNumberValidationResult): UiText = when (result) {
    is PhoneNumberValidationResult.Empty -> UiText.Resource(R.string.msg_validation_empty)
    is PhoneNumberValidationResult.CountryRequired -> UiText.Resource(R.string.msg_validation_country_required)
    is PhoneNumberValidationResult.Invalid -> when (result.reason) {
      PhoneValidationError.TOO_SHORT -> UiText.Resource(R.string.msg_validation_too_short)
      PhoneValidationError.TOO_LONG -> UiText.Resource(R.string.msg_validation_too_long)
      PhoneValidationError.INVALID_COUNTRY_CODE -> UiText.Resource(R.string.msg_validation_invalid_country_code)
      PhoneValidationError.NOT_A_NUMBER -> UiText.Resource(R.string.msg_validation_not_a_number)
      PhoneValidationError.INVALID_FORMAT -> UiText.Resource(R.string.msg_validation_invalid_format)
    }
    is PhoneNumberValidationResult.Valid -> UiText.Resource(R.string.msg_validation_valid_e164, result.normalizedE164)
  }
}
