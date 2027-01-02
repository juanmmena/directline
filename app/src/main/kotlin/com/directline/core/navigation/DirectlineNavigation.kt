package com.directline.core.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.PermanentDrawerSheet
import androidx.compose.material3.PermanentNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.annotation.StringRes
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.directline.BuildConfig
import com.directline.R
import com.directline.core.ads.AdMobBanner
import com.directline.core.designsystem.DirectlineLogoMark
import com.directline.core.designsystem.DirectlineSpacing
import com.directline.feature.history.HistoryScreen
import com.directline.feature.home.HomeScreen
import com.directline.feature.settings.SettingsScreen
import com.directline.feature.templates.TemplatesScreen
import kotlinx.coroutines.launch

enum class DirectlineTab(
  val route: String,
  @param:StringRes val labelRes: Int,
  val icon: ImageVector,
) {
  HOME("home", R.string.nav_direct_chat, Icons.AutoMirrored.Filled.Send),
  TEMPLATES("templates", R.string.nav_templates, Icons.Default.Bookmark),
  HISTORY("history", R.string.nav_history, Icons.Default.History),
  SETTINGS("settings", R.string.nav_settings, Icons.Default.Settings),
}

@Composable
fun DirectlineApp(
  incomingSharedText: String?,
  onConsumeSharedText: () -> Unit,
  incomingTemplateText: String? = null,
  onConsumeIncomingTemplate: () -> Unit = {},
  pendingTab: DirectlineTab? = null,
  onConsumePendingTab: () -> Unit = {},
  onBeforeWhatsAppLaunch: (proceed: () -> Unit) -> Unit,
) {
  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentDestination = navBackStackEntry?.destination
  val snackbarHostState = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()
  var pendingTemplateMessage by remember { mutableStateOf<String?>(null) }

  fun navigateToTab(tab: DirectlineTab) {
    navController.navigate(tab.route) {
      popUpTo(navController.graph.findStartDestination().id) {
        saveState = true
      }
      launchSingleTop = true
      restoreState = true
    }
  }

  val showSnackbar: (String) -> Unit = remember(snackbarHostState, scope) {
    { message ->
      scope.launch {
        snackbarHostState.currentSnackbarData?.dismiss()
        snackbarHostState.showSnackbar(message)
      }
    }
  }

  LaunchedEffect(incomingSharedText) {
    if (!incomingSharedText.isNullOrBlank()) {
      navigateToTab(DirectlineTab.HOME)
    }
  }

  LaunchedEffect(incomingTemplateText) {
    if (!incomingTemplateText.isNullOrBlank()) {
      pendingTemplateMessage = incomingTemplateText
      onConsumeIncomingTemplate()
      navigateToTab(DirectlineTab.HOME)
    }
  }

  LaunchedEffect(pendingTab) {
    if (pendingTab != null) {
      navigateToTab(pendingTab)
      onConsumePendingTab()
    }
  }

  val contentScaffold: @Composable (showBottomBar: Boolean, modifier: Modifier) -> Unit =
    { showBottomBar, modifier ->
      Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        bottomBar = {
          Column(modifier = Modifier.fillMaxWidth()) {
            if (BuildConfig.ADS_ENABLED) {
              AdMobBanner(
                modifier = if (showBottomBar) Modifier else Modifier.navigationBarsPadding(),
              )
            }
            if (showBottomBar) {
              NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
              ) {
                DirectlineTab.entries.forEach { tab ->
                  val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                  NavigationBarItem(
                    selected = selected,
                    onClick = { navigateToTab(tab) },
                    icon = { Icon(tab.icon, contentDescription = null) },
                    label = {
                      Text(
                        text = stringResource(tab.labelRes),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    },
                    colors = NavigationBarItemDefaults.colors(
                      selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                      selectedTextColor = MaterialTheme.colorScheme.primary,
                      indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                      unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                      unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
                  )
                }
              }
            }
          }
        },
      ) { innerPadding ->
        NavHost(
          navController = navController,
          startDestination = DirectlineTab.HOME.route,
          modifier = Modifier
            .padding(innerPadding)
            .consumeWindowInsets(innerPadding),
        ) {
          composable(DirectlineTab.HOME.route) {
            HomeScreen(
              incomingSharedText = incomingSharedText,
              onConsumeSharedText = onConsumeSharedText,
              pendingTemplateMessage = pendingTemplateMessage,
              onConsumePendingTemplate = { pendingTemplateMessage = null },
              onNavigateToHistory = { navigateToTab(DirectlineTab.HISTORY) },
              onBeforeWhatsAppLaunch = onBeforeWhatsAppLaunch,
              onShowSnackbar = showSnackbar,
            )
          }
          composable(DirectlineTab.TEMPLATES.route) {
            TemplatesScreen(
              onUseTemplateInLauncher = { renderedMessage ->
                pendingTemplateMessage = renderedMessage
                navigateToTab(DirectlineTab.HOME)
              },
              onShowSnackbar = showSnackbar,
            )
          }
          composable(DirectlineTab.HISTORY.route) {
            HistoryScreen(
              onBeforeWhatsAppLaunch = onBeforeWhatsAppLaunch,
              onShowSnackbar = showSnackbar,
            )
          }
          composable(DirectlineTab.SETTINGS.route) {
            SettingsScreen(onShowSnackbar = showSnackbar)
          }
        }
      }
    }

  BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
    when {
      maxWidth >= 840.dp -> {
        PermanentNavigationDrawer(
          drawerContent = {
            PermanentDrawerSheet(modifier = Modifier.width(240.dp)) {
              Column(
                modifier = Modifier
                  .fillMaxSize()
                  .verticalScroll(rememberScrollState()),
              ) {
                Row(
                  modifier = Modifier.padding(DirectlineSpacing.md),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  DirectlineLogoMark(size = 36.dp)
                  Text("Directline", style = MaterialTheme.typography.titleLarge)
                }
                Spacer(modifier = Modifier.height(DirectlineSpacing.sm))
                DirectlineTab.entries.forEach { tab ->
                  val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                  NavigationDrawerItem(
                    selected = selected,
                    onClick = { navigateToTab(tab) },
                    icon = { Icon(tab.icon, contentDescription = null) },
                    label = {
                      Text(
                        text = stringResource(tab.labelRes),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                  )
                }
              }
            }
          },
        ) {
          contentScaffold(false, Modifier.fillMaxSize())
        }
      }

      maxWidth >= 600.dp -> {
        Row(modifier = Modifier.fillMaxSize()) {
          NavigationRail(
            header = {
              DirectlineLogoMark(
                size = 36.dp,
                modifier = Modifier.padding(vertical = 8.dp),
              )
            },
          ) {
            DirectlineTab.entries.forEach { tab ->
              val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
              NavigationRailItem(
                selected = selected,
                onClick = { navigateToTab(tab) },
                icon = { Icon(tab.icon, contentDescription = null) },
                label = {
                  Text(
                    text = stringResource(tab.labelRes),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                },
                colors = NavigationRailItemDefaults.colors(
                  selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                  selectedTextColor = MaterialTheme.colorScheme.primary,
                  indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                  unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                  unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ),
              )
            }
          }
          contentScaffold(false, Modifier.weight(1f))
        }
      }

      else -> {
        contentScaffold(true, Modifier.fillMaxSize())
      }
    }
  }
}
