package com.directline.widget

import com.directline.core.whatsapp.CountryInfo
import com.directline.domain.model.WhatsAppClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DirectlineWidgetStateResolverTest {

  @Test
  fun `formats default country pill with flag and calling code`() {
    val state = DirectlineWidgetStateResolver.resolve(
      defaultClient = WhatsAppClient.WHATSAPP,
      defaultCountry = CountryInfo(isoCode = "CO", name = "Colombia", callingCode = 57),
      minHeightDp = 160,
    )

    assertEquals(WhatsAppClient.WHATSAPP, state.defaultClient)
    assertEquals("🇨🇴 +57 ▾", state.countryLabel)
    assertFalse(state.isCompact)
  }

  @Test
  fun `returns null country label when no default country is configured`() {
    val state = DirectlineWidgetStateResolver.resolve(
      defaultClient = WhatsAppClient.WHATSAPP_BUSINESS,
      defaultCountry = null,
      minHeightDp = 160,
    )

    assertEquals(WhatsAppClient.WHATSAPP_BUSINESS, state.defaultClient)
    assertNull(state.countryLabel)
    assertFalse(state.isCompact)
  }

  @Test
  fun `marks compact only when reported height is below threshold`() {
    val compact = DirectlineWidgetStateResolver.resolve(
      defaultClient = WhatsAppClient.WHATSAPP,
      defaultCountry = null,
      minHeightDp = 120,
    )
    val unknownHeight = DirectlineWidgetStateResolver.resolve(
      defaultClient = WhatsAppClient.WHATSAPP,
      defaultCountry = null,
      minHeightDp = 0,
    )
    val standard = DirectlineWidgetStateResolver.resolve(
      defaultClient = WhatsAppClient.WHATSAPP,
      defaultCountry = null,
      minHeightDp = DirectlineWidgetStateResolver.COMPACT_HEIGHT_THRESHOLD_DP,
    )

    assertTrue(compact.isCompact)
    assertFalse(unknownHeight.isCompact)
    assertFalse(standard.isCompact)
  }
}
