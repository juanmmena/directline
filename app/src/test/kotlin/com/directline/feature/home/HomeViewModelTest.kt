package com.directline.feature.home

import com.directline.R
import com.directline.core.share.SharedTextPhoneExtractor
import com.directline.core.template.TemplateProcessor
import com.directline.core.ui.UiText
import com.directline.core.whatsapp.AndroidIntentLauncher
import com.directline.core.whatsapp.CountryCodeProvider
import com.directline.core.whatsapp.MessageEncoder
import com.directline.core.whatsapp.PhoneNumberNormalizer
import com.directline.core.whatsapp.PhoneNumberParser
import com.directline.core.whatsapp.PhoneNumberValidationResult
import com.directline.core.whatsapp.PhoneNumberValidator
import com.directline.core.whatsapp.WhatsAppDestination
import com.directline.core.whatsapp.WhatsAppDestinationBuilder
import com.directline.core.whatsapp.WhatsAppLaunchResult
import com.directline.core.whatsapp.WhatsAppLauncher
import com.directline.domain.model.WhatsAppClient
import com.directline.domain.usecase.LaunchWhatsAppUseCase
import com.directline.testing.FakeHistoryRepository
import com.directline.testing.FakePreferencesRepository
import com.directline.testing.FakeTemplateRepository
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
class HomeViewModelTest {

  @get:Rule
  val mainDispatcherRule = MainDispatcherRule()

  private fun createViewModel(
    intentResult: (WhatsAppDestination, WhatsAppClient) -> WhatsAppLaunchResult = { dest, client ->
      WhatsAppLaunchResult.LaunchInitiated(dest, client)
    },
  ): HomeViewModel {
    val parser = PhoneNumberParser()
    val validator = PhoneNumberValidator(parser, PhoneNumberNormalizer(parser))
    val builder = WhatsAppDestinationBuilder(MessageEncoder())
    val fakeIntent = object : AndroidIntentLauncher {
      override fun launch(destination: WhatsAppDestination, targetClient: WhatsAppClient): WhatsAppLaunchResult =
        intentResult(destination, targetClient)
    }
    val historyRepo = FakeHistoryRepository()
    val useCase = LaunchWhatsAppUseCase(
      whatsAppLauncher = WhatsAppLauncher(validator, builder, fakeIntent),
      historyRepository = historyRepo,
    )
    return HomeViewModel(
      countryCodeProvider = CountryCodeProvider(),
      phoneNumberValidator = validator,
      destinationBuilder = builder,
      templateProcessor = TemplateProcessor(),
      sharedTextPhoneExtractor = SharedTextPhoneExtractor(),
      launchWhatsAppUseCase = useCase,
      historyRepository = historyRepo,
      templateRepository = FakeTemplateRepository(),
      preferencesRepository = FakePreferencesRepository(),
    )
  }

  @Test
  fun `message input is capped at MAX_MESSAGE_LENGTH`() = runTest {
    val vm = createViewModel()
    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

    val oversized = "x".repeat(WhatsAppDestinationBuilder.MAX_MESSAGE_LENGTH + 50)
    vm.onAction(HomeUiAction.MessageChanged(oversized))

    assertEquals(WhatsAppDestinationBuilder.MAX_MESSAGE_LENGTH, vm.uiState.value.messageInput.length)
    collectJob.cancel()
  }

  @Test
  fun `valid international phone produces preview URL and emits CopyToClipboard effect`() = runTest {
    val vm = createViewModel()
    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

    vm.onAction(HomeUiAction.PhoneChanged("+573001234567"))
    vm.onAction(HomeUiAction.MessageChanged("Hola"))

    assertTrue(vm.uiState.value.validationResult is PhoneNumberValidationResult.Valid)
    assertEquals("https://wa.me/573001234567?text=Hola", vm.uiState.value.previewUrl)

    vm.onAction(HomeUiAction.CopyLink)
    val effect = vm.effects.first()
    assertTrue(effect is HomeUiEffect.CopyToClipboard)
    assertEquals("https://wa.me/573001234567?text=Hola", (effect as HomeUiEffect.CopyToClipboard).text)
    collectJob.cancel()
  }

  @Test
  fun `apply rendered template updates message and emits localized snackbar`() = runTest {
    val vm = createViewModel()
    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

    vm.onAction(HomeUiAction.ApplyRenderedTemplate("Hello from template"))

    assertEquals("Hello from template", vm.uiState.value.messageInput)
    val effect = vm.effects.first() as HomeUiEffect.ShowSnackbar
    assertEquals(UiText.Resource(R.string.msg_template_applied), effect.message)
    collectJob.cancel()
  }

  @Test
  fun `reopening same number deduplicates recent destinations and moves it to the top`() = runTest {
    val vm = createViewModel()
    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

    vm.onAction(HomeUiAction.PhoneChanged("+573001111111"))
    vm.onAction(HomeUiAction.MessageChanged("First"))
    vm.onAction(HomeUiAction.LaunchWhatsApp)

    vm.onAction(HomeUiAction.PhoneChanged("+573002222222"))
    vm.onAction(HomeUiAction.MessageChanged("Second"))
    vm.onAction(HomeUiAction.LaunchWhatsApp)

    vm.onAction(HomeUiAction.PhoneChanged("+573001111111"))
    vm.onAction(HomeUiAction.MessageChanged("Latest"))
    vm.onAction(HomeUiAction.LaunchWhatsApp)

    val recent = vm.uiState.value.recentHistory
    assertEquals(2, recent.size)
    assertEquals("+573001111111", recent[0].phoneNumberSnapshot)
    assertEquals("Latest", recent[0].messagePreview)
    assertEquals("+573002222222", recent[1].phoneNumberSnapshot)
    collectJob.cancel()
  }

  @Test
  fun `deleteRecentContact removes all entries for that contact without deleting others`() = runTest {
    val vm = createViewModel()
    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

    vm.onAction(HomeUiAction.PhoneChanged("+573001111111"))
    vm.onAction(HomeUiAction.LaunchWhatsApp)
    vm.onAction(HomeUiAction.LaunchWhatsApp)
    vm.onAction(HomeUiAction.PhoneChanged("+573002222222"))
    vm.onAction(HomeUiAction.LaunchWhatsApp)

    assertEquals(2, vm.uiState.value.recentHistory.size)

    vm.onAction(HomeUiAction.DeleteRecentContact("+573001111111"))

    assertEquals(1, vm.uiState.value.recentHistory.size)
    assertEquals("+573002222222", vm.uiState.value.recentHistory[0].phoneNumberSnapshot)
    collectJob.cancel()
  }

  @Test
  fun `clearAllHistory removes all recent contacts and emits snackbar`() = runTest {
    val vm = createViewModel()
    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

    vm.onAction(HomeUiAction.PhoneChanged("+573001111111"))
    vm.onAction(HomeUiAction.LaunchWhatsApp)
    vm.onAction(HomeUiAction.PhoneChanged("+573002222222"))
    vm.onAction(HomeUiAction.LaunchWhatsApp)
    // Drain launch snackbars
    vm.effects.first()
    vm.effects.first()

    vm.onAction(HomeUiAction.ClearAllHistory)

    assertTrue(vm.uiState.value.recentHistory.isEmpty())
    val effect = vm.effects.first() as HomeUiEffect.ShowSnackbar
    assertEquals(UiText.Resource(R.string.msg_history_cleared), effect.message)
    collectJob.cancel()
  }
}
