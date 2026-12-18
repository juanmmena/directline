package com.directline.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.directline.R
import com.directline.core.ui.UiText
import com.directline.core.whatsapp.CountryCodeProvider
import com.directline.core.whatsapp.CountryInfo
import com.directline.domain.model.AppLanguage
import com.directline.domain.model.RatePromptStatus
import com.directline.domain.model.ThemeMode
import com.directline.domain.model.UserPreferences
import com.directline.domain.model.WhatsAppClient
import com.directline.domain.repository.PreferencesRepository
import com.directline.domain.usecase.DeleteAllLocalDataUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
  val preferences: UserPreferences = UserPreferences(),
  val defaultCountry: CountryInfo? = null,
  val countries: List<CountryInfo> = emptyList(),
)

sealed interface SettingsUiAction {
  data class SetThemeMode(val mode: ThemeMode) : SettingsUiAction
  data class SetAppLanguage(val language: AppLanguage) : SettingsUiAction
  data class SetDefaultClient(val client: WhatsAppClient) : SettingsUiAction
  data class SetDefaultCountry(val country: CountryInfo?) : SettingsUiAction
  data class SetDefaultMessagePrefix(val prefix: String) : SettingsUiAction
  data class SetAppLockEnabled(val enabled: Boolean) : SettingsUiAction
  data class ShowFeedback(val message: UiText, val isError: Boolean = false) : SettingsUiAction
  data object MarkAppRated : SettingsUiAction
  data object DeleteAllLocalData : SettingsUiAction
}

sealed interface SettingsUiEffect {
  data class ShowSnackbar(val message: UiText, val isError: Boolean = false) : SettingsUiEffect
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
  private val preferencesRepository: PreferencesRepository,
  private val deleteAllLocalDataUseCase: DeleteAllLocalDataUseCase,
  private val countryCodeProvider: CountryCodeProvider,
) : ViewModel() {

  private val countriesState = MutableStateFlow<List<CountryInfo>>(emptyList())
  private val effectsChannel = Channel<SettingsUiEffect>(Channel.BUFFERED)
  val effects: Flow<SettingsUiEffect> = effectsChannel.receiveAsFlow()

  val uiState: StateFlow<SettingsUiState> = combine(
    preferencesRepository.observePreferences(),
    countriesState,
  ) { prefs, countries ->
    val resolvedDefault = prefs.defaultCountryIso
      .takeIf { it.isNotBlank() }
      ?.let { iso -> countries.firstOrNull { it.isoCode.equals(iso, ignoreCase = true) } }
    SettingsUiState(
      preferences = prefs,
      defaultCountry = resolvedDefault,
      countries = countries,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = SettingsUiState(),
  )

  init {
    viewModelScope.launch {
      countriesState.value = countryCodeProvider.getAllCountries()
    }
  }

  fun onAction(action: SettingsUiAction) {
    when (action) {
      is SettingsUiAction.SetThemeMode -> viewModelScope.launch {
        preferencesRepository.setThemeMode(action.mode)
      }
      is SettingsUiAction.SetAppLanguage -> viewModelScope.launch {
        preferencesRepository.setAppLanguage(action.language)
      }
      is SettingsUiAction.SetDefaultClient -> viewModelScope.launch {
        preferencesRepository.setDefaultClient(action.client)
        effectsChannel.trySend(
          SettingsUiEffect.ShowSnackbar(
            UiText.Resource(R.string.msg_default_client_set, action.client.displayName),
          ),
        )
      }
      is SettingsUiAction.SetDefaultCountry -> viewModelScope.launch {
        preferencesRepository.setDefaultCountryIso(action.country?.isoCode.orEmpty())
      }
      is SettingsUiAction.SetDefaultMessagePrefix -> viewModelScope.launch {
        preferencesRepository.setDefaultMessagePrefix(action.prefix)
        effectsChannel.trySend(
          SettingsUiEffect.ShowSnackbar(UiText.Resource(R.string.msg_default_message_updated)),
        )
      }
      is SettingsUiAction.SetAppLockEnabled -> viewModelScope.launch {
        preferencesRepository.setAppLockEnabled(action.enabled)
        effectsChannel.trySend(
          SettingsUiEffect.ShowSnackbar(
            UiText.Resource(
              if (action.enabled) R.string.settings_app_lock_enabled else R.string.settings_app_lock_disabled,
            ),
          ),
        )
      }
      is SettingsUiAction.ShowFeedback -> {
        effectsChannel.trySend(SettingsUiEffect.ShowSnackbar(action.message, action.isError))
      }
      SettingsUiAction.MarkAppRated -> viewModelScope.launch {
        preferencesRepository.setRatePromptStatus(
          status = RatePromptStatus.RATED,
          nowMillis = System.currentTimeMillis(),
        )
      }
      SettingsUiAction.DeleteAllLocalData -> viewModelScope.launch {
        deleteAllLocalDataUseCase()
        effectsChannel.trySend(
          SettingsUiEffect.ShowSnackbar(UiText.Resource(R.string.msg_all_data_deleted)),
        )
      }
    }
  }
}
