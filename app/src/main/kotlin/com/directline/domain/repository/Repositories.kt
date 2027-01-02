package com.directline.domain.repository

import com.directline.domain.model.AppLanguage
import com.directline.domain.model.InteractionHistory
import com.directline.domain.model.MessageTemplate
import com.directline.domain.model.RatePromptState
import com.directline.domain.model.RatePromptStatus
import com.directline.domain.model.TemplateCategory
import com.directline.domain.model.ThemeMode
import com.directline.domain.model.UserPreferences
import com.directline.domain.model.WhatsAppClient
import kotlinx.coroutines.flow.Flow

interface TemplateRepository {
  fun observeTemplates(): Flow<List<MessageTemplate>>
  fun observeCategories(): Flow<List<TemplateCategory>>
  suspend fun getTemplateById(id: String): MessageTemplate?
  suspend fun saveTemplate(
    id: String?,
    title: String,
    content: String,
    categoryName: String?,
  ): String
  suspend fun duplicateTemplate(templateId: String): String?
  suspend fun deleteTemplate(templateId: String)
  suspend fun deleteAllTemplates()
  suspend fun seedPredefinedTemplatesIfNeeded()
  suspend fun restoreDefaultTemplates()
}

interface HistoryRepository {
  fun observeHistory(): Flow<List<InteractionHistory>>
  fun observeRecentHistory(limit: Int = 5): Flow<List<InteractionHistory>>
  suspend fun recordLaunchAttempt(
    phoneNumberSnapshot: String,
    messagePreview: String?,
  )
  suspend fun deleteHistoryItem(id: String)
  suspend fun deleteHistoryByPhone(phoneNumberSnapshot: String)
  suspend fun clearHistory()
}

interface PreferencesRepository {
  fun observePreferences(): Flow<UserPreferences>
  suspend fun setThemeMode(themeMode: ThemeMode)
  suspend fun setAppLanguage(language: AppLanguage)
  suspend fun setDefaultClient(client: WhatsAppClient)
  suspend fun setDefaultCountryIso(countryIso: String)
  suspend fun setDefaultMessagePrefix(prefix: String)
  suspend fun setAppLockEnabled(enabled: Boolean)
  suspend fun recordAppLaunch(nowMillis: Long): RatePromptState
  suspend fun markRatePromptShown(nowMillis: Long)
  suspend fun setRatePromptStatus(status: RatePromptStatus, nowMillis: Long)
  suspend fun resetPreferences()
}
