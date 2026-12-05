package com.directline.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.directline.core.whatsapp.CountryCodeProvider
import com.directline.core.whatsapp.CountryInfo
import com.directline.domain.model.AppLanguage
import com.directline.domain.model.ThemeMode
import com.directline.domain.model.UserPreferences
import com.directline.domain.model.WhatsAppClient
import com.directline.domain.repository.HistoryRepository
import com.directline.domain.repository.PreferencesRepository
import com.directline.domain.repository.TemplateRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
  val preferences: UserPreferences = UserPreferences(),
  val defaultCountry: CountryInfo? = null,
  val countries: List<CountryInfo> = emptyList(),
  val feedbackMessage: String? = null,
  val isFeedbackError: Boolean = false,
)

private data class SettingsTransientState(
  val feedbackMessage: String? = null,
  val isFeedbackError: Boolean = false,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
  private val preferencesRepository: PreferencesRepository,
  private val templateRepository: TemplateRepository,
  private val historyRepository: HistoryRepository,
  private val countryCodeProvider: CountryCodeProvider,
) : ViewModel() {

  private val countriesState = MutableStateFlow<List<CountryInfo>>(emptyList())

  private val transientState = MutableStateFlow(SettingsTransientState())

  val uiState: StateFlow<SettingsUiState> = combine(
    preferencesRepository.observePreferences(),
    transientState,
    countriesState,
  ) { prefs, transient, countries ->
    val resolvedDefault = prefs.defaultCountryIso
      .takeIf { it.isNotBlank() }
      ?.let { iso -> countries.firstOrNull { it.isoCode.equals(iso, ignoreCase = true) } }
    SettingsUiState(
      preferences = prefs,
      defaultCountry = resolvedDefault,
      countries = countries,
      feedbackMessage = transient.feedbackMessage,
      isFeedbackError = transient.isFeedbackError,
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

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
  }

  fun setAppLanguage(language: AppLanguage) {
    viewModelScope.launch { preferencesRepository.setAppLanguage(language) }
  }

  fun setDefaultClient(client: WhatsAppClient) {
    viewModelScope.launch {
      preferencesRepository.setDefaultClient(client)
      transientState.update {
        it.copy(feedbackMessage = "Default client set to ${client.displayName}.", isFeedbackError = false)
      }
    }
  }

  fun setDefaultCountry(country: CountryInfo?) {
    viewModelScope.launch {
      preferencesRepository.setDefaultCountryIso(country?.isoCode.orEmpty())
    }
  }

  fun setDefaultMessagePrefix(prefix: String) {
    viewModelScope.launch {
      preferencesRepository.setDefaultMessagePrefix(prefix)
      transientState.update {
        it.copy(feedbackMessage = "Default message updated.", isFeedbackError = false)
      }
    }
  }

  fun setAppLockEnabled(enabled: Boolean, feedbackMessage: String) {
    viewModelScope.launch {
      preferencesRepository.setAppLockEnabled(enabled)
      transientState.update {
        it.copy(feedbackMessage = feedbackMessage, isFeedbackError = false)
      }
    }
  }

  fun showFeedback(message: String, isError: Boolean = false) {
    transientState.update {
      it.copy(feedbackMessage = message, isFeedbackError = isError)
    }
  }

  fun dismissFeedback() {
    transientState.update { it.copy(feedbackMessage = null) }
  }

  fun deleteAllLocalData() {
    viewModelScope.launch {
      historyRepository.clearHistory()
      templateRepository.deleteAllTemplates()
      preferencesRepository.resetPreferences()
      transientState.update {
        it.copy(feedbackMessage = "All local data has been deleted.", isFeedbackError = false)
      }
    }
  }
}
