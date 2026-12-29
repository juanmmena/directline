package com.directline.widget

import com.directline.domain.model.InteractionHistory
import com.directline.domain.model.MessageTemplate
import com.directline.domain.model.WhatsAppClient

enum class WidgetListSectionState {
  LOCKED,
  EMPTY,
  ITEMS,
}

data class WidgetRecentItem(
  val phoneNumber: String,
  val messagePreview: String?,
)

data class WidgetTemplateItem(
  val id: String,
  val title: String,
  val content: String,
)

data class DirectlineWidgetRenderState(
  val defaultClient: WhatsAppClient,
  val activeTab: WidgetTab,
  val isCompact: Boolean,
  val showTabBar: Boolean,
  val showRecentsPanel: Boolean,
  val showTemplatesPanel: Boolean,
  val recentsState: WidgetListSectionState,
  val recentItems: List<WidgetRecentItem>,
  val templatesState: WidgetListSectionState,
  val templateItems: List<WidgetTemplateItem>,
)

/**
 * Pure presentation resolver for the interactive Directline home screen widget.
 * Determines responsive visibility, tab items, and App Lock privacy masking.
 */
object DirectlineWidgetStateResolver {
  const val COMPACT_HEIGHT_THRESHOLD_DP = 150
  const val MEDIUM_HEIGHT_THRESHOLD_DP = 215
  const val TALL_HEIGHT_THRESHOLD_DP = 275
  const val MAX_ITEMS_SMALL = 1
  const val MAX_ITEMS_MEDIUM = 2
  const val MAX_ITEMS_TALL = 3

  fun maxVisibleItemsForHeight(minHeightDp: Int): Int = when {
    minHeightDp in 1 until COMPACT_HEIGHT_THRESHOLD_DP -> 0
    minHeightDp >= TALL_HEIGHT_THRESHOLD_DP -> MAX_ITEMS_TALL
    minHeightDp >= MEDIUM_HEIGHT_THRESHOLD_DP || minHeightDp <= 0 -> MAX_ITEMS_MEDIUM
    else -> MAX_ITEMS_SMALL
  }

  fun resolve(
    defaultClient: WhatsAppClient,
    activeTab: WidgetTab,
    appLockEnabled: Boolean,
    recentHistory: List<InteractionHistory>,
    templates: List<MessageTemplate>,
    minHeightDp: Int,
  ): DirectlineWidgetRenderState {
    val maxSlots = maxVisibleItemsForHeight(minHeightDp)
    val isCompact = maxSlots == 0

    val (recentsState, recentItems) = when {
      appLockEnabled -> WidgetListSectionState.LOCKED to emptyList()
      else -> {
        val items = recentHistory
          .distinctBy { it.phoneNumberSnapshot }
          .take(maxSlots.coerceAtLeast(1))
          .map { item ->
            WidgetRecentItem(
              phoneNumber = item.phoneNumberSnapshot,
              messagePreview = item.messagePreview?.trim()?.takeIf { it.isNotEmpty() },
            )
          }
        if (items.isEmpty()) {
          WidgetListSectionState.EMPTY to emptyList()
        } else {
          WidgetListSectionState.ITEMS to items
        }
      }
    }

    val (templatesState, templateItems) = when {
      appLockEnabled -> WidgetListSectionState.LOCKED to emptyList()
      else -> {
        val items = templates
          .take(maxSlots.coerceAtLeast(1))
          .map { template ->
            WidgetTemplateItem(
              id = template.id,
              title = template.title,
              content = template.content,
            )
          }
        if (items.isEmpty()) {
          WidgetListSectionState.EMPTY to emptyList()
        } else {
          WidgetListSectionState.ITEMS to items
        }
      }
    }

    val showTabBar = !isCompact &&
      (recentsState != WidgetListSectionState.EMPTY || templatesState != WidgetListSectionState.EMPTY)
    val showRecentsPanel = showTabBar &&
      activeTab == WidgetTab.RECENT &&
      recentsState != WidgetListSectionState.EMPTY
    val showTemplatesPanel = showTabBar &&
      activeTab == WidgetTab.TEMPLATES

    return DirectlineWidgetRenderState(
      defaultClient = defaultClient,
      activeTab = activeTab,
      isCompact = isCompact,
      showTabBar = showTabBar,
      showRecentsPanel = showRecentsPanel,
      showTemplatesPanel = showTemplatesPanel,
      recentsState = recentsState,
      recentItems = if (showRecentsPanel) recentItems else emptyList(),
      templatesState = templatesState,
      templateItems = if (showTemplatesPanel) templateItems else emptyList(),
    )
  }
}
