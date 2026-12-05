package com.directline.data.repository

import androidx.room.withTransaction
import com.directline.core.database.DirectlineDatabase
import com.directline.core.database.dao.HistoryDao
import com.directline.core.database.dao.TemplateDao
import com.directline.core.database.entity.InteractionHistoryEntity
import com.directline.core.database.entity.MessageTemplateEntity
import com.directline.core.database.entity.TemplateCategoryEntity
import com.directline.core.database.entity.TemplateWithCategory
import com.directline.core.datastore.UserPreferencesDataStore
import com.directline.domain.model.AppLanguage
import com.directline.domain.model.InteractionActionType
import com.directline.domain.model.InteractionHistory
import com.directline.domain.model.MessageTemplate
import com.directline.domain.model.TemplateCategory
import com.directline.domain.model.ThemeMode
import com.directline.domain.model.UserPreferences
import com.directline.domain.model.WhatsAppClient
import com.directline.domain.repository.HistoryRepository
import com.directline.domain.repository.PreferencesRepository
import com.directline.domain.repository.TemplateRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Locale
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

private fun TemplateWithCategory.toDomain(): MessageTemplate = MessageTemplate(
  id = template.id,
  title = template.title,
  content = template.content,
  categoryId = template.categoryId,
  categoryName = category?.name,
  createdAt = template.createdAt,
  updatedAt = template.updatedAt,
)

private fun InteractionHistoryEntity.toDomain(): InteractionHistory = InteractionHistory(
  id = id,
  phoneNumberSnapshot = phoneNumberSnapshot,
  messagePreview = messagePreview,
  actionType = InteractionActionType.entries.firstOrNull { it.name == actionType }
    ?: InteractionActionType.WHATSAPP_LAUNCH_ATTEMPT,
  createdAt = createdAt,
)

internal data class LocalizedTemplateText(
  val title: String,
  val content: String,
)

internal data class PredefinedTemplateSpec(
  val en: LocalizedTemplateText,
  val es: LocalizedTemplateText,
  val pt: LocalizedTemplateText,
) {
  val allVariants: List<LocalizedTemplateText> = listOf(en, es, pt)

  fun forLanguage(
    language: AppLanguage,
    systemLanguage: String = Locale.getDefault().language,
  ): LocalizedTemplateText = when (resolveTemplateLanguage(language, systemLanguage)) {
    AppLanguage.ES -> es
    AppLanguage.PT -> pt
    AppLanguage.EN, AppLanguage.SYSTEM -> en
  }

  fun matchesUnmodified(title: String, content: String): Boolean =
    allVariants.any { it.title == title && it.content == content }

  fun matchesAnyTitle(title: String): Boolean =
    allVariants.any { it.title.equals(title, ignoreCase = true) }
}

internal val PredefinedTemplates: List<PredefinedTemplateSpec> = listOf(
  PredefinedTemplateSpec(
    en = LocalizedTemplateText(
      title = "Price / Info Inquiry",
      content = "Hi! I'd like more information about {{product}}.",
    ),
    es = LocalizedTemplateText(
      title = "Consulta de precio / info",
      content = "¡Hola! Me gustaría más información sobre {{product}}.",
    ),
    pt = LocalizedTemplateText(
      title = "Consulta de preço / info",
      content = "Olá! Gostaria de mais informações sobre {{product}}.",
    ),
  ),
  PredefinedTemplateSpec(
    en = LocalizedTemplateText(
      title = "Location / Address",
      content = "Hi! Could you please send me your location or address?",
    ),
    es = LocalizedTemplateText(
      title = "Ubicación / Dirección",
      content = "¡Hola! ¿Podrías enviarme tu ubicación o dirección?",
    ),
    pt = LocalizedTemplateText(
      title = "Localização / Endereço",
      content = "Olá! Poderia me enviar sua localização ou endereço?",
    ),
  ),
  PredefinedTemplateSpec(
    en = LocalizedTemplateText(
      title = "Quick Greeting",
      content = "Hello! Reaching out to you on WhatsApp.",
    ),
    es = LocalizedTemplateText(
      title = "Saludo rápido",
      content = "¡Hola! Te escribo por WhatsApp.",
    ),
    pt = LocalizedTemplateText(
      title = "Saudação rápida",
      content = "Olá! Entrando em contato pelo WhatsApp.",
    ),
  ),
)

internal fun resolveTemplateLanguage(
  appLanguage: AppLanguage,
  systemLanguage: String = Locale.getDefault().language,
): AppLanguage = when (appLanguage) {
  AppLanguage.EN, AppLanguage.ES, AppLanguage.PT -> appLanguage
  AppLanguage.SYSTEM -> when (systemLanguage.lowercase()) {
    "es" -> AppLanguage.ES
    "pt" -> AppLanguage.PT
    else -> AppLanguage.EN
  }
}

internal fun MessageTemplate.localizeIfPredefined(
  appLanguage: AppLanguage,
  systemLanguage: String = Locale.getDefault().language,
): MessageTemplate {
  val spec = PredefinedTemplates.firstOrNull { it.matchesUnmodified(title, content) } ?: return this
  val localized = spec.forLanguage(appLanguage, systemLanguage)
  return copy(title = localized.title, content = localized.content)
}

@Singleton
class TemplateRepositoryImpl @Inject constructor(
  private val database: DirectlineDatabase,
  private val templateDao: TemplateDao,
  private val dataStore: UserPreferencesDataStore,
) : TemplateRepository {

  override fun observeTemplates(): Flow<List<MessageTemplate>> =
    combine(
      templateDao.observeTemplatesWithCategory(),
      dataStore.preferences.map { it.appLanguage }.distinctUntilChanged(),
    ) { list, appLanguage ->
      list.map { it.toDomain().localizeIfPredefined(appLanguage) }
    }

  override fun observeCategories(): Flow<List<TemplateCategory>> =
    templateDao.observeCategories().map { list ->
      list.map { TemplateCategory(id = it.id, name = it.name, createdAt = it.createdAt) }
    }

  override suspend fun getTemplateById(id: String): MessageTemplate? {
    val appLanguage = dataStore.preferences.first().appLanguage
    return templateDao.getTemplateWithCategoryById(id)?.toDomain()?.localizeIfPredefined(appLanguage)
  }

  override suspend fun saveTemplate(
    id: String?,
    title: String,
    content: String,
    categoryName: String?,
  ): String {
    val now = System.currentTimeMillis()
    val templateId = id ?: UUID.randomUUID().toString()

    database.withTransaction {
      val existing = if (id != null) templateDao.getTemplateWithCategoryById(id) else null
      val trimmedCategory = categoryName?.trim()?.ifBlank { null }
      val categoryId = if (trimmedCategory != null) {
        val existingCat = templateDao.getCategoryByName(trimmedCategory)
        if (existingCat != null) {
          existingCat.id
        } else {
          val newCatId = UUID.randomUUID().toString()
          templateDao.insertCategory(
            TemplateCategoryEntity(id = newCatId, name = trimmedCategory, createdAt = now),
          )
          newCatId
        }
      } else {
        null
      }

      templateDao.upsertTemplate(
        MessageTemplateEntity(
          id = templateId,
          title = title.trim(),
          content = content,
          categoryId = categoryId,
          createdAt = existing?.template?.createdAt ?: now,
          updatedAt = now,
        ),
      )
    }

    return templateId
  }

  override suspend fun duplicateTemplate(templateId: String): String? {
    val existing = templateDao.getTemplateWithCategoryById(templateId) ?: return null
    val appLanguage = dataStore.preferences.first().appLanguage
    val localized = existing.toDomain().localizeIfPredefined(appLanguage)
    val now = System.currentTimeMillis()
    val newId = UUID.randomUUID().toString()
    templateDao.upsertTemplate(
      existing.template.copy(
        id = newId,
        title = "${localized.title} (Copy)",
        content = localized.content,
        createdAt = now,
        updatedAt = now,
      ),
    )
    return newId
  }

  override suspend fun deleteTemplate(templateId: String) {
    templateDao.deleteTemplate(templateId)
  }

  override suspend fun deleteAllTemplates() {
    database.withTransaction {
      templateDao.deleteAllTemplates()
      templateDao.deleteAllCategories()
    }
  }

  override suspend fun seedPredefinedTemplatesIfNeeded() {
    if (dataStore.isTemplatesSeeded()) return
    // Clean up older retired default templates from earlier app versions without touching user-created ones.
    val existing = templateDao.observeTemplatesWithCategory().first()
    existing.forEach { entry ->
      if (entry.template.title.lowercase() in RetiredPredefinedTitles) {
        templateDao.deleteTemplate(entry.template.id)
      }
    }
    insertMissingPredefinedTemplates()
    dataStore.markTemplatesSeeded()
  }

  override suspend fun restoreDefaultTemplates() {
    insertMissingPredefinedTemplates()
    dataStore.markTemplatesSeeded()
  }

  private suspend fun insertMissingPredefinedTemplates() {
    val appLanguage = dataStore.preferences.first().appLanguage
    val existingTemplates = templateDao.observeTemplatesWithCategory().first()

    PredefinedTemplates.forEach { spec ->
      val alreadyExists = existingTemplates.any { entry ->
        spec.matchesAnyTitle(entry.template.title)
      }
      if (!alreadyExists) {
        val localized = spec.forLanguage(appLanguage)
        saveTemplate(
          id = null,
          title = localized.title,
          content = localized.content,
          categoryName = null,
        )
      }
    }
  }

  private companion object {
    val RetiredPredefinedTitles = setOf(
      "quick delivery confirmation",
      "product price quote",
      "general follow-up",
      "support ticket update",
      "delivery address request",
      "appointment confirmation",
      "call back later",
      "delivery update",
      "price quote",
      "location request",
      "on my way",
      "follow-up",
    )
  }
}

@Singleton
class HistoryRepositoryImpl @Inject constructor(
  private val historyDao: HistoryDao,
) : HistoryRepository {

  override fun observeHistory(): Flow<List<InteractionHistory>> =
    historyDao.observeAllHistory().map { list -> list.map { it.toDomain() } }

  override fun observeRecentHistory(limit: Int): Flow<List<InteractionHistory>> =
    historyDao.observeRecentHistory(limit).map { list -> list.map { it.toDomain() } }

  override suspend fun recordLaunchAttempt(
    phoneNumberSnapshot: String,
    messagePreview: String?,
  ) {
    historyDao.insertHistory(
      InteractionHistoryEntity(
        id = UUID.randomUUID().toString(),
        phoneNumberSnapshot = phoneNumberSnapshot,
        messagePreview = messagePreview,
        actionType = InteractionActionType.WHATSAPP_LAUNCH_ATTEMPT.name,
        createdAt = System.currentTimeMillis(),
      ),
    )
  }

  override suspend fun deleteHistoryItem(id: String) {
    historyDao.deleteHistoryItem(id)
  }

  override suspend fun clearHistory() {
    historyDao.clearHistory()
  }
}

@Singleton
class PreferencesRepositoryImpl @Inject constructor(
  private val dataStore: UserPreferencesDataStore,
) : PreferencesRepository {

  override fun observePreferences(): Flow<UserPreferences> = dataStore.preferences

  override suspend fun setThemeMode(themeMode: ThemeMode) = dataStore.setThemeMode(themeMode)

  override suspend fun setAppLanguage(language: AppLanguage) = dataStore.setAppLanguage(language)

  override suspend fun setDefaultClient(client: WhatsAppClient) = dataStore.setDefaultClient(client)

  override suspend fun setDefaultCountryIso(countryIso: String) =
    dataStore.setDefaultCountryIso(countryIso)

  override suspend fun setDefaultMessagePrefix(prefix: String) =
    dataStore.setDefaultMessagePrefix(prefix)

  override suspend fun setAppLockEnabled(enabled: Boolean) =
    dataStore.setAppLockEnabled(enabled)

  override suspend fun resetPreferences() = dataStore.resetPreferences()
}
