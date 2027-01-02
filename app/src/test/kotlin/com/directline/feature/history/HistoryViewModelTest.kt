package com.directline.feature.history

import com.directline.R
import com.directline.core.ui.UiText
import com.directline.core.whatsapp.AndroidIntentLauncher
import com.directline.core.whatsapp.CountryCodeProvider
import com.directline.core.whatsapp.MessageEncoder
import com.directline.core.whatsapp.PhoneNumberNormalizer
import com.directline.core.whatsapp.PhoneNumberParser
import com.directline.core.whatsapp.PhoneNumberValidator
import com.directline.core.whatsapp.WhatsAppDestination
import com.directline.core.whatsapp.WhatsAppDestinationBuilder
import com.directline.core.whatsapp.WhatsAppLaunchResult
import com.directline.core.whatsapp.WhatsAppLauncher
import com.directline.domain.model.InteractionActionType
import com.directline.domain.model.InteractionHistory
import com.directline.domain.model.WhatsAppClient
import com.directline.domain.usecase.LaunchWhatsAppUseCase
import com.directline.testing.FakeHistoryRepository
import com.directline.testing.FakePreferencesRepository
import com.directline.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {

  @get:Rule
  val mainDispatcherRule = MainDispatcherRule()

  @Test
  fun `clearHistory empties items and emits localized snackbar`() = runTest {
    val historyRepo = FakeHistoryRepository(
      listOf(
        InteractionHistory(
          id = "h1",
          phoneNumberSnapshot = "+573001234567",
          messagePreview = "Hi",
          actionType = InteractionActionType.WHATSAPP_LAUNCH_ATTEMPT,
          createdAt = 1_000L,
        ),
      ),
    )
    val builder = WhatsAppDestinationBuilder(MessageEncoder())
    val fakeIntent = object : AndroidIntentLauncher {
      override fun launch(destination: WhatsAppDestination, targetClient: WhatsAppClient): WhatsAppLaunchResult =
        WhatsAppLaunchResult.LaunchInitiated(destination, targetClient)
    }
    val parser = PhoneNumberParser()
    val validator = PhoneNumberValidator(parser, PhoneNumberNormalizer(parser))
    val vm = HistoryViewModel(
      historyRepository = historyRepo,
      preferencesRepository = FakePreferencesRepository(),
      launchWhatsAppUseCase = LaunchWhatsAppUseCase(
        WhatsAppLauncher(validator, builder, fakeIntent),
        historyRepo,
      ),
      destinationBuilder = builder,
      countryCodeProvider = CountryCodeProvider(),
    )
    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

    assertEquals(1, vm.uiState.value.totalCount)
    vm.onAction(HistoryUiAction.ClearHistory)

    assertTrue(vm.uiState.value.items.isEmpty())
    val effect = vm.effects.first() as HistoryUiEffect.ShowSnackbar
    assertEquals(UiText.Resource(R.string.msg_history_cleared), effect.message)
    collectJob.cancel()
  }

  @Test
  fun `deleteItem removes single entry and emits snackbar`() = runTest {
    val historyRepo = FakeHistoryRepository(
      listOf(
        InteractionHistory(
          id = "h1",
          phoneNumberSnapshot = "+573001234567",
          messagePreview = "Hi",
          actionType = InteractionActionType.WHATSAPP_LAUNCH_ATTEMPT,
          createdAt = 1_000L,
        ),
        InteractionHistory(
          id = "h2",
          phoneNumberSnapshot = "+573009876543",
          messagePreview = "Hello",
          actionType = InteractionActionType.WHATSAPP_LAUNCH_ATTEMPT,
          createdAt = 2_000L,
        ),
      ),
    )
    val builder = WhatsAppDestinationBuilder(MessageEncoder())
    val fakeIntent = object : AndroidIntentLauncher {
      override fun launch(destination: WhatsAppDestination, targetClient: WhatsAppClient): WhatsAppLaunchResult =
        WhatsAppLaunchResult.LaunchInitiated(destination, targetClient)
    }
    val parser = PhoneNumberParser()
    val validator = PhoneNumberValidator(parser, PhoneNumberNormalizer(parser))
    val vm = HistoryViewModel(
      historyRepository = historyRepo,
      preferencesRepository = FakePreferencesRepository(),
      launchWhatsAppUseCase = LaunchWhatsAppUseCase(
        WhatsAppLauncher(validator, builder, fakeIntent),
        historyRepo,
      ),
      destinationBuilder = builder,
      countryCodeProvider = CountryCodeProvider(),
    )
    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

    assertEquals(2, vm.uiState.value.totalCount)
    vm.onAction(HistoryUiAction.DeleteItem("h1"))

    assertEquals(1, vm.uiState.value.totalCount)
    assertEquals("h2", vm.uiState.value.items.first().id)
    val effect = vm.effects.first() as HistoryUiEffect.ShowSnackbar
    assertEquals(UiText.Resource(R.string.msg_history_item_deleted), effect.message)
    collectJob.cancel()
  }
}
