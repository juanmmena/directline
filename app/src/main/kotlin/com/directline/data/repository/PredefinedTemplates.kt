package com.directline.data.repository

import com.directline.domain.model.AppLanguage
import com.directline.domain.model.MessageTemplate
import java.util.Locale

internal data class LocalizedTemplateText(
  val title: String,
  val content: String,
)

internal data class PredefinedTemplateSpec(
  val en: LocalizedTemplateText,
  val es: LocalizedTemplateText,
  val pt: LocalizedTemplateText,
) {
  val allVariants: List<LocalizedTemplateText> = listOf(en, es, pt)

  fun forLanguage(
    language: AppLanguage,
    systemLanguage: String = Locale.getDefault().language,
  ): LocalizedTemplateText = when (resolveTemplateLanguage(language, systemLanguage)) {
    AppLanguage.ES -> es
    AppLanguage.PT -> pt
    AppLanguage.EN, AppLanguage.SYSTEM -> en
  }

  fun matchesUnmodified(title: String, content: String): Boolean =
    allVariants.any { it.title == title && it.content == content }

  fun matchesAnyTitle(title: String): Boolean =
    allVariants.any { it.title.equals(title, ignoreCase = true) }
}

internal val PredefinedTemplates: List<PredefinedTemplateSpec> = listOf(
  PredefinedTemplateSpec(
    en = LocalizedTemplateText(
      title = "Price / Info Inquiry",
      content = "Hi! I'd like more information about {{product}}.",
    ),
    es = LocalizedTemplateText(
      title = "Consulta de precio / info",
      content = "¡Hola! Me gustaría más información sobre {{product}}.",
    ),
    pt = LocalizedTemplateText(
      title = "Consulta de preço / info",
      content = "Olá! Gostaria de mais informações sobre {{product}}.",
    ),
  ),
  PredefinedTemplateSpec(
    en = LocalizedTemplateText(
      title = "Location / Address",
      content = "Hi! Could you please send me your location or address?",
    ),
    es = LocalizedTemplateText(
      title = "Ubicación / Dirección",
      content = "¡Hola! ¿Podrías enviarme tu ubicación o dirección?",
    ),
    pt = LocalizedTemplateText(
      title = "Localização / Endereço",
      content = "Olá! Poderia me enviar sua localização ou endereço?",
    ),
  ),
  PredefinedTemplateSpec(
    en = LocalizedTemplateText(
      title = "Quick Greeting",
      content = "Hello! Reaching out to you on WhatsApp.",
    ),
    es = LocalizedTemplateText(
      title = "Saludo rápido",
      content = "¡Hola! Te escribo por WhatsApp.",
    ),
    pt = LocalizedTemplateText(
      title = "Saudação rápida",
      content = "Olá! Entrando em contato pelo WhatsApp.",
    ),
  ),
)

internal fun resolveTemplateLanguage(
  appLanguage: AppLanguage,
  systemLanguage: String = Locale.getDefault().language,
): AppLanguage = when (appLanguage) {
  AppLanguage.EN, AppLanguage.ES, AppLanguage.PT -> appLanguage
  AppLanguage.SYSTEM -> when (systemLanguage.lowercase()) {
    "es" -> AppLanguage.ES
    "pt" -> AppLanguage.PT
    else -> AppLanguage.EN
  }
}

internal fun MessageTemplate.localizeIfPredefined(
  appLanguage: AppLanguage,
  systemLanguage: String = Locale.getDefault().language,
): MessageTemplate {
  val spec = PredefinedTemplates.firstOrNull { it.matchesUnmodified(title, content) } ?: return this
  val localized = spec.forLanguage(appLanguage, systemLanguage)
  return copy(title = localized.title, content = localized.content)
}
