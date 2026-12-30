package com.directline.data.repository

import android.content.Context
import com.directline.core.datastore.UserPreferencesDataStore
import com.directline.domain.model.AppLanguage
import com.directline.domain.model.RatePromptState
import com.directline.domain.model.RatePromptStatus
import com.directline.domain.model.ThemeMode
import com.directline.domain.model.UserPreferences
import com.directline.domain.model.WhatsAppClient
import com.directline.domain.repository.PreferencesRepository
import com.directline.widget.DirectlineWidgetProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PreferencesRepositoryImpl @Inject constructor(
  @param:ApplicationContext private val context: Context,
  private val dataStore: UserPreferencesDataStore,
) : PreferencesRepository {

  override fun observePreferences(): Flow<UserPreferences> = dataStore.preferences

  override suspend fun setThemeMode(themeMode: ThemeMode) = dataStore.setThemeMode(themeMode)

  override suspend fun setAppLanguage(language: AppLanguage) {
    dataStore.setAppLanguage(language)
    DirectlineWidgetProvider.requestUpdate(context)
  }

  override suspend fun setDefaultClient(client: WhatsAppClient) {
    dataStore.setDefaultClient(client)
    DirectlineWidgetProvider.requestUpdate(context)
  }

  override suspend fun setDefaultCountryIso(countryIso: String) {
    dataStore.setDefaultCountryIso(countryIso)
    DirectlineWidgetProvider.requestUpdate(context)
  }

  override suspend fun setDefaultMessagePrefix(prefix: String) =
    dataStore.setDefaultMessagePrefix(prefix)

  override suspend fun setAppLockEnabled(enabled: Boolean) {
    dataStore.setAppLockEnabled(enabled)
    DirectlineWidgetProvider.requestUpdate(context)
  }

  override suspend fun recordAppLaunch(nowMillis: Long): RatePromptState =
    dataStore.recordAppLaunch(nowMillis)

  override suspend fun markRatePromptShown(nowMillis: Long) =
    dataStore.markRatePromptShown(nowMillis)

  override suspend fun setRatePromptStatus(status: RatePromptStatus, nowMillis: Long) =
    dataStore.setRatePromptStatus(status, nowMillis)

  override suspend fun resetPreferences() {
    dataStore.resetPreferences()
    DirectlineWidgetProvider.requestUpdate(context)
  }
}
