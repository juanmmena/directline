package com.directline.feature.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.directline.R
import com.directline.core.ui.UiText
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
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class HistoryUiState(
  val items: List<InteractionHistory> = emptyList(),
  val totalCount: Int = 0,
  val searchQuery: String = "",
  val defaultClient: WhatsAppClient = WhatsAppClient.WHATSAPP,
)

sealed interface HistoryUiAction {
  data class SearchQueryChanged(val query: String) : HistoryUiAction
  data class ReopenDestination(val item: InteractionHistory) : HistoryUiAction
  data class DeleteItem(val id: String) : HistoryUiAction
  data object ClearHistory : HistoryUiAction
}

sealed interface HistoryUiEffect {
  data class ShowSnackbar(val message: UiText, val isError: Boolean = false) : HistoryUiEffect
}

@HiltViewModel
class HistoryViewModel @Inject constructor(
  private val historyRepository: HistoryRepository,
  private val preferencesRepository: PreferencesRepository,
  private val launchWhatsAppUseCase: LaunchWhatsAppUseCase,
  private val destinationBuilder: WhatsAppDestinationBuilder,
  private val countryCodeProvider: CountryCodeProvider,
) : ViewModel() {

  private val searchQuery = MutableStateFlow("")
  private val effectsChannel = Channel<HistoryUiEffect>(Channel.BUFFERED)
  val effects: Flow<HistoryUiEffect> = effectsChannel.receiveAsFlow()

  val uiState: StateFlow<HistoryUiState> = combine(
    historyRepository.observeHistory(),
    searchQuery,
    preferencesRepository.observePreferences(),
  ) { items, query, prefs ->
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
    )
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = HistoryUiState(),
  )

  fun onAction(action: HistoryUiAction) {
    when (action) {
      is HistoryUiAction.SearchQueryChanged -> searchQuery.value = action.query
      is HistoryUiAction.ReopenDestination -> reopenDestination(action.item)
      is HistoryUiAction.DeleteItem -> deleteItem(action.id)
      HistoryUiAction.ClearHistory -> clearHistory()
    }
  }

  fun buildDestinationUrl(item: InteractionHistory): String? =
    (destinationBuilder.build(item.phoneNumberSnapshot, item.messagePreview) as? DestinationValidationResult.Valid)
      ?.destination?.url

  fun flagForPhone(phoneE164: String): String =
    countryCodeProvider.detectCountryFromInternationalInput(phoneE164)?.flagEmoji.orEmpty()

  private fun reopenDestination(item: InteractionHistory) {
    viewModelScope.launch {
      val client = preferencesRepository.observePreferences().first().defaultClient
      val result = launchWhatsAppUseCase.launchNormalized(
        normalizedE164 = item.phoneNumberSnapshot,
        message = item.messagePreview,
        targetClient = client,
      )
      val (msg, isError) = when (result) {
        is WhatsAppLaunchResult.LaunchInitiated ->
          UiText.Resource(
            R.string.msg_history_reopening,
            result.targetClient.displayName,
            item.phoneNumberSnapshot,
          ) to false
        is WhatsAppLaunchResult.ApplicationUnavailable ->
          UiText.Resource(R.string.msg_no_compatible_app) to true
        is WhatsAppLaunchResult.InvalidDestination -> UiText.Dynamic(result.reason) to true
        is WhatsAppLaunchResult.LaunchFailed -> UiText.Dynamic(result.reason) to true
        is WhatsAppLaunchResult.InvalidPhoneNumber ->
          UiText.Resource(R.string.msg_history_invalid_snapshot) to true
      }
      effectsChannel.trySend(HistoryUiEffect.ShowSnackbar(msg, isError))
    }
  }

  private fun deleteItem(id: String) {
    viewModelScope.launch {
      historyRepository.deleteHistoryItem(id)
      effectsChannel.trySend(
        HistoryUiEffect.ShowSnackbar(UiText.Resource(R.string.msg_history_item_deleted)),
      )
    }
  }

  private fun clearHistory() {
    viewModelScope.launch {
      historyRepository.clearHistory()
      effectsChannel.trySend(
        HistoryUiEffect.ShowSnackbar(UiText.Resource(R.string.msg_history_cleared)),
      )
    }
  }
}
