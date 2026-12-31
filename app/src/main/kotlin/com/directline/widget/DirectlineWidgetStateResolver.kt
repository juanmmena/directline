package com.directline.widget

import com.directline.core.whatsapp.CountryInfo
import com.directline.domain.model.WhatsAppClient

data class DirectlineWidgetRenderState(
  val defaultClient: WhatsAppClient,
  val countryLabel: String?,
  val isCompact: Boolean,
)

/**
 * Pure presentation resolver for the Directline quick-dial home screen widget.
 * Determines client branding, formatted country code pill, and compact height visibility.
 */
object DirectlineWidgetStateResolver {
  const val COMPACT_HEIGHT_THRESHOLD_DP = 145

  fun resolve(
    defaultClient: WhatsAppClient,
    defaultCountry: CountryInfo?,
    minHeightDp: Int,
  ): DirectlineWidgetRenderState {
    val isCompact = minHeightDp in 1 until COMPACT_HEIGHT_THRESHOLD_DP
    val countryLabel = defaultCountry?.let { country ->
      val flag = country.flagEmoji.takeIf { it.isNotEmpty() }?.let { "$it " }.orEmpty()
      "$flag${country.formattedCallingCode} ▾"
    }

    return DirectlineWidgetRenderState(
      defaultClient = defaultClient,
      countryLabel = countryLabel,
      isCompact = isCompact,
    )
  }
}
