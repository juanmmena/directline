package com.directline.domain.model

data class TemplateCategory(
  val id: String,
  val name: String,
  val createdAt: Long,
)

data class MessageTemplate(
  val id: String,
  val title: String,
  val content: String,
  val categoryId: String?,
  val categoryName: String?,
  val createdAt: Long,
  val updatedAt: Long,
)

enum class InteractionActionType {
  WHATSAPP_LAUNCH_ATTEMPT,
}

data class InteractionHistory(
  val id: String,
  val phoneNumberSnapshot: String,
  val messagePreview: String?,
  val actionType: InteractionActionType,
  val createdAt: Long,
)

enum class ThemeMode {
  SYSTEM,
  LIGHT,
  DARK,
}

enum class AppLanguage(
  val tag: String,
  val nativeLabel: String,
) {
  SYSTEM("", "System"),
  EN("en", "English"),
  ES("es", "Español"),
  PT("pt", "Português"),
}

enum class WhatsAppClient(
  val packageName: String,
  val displayName: String,
) {
  WHATSAPP("com.whatsapp", "WhatsApp"),
  WHATSAPP_BUSINESS("com.whatsapp.w4b", "WA Business"),
}

data class UserPreferences(
  val themeMode: ThemeMode = ThemeMode.SYSTEM,
  val appLanguage: AppLanguage = AppLanguage.SYSTEM,
  val defaultClient: WhatsAppClient = WhatsAppClient.WHATSAPP,
  val defaultCountryIso: String = "",
  val defaultMessagePrefix: String = "",
  val appLockEnabled: Boolean = false,
)

enum class RatePromptStatus {
  PENDING,
  RATED,
  OPTED_OUT,
}

data class RatePromptState(
  val firstOpenAtMillis: Long = 0L,
  val launchCount: Int = 0,
  val lastPromptAtMillis: Long = 0L,
  val status: RatePromptStatus = RatePromptStatus.PENDING,
)
