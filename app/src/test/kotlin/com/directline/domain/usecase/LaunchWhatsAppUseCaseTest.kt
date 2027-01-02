package com.directline.domain.usecase

import com.directline.core.whatsapp.AndroidIntentLauncher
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
import com.directline.domain.repository.HistoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LaunchWhatsAppUseCaseTest {

  private class FakeIntentLauncher(
    private val resultFactory: (WhatsAppDestination, WhatsAppClient) -> WhatsAppLaunchResult,
  ) : AndroidIntentLauncher {
    var lastDestination: WhatsAppDestination? = null
    var lastClient: WhatsAppClient? = null
    override fun launch(
      destination: WhatsAppDestination,
      targetClient: WhatsAppClient,
    ): WhatsAppLaunchResult {
      lastDestination = destination
      lastClient = targetClient
      return resultFactory(destination, targetClient)
    }
  }

  private class FakeHistoryRepository : HistoryRepository {
    val recorded = mutableListOf<InteractionHistory>()
    override fun observeHistory(): Flow<List<InteractionHistory>> = MutableStateFlow(recorded)
    override fun observeRecentHistory(limit: Int): Flow<List<InteractionHistory>> =
      MutableStateFlow(recorded.take(limit))
    override suspend fun recordLaunchAttempt(
      phoneNumberSnapshot: String,
      messagePreview: String?,
    ) {
      recorded.add(
        InteractionHistory(
          id = "h${recorded.size + 1}",
          phoneNumberSnapshot = phoneNumberSnapshot,
          messagePreview = messagePreview,
          actionType = InteractionActionType.WHATSAPP_LAUNCH_ATTEMPT,
          createdAt = 1L,
        ),
      )
    }
    override suspend fun deleteHistoryItem(id: String) { recorded.removeAll { it.id == id } }
    override suspend fun deleteHistoryByPhone(phoneNumberSnapshot: String) {
      recorded.removeAll { it.phoneNumberSnapshot == phoneNumberSnapshot }
    }
    override suspend fun clearHistory() { recorded.clear() }
  }

  private fun createUseCase(
    launcherResult: (WhatsAppDestination, WhatsAppClient) -> WhatsAppLaunchResult,
    historyRepo: FakeHistoryRepository,
  ): Pair<LaunchWhatsAppUseCase, FakeIntentLauncher> {
    val parser = PhoneNumberParser()
    val validator = PhoneNumberValidator(parser, PhoneNumberNormalizer(parser))
    val builder = WhatsAppDestinationBuilder(MessageEncoder())
    val fakeIntent = FakeIntentLauncher(launcherResult)
    val whatsAppLauncher = WhatsAppLauncher(validator, builder, fakeIntent)
    val useCase = LaunchWhatsAppUseCase(whatsAppLauncher, historyRepo)
    return useCase to fakeIntent
  }

  @Test
  fun `valid launch initiates intent and records history snapshot`() = runTest {
    val history = FakeHistoryRepository()
    val (useCase, fakeIntent) = createUseCase(
      launcherResult = { dest, client -> WhatsAppLaunchResult.LaunchInitiated(dest, client) },
      historyRepo = history,
    )

    val result = useCase(
      rawPhoneNumber = "300 123 4567",
      selectedCountryIso = "CO",
      message = "Hello!",
    )

    assertTrue(result is WhatsAppLaunchResult.LaunchInitiated)
    assertEquals("https://wa.me/573001234567?text=Hello%21", fakeIntent.lastDestination?.url)
    assertEquals(WhatsAppClient.WHATSAPP, fakeIntent.lastClient)
    assertEquals(1, history.recorded.size)
    assertEquals("+573001234567", history.recorded.first().phoneNumberSnapshot)
  }

  @Test
  fun `WhatsApp Business launch forwards WHATSAPP_BUSINESS client`() = runTest {
    val history = FakeHistoryRepository()
    val (useCase, fakeIntent) = createUseCase(
      launcherResult = { dest, client -> WhatsAppLaunchResult.LaunchInitiated(dest, client) },
      historyRepo = history,
    )

    val result = useCase(
      rawPhoneNumber = "+55 11 98765 4321",
      selectedCountryIso = null,
      message = "Price quote",
      targetClient = WhatsAppClient.WHATSAPP_BUSINESS,
    )

    assertTrue(result is WhatsAppLaunchResult.LaunchInitiated)
    assertEquals(WhatsAppClient.WHATSAPP_BUSINESS, fakeIntent.lastClient)
    assertEquals("com.whatsapp.w4b", fakeIntent.lastClient?.packageName)
    assertEquals("https://wa.me/5511987654321?text=Price%20quote", fakeIntent.lastDestination?.url)
    assertEquals(1, history.recorded.size)
  }

  @Test
  fun `invalid phone rejects without recording history`() = runTest {
    val history = FakeHistoryRepository()
    val (useCase, _) = createUseCase(
      launcherResult = { dest, client -> WhatsAppLaunchResult.LaunchInitiated(dest, client) },
      historyRepo = history,
    )

    val result = useCase(
      rawPhoneNumber = "123",
      selectedCountryIso = "CO",
      message = null,
    )

    assertTrue(result is WhatsAppLaunchResult.InvalidPhoneNumber)
    assertTrue(history.recorded.isEmpty())
  }

  @Test
  fun `unavailable application returns ApplicationUnavailable and does not record history`() = runTest {
    val history = FakeHistoryRepository()
    val (useCase, _) = createUseCase(
      launcherResult = { _, _ -> WhatsAppLaunchResult.ApplicationUnavailable },
      historyRepo = history,
    )

    val result = useCase(
      rawPhoneNumber = "+573001234567",
      selectedCountryIso = null,
      message = null,
    )

    assertEquals(WhatsAppLaunchResult.ApplicationUnavailable, result)
    assertTrue(history.recorded.isEmpty())
  }
}
