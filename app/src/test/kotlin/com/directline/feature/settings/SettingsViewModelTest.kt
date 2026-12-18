package com.directline.feature.settings

import androidx.lifecycle.viewModelScope
import com.directline.R
import com.directline.core.ui.UiText
import com.directline.core.whatsapp.CountryCodeProvider
import com.directline.domain.model.AppLanguage
import com.directline.domain.model.InteractionActionType
import com.directline.domain.model.InteractionHistory
import com.directline.domain.model.MessageTemplate
import com.directline.domain.model.RatePromptStatus
import com.directline.domain.model.ThemeMode
import com.directline.domain.usecase.DeleteAllLocalDataUseCase
import com.directline.testing.FakeHistoryRepository
import com.directline.testing.FakePreferencesRepository
import com.directline.testing.FakeTemplateRepository
import com.directline.testing.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

  @get:Rule
  val mainDispatcherRule = MainDispatcherRule()

  @Test
  fun `setAppLockEnabled persists flag and emits localized feedback`() = runTest(mainDispatcherRule.dispatcher) {
    val prefsRepo = FakePreferencesRepository()
    val vm = SettingsViewModel(
      preferencesRepository = prefsRepo,
      deleteAllLocalDataUseCase = DeleteAllLocalDataUseCase(
        FakeHistoryRepository(),
        FakeTemplateRepository(),
        prefsRepo,
      ),
      countryCodeProvider = CountryCodeProvider(),
    )
    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

    vm.onAction(SettingsUiAction.SetAppLockEnabled(true))

    assertTrue(vm.uiState.value.preferences.appLockEnabled)
    val effect = vm.effects.first() as SettingsUiEffect.ShowSnackbar
    assertEquals(UiText.Resource(R.string.settings_app_lock_enabled), effect.message)
    collectJob.cancel()
    vm.viewModelScope.cancel()
  }

  @Test
  fun `deleteAllLocalData clears history templates and resets preferences`() = runTest(mainDispatcherRule.dispatcher) {
    val historyRepo = FakeHistoryRepository(
      listOf(
        InteractionHistory("h1", "+573001234567", "Hi", InteractionActionType.WHATSAPP_LAUNCH_ATTEMPT, 1L),
      ),
    )
    val templateRepo = FakeTemplateRepository(
      listOf(MessageTemplate("t1", "Hi", "Hello", null, null, 1L, 1L)),
    )
    val prefsRepo = FakePreferencesRepository()
    prefsRepo.setThemeMode(ThemeMode.DARK)
    prefsRepo.setAppLanguage(AppLanguage.ES)
    prefsRepo.setAppLockEnabled(true)

    val vm = SettingsViewModel(
      preferencesRepository = prefsRepo,
      deleteAllLocalDataUseCase = DeleteAllLocalDataUseCase(historyRepo, templateRepo, prefsRepo),
      countryCodeProvider = CountryCodeProvider(),
    )
    val collectJob = launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.collect {} }

    vm.onAction(SettingsUiAction.DeleteAllLocalData)

    assertTrue(historyRepo.observeHistory().first().isEmpty())
    assertTrue(templateRepo.observeTemplates().first().isEmpty())
    assertEquals(ThemeMode.SYSTEM, vm.uiState.value.preferences.themeMode)
    assertFalse(vm.uiState.value.preferences.appLockEnabled)

    val effect = vm.effects.first() as SettingsUiEffect.ShowSnackbar
    assertEquals(UiText.Resource(R.string.msg_all_data_deleted), effect.message)
    collectJob.cancel()
    vm.viewModelScope.cancel()
  }

  @Test
  fun `markAppRated persists rated status in preferences repository`() = runTest(mainDispatcherRule.dispatcher) {
    val prefsRepo = FakePreferencesRepository()
    val vm = SettingsViewModel(
      preferencesRepository = prefsRepo,
      deleteAllLocalDataUseCase = DeleteAllLocalDataUseCase(
        FakeHistoryRepository(),
        FakeTemplateRepository(),
        prefsRepo,
      ),
      countryCodeProvider = CountryCodeProvider(),
    )

    vm.onAction(SettingsUiAction.MarkAppRated)

    assertEquals(RatePromptStatus.RATED, prefsRepo.ratePromptState.status)
    assertTrue(prefsRepo.ratePromptState.lastPromptAtMillis > 0L)
    vm.viewModelScope.cancel()
  }
}
