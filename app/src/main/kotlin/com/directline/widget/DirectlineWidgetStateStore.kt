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

  fun getKeypadState(): WidgetKeypadState {
    val text = prefs.getString(KEY_KEYPAD_INPUT, "").orEmpty()
    val rawCursor = prefs.getInt(KEY_KEYPAD_CURSOR, CURSOR_UNSET)
    val cursor = if (rawCursor == CURSOR_UNSET) text.length else rawCursor
    return WidgetKeypadEditor.normalize(text, cursor)
  }

  fun getKeypadInput(): String = getKeypadState().text

  fun getKeypadCursor(): Int = getKeypadState().cursor

  fun insertKeypadChar(ch: String): WidgetKeypadState {
    val updated = WidgetKeypadEditor.insertChar(getKeypadState(), ch)
    saveKeypadState(updated)
    return updated
  }

  fun backspaceKeypad(): WidgetKeypadState {
    val updated = WidgetKeypadEditor.backspace(getKeypadState())
    saveKeypadState(updated)
    return updated
  }

  fun moveCursorLeft(): WidgetKeypadState {
    val updated = WidgetKeypadEditor.moveCursorLeft(getKeypadState())
    saveKeypadState(updated)
    return updated
  }

  fun moveCursorRight(): WidgetKeypadState {
    val updated = WidgetKeypadEditor.moveCursorRight(getKeypadState())
    saveKeypadState(updated)
    return updated
  }

  fun setKeypadCursor(position: Int): WidgetKeypadState {
    val updated = WidgetKeypadEditor.setCursor(getKeypadState(), position)
    saveKeypadState(updated)
    return updated
  }

  fun tapKeypadCharacter(charIndex: Int): WidgetKeypadState {
    val updated = WidgetKeypadEditor.tapCharacter(getKeypadState(), charIndex)
    saveKeypadState(updated)
    return updated
  }

  fun clearKeypad() {
    saveKeypadState(WidgetKeypadEditor.clear())
  }

  private fun saveKeypadState(state: WidgetKeypadState) {
    prefs.edit()
      .putString(KEY_KEYPAD_INPUT, state.text)
      .putInt(KEY_KEYPAD_CURSOR, state.cursor)
      .apply()
  }

  companion object {
    private const val PREFS_NAME = "directline_widget_state"
    private const val KEY_ACTIVE_TAB = "active_tab"
    private const val KEY_KEYPAD_INPUT = "keypad_input"
    private const val KEY_KEYPAD_CURSOR = "keypad_cursor"
    private const val CURSOR_UNSET = -1
  }
}
