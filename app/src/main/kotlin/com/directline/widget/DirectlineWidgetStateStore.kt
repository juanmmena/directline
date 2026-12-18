package com.directline.widget

import android.content.Context

enum class WidgetTab {
  RECENT,
  TEMPLATES,
  KEYPAD,
}

/**
 * Fast, lightweight local state for interactive widget controls (active tab & keypad buffer).
 */
class DirectlineWidgetStateStore(context: Context) {
  private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

  fun getActiveTab(): WidgetTab {
    val raw = prefs.getString(KEY_ACTIVE_TAB, WidgetTab.RECENT.name)
    return WidgetTab.entries.firstOrNull { it.name == raw } ?: WidgetTab.RECENT
  }

  fun setActiveTab(tab: WidgetTab) {
    prefs.edit().putString(KEY_ACTIVE_TAB, tab.name).apply()
  }

  fun getKeypadInput(): String = prefs.getString(KEY_KEYPAD_INPUT, "").orEmpty()

  fun appendKeypadChar(ch: String): String {
    val current = getKeypadInput()
    if (current.length >= MAX_KEYPAD_LENGTH) return current
    if (ch == "+" && current.isNotEmpty()) return current
    val updated = current + ch
    prefs.edit().putString(KEY_KEYPAD_INPUT, updated).apply()
    return updated
  }

  fun backspaceKeypad(): String {
    val current = getKeypadInput()
    if (current.isEmpty()) return ""
    val updated = current.dropLast(1)
    prefs.edit().putString(KEY_KEYPAD_INPUT, updated).apply()
    return updated
  }

  fun clearKeypad() {
    prefs.edit().putString(KEY_KEYPAD_INPUT, "").apply()
  }

  companion object {
    private const val PREFS_NAME = "directline_widget_state"
    private const val KEY_ACTIVE_TAB = "active_tab"
    private const val KEY_KEYPAD_INPUT = "keypad_input"
    private const val MAX_KEYPAD_LENGTH = 20
  }
}
