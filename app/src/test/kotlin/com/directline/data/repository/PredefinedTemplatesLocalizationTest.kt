package com.directline.data.repository

import com.directline.domain.model.AppLanguage
import com.directline.domain.model.MessageTemplate
import org.junit.Assert.assertEquals
import org.junit.Test

class PredefinedTemplatesLocalizationTest {

  private fun template(title: String, content: String) = MessageTemplate(
    id = "t1",
    title = title,
    content = content,
    categoryId = null,
    categoryName = null,
    createdAt = 1L,
    updatedAt = 1L,
  )

  @Test
  fun `localizes predefined English template to Spanish when ES is selected`() {
    val english = template(
      title = "Quick Greeting",
      content = "Hello! Reaching out to you on WhatsApp.",
    )
    val localized = english.localizeIfPredefined(AppLanguage.ES)
    assertEquals("Saludo rápido", localized.title)
    assertEquals("¡Hola! Te escribo por WhatsApp.", localized.content)
  }

  @Test
  fun `localizes predefined Spanish template to Portuguese when PT is selected`() {
    val spanish = template(
      title = "Consulta de precio / info",
      content = "¡Hola! Me gustaría más información sobre {{product}}.",
    )
    val localized = spanish.localizeIfPredefined(AppLanguage.PT)
    assertEquals("Consulta de preço / info", localized.title)
    assertEquals("Olá! Gostaria de mais informações sobre {{product}}.", localized.content)
  }

  @Test
  fun `follows system locale when AppLanguage is SYSTEM`() {
    val english = template(
      title = "Location / Address",
      content = "Hi! Could you please send me your location or address?",
    )
    val localizedEs = english.localizeIfPredefined(AppLanguage.SYSTEM, systemLanguage = "es")
    assertEquals("Ubicación / Dirección", localizedEs.title)

    val localizedPt = english.localizeIfPredefined(AppLanguage.SYSTEM, systemLanguage = "pt")
    assertEquals("Localização / Endereço", localizedPt.title)

    val localizedFallback = english.localizeIfPredefined(AppLanguage.SYSTEM, systemLanguage = "fr")
    assertEquals("Location / Address", localizedFallback.title)
  }

  @Test
  fun `preserves user-customized templates without overwriting`() {
    val custom = template(
      title = "Quick Greeting",
      content = "My custom greeting text!",
    )
    val localized = custom.localizeIfPredefined(AppLanguage.ES)
    assertEquals(custom, localized)
  }
}
