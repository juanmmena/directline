package com.directline.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.directline.MainActivity
import com.directline.R
import com.directline.core.datastore.UserPreferencesDataStore
import com.directline.core.whatsapp.CountryCodeProvider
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
    fun userPreferencesDataStore(): UserPreferencesDataStore
    fun countryCodeProvider(): CountryCodeProvider
  }

  override fun onReceive(context: Context, intent: Intent) {
    super.onReceive(context, intent)
    if (intent.action == BROADCAST_TOGGLE_CLIENT) {
      handleToggleClient(context)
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
    val defaultCountry = entryPoint.countryCodeProvider().findByIsoAsync(prefs.defaultCountryIso)
    val localizedContext = appContext.createLocalizedContext(prefs.appLanguage)

    appWidgetIds.forEach { widgetId ->
      val options = appWidgetManager.getAppWidgetOptions(widgetId)
      val minHeightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 0)
      val renderState = DirectlineWidgetStateResolver.resolve(
        defaultClient = prefs.defaultClient,
        defaultCountry = defaultCountry,
        minHeightDp = minHeightDp,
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

    // Header, Client Switcher & Open App
    val openAppIntent = createMainActivityIntent(context, ACTION_NEW_CHAT, REQUEST_NEW_CHAT)
    views.setTextViewText(R.id.widget_title, localizedContext.getString(R.string.app_name))
    views.setOnClickPendingIntent(R.id.widget_header, openAppIntent)
    views.setTextViewText(R.id.widget_btn_toggle_client, "${state.defaultClient.displayName} ⇄")
    views.setOnClickPendingIntent(
      R.id.widget_btn_toggle_client,
      createBroadcastIntent(context, BROADCAST_TOGGLE_CLIENT, REQUEST_TOGGLE_CLIENT),
    )
    views.setOnClickPendingIntent(R.id.widget_btn_open_app, openAppIntent)
    views.setContentDescription(
      R.id.widget_btn_open_app,
      localizedContext.getString(R.string.widget_open_app),
    )

    // Country Pill + Phone Input Field
    val countryText = state.countryLabel
      ?: "${localizedContext.getString(R.string.home_country)} ▾"
    views.setTextViewText(R.id.widget_country_pill, countryText)
    views.setOnClickPendingIntent(
      R.id.widget_country_pill,
      createQuickDialIntent(
        context = context,
        autoPaste = false,
        openCountryPicker = true,
        requestCode = REQUEST_OPEN_COUNTRY_PICKER,
      ),
    )

    val quickDialIntent = createQuickDialIntent(
      context = context,
      autoPaste = false,
      openCountryPicker = false,
      requestCode = REQUEST_QUICK_DIAL,
    )
    views.setTextViewText(
      R.id.widget_quick_dial_input,
      localizedContext.getString(R.string.widget_keypad_hint),
    )
    views.setOnClickPendingIntent(R.id.widget_quick_dial_input, quickDialIntent)

    // Bottom Action Row: Paste + Open in WhatsApp / WA Business
    views.setViewVisibility(
      R.id.widget_action_row,
      if (state.isCompact) View.GONE else View.VISIBLE,
    )
    views.setTextViewText(R.id.widget_btn_paste, localizedContext.getString(R.string.action_paste))
    views.setOnClickPendingIntent(
      R.id.widget_btn_paste,
      createQuickDialIntent(
        context = context,
        autoPaste = true,
        openCountryPicker = false,
        requestCode = REQUEST_PASTE_NUMBER,
      ),
    )

    val openLabel = localizedContext.getString(
      if (state.defaultClient == WhatsAppClient.WHATSAPP_BUSINESS) {
        R.string.home_open_wa_business
      } else {
        R.string.home_open_whatsapp
      },
    )
    views.setTextViewText(R.id.widget_btn_open_whatsapp, openLabel)
    views.setOnClickPendingIntent(R.id.widget_btn_open_whatsapp, quickDialIntent)

    return views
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

  private fun createQuickDialIntent(
    context: Context,
    autoPaste: Boolean,
    openCountryPicker: Boolean,
    requestCode: Int,
  ): PendingIntent {
    val intent = Intent(context, WidgetQuickDialActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
      putExtra(WidgetQuickDialActivity.EXTRA_AUTO_PASTE, autoPaste)
      putExtra(WidgetQuickDialActivity.EXTRA_OPEN_COUNTRY_PICKER, openCountryPicker)
    }
    return PendingIntent.getActivity(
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

  private fun Context.createLocalizedContext(appLanguage: AppLanguage): Context {
    if (appLanguage == AppLanguage.SYSTEM) return this
    val locale = Locale.forLanguageTag(appLanguage.tag)
    val config = Configuration(resources.configuration).apply {
      setLocale(locale)
      setLayoutDirection(locale)
    }
    return createConfigurationContext(config)
  }

  companion object {
    const val EXTRA_WIDGET_ACTION = "com.directline.extra.WIDGET_ACTION"
    const val EXTRA_PHONE_NUMBER = "com.directline.extra.PHONE_NUMBER"
    const val ACTION_NEW_CHAT = "new_chat"

    private const val BROADCAST_TOGGLE_CLIENT = "com.directline.widget.ACTION_TOGGLE_CLIENT"

    private const val REQUEST_NEW_CHAT = 1001
    private const val REQUEST_PASTE_NUMBER = 1002
    private const val REQUEST_TOGGLE_CLIENT = 1004
    private const val REQUEST_QUICK_DIAL = 1007
    private const val REQUEST_OPEN_COUNTRY_PICKER = 1008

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
