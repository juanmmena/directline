package com.directline.widget

import android.content.Context

enum class WidgetTab {
  RECENT,
  TEMPLATES,
}

/**
 * Fast, lightweight local state for interactive widget controls (active tab).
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

  companion object {
    private const val PREFS_NAME = "directline_widget_state"
    private const val KEY_ACTIVE_TAB = "active_tab"
  }
}
