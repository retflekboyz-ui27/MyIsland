package com.example.service.overlay

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.example.service.slot.DynamicIslandEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Accessibility service dedicated strictly to hosting the Dynamic Motion overlay window
 * above the status bar. Screen content retrieval is disabled in accessibility_service_config.xml.
 */
@SuppressLint("AccessibilityPolicy")
class DynamicAccessibilityService : AccessibilityService() {

  private var overlayController: OverlayWindowController? = null
  private val engine: DynamicIslandEngine by lazy { DynamicIslandEngine.get(applicationContext) }

  override fun onServiceConnected() {
    super.onServiceConnected()
    _isConnected.value = true
    overlayController = OverlayWindowController(this, engine).also { it.attach() }
    engine.startSystemEventMonitoring()
    engine.startMediaSessionTracking()
  }

  override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
      val st = engine.slotState.value
      val isExpanded = st.expandedSlot != null || st.isIdleWidgetExpanded || st.isSystemEventExpanded
      val hideEnabled = engine.latestSettings.hideInFullscreenGames
      val isFullscreen =
        if (hideEnabled && !isExpanded) {
          FullscreenGameDetector.isFullscreenOrGame(
            context = applicationContext,
            foregroundPackage = event.packageName?.toString(),
            event = event,
          )
        } else {
          false
        }
      overlayController?.setFullscreenHidden(isFullscreen)
    }
  }

  override fun onInterrupt() {
    // No-op
  }

  override fun onUnbind(intent: Intent?): Boolean {
    _isConnected.value = false
    engine.stopSystemEventMonitoring()
    overlayController?.detach()
    overlayController = null
    return super.onUnbind(intent)
  }

  override fun onDestroy() {
    _isConnected.value = false
    engine.stopSystemEventMonitoring()
    overlayController?.detach()
    overlayController = null
    super.onDestroy()
  }

  companion object {
    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()
  }
}
