package com.directline.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.RemoteViews
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.directline.MainActivity
import com.directline.R
import com.directline.core.database.dao.HistoryDao
import com.directline.core.database.dao.TemplateDao
import com.directline.core.datastore.UserPreferencesDataStore
import com.directline.core.ui.PlatformActions
import com.directline.data.mapper.toDomain
import com.directline.data.repository.localizeIfPredefined
import com.directline.domain.model.AppLanguage
import com.directline.domain.model.WhatsAppClient
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale

class DirectlineWidgetProvider : AppWidgetProvider() {

  @EntryPoint
  @InstallIn(SingletonComponent::class)
  interface DirectlineWidgetEntryPoint {
    fun historyDao(): HistoryDao
    fun templateDao(): TemplateDao
    fun userPreferencesDataStore(): UserPreferencesDataStore
  }

  override fun onReceive(context: Context, intent: Intent) {
    super.onReceive(context, intent)
    val action = intent.action ?: return
    when (action) {
      BROADCAST_TOGGLE_CLIENT -> handleToggleClient(context)
      BROADCAST_SELECT_TAB -> {
        val tabName = intent.getStringExtra(EXTRA_TAB)
        val tab = WidgetTab.entries.firstOrNull { it.name == tabName } ?: return
        DirectlineWidgetStateStore(context).setActiveTab(tab)
        refreshAllWidgets(context)
      }

      BROADCAST_KEYPAD_CHAR -> {
        val ch = intent.getStringExtra(EXTRA_KEY_CHAR) ?: return
        DirectlineWidgetStateStore(context).insertKeypadChar(ch)
        refreshAllWidgets(context)
      }

      BROADCAST_KEYPAD_BACKSPACE -> {
        DirectlineWidgetStateStore(context).backspaceKeypad()
        refreshAllWidgets(context)
      }

      BROADCAST_KEYPAD_CLEAR -> {
        DirectlineWidgetStateStore(context).clearKeypad()
        refreshAllWidgets(context)
      }

      BROADCAST_KEYPAD_CURSOR_LEFT -> {
        DirectlineWidgetStateStore(context).moveCursorLeft()
        refreshAllWidgets(context)
      }

      BROADCAST_KEYPAD_CURSOR_RIGHT -> {
        DirectlineWidgetStateStore(context).moveCursorRight()
        refreshAllWidgets(context)
      }

      BROADCAST_KEYPAD_TAP_CHAR -> {
        val charIndex = intent.getIntExtra(EXTRA_CHAR_INDEX, -1)
        if (charIndex >= 0) {
          DirectlineWidgetStateStore(context).tapKeypadCharacter(charIndex)
          refreshAllWidgets(context)
        }
      }

      BROADCAST_KEYPAD_SET_CURSOR -> {
        val cursorIndex = intent.getIntExtra(EXTRA_CURSOR_INDEX, -1)
        if (cursorIndex >= 0) {
          DirectlineWidgetStateStore(context).setKeypadCursor(cursorIndex)
          refreshAllWidgets(context)
        }
      }

      BROADCAST_COPY_TEMPLATE -> {
        val content = intent.getStringExtra(EXTRA_TEMPLATE_CONTENT).orEmpty()
        if (content.isNotBlank()) {
          handleCopyTemplate(context, content)
        }
      }
    }
  }

  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    if (appWidgetIds.isEmpty()) return
    updateWidgetsAsync(context, appWidgetManager, appWidgetIds)
  }

  override fun onAppWidgetOptionsChanged(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetId: Int,
    newOptions: Bundle,
  ) {
    super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
    updateWidgetsAsync(context, appWidgetManager, intArrayOf(appWidgetId))
  }

  private fun handleToggleClient(context: Context) {
    val pendingResult = goAsync()
    val appContext = context.applicationContext
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
      try {
        val entryPoint = EntryPointAccessors.fromApplication(
          appContext,
          DirectlineWidgetEntryPoint::class.java,
        )
        val dataStore = entryPoint.userPreferencesDataStore()
        val current = dataStore.preferences.first().defaultClient
        val next = if (current == WhatsAppClient.WHATSAPP) {
          WhatsAppClient.WHATSAPP_BUSINESS
        } else {
          WhatsAppClient.WHATSAPP
        }
        dataStore.setDefaultClient(next)
        renderAllWidgetsNow(appContext)
      } finally {
        pendingResult.finish()
      }
    }
  }

  private fun handleCopyTemplate(context: Context, content: String) {
    val pendingResult = goAsync()
    val appContext = context.applicationContext
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
      try {
        val entryPoint = EntryPointAccessors.fromApplication(
          appContext,
          DirectlineWidgetEntryPoint::class.java,
        )
        val prefs = entryPoint.userPreferencesDataStore().preferences.first()
        val localizedContext = appContext.createLocalizedContext(prefs.appLanguage)
        val toastMsg = localizedContext.getString(R.string.widget_template_copied)
        Handler(Looper.getMainLooper()).post {
          PlatformActions.copyToClipboard(appContext, "Directline Template", content)
          Toast.makeText(localizedContext, toastMsg, Toast.LENGTH_SHORT).show()
        }
      } finally {
        pendingResult.finish()
      }
    }
  }

  private fun refreshAllWidgets(context: Context) {
    val appContext = context.applicationContext
    val manager = AppWidgetManager.getInstance(appContext)
    val widgetIds = manager.getAppWidgetIds(
      ComponentName(appContext, DirectlineWidgetProvider::class.java),
    )
    if (widgetIds.isEmpty()) return
    updateWidgetsAsync(appContext, manager, widgetIds)
  }

  private fun updateWidgetsAsync(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    val pendingResult = goAsync()
    val appContext = context.applicationContext
    CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
      try {
        renderWidgets(appContext, appWidgetManager, appWidgetIds)
      } finally {
        pendingResult.finish()
      }
    }
  }

  private suspend fun renderAllWidgetsNow(appContext: Context) {
    val manager = AppWidgetManager.getInstance(appContext)
    val widgetIds = manager.getAppWidgetIds(
      ComponentName(appContext, DirectlineWidgetProvider::class.java),
    )
    if (widgetIds.isEmpty()) return
    renderWidgets(appContext, manager, widgetIds)
  }

  private suspend fun renderWidgets(
    appContext: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    val entryPoint = EntryPointAccessors.fromApplication(
      appContext,
      DirectlineWidgetEntryPoint::class.java,
    )
    val prefs = entryPoint.userPreferencesDataStore().preferences.first()
    val stateStore = DirectlineWidgetStateStore(appContext)
    val activeTab = stateStore.getActiveTab()
    val keypadState = stateStore.getKeypadState()

    val recentHistory = if (prefs.appLockEnabled) {
      emptyList()
    } else {
      entryPoint.historyDao()
        .getRecentHistoryOnce(DirectlineWidgetStateResolver.MAX_ITEMS_TALL)
        .map { it.toDomain() }
    }

    val templates = if (prefs.appLockEnabled) {
      emptyList()
    } else {
      entryPoint.templateDao()
        .getTopTemplatesOnce(DirectlineWidgetStateResolver.MAX_ITEMS_TALL)
        .map { it.toDomain().localizeIfPredefined(prefs.appLanguage) }
    }

    val localizedContext = appContext.createLocalizedContext(prefs.appLanguage)
    val fontScale = appContext.resources.configuration.fontScale

    appWidgetIds.forEach { widgetId ->
      val options = appWidgetManager.getAppWidgetOptions(widgetId)
      val minHeightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
      val minWidthDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
      val renderState = DirectlineWidgetStateResolver.resolve(
        defaultClient = prefs.defaultClient,
        activeTab = activeTab,
        appLockEnabled = prefs.appLockEnabled,
        recentHistory = recentHistory,
        templates = templates,
        keypadInput = keypadState.text,
        keypadCursor = keypadState.cursor,
        minHeightDp = minHeightDp,
        minWidthDp = minWidthDp,
        fontScale = fontScale,
      )
      val views = buildRemoteViews(appContext, localizedContext, renderState)
      appWidgetManager.updateAppWidget(widgetId, views)
    }
  }

  private fun buildRemoteViews(
    context: Context,
    localizedContext: Context,
    state: DirectlineWidgetRenderState,
  ): RemoteViews {
    val views = RemoteViews(context.packageName, R.layout.widget_directline)

    // Header & Client Toggle
    val newChatIntent = createMainActivityIntent(context, ACTION_NEW_CHAT, REQUEST_NEW_CHAT)
    val pasteIntent = createMainActivityIntent(context, ACTION_PASTE_NUMBER, REQUEST_PASTE_NUMBER)

    views.setOnClickPendingIntent(R.id.widget_header, newChatIntent)
    views.setTextViewText(R.id.widget_btn_toggle_client, "${state.defaultClient.displayName} ⇄")
    views.setOnClickPendingIntent(
      R.id.widget_btn_toggle_client,
      createBroadcastIntent(context, BROADCAST_TOGGLE_CLIENT, REQUEST_TOGGLE_CLIENT),
    )

    // Bottom Quick Action Bar
    views.setTextViewText(R.id.widget_btn_paste, localizedContext.getString(R.string.widget_action_paste))
    views.setTextViewText(R.id.widget_btn_new_chat, localizedContext.getString(R.string.widget_action_new_chat))
    views.setOnClickPendingIntent(R.id.widget_btn_paste, pasteIntent)
    views.setOnClickPendingIntent(R.id.widget_btn_new_chat, newChatIntent)

    if (state.isCompact) {
      views.setViewVisibility(R.id.widget_tab_bar, View.GONE)
      views.setViewVisibility(R.id.widget_panel_recent, View.GONE)
      views.setViewVisibility(R.id.widget_panel_templates, View.GONE)
      views.setViewVisibility(R.id.widget_panel_keypad, View.GONE)
      views.setViewVisibility(R.id.widget_footer_bar, View.VISIBLE)
      return views
    }

    // Interactive Tab Bar
    views.setViewVisibility(R.id.widget_tab_bar, View.VISIBLE)
    bindTabButton(
      context = context,
      views = views,
      viewId = R.id.widget_tab_recent,
      label = localizedContext.getString(R.string.widget_recent_chats),
      tab = WidgetTab.RECENT,
      selected = state.activeTab == WidgetTab.RECENT,
      requestCode = REQUEST_TAB_RECENT,
    )
    bindTabButton(
      context = context,
      views = views,
      viewId = R.id.widget_tab_templates,
      label = localizedContext.getString(R.string.widget_action_templates),
      tab = WidgetTab.TEMPLATES,
      selected = state.activeTab == WidgetTab.TEMPLATES,
      requestCode = REQUEST_TAB_TEMPLATES,
    )
    bindTabButton(
      context = context,
      views = views,
      viewId = R.id.widget_tab_keypad,
      label = localizedContext.getString(R.string.widget_tab_keypad),
      tab = WidgetTab.KEYPAD,
      selected = state.activeTab == WidgetTab.KEYPAD,
      requestCode = REQUEST_TAB_KEYPAD,
    )

    // Panel visibility
    views.setViewVisibility(
      R.id.widget_panel_recent,
      if (state.activeTab == WidgetTab.RECENT) View.VISIBLE else View.GONE,
    )
    views.setViewVisibility(
      R.id.widget_panel_templates,
      if (state.activeTab == WidgetTab.TEMPLATES) View.VISIBLE else View.GONE,
    )
    views.setViewVisibility(
      R.id.widget_panel_keypad,
      if (state.activeTab == WidgetTab.KEYPAD) View.VISIBLE else View.GONE,
    )
    views.setViewVisibility(
      R.id.widget_footer_bar,
      if (state.activeTab == WidgetTab.KEYPAD) View.GONE else View.VISIBLE,
    )

    // Bind active panel content
    when (state.activeTab) {
      WidgetTab.RECENT -> bindRecentPanel(context, localizedContext, views, state, newChatIntent)
      WidgetTab.TEMPLATES -> bindTemplatesPanel(context, localizedContext, views, state)
      WidgetTab.KEYPAD -> bindKeypadPanel(context, localizedContext, views, state)
    }

    return views
  }

  private fun bindTabButton(
    context: Context,
    views: RemoteViews,
    viewId: Int,
    label: String,
    tab: WidgetTab,
    selected: Boolean,
    requestCode: Int,
  ) {
    views.setTextViewText(viewId, label)
    views.setInt(
      viewId,
      "setBackgroundResource",
      if (selected) R.drawable.widget_tab_selected_bg else android.R.color.transparent,
    )
    views.setTextColor(
      viewId,
      ContextCompat.getColor(
        context,
        if (selected) R.color.widget_on_primary else R.color.widget_on_surface_variant,
      ),
    )
    val intent = Intent(context, DirectlineWidgetProvider::class.java).apply {
      action = BROADCAST_SELECT_TAB
      putExtra(EXTRA_TAB, tab.name)
    }
    views.setOnClickPendingIntent(
      viewId,
      PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      ),
    )
  }

  private fun bindRecentPanel(
    context: Context,
    localizedContext: Context,
    views: RemoteViews,
    state: DirectlineWidgetRenderState,
    fallbackIntent: PendingIntent,
  ) {
    when (state.recentsState) {
      WidgetListSectionState.LOCKED -> {
        views.setViewVisibility(R.id.widget_recents_placeholder, View.VISIBLE)
        views.setTextViewText(
          R.id.widget_recents_placeholder,
          localizedContext.getString(R.string.widget_recents_locked),
        )
        views.setOnClickPendingIntent(R.id.widget_recents_placeholder, fallbackIntent)
        RECENT_SLOTS.forEach { views.setViewVisibility(it.rowId, View.GONE) }
      }

      WidgetListSectionState.EMPTY -> {
        views.setViewVisibility(R.id.widget_recents_placeholder, View.VISIBLE)
        views.setTextViewText(
          R.id.widget_recents_placeholder,
          localizedContext.getString(R.string.widget_recents_empty),
        )
        views.setOnClickPendingIntent(R.id.widget_recents_placeholder, fallbackIntent)
        RECENT_SLOTS.forEach { views.setViewVisibility(it.rowId, View.GONE) }
      }

      WidgetListSectionState.ITEMS -> {
        views.setViewVisibility(R.id.widget_recents_placeholder, View.GONE)
        val noMessageLabel = localizedContext.getString(R.string.history_no_message)
        val chatLabel = localizedContext.getString(R.string.widget_action_chat)
        RECENT_SLOTS.forEachIndexed { index, slot ->
          val item = state.recentItems.getOrNull(index)
          if (item != null) {
            views.setViewVisibility(slot.rowId, View.VISIBLE)
            views.setTextViewText(slot.phoneId, item.phoneNumber)
            views.setTextViewText(slot.messageId, item.messagePreview ?: noMessageLabel)
            views.setTextViewText(slot.chatBtnId, chatLabel)
            views.setOnClickPendingIntent(
              slot.infoId,
              createLoadRecentIntent(context, item.phoneNumber, REQUEST_RECENT_LOAD_BASE + index),
            )
            views.setOnClickPendingIntent(
              slot.chatBtnId,
              createDirectWhatsAppLaunchIntent(context, item.phoneNumber, REQUEST_RECENT_CHAT_BASE + index),
            )
          } else {
            views.setViewVisibility(slot.rowId, View.GONE)
          }
        }
      }
    }
  }

  private fun bindTemplatesPanel(
    context: Context,
    localizedContext: Context,
    views: RemoteViews,
    state: DirectlineWidgetRenderState,
  ) {
    val openTemplatesIntent = createMainActivityIntent(
      context,
      ACTION_OPEN_TEMPLATES,
      REQUEST_OPEN_TEMPLATES,
    )
    when (state.templatesState) {
      WidgetListSectionState.LOCKED -> {
        views.setViewVisibility(R.id.widget_templates_placeholder, View.VISIBLE)
        views.setTextViewText(
          R.id.widget_templates_placeholder,
          localizedContext.getString(R.string.widget_templates_locked),
        )
        views.setOnClickPendingIntent(R.id.widget_templates_placeholder, openTemplatesIntent)
        TEMPLATE_SLOTS.forEach { views.setViewVisibility(it.rowId, View.GONE) }
      }

      WidgetListSectionState.EMPTY -> {
        views.setViewVisibility(R.id.widget_templates_placeholder, View.VISIBLE)
        views.setTextViewText(
          R.id.widget_templates_placeholder,
          localizedContext.getString(R.string.widget_templates_empty),
        )
        views.setOnClickPendingIntent(R.id.widget_templates_placeholder, openTemplatesIntent)
        TEMPLATE_SLOTS.forEach { views.setViewVisibility(it.rowId, View.GONE) }
      }

      WidgetListSectionState.ITEMS -> {
        views.setViewVisibility(R.id.widget_templates_placeholder, View.GONE)
        val copyLabel = localizedContext.getString(R.string.action_copy)
        TEMPLATE_SLOTS.forEachIndexed { index, slot ->
          val item = state.templateItems.getOrNull(index)
          if (item != null) {
            views.setViewVisibility(slot.rowId, View.VISIBLE)
            views.setTextViewText(slot.titleId, item.title)
            views.setTextViewText(slot.bodyId, item.content)
            views.setTextViewText(slot.copyBtnId, copyLabel)
            views.setOnClickPendingIntent(
              slot.infoId,
              createUseTemplateIntent(context, item.content, REQUEST_TEMPLATE_USE_BASE + index),
            )
            views.setOnClickPendingIntent(
              slot.copyBtnId,
              createCopyTemplateIntent(context, item.content, REQUEST_TEMPLATE_COPY_BASE + index),
            )
          } else {
            views.setViewVisibility(slot.rowId, View.GONE)
          }
        }
      }
    }
  }

  private fun bindKeypadPanel(
    context: Context,
    localizedContext: Context,
    views: RemoteViews,
    state: DirectlineWidgetRenderState,
  ) {
    val hasInput = state.keypadInput.isNotEmpty()
    views.removeAllViews(R.id.widget_keypad_chars_container)

    if (!hasInput) {
      views.setViewVisibility(R.id.widget_keypad_display, View.VISIBLE)
      views.setTextViewText(
        R.id.widget_keypad_display,
        localizedContext.getString(R.string.widget_keypad_hint),
      )
      views.setViewVisibility(R.id.widget_keypad_display_active, View.GONE)
      views.setViewVisibility(R.id.widget_keypad_cursor_left, View.GONE)
      views.setViewVisibility(R.id.widget_keypad_cursor_right, View.GONE)
      views.setViewVisibility(R.id.widget_keypad_clear, View.GONE)
    } else {
      views.setViewVisibility(R.id.widget_keypad_display, View.GONE)
      views.setViewVisibility(R.id.widget_keypad_display_active, View.VISIBLE)
      views.setViewVisibility(R.id.widget_keypad_cursor_left, View.VISIBLE)
      views.setViewVisibility(R.id.widget_keypad_cursor_right, View.VISIBLE)
      views.setViewVisibility(R.id.widget_keypad_clear, View.VISIBLE)

      views.setTextColor(
        R.id.widget_keypad_cursor_left,
        ContextCompat.getColor(
          context,
          if (state.keypadCursor > 0) R.color.widget_primary else R.color.widget_border,
        ),
      )
      views.setTextColor(
        R.id.widget_keypad_cursor_right,
        ContextCompat.getColor(
          context,
          if (state.keypadCursor < state.keypadInput.length) R.color.widget_primary else R.color.widget_border,
        ),
      )
      views.setOnClickPendingIntent(
        R.id.widget_keypad_cursor_left,
        createBroadcastIntent(context, BROADCAST_KEYPAD_CURSOR_LEFT, REQUEST_KEYPAD_CURSOR_LEFT),
      )
      views.setOnClickPendingIntent(
        R.id.widget_keypad_cursor_right,
        createBroadcastIntent(context, BROADCAST_KEYPAD_CURSOR_RIGHT, REQUEST_KEYPAD_CURSOR_RIGHT),
      )
      views.setOnClickPendingIntent(
        R.id.widget_keypad_clear,
        createBroadcastIntent(context, BROADCAST_KEYPAD_CLEAR, REQUEST_KEYPAD_CLEAR),
      )
      views.setOnClickPendingIntent(
        R.id.widget_keypad_display_tail,
        createSetCursorIntent(context, state.keypadInput.length, REQUEST_KEYPAD_CURSOR_TAIL),
      )

      val keypadState = WidgetKeypadState(state.keypadInput, state.keypadCursor)
      val window = WidgetKeypadEditor.visibleWindow(keypadState, state.keypadMaxVisibleChars)

      if (window.hasLeadingOverflow) {
        views.addView(
          R.id.widget_keypad_chars_container,
          createOverflowTokenView(
            context = context,
            targetCursor = (window.startIndex - 1).coerceAtLeast(0),
            requestCode = REQUEST_KEYPAD_CURSOR_OVERFLOW_LEFT,
          ),
        )
      }

      for (index in window.startIndex until window.endIndex) {
        if (state.keypadCursor == index) {
          views.addView(
            R.id.widget_keypad_chars_container,
            RemoteViews(context.packageName, R.layout.widget_keypad_cursor),
          )
        }
        val charView = RemoteViews(context.packageName, R.layout.widget_keypad_char).apply {
          setTextViewText(R.id.widget_keypad_char, state.keypadInput[index].toString())
          setOnClickPendingIntent(
            R.id.widget_keypad_char,
            createTapCharIntent(context, index),
          )
        }
        views.addView(R.id.widget_keypad_chars_container, charView)
      }

      if (state.keypadCursor == window.endIndex) {
        views.addView(
          R.id.widget_keypad_chars_container,
          RemoteViews(context.packageName, R.layout.widget_keypad_cursor),
        )
      }

      if (window.hasTrailingOverflow) {
        views.addView(
          R.id.widget_keypad_chars_container,
          createOverflowTokenView(
            context = context,
            targetCursor = (window.endIndex + 1).coerceAtMost(state.keypadInput.length),
            requestCode = REQUEST_KEYPAD_CURSOR_OVERFLOW_RIGHT,
          ),
        )
      }
    }

    KEYPAD_KEYS.forEachIndexed { index, (viewId, char) ->
      val intent = Intent(context, DirectlineWidgetProvider::class.java).apply {
        action = BROADCAST_KEYPAD_CHAR
        putExtra(EXTRA_KEY_CHAR, char)
      }
      views.setOnClickPendingIntent(
        viewId,
        PendingIntent.getBroadcast(
          context,
          REQUEST_KEYPAD_CHAR_BASE + index,
          intent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        ),
      )
    }

    views.setOnClickPendingIntent(
      R.id.widget_key_backspace,
      createBroadcastIntent(context, BROADCAST_KEYPAD_BACKSPACE, REQUEST_KEYPAD_BACKSPACE),
    )

    val launchLabel = localizedContext.getString(
      if (state.defaultClient == WhatsAppClient.WHATSAPP_BUSINESS) {
        R.string.home_open_wa_business
      } else {
        R.string.home_open_whatsapp
      },
    )
    views.setTextViewText(R.id.widget_keypad_launch, launchLabel)
    views.setOnClickPendingIntent(
      R.id.widget_keypad_launch,
      createKeypadLaunchIntent(context),
    )
  }

  private fun createOverflowTokenView(
    context: Context,
    targetCursor: Int,
    requestCode: Int,
  ): RemoteViews = RemoteViews(context.packageName, R.layout.widget_keypad_char).apply {
    setTextViewText(R.id.widget_keypad_char, "…")
    setTextColor(
      R.id.widget_keypad_char,
      ContextCompat.getColor(context, R.color.widget_on_surface_variant),
    )
    setOnClickPendingIntent(
      R.id.widget_keypad_char,
      createSetCursorIntent(context, targetCursor, requestCode),
    )
  }

  private fun createTapCharIntent(
    context: Context,
    charIndex: Int,
  ): PendingIntent {
    val intent = Intent(context, DirectlineWidgetProvider::class.java).apply {
      action = BROADCAST_KEYPAD_TAP_CHAR
      putExtra(EXTRA_CHAR_INDEX, charIndex)
    }
    return PendingIntent.getBroadcast(
      context,
      REQUEST_KEYPAD_TAP_CHAR_BASE + charIndex,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  private fun createSetCursorIntent(
    context: Context,
    cursorIndex: Int,
    requestCode: Int,
  ): PendingIntent {
    val intent = Intent(context, DirectlineWidgetProvider::class.java).apply {
      action = BROADCAST_KEYPAD_SET_CURSOR
      putExtra(EXTRA_CURSOR_INDEX, cursorIndex)
    }
    return PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  private fun createBroadcastIntent(
    context: Context,
    action: String,
    requestCode: Int,
  ): PendingIntent {
    val intent = Intent(context, DirectlineWidgetProvider::class.java).apply {
      this.action = action
    }
    return PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  private fun createCopyTemplateIntent(
    context: Context,
    content: String,
    requestCode: Int,
  ): PendingIntent {
    val intent = Intent(context, DirectlineWidgetProvider::class.java).apply {
      action = BROADCAST_COPY_TEMPLATE
      putExtra(EXTRA_TEMPLATE_CONTENT, content)
    }
    return PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  private fun createMainActivityIntent(
    context: Context,
    action: String,
    requestCode: Int,
  ): PendingIntent {
    val intent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra(EXTRA_WIDGET_ACTION, action)
    }
    return PendingIntent.getActivity(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  private fun createLoadRecentIntent(
    context: Context,
    phoneNumber: String,
    requestCode: Int,
  ): PendingIntent {
    val intent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra(EXTRA_WIDGET_ACTION, ACTION_LOAD_RECENT)
      putExtra(EXTRA_PHONE_NUMBER, phoneNumber)
    }
    return PendingIntent.getActivity(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  private fun createUseTemplateIntent(
    context: Context,
    templateContent: String,
    requestCode: Int,
  ): PendingIntent {
    val intent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra(EXTRA_WIDGET_ACTION, ACTION_USE_TEMPLATE)
      putExtra(EXTRA_TEMPLATE_CONTENT, templateContent)
    }
    return PendingIntent.getActivity(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  private fun createDirectWhatsAppLaunchIntent(
    context: Context,
    phoneNumber: String,
    requestCode: Int,
  ): PendingIntent {
    val intent = Intent(context, WidgetLaunchActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION
      putExtra(EXTRA_PHONE_NUMBER, phoneNumber)
    }
    return PendingIntent.getActivity(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  private fun createKeypadLaunchIntent(context: Context): PendingIntent {
    val intent = Intent(context, WidgetLaunchActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION
      putExtra(WidgetLaunchActivity.EXTRA_USE_KEYPAD, true)
    }
    return PendingIntent.getActivity(
      context,
      REQUEST_KEYPAD_LAUNCH,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  private fun Context.createLocalizedContext(appLanguage: AppLanguage): Context {
    if (appLanguage == AppLanguage.SYSTEM) return this
    val locale = Locale.forLanguageTag(appLanguage.tag)
    val config = Configuration(resources.configuration).apply {
      setLocale(locale)
      setLayoutDirection(locale)
    }
    return createConfigurationContext(config)
  }

  private data class RecentSlotIds(
    val rowId: Int,
    val infoId: Int,
    val phoneId: Int,
    val messageId: Int,
    val chatBtnId: Int,
  )

  private data class TemplateSlotIds(
    val rowId: Int,
    val infoId: Int,
    val titleId: Int,
    val bodyId: Int,
    val copyBtnId: Int,
  )

  companion object {
    const val EXTRA_WIDGET_ACTION = "com.directline.extra.WIDGET_ACTION"
    const val EXTRA_PHONE_NUMBER = "com.directline.extra.PHONE_NUMBER"
    const val EXTRA_TEMPLATE_CONTENT = "com.directline.extra.TEMPLATE_CONTENT"
    const val ACTION_NEW_CHAT = "new_chat"
    const val ACTION_PASTE_NUMBER = "paste_number"
    const val ACTION_OPEN_TEMPLATES = "open_templates"
    const val ACTION_LOAD_RECENT = "load_recent"
    const val ACTION_USE_TEMPLATE = "use_template"

    private const val BROADCAST_TOGGLE_CLIENT = "com.directline.widget.ACTION_TOGGLE_CLIENT"
    private const val BROADCAST_SELECT_TAB = "com.directline.widget.ACTION_SELECT_TAB"
    private const val BROADCAST_KEYPAD_CHAR = "com.directline.widget.ACTION_KEYPAD_CHAR"
    private const val BROADCAST_KEYPAD_BACKSPACE = "com.directline.widget.ACTION_KEYPAD_BACKSPACE"
    private const val BROADCAST_KEYPAD_CLEAR = "com.directline.widget.ACTION_KEYPAD_CLEAR"
    private const val BROADCAST_KEYPAD_CURSOR_LEFT = "com.directline.widget.ACTION_KEYPAD_CURSOR_LEFT"
    private const val BROADCAST_KEYPAD_CURSOR_RIGHT = "com.directline.widget.ACTION_KEYPAD_CURSOR_RIGHT"
    private const val BROADCAST_KEYPAD_TAP_CHAR = "com.directline.widget.ACTION_KEYPAD_TAP_CHAR"
    private const val BROADCAST_KEYPAD_SET_CURSOR = "com.directline.widget.ACTION_KEYPAD_SET_CURSOR"
    private const val BROADCAST_COPY_TEMPLATE = "com.directline.widget.ACTION_COPY_TEMPLATE"

    private const val EXTRA_TAB = "com.directline.extra.WIDGET_TAB"
    private const val EXTRA_KEY_CHAR = "com.directline.extra.KEY_CHAR"
    private const val EXTRA_CHAR_INDEX = "com.directline.extra.CHAR_INDEX"
    private const val EXTRA_CURSOR_INDEX = "com.directline.extra.CURSOR_INDEX"

    private const val REQUEST_NEW_CHAT = 1001
    private const val REQUEST_PASTE_NUMBER = 1002
    private const val REQUEST_OPEN_TEMPLATES = 1003
    private const val REQUEST_TOGGLE_CLIENT = 1004
    private const val REQUEST_TAB_RECENT = 1005
    private const val REQUEST_TAB_TEMPLATES = 1006
    private const val REQUEST_TAB_KEYPAD = 1007
    private const val REQUEST_KEYPAD_BACKSPACE = 1008
    private const val REQUEST_KEYPAD_CLEAR = 1009
    private const val REQUEST_KEYPAD_LAUNCH = 1010
    private const val REQUEST_KEYPAD_CURSOR_LEFT = 1011
    private const val REQUEST_KEYPAD_CURSOR_RIGHT = 1012
    private const val REQUEST_KEYPAD_CURSOR_TAIL = 1013
    private const val REQUEST_KEYPAD_CURSOR_OVERFLOW_LEFT = 1014
    private const val REQUEST_KEYPAD_CURSOR_OVERFLOW_RIGHT = 1015
    private const val REQUEST_RECENT_LOAD_BASE = 1020
    private const val REQUEST_RECENT_CHAT_BASE = 1030
    private const val REQUEST_TEMPLATE_USE_BASE = 1040
    private const val REQUEST_TEMPLATE_COPY_BASE = 1050
    private const val REQUEST_KEYPAD_CHAR_BASE = 1060
    private const val REQUEST_KEYPAD_TAP_CHAR_BASE = 1100

    private val RECENT_SLOTS = listOf(
      RecentSlotIds(
        R.id.widget_recent_row_1,
        R.id.widget_recent_info_1,
        R.id.widget_recent_phone_1,
        R.id.widget_recent_msg_1,
        R.id.widget_recent_chat_1,
      ),
      RecentSlotIds(
        R.id.widget_recent_row_2,
        R.id.widget_recent_info_2,
        R.id.widget_recent_phone_2,
        R.id.widget_recent_msg_2,
        R.id.widget_recent_chat_2,
      ),
      RecentSlotIds(
        R.id.widget_recent_row_3,
        R.id.widget_recent_info_3,
        R.id.widget_recent_phone_3,
        R.id.widget_recent_msg_3,
        R.id.widget_recent_chat_3,
      ),
    )

    private val TEMPLATE_SLOTS = listOf(
      TemplateSlotIds(
        R.id.widget_template_row_1,
        R.id.widget_template_info_1,
        R.id.widget_template_title_1,
        R.id.widget_template_body_1,
        R.id.widget_template_copy_1,
      ),
      TemplateSlotIds(
        R.id.widget_template_row_2,
        R.id.widget_template_info_2,
        R.id.widget_template_title_2,
        R.id.widget_template_body_2,
        R.id.widget_template_copy_2,
      ),
      TemplateSlotIds(
        R.id.widget_template_row_3,
        R.id.widget_template_info_3,
        R.id.widget_template_title_3,
        R.id.widget_template_body_3,
        R.id.widget_template_copy_3,
      ),
    )

    private val KEYPAD_KEYS = listOf(
      R.id.widget_key_1 to "1",
      R.id.widget_key_2 to "2",
      R.id.widget_key_3 to "3",
      R.id.widget_key_4 to "4",
      R.id.widget_key_5 to "5",
      R.id.widget_key_6 to "6",
      R.id.widget_key_7 to "7",
      R.id.widget_key_8 to "8",
      R.id.widget_key_9 to "9",
      R.id.widget_key_plus to "+",
      R.id.widget_key_0 to "0",
    )

    fun requestUpdate(context: Context) {
      runCatching {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val widgetIds = manager.getAppWidgetIds(
          ComponentName(appContext, DirectlineWidgetProvider::class.java),
        )
        if (widgetIds.isEmpty()) return
        val intent = Intent(appContext, DirectlineWidgetProvider::class.java).apply {
          action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
          putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, widgetIds)
        }
        appContext.sendBroadcast(intent)
      }
    }
  }
}
