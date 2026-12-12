package com.example.core.accessibility

import android.content.Context
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class SystemAccessibilityState(
  val reduceMotion: Boolean = false,
  val highTextContrast: Boolean = false,
  val talkBackEnabled: Boolean = false,
  val colorCorrectionOrInversion: Boolean = false,
  val systemFontScale: Float = 1f,
)

class AccessibilitySettingsObserver(context: Context) {

  private val appContext = context.applicationContext
  private val accessibilityManager =
    appContext.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager

  private val _state = MutableStateFlow(readCurrent())
  val state: StateFlow<SystemAccessibilityState> = _state.asStateFlow()

  private val observer =
    object : ContentObserver(Handler(Looper.getMainLooper())) {
      override fun onChange(selfChange: Boolean) {
        _state.value = readCurrent()
      }
    }

  private val touchExplorationListener =
    AccessibilityManager.TouchExplorationStateChangeListener {
      _state.value = readCurrent()
    }

  fun start() {
    _state.value = readCurrent()
    val cr = appContext.contentResolver
    listOf(
        Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE),
        Settings.Secure.getUriFor("high_text_contrast_enabled"),
        Settings.Secure.getUriFor(Settings.Secure.ACCESSIBILITY_DISPLAY_INVERSION_ENABLED),
        Settings.Secure.getUriFor("accessibility_display_daltonizer_enabled"),
      )
      .forEach { uri ->
        runCatching { cr.registerContentObserver(uri, false, observer) }
      }
    runCatching {
      accessibilityManager?.addTouchExplorationStateChangeListener(touchExplorationListener)
    }
  }

  fun stop() {
    runCatching { appContext.contentResolver.unregisterContentObserver(observer) }
    runCatching {
      accessibilityManager?.removeTouchExplorationStateChangeListener(touchExplorationListener)
    }
  }

  fun readCurrent(): SystemAccessibilityState {
    val cr = appContext.contentResolver
    val animScale =
      runCatching {
          Settings.Global.getFloat(cr, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
        }
        .getOrDefault(1f)
    val highContrast =
      runCatching { Settings.Secure.getInt(cr, "high_text_contrast_enabled", 0) == 1 }
        .getOrDefault(false)
    val inversion =
      runCatching {
          Settings.Secure.getInt(cr, Settings.Secure.ACCESSIBILITY_DISPLAY_INVERSION_ENABLED, 0) == 1
        }
        .getOrDefault(false)
    val daltonizer =
      runCatching { Settings.Secure.getInt(cr, "accessibility_display_daltonizer_enabled", 0) == 1 }
        .getOrDefault(false)
    val talkBack = accessibilityManager?.isTouchExplorationEnabled == true
    val fontScale = appContext.resources.configuration.fontScale

    return SystemAccessibilityState(
      reduceMotion = animScale == 0f,
      highTextContrast = highContrast,
      talkBackEnabled = talkBack,
      colorCorrectionOrInversion = inversion || daltonizer,
      systemFontScale = fontScale,
    )
  }
}
