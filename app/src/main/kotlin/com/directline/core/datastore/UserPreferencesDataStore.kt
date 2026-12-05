package com.directline.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.directline.domain.model.AppLanguage
import com.directline.domain.model.ThemeMode
import com.directline.domain.model.UserPreferences
import com.directline.domain.model.WhatsAppClient
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.userPreferencesDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "directline_preferences",
)

@Singleton
class UserPreferencesDataStore @Inject constructor(
  @param:ApplicationContext private val context: Context,
) {
  private object Keys {
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val APP_LANGUAGE = stringPreferencesKey("app_language")
    val DEFAULT_CLIENT = stringPreferencesKey("default_client")
    val DEFAULT_COUNTRY_ISO = stringPreferencesKey("default_country_iso")
    val DEFAULT_MESSAGE_PREFIX = stringPreferencesKey("default_message_prefix")
    val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
    val TEMPLATES_SEEDED_V3 = booleanPreferencesKey("templates_seeded_v3")
  }

  val preferences: Flow<UserPreferences> = context.userPreferencesDataStore.data.map { prefs ->
    val themeMode = prefs[Keys.THEME_MODE]?.let { raw ->
      ThemeMode.entries.firstOrNull { it.name == raw }
    } ?: ThemeMode.SYSTEM
    val appLanguage = prefs[Keys.APP_LANGUAGE]?.let { raw ->
      AppLanguage.entries.firstOrNull { it.name == raw }
    } ?: AppLanguage.SYSTEM
    val defaultClient = prefs[Keys.DEFAULT_CLIENT]?.let { raw ->
      WhatsAppClient.entries.firstOrNull { it.name == raw }
    } ?: WhatsAppClient.WHATSAPP

    UserPreferences(
      themeMode = themeMode,
      appLanguage = appLanguage,
      defaultClient = defaultClient,
      defaultCountryIso = prefs[Keys.DEFAULT_COUNTRY_ISO].orEmpty(),
      defaultMessagePrefix = prefs[Keys.DEFAULT_MESSAGE_PREFIX].orEmpty(),
      appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
    )
  }

  suspend fun setThemeMode(themeMode: ThemeMode) {
    context.userPreferencesDataStore.edit { prefs ->
      prefs[Keys.THEME_MODE] = themeMode.name
    }
  }

  suspend fun setAppLanguage(language: AppLanguage) {
    context.userPreferencesDataStore.edit { prefs ->
      prefs[Keys.APP_LANGUAGE] = language.name
    }
  }

  suspend fun setDefaultClient(client: WhatsAppClient) {
    context.userPreferencesDataStore.edit { prefs ->
      prefs[Keys.DEFAULT_CLIENT] = client.name
    }
  }

  suspend fun isTemplatesSeeded(): Boolean =
    context.userPreferencesDataStore.data.first()[Keys.TEMPLATES_SEEDED_V3] == true

  suspend fun markTemplatesSeeded() {
    context.userPreferencesDataStore.edit { prefs ->
      prefs[Keys.TEMPLATES_SEEDED_V3] = true
    }
  }

  suspend fun setDefaultCountryIso(countryIso: String) {
    context.userPreferencesDataStore.edit { prefs ->
      prefs[Keys.DEFAULT_COUNTRY_ISO] = countryIso.trim().uppercase()
    }
  }

  suspend fun setDefaultMessagePrefix(prefix: String) {
    context.userPreferencesDataStore.edit { prefs ->
      prefs[Keys.DEFAULT_MESSAGE_PREFIX] = prefix
    }
  }

  suspend fun setAppLockEnabled(enabled: Boolean) {
    context.userPreferencesDataStore.edit { prefs ->
      prefs[Keys.APP_LOCK_ENABLED] = enabled
    }
  }

  suspend fun resetPreferences() {
    context.userPreferencesDataStore.edit { it.clear() }
  }
}
