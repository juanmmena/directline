package com.directline.core.ui

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/**
 * Presentation-safe text wrapper that allows ViewModels to emit localized
 * string resource IDs without holding a Context reference.
 */
sealed interface UiText {
  data class Dynamic(val value: String) : UiText

  class Resource(
    @param:StringRes val resId: Int,
    vararg val args: Any,
  ) : UiText {
    override fun equals(other: Any?): Boolean {
      if (this === other) return true
      if (other !is Resource) return false
      return resId == other.resId && args.contentEquals(other.args)
    }

    override fun hashCode(): Int {
      var result = resId
      result = 31 * result + args.contentHashCode()
      return result
    }
  }
}

@Composable
fun UiText.asString(): String = when (this) {
  is UiText.Dynamic -> value
  is UiText.Resource -> stringResource(resId, *args)
}

fun UiText.resolve(context: Context): String = when (this) {
  is UiText.Dynamic -> value
  is UiText.Resource -> if (args.isEmpty()) {
    context.getString(resId)
  } else {
    context.getString(resId, *args)
  }
}
