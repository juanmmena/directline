package com.directline.data.mapper

import com.directline.core.database.entity.InteractionHistoryEntity
import com.directline.core.database.entity.TemplateWithCategory
import com.directline.domain.model.InteractionActionType
import com.directline.domain.model.InteractionHistory
import com.directline.domain.model.MessageTemplate

internal fun TemplateWithCategory.toDomain(): MessageTemplate = MessageTemplate(
  id = template.id,
  title = template.title,
  content = template.content,
  categoryId = template.categoryId,
  categoryName = category?.name,
  createdAt = template.createdAt,
  updatedAt = template.updatedAt,
)

internal fun InteractionHistoryEntity.toDomain(): InteractionHistory = InteractionHistory(
  id = id,
  phoneNumberSnapshot = phoneNumberSnapshot,
  messagePreview = messagePreview,
  actionType = InteractionActionType.entries.firstOrNull { it.name == actionType }
    ?: InteractionActionType.WHATSAPP_LAUNCH_ATTEMPT,
  createdAt = createdAt,
)
