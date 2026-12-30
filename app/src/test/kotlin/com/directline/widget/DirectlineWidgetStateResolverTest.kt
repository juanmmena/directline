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
  fun `compact height marks widget compact and hides tab bar and panels`() {
    val state = DirectlineWidgetStateResolver.resolve(
      defaultClient = WhatsAppClient.WHATSAPP,
      activeTab = WidgetTab.RECENT,
      appLockEnabled = false,
      recentHistory = sampleHistory(3),
      templates = sampleTemplates(3),
      minHeightDp = 120,
    )

    assertTrue(state.isCompact)
    assertFalse(state.showTabBar)
    assertFalse(state.showRecentsPanel)
    assertFalse(state.showTemplatesPanel)
    assertTrue(state.recentItems.isEmpty())
    assertTrue(state.templateItems.isEmpty())
  }

  @Test
  fun `app lock masks both recent numbers and templates while showing lock notice`() {
    val state = DirectlineWidgetStateResolver.resolve(
      defaultClient = WhatsAppClient.WHATSAPP_BUSINESS,
      activeTab = WidgetTab.TEMPLATES,
      appLockEnabled = true,
      recentHistory = sampleHistory(3),
      templates = sampleTemplates(3),
      minHeightDp = 240,
    )

    assertFalse(state.isCompact)
    assertTrue(state.showTabBar)
    assertFalse(state.showRecentsPanel)
    assertTrue(state.showTemplatesPanel)
    assertEquals(WhatsAppClient.WHATSAPP_BUSINESS, state.defaultClient)
    assertEquals(WidgetTab.TEMPLATES, state.activeTab)
    assertEquals(WidgetListSectionState.LOCKED, state.recentsState)
    assertEquals(WidgetListSectionState.LOCKED, state.templatesState)
    assertTrue(state.recentItems.isEmpty())
    assertTrue(state.templateItems.isEmpty())
  }

  @Test
  fun `empty history and empty templates hide tab bar and both panels`() {
    val state = DirectlineWidgetStateResolver.resolve(
      defaultClient = WhatsAppClient.WHATSAPP,
      activeTab = WidgetTab.RECENT,
      appLockEnabled = false,
      recentHistory = emptyList(),
      templates = emptyList(),
      minHeightDp = 240,
    )

    assertFalse(state.showTabBar)
    assertFalse(state.showRecentsPanel)
    assertFalse(state.showTemplatesPanel)
    assertEquals(WidgetListSectionState.EMPTY, state.recentsState)
    assertEquals(WidgetListSectionState.EMPTY, state.templatesState)
    assertTrue(state.recentItems.isEmpty())
    assertTrue(state.templateItems.isEmpty())
  }

  @Test
  fun `empty history with templates collapses recents panel without hiding templates tab`() {
    val state = DirectlineWidgetStateResolver.resolve(
      defaultClient = WhatsAppClient.WHATSAPP,
      activeTab = WidgetTab.RECENT,
      appLockEnabled = false,
      recentHistory = emptyList(),
      templates = sampleTemplates(2),
      minHeightDp = 240,
    )

    assertTrue(state.showTabBar)
    assertFalse(state.showRecentsPanel)
    assertFalse(state.showTemplatesPanel)
    assertEquals(WidgetListSectionState.EMPTY, state.recentsState)
    assertEquals(WidgetListSectionState.ITEMS, state.templatesState)
  }

  @Test
  fun `small height caps visible items to 1`() {
    val state = DirectlineWidgetStateResolver.resolve(
      defaultClient = WhatsAppClient.WHATSAPP,
      activeTab = WidgetTab.RECENT,
      appLockEnabled = false,
      recentHistory = sampleHistory(4),
      templates = sampleTemplates(4),
      minHeightDp = 180,
    )

    assertTrue(state.showRecentsPanel)
    assertEquals(1, state.recentItems.size)
    assertEquals("+573001234561", state.recentItems[0].phoneNumber)
  }

  @Test
  fun `medium height caps visible items to 2 and normalizes blank previews`() {
    val recentState = DirectlineWidgetStateResolver.resolve(
      defaultClient = WhatsAppClient.WHATSAPP,
      activeTab = WidgetTab.RECENT,
      appLockEnabled = false,
      recentHistory = sampleHistory(4),
      templates = sampleTemplates(4),
      minHeightDp = 230,
    )

    assertEquals(WidgetListSectionState.ITEMS, recentState.recentsState)
    assertEquals(2, recentState.recentItems.size)
    assertEquals("+573001234561", recentState.recentItems[0].phoneNumber)
    assertEquals("Hello 1", recentState.recentItems[0].messagePreview)
    assertEquals("+573001234562", recentState.recentItems[1].phoneNumber)
    assertNull(recentState.recentItems[1].messagePreview)

    val templatesState = DirectlineWidgetStateResolver.resolve(
      defaultClient = WhatsAppClient.WHATSAPP,
      activeTab = WidgetTab.TEMPLATES,
      appLockEnabled = false,
      recentHistory = sampleHistory(4),
      templates = sampleTemplates(4),
      minHeightDp = 230,
    )

    assertTrue(templatesState.showTemplatesPanel)
    assertEquals(2, templatesState.templateItems.size)
    assertEquals("Template 1", templatesState.templateItems[0].title)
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

    val recentState = DirectlineWidgetStateResolver.resolve(
      defaultClient = WhatsAppClient.WHATSAPP,
      activeTab = WidgetTab.RECENT,
      appLockEnabled = false,
      recentHistory = duplicated,
      templates = sampleTemplates(5),
      minHeightDp = 290,
    )

    assertEquals(WidgetListSectionState.ITEMS, recentState.recentsState)
    assertEquals(3, recentState.recentItems.size)
    assertEquals(
      listOf("+573001111111", "+573002222222", "+573003333333"),
      recentState.recentItems.map { it.phoneNumber },
    )

    val templatesState = DirectlineWidgetStateResolver.resolve(
      defaultClient = WhatsAppClient.WHATSAPP,
      activeTab = WidgetTab.TEMPLATES,
      appLockEnabled = false,
      recentHistory = duplicated,
      templates = sampleTemplates(5),
      minHeightDp = 290,
    )

    assertEquals(3, templatesState.templateItems.size)
  }
}
