package com.directline.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.directline.MainActivity
import com.directline.R

class DirectlineWidgetProvider : AppWidgetProvider() {

  override fun onUpdate(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetIds: IntArray,
  ) {
    appWidgetIds.forEach { widgetId ->
      val views = RemoteViews(context.packageName, R.layout.widget_directline)

      val newChatIntent = createLaunchIntent(context, ACTION_NEW_CHAT, REQUEST_NEW_CHAT)
      val pasteIntent = createLaunchIntent(context, ACTION_PASTE_NUMBER, REQUEST_PASTE_NUMBER)

      views.setOnClickPendingIntent(R.id.widget_header, newChatIntent)
      views.setOnClickPendingIntent(R.id.widget_btn_new_chat, newChatIntent)
      views.setOnClickPendingIntent(R.id.widget_btn_paste, pasteIntent)

      appWidgetManager.updateAppWidget(widgetId, views)
    }
  }

  private fun createLaunchIntent(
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

  companion object {
    const val EXTRA_WIDGET_ACTION = "com.directline.extra.WIDGET_ACTION"
    const val ACTION_NEW_CHAT = "new_chat"
    const val ACTION_PASTE_NUMBER = "paste_number"

    private const val REQUEST_NEW_CHAT = 1001
    private const val REQUEST_PASTE_NUMBER = 1002
  }
}
