package com.directline

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.directline.core.ads.InterstitialAdManager
import com.directline.core.designsystem.DirectlineTheme
import com.directline.core.designsystem.resolveDarkTheme
import com.directline.core.navigation.DirectlineApp
import com.directline.domain.model.AppLanguage
import com.directline.domain.model.UserPreferences
import com.directline.domain.repository.PreferencesRepository
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

  @Inject
  lateinit var preferencesRepository: PreferencesRepository

  @Inject
  lateinit var interstitialAdManager: InterstitialAdManager

  private val incomingSharedText = MutableStateFlow<String?>(null)

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    extractSharedText(intent)
    enableEdgeToEdge()

    setContent {
      val prefs by preferencesRepository.observePreferences()
        .collectAsStateWithLifecycle(initialValue = UserPreferences())
      val sharedText by incomingSharedText.collectAsStateWithLifecycle()
      val darkTheme = resolveDarkTheme(prefs.themeMode)

      DisposableEffect(darkTheme) {
        enableEdgeToEdge(
          statusBarStyle = if (darkTheme) {
            SystemBarStyle.dark(Color.TRANSPARENT)
          } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
          },
          navigationBarStyle = if (darkTheme) {
            SystemBarStyle.dark(Color.TRANSPARENT)
          } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
          },
        )
        onDispose {}
      }

      val baseContext = LocalContext.current
      val baseConfig = LocalConfiguration.current
      val (localizedContext, localizedConfig) = remember(prefs.appLanguage, baseConfig) {
        if (prefs.appLanguage == AppLanguage.SYSTEM) {
          baseContext to baseConfig
        } else {
          val locale = Locale.forLanguageTag(prefs.appLanguage.tag)
          val updatedConfig = Configuration(baseConfig).apply {
            setLocale(locale)
            setLayoutDirection(locale)
          }
          val localizedResources = baseContext.createConfigurationContext(updatedConfig).resources
          val wrappedActivityContext: Context = object : ContextWrapper(baseContext) {
            override fun getResources(): Resources = localizedResources
          }
          wrappedActivityContext to updatedConfig
        }
      }

      CompositionLocalProvider(
        LocalContext provides localizedContext,
        LocalResources provides localizedContext.resources,
        LocalConfiguration provides localizedConfig,
      ) {
        DirectlineTheme(
          themeMode = prefs.themeMode,
        ) {
          Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
          ) {
            DirectlineApp(
              incomingSharedText = sharedText,
              onConsumeSharedText = { incomingSharedText.value = null },
              onBeforeWhatsAppLaunch = { proceed ->
                interstitialAdManager.maybeShowOnAction(
                  activity = this@MainActivity,
                  onComplete = proceed,
                )
              },
            )
          }
        }
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    extractSharedText(intent)
  }

  private fun extractSharedText(intent: Intent?) {
    if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
      val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
      if (!shared.isNullOrBlank()) {
        incomingSharedText.value = shared
      }
    }
  }
}
