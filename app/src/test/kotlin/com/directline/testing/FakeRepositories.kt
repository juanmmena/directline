package com.directline.testing

import com.directline.domain.model.AppLanguage
import com.directline.domain.model.InteractionActionType
import com.directline.domain.model.InteractionHistory
import com.directline.domain.model.MessageTemplate
import com.directline.domain.model.RatePromptState
import com.directline.domain.model.RatePromptStatus
import com.directline.domain.model.TemplateCategory
import com.directline.domain.model.ThemeMode
import com.directline.domain.model.UserPreferences
import com.directline.domain.model.WhatsAppClient
import com.directline.domain.repository.HistoryRepository
import com.directline.domain.repository.PreferencesRepository
import com.directline.domain.repository.TemplateRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.util.UUID

class FakeTemplateRepository(
  initialTemplates: List<MessageTemplate> = emptyList(),
) : TemplateRepository {

  private val templates = MutableStateFlow(initialTemplates)
  private val categories = MutableStateFlow<List<TemplateCategory>>(emptyList())
  var seedCalled = false
  var restoreDefaultsCalled = false

  override fun observeTemplates(): Flow<List<MessageTemplate>> = templates

  override fun observeCategories(): Flow<List<TemplateCategory>> = categories

  override suspend fun getTemplateById(id: String): MessageTemplate? =
    templates.value.firstOrNull { it.id == id }

  override suspend fun saveTemplate(
    id: String?,
    title: String,
    content: String,
    categoryName: String?,
  ): String {
    val templateId = id ?: UUID.randomUUID().toString()
    val now = 1_000L
    val updated = MessageTemplate(
      id = templateId,
      title = title.trim(),
      content = content,
      categoryId = null,
      categoryName = categoryName,
      createdAt = now,
      updatedAt = now,
    )
    templates.update { list ->
      if (list.any { it.id == templateId }) {
        list.map { if (it.id == templateId) updated else it }
      } else {
        list + updated
      }
    }
    return templateId
  }

  override suspend fun duplicateTemplate(templateId: String): String? {
    val existing = templates.value.firstOrNull { it.id == templateId } ?: return null
    val newId = UUID.randomUUID().toString()
    templates.update { it + existing.copy(id = newId, title = "${existing.title} (Copy)") }
    return newId
  }

  override suspend fun deleteTemplate(templateId: String) {
    templates.update { list -> list.filterNot { it.id == templateId } }
  }

  override suspend fun deleteAllTemplates() {
    templates.value = emptyList()
    categories.value = emptyList()
  }

  override suspend fun seedPredefinedTemplatesIfNeeded() {
    seedCalled = true
  }

  override suspend fun restoreDefaultTemplates() {
    restoreDefaultsCalled = true
  }
}

class FakeHistoryRepository(
  initialHistory: List<InteractionHistory> = emptyList(),
) : HistoryRepository {

  private val history = MutableStateFlow(initialHistory)
  private var nextTimestamp = (initialHistory.maxOfOrNull { it.createdAt } ?: 1_000L)

  override fun observeHistory(): Flow<List<InteractionHistory>> = history

  override fun observeRecentHistory(limit: Int): Flow<List<InteractionHistory>> =
    history.map { list ->
      list
        .sortedByDescending { it.createdAt }
        .distinctBy { it.phoneNumberSnapshot }
        .take(limit)
    }

  override suspend fun recordLaunchAttempt(phoneNumberSnapshot: String, messagePreview: String?) {
    val item = InteractionHistory(
      id = UUID.randomUUID().toString(),
      phoneNumberSnapshot = phoneNumberSnapshot,
      messagePreview = messagePreview,
      actionType = InteractionActionType.WHATSAPP_LAUNCH_ATTEMPT,
      createdAt = ++nextTimestamp,
    )
    history.update { listOf(item) + it }
  }

  override suspend fun deleteHistoryItem(id: String) {
    history.update { list -> list.filterNot { it.id == id } }
  }

  override suspend fun deleteHistoryByPhone(phoneNumberSnapshot: String) {
    history.update { list -> list.filterNot { it.phoneNumberSnapshot == phoneNumberSnapshot } }
  }

  override suspend fun clearHistory() {
    history.value = emptyList()
  }
}

class FakePreferencesRepository(
  initial: UserPreferences = UserPreferences(),
) : PreferencesRepository {

  private val prefs = MutableStateFlow(initial)
  var ratePromptState = RatePromptState()

  override fun observePreferences(): Flow<UserPreferences> = prefs

  override suspend fun setThemeMode(themeMode: ThemeMode) {
    prefs.update { it.copy(themeMode = themeMode) }
  }

  override suspend fun setAppLanguage(language: AppLanguage) {
    prefs.update { it.copy(appLanguage = language) }
  }

  override suspend fun setDefaultClient(client: WhatsAppClient) {
    prefs.update { it.copy(defaultClient = client) }
  }

  override suspend fun setDefaultCountryIso(countryIso: String) {
    prefs.update { it.copy(defaultCountryIso = countryIso) }
  }

  override suspend fun setDefaultMessagePrefix(prefix: String) {
    prefs.update { it.copy(defaultMessagePrefix = prefix) }
  }

  override suspend fun setAppLockEnabled(enabled: Boolean) {
    prefs.update { it.copy(appLockEnabled = enabled) }
  }

  override suspend fun recordAppLaunch(nowMillis: Long): RatePromptState {
    val firstOpen = if (ratePromptState.firstOpenAtMillis == 0L) nowMillis else ratePromptState.firstOpenAtMillis
    ratePromptState = ratePromptState.copy(
      firstOpenAtMillis = firstOpen,
      launchCount = ratePromptState.launchCount + 1,
    )
    return ratePromptState
  }

  override suspend fun markRatePromptShown(nowMillis: Long) {
    ratePromptState = ratePromptState.copy(lastPromptAtMillis = nowMillis)
  }

  override suspend fun setRatePromptStatus(status: RatePromptStatus, nowMillis: Long) {
    ratePromptState = ratePromptState.copy(status = status, lastPromptAtMillis = nowMillis)
  }

  override suspend fun resetPreferences() {
    prefs.value = UserPreferences()
    ratePromptState = RatePromptState()
  }
}
