package com.directline.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.directline.core.database.DirectlineDatabase
import com.directline.core.database.dao.TemplateDao
import com.directline.core.database.entity.MessageTemplateEntity
import com.directline.core.database.entity.TemplateCategoryEntity
import com.directline.core.datastore.UserPreferencesDataStore
import com.directline.data.mapper.toDomain
import com.directline.domain.model.MessageTemplate
import com.directline.domain.model.TemplateCategory
import com.directline.domain.repository.TemplateRepository
import com.directline.widget.DirectlineWidgetProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TemplateRepositoryImpl @Inject constructor(
  @param:ApplicationContext private val context: Context,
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

    DirectlineWidgetProvider.requestUpdate(context)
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
    DirectlineWidgetProvider.requestUpdate(context)
    return newId
  }

  override suspend fun deleteTemplate(templateId: String) {
    templateDao.deleteTemplate(templateId)
    DirectlineWidgetProvider.requestUpdate(context)
  }

  override suspend fun deleteAllTemplates() {
    database.withTransaction {
      templateDao.deleteAllTemplates()
      templateDao.deleteAllCategories()
    }
    DirectlineWidgetProvider.requestUpdate(context)
  }

  override suspend fun seedPredefinedTemplatesIfNeeded() {
    if (dataStore.isTemplatesSeeded()) return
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
