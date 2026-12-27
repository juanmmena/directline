package com.directline.widget

import com.directline.domain.model.InteractionActionType
import com.directline.domain.model.InteractionHistory
import com.directline.domain.model.MessageTemplate
import com.directline.domain.model.WhatsAppClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectlineWidgetStateResolverTest {

  private fun sampleHistory(count: Int): List<InteractionHistory> =
    (1..count).map { index ->
      InteractionHistory(
        id = "id-$index",
        phoneNumberSnapshot = "+57300123456$index",
        messagePreview = if (index % 2 == 0) "   " else "Hello $index",
        actionType = InteractionActionType.WHATSAPP_LAUNCH_ATTEMPT,
        createdAt = 1000L * index,
      )
    }

  private fun sampleTemplates(count: Int): List<MessageTemplate> =
    (1..count).map { index ->
      MessageTemplate(
        id = "tpl-$index",
        title = "Template $index",
        content = "Message body $index",
        categoryId = null,
        categoryName = null,
        createdAt = 1000L * index,
        updatedAt = 1000L * index,
      )
    }

  @Test
  fun `compact height marks widget compact and clears visible lists`() {
    val state = DirectlineWidgetStateResolver.resolve(
      defaultClient = WhatsAppClient.WHATSAPP,
      activeTab = WidgetTab.RECENT,
      appLockEnabled = false,
      recentHistory = sampleHistory(3),
      templates = sampleTemplates(3),
      keypadInput = "+57300",
      minHeightDp = 120,
    )

    assertTrue(state.isCompact)
    assertTrue(state.recentItems.isEmpty())
    assertTrue(state.templateItems.isEmpty())
  }

  @Test
  fun `app lock masks both recent numbers and templates while preserving keypad input`() {
    val state = DirectlineWidgetStateResolver.resolve(
      defaultClient = WhatsAppClient.WHATSAPP_BUSINESS,
      activeTab = WidgetTab.KEYPAD,
      appLockEnabled = true,
      recentHistory = sampleHistory(3),
      templates = sampleTemplates(3),
      keypadInput = "+573001234567",
      minHeightDp = 240,
    )

    assertFalse(state.isCompact)
    assertEquals(WhatsAppClient.WHATSAPP_BUSINESS, state.defaultClient)
    assertEquals(WidgetTab.KEYPAD, state.activeTab)
    assertEquals(WidgetListSectionState.LOCKED, state.recentsState)
    assertEquals(WidgetListSectionState.LOCKED, state.templatesState)
    assertTrue(state.recentItems.isEmpty())
    assertTrue(state.templateItems.isEmpty())
    assertEquals("+573001234567", state.keypadInput)
  }

  @Test
  fun `empty history and templates return EMPTY states`() {
    val state = DirectlineWidgetStateResolver.resolve(
      defaultClient = WhatsAppClient.WHATSAPP,
      activeTab = WidgetTab.TEMPLATES,
      appLockEnabled = false,
      recentHistory = emptyList(),
      templates = emptyList(),
      keypadInput = "",
      minHeightDp = 180,
    )

    assertEquals(WidgetListSectionState.EMPTY, state.recentsState)
    assertEquals(WidgetListSectionState.EMPTY, state.templatesState)
    assertTrue(state.recentItems.isEmpty())
    assertTrue(state.templateItems.isEmpty())
  }

  @Test
  fun `medium height caps both recents and templates to 2 and normalizes blank previews`() {
    val state = DirectlineWidgetStateResolver.resolve(
      defaultClient = WhatsAppClient.WHATSAPP,
      activeTab = WidgetTab.RECENT,
      appLockEnabled = false,
      recentHistory = sampleHistory(4),
      templates = sampleTemplates(4),
      keypadInput = "",
      minHeightDp = 180,
    )

    assertEquals(WidgetListSectionState.ITEMS, state.recentsState)
    assertEquals(2, state.recentItems.size)
    assertEquals("+573001234561", state.recentItems[0].phoneNumber)
    assertEquals("Hello 1", state.recentItems[0].messagePreview)
    assertEquals("+573001234562", state.recentItems[1].phoneNumber)
    assertNull(state.recentItems[1].messagePreview)

    assertEquals(WidgetListSectionState.ITEMS, state.templatesState)
    assertEquals(2, state.templateItems.size)
    assertEquals("Template 1", state.templateItems[0].title)
  }

  @Test
  fun `tall height shows up to 3 distinct recent items and 3 templates`() {
    val duplicated = listOf(
      InteractionHistory("1", "+573001111111", "First", InteractionActionType.WHATSAPP_LAUNCH_ATTEMPT, 1L),
      InteractionHistory("2", "+573001111111", "Duplicate", InteractionActionType.WHATSAPP_LAUNCH_ATTEMPT, 2L),
      InteractionHistory("3", "+573002222222", "Second", InteractionActionType.WHATSAPP_LAUNCH_ATTEMPT, 3L),
      InteractionHistory("4", "+573003333333", "Third", InteractionActionType.WHATSAPP_LAUNCH_ATTEMPT, 4L),
      InteractionHistory("5", "+573004444444", "Fourth", InteractionActionType.WHATSAPP_LAUNCH_ATTEMPT, 5L),
    )

    val state = DirectlineWidgetStateResolver.resolve(
      defaultClient = WhatsAppClient.WHATSAPP,
      activeTab = WidgetTab.RECENT,
      appLockEnabled = false,
      recentHistory = duplicated,
      templates = sampleTemplates(5),
      keypadInput = "",
      minHeightDp = 250,
    )

    assertEquals(WidgetListSectionState.ITEMS, state.recentsState)
    assertEquals(3, state.recentItems.size)
    assertEquals(
      listOf("+573001111111", "+573002222222", "+573003333333"),
      state.recentItems.map { it.phoneNumber },
    )
    assertEquals(3, state.templateItems.size)
  }

  @Test
  fun `keypad cursor is clamped and visible char capacity scales with width and font scale`() {
    val state = DirectlineWidgetStateResolver.resolve(
      defaultClient = WhatsAppClient.WHATSAPP,
      activeTab = WidgetTab.KEYPAD,
      appLockEnabled = false,
      recentHistory = emptyList(),
      templates = emptyList(),
      keypadInput = "+57300123",
      keypadCursor = 99,
      minHeightDp = 240,
      minWidthDp = 180,
      fontScale = 1.0f,
    )

    assertEquals(9, state.keypadCursor)
    assertTrue(state.keypadMaxVisibleChars >= DirectlineWidgetStateResolver.MIN_VISIBLE_KEYPAD_CHARS)
    assertTrue(state.keypadMaxVisibleChars < WidgetKeypadEditor.MAX_LENGTH)

    val wideState = DirectlineWidgetStateResolver.resolve(
      defaultClient = WhatsAppClient.WHATSAPP,
      activeTab = WidgetTab.KEYPAD,
      appLockEnabled = false,
      recentHistory = emptyList(),
      templates = emptyList(),
      keypadInput = "+57300123",
      keypadCursor = 4,
      minHeightDp = 240,
      minWidthDp = 340,
      fontScale = 1.0f,
    )

    assertEquals(4, wideState.keypadCursor)
    assertTrue(wideState.keypadMaxVisibleChars > state.keypadMaxVisibleChars)

    val largeFontChars = DirectlineWidgetStateResolver.maxVisibleKeypadCharsForWidth(
      minWidthDp = 250,
      fontScale = 1.5f,
    )
    val normalFontChars = DirectlineWidgetStateResolver.maxVisibleKeypadCharsForWidth(
      minWidthDp = 250,
      fontScale = 1.0f,
    )
    assertTrue(largeFontChars < normalFontChars)
  }
}
