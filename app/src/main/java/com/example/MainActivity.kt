package com.example

import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.model.AppLanguage
import com.example.core.model.AppThemeMode
import com.example.service.overlay.ServiceWatchdogWorker
import com.example.ui.navigation.DynamicMotionApp
import com.example.ui.navigation.MainViewModel
import com.example.ui.onboarding.PermissionViewModel
import com.example.ui.theme.DynamicMotionTheme
import java.util.Locale

class MainActivity : ComponentActivity() {

  private val mainViewModel: MainViewModel by viewModels()
  private val permissionViewModel: PermissionViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      val state by mainViewModel.uiState.collectAsStateWithLifecycle()
      val lifecycleOwner = LocalLifecycleOwner.current

      DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
          if (event == Lifecycle.Event.ON_RESUME) {
            permissionViewModel.refreshPermissions()
            mainViewModel.refreshPermissions()
          }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
      }

      LaunchedEffect(state.settings.watchdogEnabled) {
        ServiceWatchdogWorker.syncSchedule(applicationContext, state.settings.watchdogEnabled)
      }

      val isDark =
        when (state.settings.themeMode) {
          AppThemeMode.SYSTEM -> isSystemInDarkTheme()
          AppThemeMode.LIGHT -> false
          AppThemeMode.DARK -> true
        }
      DisposableEffect(isDark) {
        enableEdgeToEdge(
          statusBarStyle =
            if (isDark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
          navigationBarStyle =
            if (isDark) SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
            else SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        onDispose {}
      }

      LocalizedAppContext(language = state.settings.language) {
        DynamicMotionTheme(themeMode = state.settings.themeMode) {
          DynamicMotionApp(
            mainViewModel = mainViewModel,
            permissionViewModel = permissionViewModel,
          )
        }
      }
    }
  }
}

@Composable
private fun LocalizedAppContext(
  language: AppLanguage,
  content: @Composable () -> Unit,
) {
  val baseContext = LocalContext.current
  val localizedContext: Context =
    remember(language, baseContext) {
      val locale = Locale.forLanguageTag(language.tag)
      val config = Configuration(baseContext.resources.configuration).apply { setLocale(locale) }
      val configContext = baseContext.createConfigurationContext(config)
      object : ContextWrapper(baseContext) {
        override fun getResources(): Resources = configContext.resources
      }
    }
  val localizedConfig = localizedContext.resources.configuration

  CompositionLocalProvider(
    LocalContext provides localizedContext,
    LocalConfiguration provides localizedConfig,
  ) {
    content()
  }
}
