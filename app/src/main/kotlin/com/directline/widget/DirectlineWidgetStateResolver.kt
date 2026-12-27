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
  val recentsState: WidgetListSectionState,
  val recentItems: List<WidgetRecentItem>,
  val templatesState: WidgetListSectionState,
  val templateItems: List<WidgetTemplateItem>,
  val keypadInput: String,
  val keypadCursor: Int = keypadInput.length,
  val keypadMaxVisibleChars: Int = WidgetKeypadEditor.MAX_LENGTH,
)

/**
 * Pure presentation resolver for the interactive Directline home screen widget.
 * Determines responsive visibility, tab items, and App Lock privacy masking.
 */
object DirectlineWidgetStateResolver {
  const val COMPACT_HEIGHT_THRESHOLD_DP = 150
  const val TALL_HEIGHT_THRESHOLD_DP = 220
  const val MAX_ITEMS_MEDIUM = 2
  const val MAX_ITEMS_TALL = 3
  const val DEFAULT_WIDTH_DP = 250
  const val MIN_VISIBLE_KEYPAD_CHARS = 4
  private const val KEYPAD_HORIZONTAL_CHROME_DP = 102f
  private const val KEYPAD_BASE_CHAR_DP = 9f
  private const val KEYPAD_CHAR_PADDING_DP = 2f

  fun maxVisibleItemsForHeight(minHeightDp: Int): Int = when {
    minHeightDp in 1 until COMPACT_HEIGHT_THRESHOLD_DP -> 0
    minHeightDp >= TALL_HEIGHT_THRESHOLD_DP -> MAX_ITEMS_TALL
    else -> MAX_ITEMS_MEDIUM
  }

  fun maxVisibleKeypadCharsForWidth(minWidthDp: Int, fontScale: Float = 1f): Int {
    val effectiveWidth = if (minWidthDp > 0) minWidthDp else DEFAULT_WIDTH_DP
    val availableWidth = (effectiveWidth - KEYPAD_HORIZONTAL_CHROME_DP).coerceAtLeast(36f)
    val charWidth = KEYPAD_BASE_CHAR_DP * fontScale.coerceAtLeast(1f) + KEYPAD_CHAR_PADDING_DP
    return (availableWidth / charWidth)
      .toInt()
      .coerceIn(MIN_VISIBLE_KEYPAD_CHARS, WidgetKeypadEditor.MAX_LENGTH)
  }

  fun resolve(
    defaultClient: WhatsAppClient,
    activeTab: WidgetTab,
    appLockEnabled: Boolean,
    recentHistory: List<InteractionHistory>,
    templates: List<MessageTemplate>,
    keypadInput: String,
    keypadCursor: Int = keypadInput.length,
    minHeightDp: Int,
    minWidthDp: Int = DEFAULT_WIDTH_DP,
    fontScale: Float = 1f,
  ): DirectlineWidgetRenderState {
    val maxSlots = maxVisibleItemsForHeight(minHeightDp)
    val isCompact = maxSlots == 0
    val normalizedKeypad = WidgetKeypadEditor.normalize(keypadInput, keypadCursor)
    val maxVisibleKeypadChars = maxVisibleKeypadCharsForWidth(minWidthDp, fontScale)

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

    return DirectlineWidgetRenderState(
      defaultClient = defaultClient,
      activeTab = activeTab,
      isCompact = isCompact,
      recentsState = recentsState,
      recentItems = if (isCompact) emptyList() else recentItems,
      templatesState = templatesState,
      templateItems = if (isCompact) emptyList() else templateItems,
      keypadInput = normalizedKeypad.text,
      keypadCursor = normalizedKeypad.cursor,
      keypadMaxVisibleChars = maxVisibleKeypadChars,
    )
  }
}
