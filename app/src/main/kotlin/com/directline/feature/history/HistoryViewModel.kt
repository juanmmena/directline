package com.directline.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.directline.core.whatsapp.CountryCodeProvider
import com.directline.core.whatsapp.DestinationValidationResult
import com.directline.core.whatsapp.WhatsAppDestinationBuilder
import com.directline.core.whatsapp.WhatsAppLaunchResult
import com.directline.domain.model.InteractionHistory
import com.directline.domain.model.WhatsAppClient
import com.directline.domain.repository.HistoryRepository
import com.directline.domain.repository.PreferencesRepository
import com.directline.domain.usecase.LaunchWhatsAppUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HistoryUiState(
  val items: List<InteractionHistory> = emptyList(),
  val totalCount: Int = 0,
  val searchQuery: String = "",
  val defaultClient: WhatsAppClient = WhatsAppClient.WHATSAPP,
  val feedbackMessage: String? = null,
  val isFeedbackError: Boolean = false,
)

@HiltViewModel
class HistoryViewModel @Inject constructor(
  private val historyRepository: HistoryRepository,
  private val preferencesRepository: PreferencesRepository,
  private val launchWhatsAppUseCase: LaunchWhatsAppUseCase,
  private val destinationBuilder: WhatsAppDestinationBuilder,
  private val countryCodeProvider: CountryCodeProvider,
) : ViewModel() {

  private val searchQuery = MutableStateFlow("")
  private val feedback = MutableStateFlow<Pair<String?, Boolean>>(null to false)

  val uiState: StateFlow<HistoryUiState> = combine(
    historyRepository.observeHistory(),
    searchQuery,
    preferencesRepository.observePreferences(),
    feedback,
  ) { items, query, prefs, (msg, isErr) ->
    val q = query.trim()
    val filtered = if (q.isEmpty()) {
      items
    } else {
      items.filter { item ->
        item.phoneNumberSnapshot.contains(q, ignoreCase = true) ||
          (item.messagePreview?.contains(q, ignoreCase = true) == true)
      }
    }
    HistoryUiState(
      items = filtered,
      totalCount = items.size,
      searchQuery = query,
      defaultClient = prefs.defaultClient,
      feedbackMessage = msg,
      isFeedbackError = isErr,
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = HistoryUiState(),
  )

  fun onSearchQueryChanged(query: String) {
    searchQuery.value = query
  }

  fun dismissFeedback() {
    feedback.value = null to false
  }

  fun buildDestinationUrl(item: InteractionHistory): String? =
    (destinationBuilder.build(item.phoneNumberSnapshot, item.messagePreview) as? DestinationValidationResult.Valid)
      ?.destination?.url

  fun flagForPhone(phoneE164: String): String =
    countryCodeProvider.detectCountryFromInternationalInput(phoneE164)?.flagEmoji.orEmpty()

  fun reopenDestination(item: InteractionHistory) {
    viewModelScope.launch {
      val client = preferencesRepository.observePreferences().first().defaultClient
      val result = launchWhatsAppUseCase.launchNormalized(
        normalizedE164 = item.phoneNumberSnapshot,
        message = item.messagePreview,
        targetClient = client,
      )
      feedback.update {
        when (result) {
          is WhatsAppLaunchResult.LaunchInitiated ->
            "Reopening ${result.targetClient.displayName} for ${item.phoneNumberSnapshot}." to false
          is WhatsAppLaunchResult.ApplicationUnavailable -> "No compatible WhatsApp app or browser found." to true
          is WhatsAppLaunchResult.InvalidDestination -> result.reason to true
          is WhatsAppLaunchResult.LaunchFailed -> result.reason to true
          is WhatsAppLaunchResult.InvalidPhoneNumber -> "Phone number snapshot is invalid." to true
        }
      }
    }
  }

  fun deleteItem(id: String) {
    viewModelScope.launch {
      historyRepository.deleteHistoryItem(id)
    }
  }

  fun clearHistory() {
    viewModelScope.launch {
      historyRepository.clearHistory()
      feedback.value = "Interaction history cleared." to false
    }
  }
}
