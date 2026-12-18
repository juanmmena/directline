package com.directline.data.repository

import android.content.Context
import com.directline.core.database.dao.HistoryDao
import com.directline.core.database.entity.InteractionHistoryEntity
import com.directline.data.mapper.toDomain
import com.directline.domain.model.InteractionActionType
import com.directline.domain.model.InteractionHistory
import com.directline.domain.repository.HistoryRepository
import com.directline.widget.DirectlineWidgetProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HistoryRepositoryImpl @Inject constructor(
  @param:ApplicationContext private val context: Context,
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
    DirectlineWidgetProvider.requestUpdate(context)
  }

  override suspend fun deleteHistoryItem(id: String) {
    historyDao.deleteHistoryItem(id)
    DirectlineWidgetProvider.requestUpdate(context)
  }

  override suspend fun clearHistory() {
    historyDao.clearHistory()
    DirectlineWidgetProvider.requestUpdate(context)
  }
}
