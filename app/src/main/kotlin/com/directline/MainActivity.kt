package com.directline

import android.content.ClipboardManager
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Color
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.directline.core.ads.InterstitialAdManager
import com.directline.core.designsystem.DirectlineTheme
import com.directline.core.designsystem.resolveDarkTheme
import com.directline.core.navigation.DirectlineApp
import com.directline.core.navigation.DirectlineTab
import com.directline.core.rating.RateAppDialog
import com.directline.core.rating.RatePromptPolicy
import com.directline.core.security.AppLockAuthenticator
import com.directline.core.security.AppLockScreen
import com.directline.core.ui.PlatformActions
import com.directline.domain.model.AppLanguage
import com.directline.domain.model.RatePromptStatus
import com.directline.domain.model.UserPreferences
import com.directline.domain.repository.PreferencesRepository
import com.directline.widget.DirectlineWidgetProvider
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

  @Inject
  lateinit var preferencesRepository: PreferencesRepository

  @Inject
  lateinit var interstitialAdManager: InterstitialAdManager

  private val incomingSharedText = MutableStateFlow<String?>(null)
  private val pendingTabDestination = MutableStateFlow<DirectlineTab?>(null)
  private val incomingTemplateText = MutableStateFlow<String?>(null)
  private var pendingClipboardPaste = false

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    extractSharedText(intent)
    enableEdgeToEdge()

    setContent {
      val loadedPrefs by preferencesRepository.observePreferences()
        .collectAsStateWithLifecycle(initialValue = null)
      val prefs = loadedPrefs ?: UserPreferences()
      val sharedText by incomingSharedText.collectAsStateWithLifecycle()
      val pendingTab by pendingTabDestination.collectAsStateWithLifecycle()
      val templateText by incomingTemplateText.collectAsStateWithLifecycle()
      val darkTheme = resolveDarkTheme(prefs.themeMode)

      var initialLockEvaluated by rememberSaveable { mutableStateOf(false) }
      var isLocked by rememberSaveable { mutableStateOf(false) }
      var lockError by remember { mutableStateOf<String?>(null) }
      var launchRecorded by rememberSaveable { mutableStateOf(false) }
      var showRateDialog by rememberSaveable { mutableStateOf(false) }
      val coroutineScope = rememberCoroutineScope()

      LaunchedEffect(Unit) {
        if (!launchRecorded) {
          launchRecorded = true
          val now = System.currentTimeMillis()
          val rateState = preferencesRepository.recordAppLaunch(now)
          if (RatePromptPolicy.shouldShowPrompt(rateState, now)) {
            showRateDialog = true
          }
        }
      }

      LaunchedEffect(loadedPrefs?.appLockEnabled) {
        val currentPrefs = loadedPrefs ?: return@LaunchedEffect
        if (!initialLockEvaluated) {
          initialLockEvaluated = true
          isLocked = currentPrefs.appLockEnabled
        } else if (!currentPrefs.appLockEnabled) {
          isLocked = false
          lockError = null
        }
      }

      DisposableEffect(prefs.appLockEnabled) {
        if (prefs.appLockEnabled) {
          window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
          window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
        onDispose {}
      }

      DisposableEffect(this@MainActivity, prefs.appLockEnabled) {
        val observer = LifecycleEventObserver { _, event ->
          if (event == Lifecycle.Event.ON_STOP &&
            prefs.appLockEnabled &&
            !isChangingConfigurations &&
            !AppLockAuthenticator.isAuthenticationInProgress
          ) {
            isLocked = true
            lockError = null
          }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
      }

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
            when {
              loadedPrefs == null -> {
                // Wait for initial preferences emission so locked content never flashes.
              }

              prefs.appLockEnabled && isLocked -> {
                val promptTitle = localizedContext.getString(R.string.app_lock_prompt_title)
                val promptSubtitle = localizedContext.getString(R.string.app_lock_prompt_subtitle)
                AppLockScreen(
                  errorMessage = lockError,
                  onUnlockClick = {
                    if (!AppLockAuthenticator.canAuthenticate(this@MainActivity)) {
                      isLocked = false
                      lockError = null
                      return@AppLockScreen
                    }
                    lockError = null
                    AppLockAuthenticator.authenticate(
                      activity = this@MainActivity,
                      title = promptTitle,
                      subtitle = promptSubtitle,
                      onSuccess = {
                        lockError = null
                        isLocked = false
                      },
                      onError = { message ->
                        lockError = message
                      },
                    )
                  },
                )
              }

              else -> {
                DirectlineApp(
                  incomingSharedText = sharedText,
                  onConsumeSharedText = { incomingSharedText.value = null },
                  incomingTemplateText = templateText,
                  onConsumeIncomingTemplate = { incomingTemplateText.value = null },
                  pendingTab = pendingTab,
                  onConsumePendingTab = { pendingTabDestination.value = null },
                  onBeforeWhatsAppLaunch = { proceed ->
                    interstitialAdManager.maybeShowOnAction(
                      activity = this@MainActivity,
                      onComplete = proceed,
                    )
                  },
                )
                if (showRateDialog) {
                  RateAppDialog(
                    onRateNow = {
                      showRateDialog = false
                      PlatformActions.openPlayStoreListing(this@MainActivity)
                      coroutineScope.launch {
                        preferencesRepository.setRatePromptStatus(
                          status = RatePromptStatus.RATED,
                          nowMillis = System.currentTimeMillis(),
                        )
                      }
                    },
                    onRemindLater = {
                      showRateDialog = false
                      coroutineScope.launch {
                        preferencesRepository.markRatePromptShown(System.currentTimeMillis())
                      }
                    },
                    onNeverAskAgain = {
                      showRateDialog = false
                      coroutineScope.launch {
                        preferencesRepository.setRatePromptStatus(
                          status = RatePromptStatus.OPTED_OUT,
                          nowMillis = System.currentTimeMillis(),
                        )
                      }
                    },
                  )
                }
              }
            }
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

  override fun onWindowFocusChanged(hasFocus: Boolean) {
    super.onWindowFocusChanged(hasFocus)
    if (hasFocus && pendingClipboardPaste) {
      consumePendingClipboardPaste()
    }
  }

  private fun extractSharedText(intent: Intent?) {
    if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
      val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
      if (!shared.isNullOrBlank()) {
        incomingSharedText.value = shared
      }
    }
    when (intent?.getStringExtra(DirectlineWidgetProvider.EXTRA_WIDGET_ACTION)) {
      DirectlineWidgetProvider.ACTION_PASTE_NUMBER -> {
        intent.removeExtra(DirectlineWidgetProvider.EXTRA_WIDGET_ACTION)
        pendingClipboardPaste = true
        if (hasWindowFocus()) {
          consumePendingClipboardPaste()
        }
      }

      DirectlineWidgetProvider.ACTION_OPEN_TEMPLATES -> {
        intent.removeExtra(DirectlineWidgetProvider.EXTRA_WIDGET_ACTION)
        pendingTabDestination.value = DirectlineTab.TEMPLATES
      }

      DirectlineWidgetProvider.ACTION_NEW_CHAT -> {
        intent.removeExtra(DirectlineWidgetProvider.EXTRA_WIDGET_ACTION)
        pendingTabDestination.value = DirectlineTab.HOME
      }

      DirectlineWidgetProvider.ACTION_LOAD_RECENT -> {
        intent.removeExtra(DirectlineWidgetProvider.EXTRA_WIDGET_ACTION)
        val phone = intent.getStringExtra(DirectlineWidgetProvider.EXTRA_PHONE_NUMBER)
        intent.removeExtra(DirectlineWidgetProvider.EXTRA_PHONE_NUMBER)
        if (!phone.isNullOrBlank()) {
          incomingSharedText.value = phone
        }
      }

      DirectlineWidgetProvider.ACTION_USE_TEMPLATE -> {
        intent.removeExtra(DirectlineWidgetProvider.EXTRA_WIDGET_ACTION)
        val templateContent = intent.getStringExtra(DirectlineWidgetProvider.EXTRA_TEMPLATE_CONTENT)
        intent.removeExtra(DirectlineWidgetProvider.EXTRA_TEMPLATE_CONTENT)
        if (!templateContent.isNullOrBlank()) {
          incomingTemplateText.value = templateContent
        }
      }
    }
  }

  private fun consumePendingClipboardPaste() {
    pendingClipboardPaste = false
    val clipboard = getSystemService(CLIPBOARD_SERVICE) as? ClipboardManager
    val clip = clipboard?.primaryClip
    val text = if (clip != null && clip.itemCount > 0) {
      clip.getItemAt(0)?.coerceToText(this)?.toString()
    } else {
      null
    }
    if (!text.isNullOrBlank()) {
      incomingSharedText.value = text
    }
  }
}
