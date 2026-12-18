package com.directline.core.ui

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.directline.R

/**
 * Centralized Android platform side-effect helpers so Composables stay pure
 * and free of deprecated LocalClipboardManager or raw Intent construction.
 */
object PlatformActions {

  fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
  }

  fun readClipboardText(context: Context): String? {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
    val clip = clipboard.primaryClip ?: return null
    if (clip.itemCount == 0) return null
    return clip.getItemAt(0)?.coerceToText(context)?.toString()
  }

  fun shareText(context: Context, text: String, chooserTitle: String) {
    val shareIntent = Intent(Intent.ACTION_SEND).apply {
      type = "text/plain"
      putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(shareIntent, chooserTitle))
  }

  /**
   * Opens the user's email client pre-filled with recipient, subject, and body.
   * Returns true if an email client handled the intent, or false if none was found.
   */
  fun openFeedbackEmail(
    context: Context,
    recipient: String,
    subject: String,
    body: String,
  ): Boolean {
    val mailtoUri = Uri.parse(
      "mailto:$recipient?subject=${Uri.encode(subject)}&body=${Uri.encode(body)}",
    )
    val emailIntent = Intent(Intent.ACTION_SENDTO, mailtoUri)
    return try {
      context.startActivity(emailIntent)
      true
    } catch (_: ActivityNotFoundException) {
      copyToClipboard(context, "Directline Email", recipient)
      false
    }
  }

  /**
   * Opens an external web URL in the user's browser or matching app.
   * Returns true if an activity handled the intent, or false if none was found.
   */
  fun openExternalUrl(context: Context, url: String): Boolean {
    if (url.isBlank()) return false
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
    return try {
      context.startActivity(intent)
      true
    } catch (_: ActivityNotFoundException) {
      false
    }
  }

  /**
   * Opens Directline's Google Play Store listing, falling back to the Play Store web URL
   * if the Google Play app is not installed on the device.
   */
  fun openPlayStoreListing(
    context: Context,
    packageName: String = context.getString(R.string.play_store_package_name),
  ): Boolean {
    if (packageName.isBlank()) return false
    val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName"))
    return try {
      context.startActivity(marketIntent)
      true
    } catch (_: ActivityNotFoundException) {
      openExternalUrl(context, "https://play.google.com/store/apps/details?id=$packageName")
    }
  }
}
