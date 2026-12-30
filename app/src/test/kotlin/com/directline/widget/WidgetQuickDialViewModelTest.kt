package com.directline.widget

import com.directline.core.share.SharedTextPhoneExtractor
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
import com.directline.domain.model.UserPreferences
import com.directline.domain.model.WhatsAppClient
import com.directline.domain.usecase.LaunchWhatsAppUseCase
import com.directline.testing.FakeHistoryRepository
import com.directline.testing.FakePreferencesRepository
import com.directline.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class WidgetQuickDialViewModelTest {

  @get:Rule
  val mainDispatcherRule = MainDispatcherRule()

  private fun createViewModel(
    initialPrefs: UserPreferences = UserPreferences(defaultCountryIso = "CO"),
    intentResult: (WhatsAppDestination, WhatsAppClient) -> WhatsAppLaunchResult = { dest, client ->
      WhatsAppLaunchResult.LaunchInitiated(dest, client)
    },
  ): Pair<WidgetQuickDialViewModel, FakePreferencesRepository> {
    val parser = PhoneNumberParser()
    val validator = PhoneNumberValidator(parser, PhoneNumberNormalizer(parser))
    val builder = WhatsAppDestinationBuilder(MessageEncoder())
    val fakeIntent = object : AndroidIntentLauncher {
      override fun launch(destination: WhatsAppDestination, targetClient: WhatsAppClient): WhatsAppLaunchResult =
        intentResult(destination, targetClient)
    }
    val prefsRepo = FakePreferencesRepository(initialPrefs)
    val useCase = LaunchWhatsAppUseCase(
      whatsAppLauncher = WhatsAppLauncher(validator, builder, fakeIntent),
      historyRepository = FakeHistoryRepository(),
    )
    val vm = WidgetQuickDialViewModel(
      preferencesRepository = prefsRepo,
      countryCodeProvider = CountryCodeProvider(),
      phoneNumberValidator = validator,
      sharedTextPhoneExtractor = SharedTextPhoneExtractor(),
      launchWhatsAppUseCase = useCase,
    )
    return vm to prefsRepo
  }

  @Test
  fun `loads default country from preferences and validates local number`() = runTest {
    val (vm, _) = createViewModel(UserPreferences(defaultCountryIso = "CO"))
    vm.uiState.first { it.isPreferencesLoaded }

    vm.onAction(WidgetQuickDialAction.PhoneChanged("3001234567"))

    val result = vm.uiState.value.validationResult
    assertTrue(result is PhoneNumberValidationResult.Valid)
    assertEquals("+573001234567", (result as PhoneNumberValidationResult.Valid).normalizedE164)
  }

  @Test
  fun `international prefix auto-detects country and extracts pasted phone number`() = runTest {
    val (vm, _) = createViewModel(UserPreferences(defaultCountryIso = "CO"))
    vm.uiState.first { it.isPreferencesLoaded }

    vm.onAction(WidgetQuickDialAction.ApplyPastedText("Call me at +55 11 98765-4321 thanks"))

    assertEquals("BR", vm.uiState.value.selectedCountry?.isoCode)
    val result = vm.uiState.value.validationResult
    assertTrue(result is PhoneNumberValidationResult.Valid)
    assertEquals("+5511987654321", (result as PhoneNumberValidationResult.Valid).normalizedE164)
  }

  @Test
  fun `toggle client persists new default client in preferences`() = runTest {
    val (vm, prefsRepo) = createViewModel(UserPreferences(defaultClient = WhatsAppClient.WHATSAPP))
    vm.uiState.first { it.isPreferencesLoaded }

    vm.onAction(WidgetQuickDialAction.ToggleClient)
    advanceUntilIdle()

    assertEquals(WhatsAppClient.WHATSAPP_BUSINESS, vm.uiState.value.selectedClient)
    assertEquals(WhatsAppClient.WHATSAPP_BUSINESS, prefsRepo.observePreferences().first().defaultClient)
  }

  @Test
  fun `launch emits CloseOverlay when WhatsApp launch succeeds`() = runTest {
    var launchedUrl: String? = null
    val (vm, _) = createViewModel(
      initialPrefs = UserPreferences(defaultCountryIso = "CO"),
      intentResult = { dest, client ->
        launchedUrl = dest.url
        WhatsAppLaunchResult.LaunchInitiated(dest, client)
      },
    )
    vm.uiState.first { it.isPreferencesLoaded }

    val effects = mutableListOf<WidgetQuickDialEffect>()
    val effectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
      vm.effects.collect { effects += it }
    }

    vm.onAction(WidgetQuickDialAction.PhoneChanged("3001234567"))
    vm.onAction(WidgetQuickDialAction.LaunchWhatsApp)
    advanceUntilIdle()

    assertEquals("https://wa.me/573001234567", launchedUrl)
    assertTrue(effects.contains(WidgetQuickDialEffect.CloseOverlay))
    effectJob.cancel()
  }

  @Test
  fun `launch emits ShowToast when phone number is invalid`() = runTest {
    val (vm, _) = createViewModel(UserPreferences(defaultCountryIso = "CO"))
    vm.uiState.first { it.isPreferencesLoaded }

    val effects = mutableListOf<WidgetQuickDialEffect>()
    val effectJob = launch(UnconfinedTestDispatcher(testScheduler)) {
      vm.effects.collect { effects += it }
    }

    vm.onAction(WidgetQuickDialAction.PhoneChanged("12"))
    vm.onAction(WidgetQuickDialAction.LaunchWhatsApp)
    advanceUntilIdle()

    assertTrue(effects.any { it is WidgetQuickDialEffect.ShowToast })
    effectJob.cancel()
  }
}
