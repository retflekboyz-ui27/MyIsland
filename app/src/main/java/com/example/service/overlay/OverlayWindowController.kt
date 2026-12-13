package com.example.service.overlay

import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.KeyEvent
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.core.accessibility.CutoutMetrics
import com.example.core.accessibility.DisplayCutoutHelper
import com.example.core.model.IdleMode
import com.example.core.model.IslandSettings
import com.example.service.slot.DynamicIslandEngine
import com.example.ui.island.IslandHost
import com.example.ui.theme.DynamicMotionTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class OverlayWindowController(
  private val serviceContext: Context,
  private val engine: DynamicIslandEngine,
) {

  private val windowManager =
    serviceContext.getSystemService(Context.WINDOW_SERVICE) as WindowManager
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private var lifecycleOwner: OverlayLifecycleOwner? = null
  private var containerView: FrameLayout? = null
  private var cutoutMetrics: CutoutMetrics = DisplayCutoutHelper.inspect(serviceContext)

  private val fullscreenHiddenFlow = MutableStateFlow(false)
  private val inputFocusRequestedFlow = MutableStateFlow(false)

  private var isAttached = false

  fun attach() {
    if (isAttached) return
    cutoutMetrics = DisplayCutoutHelper.inspect(serviceContext, engine.latestSettings.cutoutWidthDp)

    val owner = OverlayLifecycleOwner().also { it.onCreate() }
    lifecycleOwner = owner

    val rootContainer =
      object : FrameLayout(serviceContext) {
        override fun dispatchKeyEvent(event: KeyEvent): Boolean {
          val st = engine.slotState.value
          if (event.keyCode == KeyEvent.KEYCODE_BACK &&
            event.action == KeyEvent.ACTION_UP &&
            (st.expandedSlot != null || st.isIdleWidgetExpanded)
          ) {
            inputFocusRequestedFlow.value = false
            engine.closeExpanded()
            return true
          }
          return super.dispatchKeyEvent(event)
        }
      }

    rootContainer.setViewTreeLifecycleOwner(owner)
    rootContainer.setViewTreeSavedStateRegistryOwner(owner)
    rootContainer.setViewTreeViewModelStoreOwner(owner)

    val composeView =
      ComposeView(serviceContext).apply {
        setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
        setContent {
          val slotState by engine.slotState.collectAsStateWithLifecycle()
          val settings by engine.settingsRepository.settingsFlow.collectAsStateWithLifecycle(
            initialValue = engine.latestSettings
          )
          val accessibility by engine.accessibilityState.collectAsStateWithLifecycle()
          val hiddenByFullscreen by fullscreenHiddenFlow.collectAsStateWithLifecycle()

          val isExpanded = slotState.expandedSlot != null || slotState.isIdleWidgetExpanded

          if (!hiddenByFullscreen) {
            DynamicMotionTheme(themeMode = settings.themeMode) {
              IslandHost(
                slotState = slotState,
                settings = settings,
                cutout = cutoutMetrics,
                accessibility = accessibility,
                onOpenSlot = engine::openSlot,
                onCloseExpanded = {
                  inputFocusRequestedFlow.value = false
                  engine.closeExpanded()
                },
                onDismissSlot = engine::dismissSlot,
                onSwitchNextSlot = engine::switchToNextSlot,
                onIdleWidgetClick = engine::onIdleWidgetClick,
                onOpenApp = engine::openNotificationApp,
                onSendReply = engine::sendReply,
                onMarkAsRead = engine::markAsRead,
                onMute = engine::mute,
                onExecuteAction = engine::executeAction,
                onPlayPauseMedia = engine::playPauseMedia,
                onSkipPrevMedia = engine::skipPrevMedia,
                onSkipNextMedia = engine::skipNextMedia,
                onSeekMedia = engine::seekMedia,
                onOpenOutputSwitcher = engine::openAudioOutputSwitcher,
                onInputFocusChanged = { focused -> inputFocusRequestedFlow.value = focused },
                topBasePadding =
                  if (isExpanded) {
                    Dp(((cutoutMetrics.statusBarHeightDp - settings.capsuleHeightDp) / 2f).coerceAtLeast(6f))
                  } else {
                    Dp(0f)
                  },
                showOutsideScrim = isExpanded,
                fillScreen = isExpanded,
                applyCapsuleOffsetsInCompose = isExpanded,
              )
            }
          }
        }
      }

    rootContainer.addView(composeView)
    containerView = rootContainer

    val initialParams =
      buildLayoutParams(
        expanded = false,
        focusableForInput = false,
        visible = false,
        touchable = false,
        settings = engine.latestSettings,
      )
    runCatching {
      windowManager.addView(rootContainer, initialParams)
      isAttached = true
    }

    scope.launch {
      combine(
        engine.slotState,
        engine.settingsRepository.settingsFlow,
        fullscreenHiddenFlow,
        inputFocusRequestedFlow,
      ) { state, settings, hiddenFullscreen, inputFocused ->
        val expanded = state.expandedSlot != null || state.isIdleWidgetExpanded
        val shouldShow = state.hasAnySlot || settings.idleMode != IdleMode.HIDDEN
        val touchable =
          expanded || state.hasAnySlot || settings.idleMode == IdleMode.WIDGET_CAPSULE
        WindowUpdateSpec(expanded, shouldShow, hiddenFullscreen, inputFocused, touchable, settings)
      }.collectLatest { spec ->
        cutoutMetrics = DisplayCutoutHelper.inspect(serviceContext, spec.settings.cutoutWidthDp)
        val visible = spec.shouldShow && !spec.hiddenFullscreen
        updateWindowLayout(
          expanded = spec.expanded,
          focusableForInput = spec.expanded && spec.inputFocused,
          visible = visible,
          touchable = visible && spec.touchable,
          settings = spec.settings,
        )
      }
    }
  }

  fun setFullscreenHidden(hidden: Boolean) {
    fullscreenHiddenFlow.value = hidden
  }

  fun detach() {
    scope.cancel()
    containerView?.let { view ->
      if (isAttached) {
        runCatching { windowManager.removeViewImmediate(view) }
      }
    }
    isAttached = false
    containerView = null
    lifecycleOwner?.onDestroy()
    lifecycleOwner = null
  }

  private fun updateWindowLayout(
    expanded: Boolean,
    focusableForInput: Boolean,
    visible: Boolean,
    touchable: Boolean,
    settings: IslandSettings,
  ) {
    val view = containerView ?: return
    if (!isAttached) return
    val params = buildLayoutParams(expanded, focusableForInput, visible, touchable, settings)
    runCatching { windowManager.updateViewLayout(view, params) }
  }

  private fun buildLayoutParams(
    expanded: Boolean,
    focusableForInput: Boolean,
    visible: Boolean,
    touchable: Boolean,
    settings: IslandSettings,
  ): WindowManager.LayoutParams {
    val density = serviceContext.resources.displayMetrics.density.coerceAtLeast(1f)
    val baseFlags =
      WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
        WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
        WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL

    val touchAndFocusFlags =
      when {
        !visible || !touchable ->
          baseFlags or
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        expanded && focusableForInput -> baseFlags
        else -> baseFlags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
      }

    val blurFlag =
      if (expanded && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
        !settings.forceHighContrastSolid &&
        settings.panelBlurRadiusDp > 0f &&
        windowManager.isCrossWindowBlurEnabled
      ) {
        WindowManager.LayoutParams.FLAG_BLUR_BEHIND
      } else {
        0
      }

    val width =
      if (!visible) 0
      else if (expanded) WindowManager.LayoutParams.MATCH_PARENT
      else WindowManager.LayoutParams.WRAP_CONTENT

    val height =
      if (!visible) 0
      else if (expanded) WindowManager.LayoutParams.MATCH_PARENT
      else WindowManager.LayoutParams.WRAP_CONTENT

    val collapsedTopDp =
      ((cutoutMetrics.statusBarHeightDp - settings.capsuleHeightDp) / 2f).coerceAtLeast(6f) +
        settings.capsuleStatusBarOffsetDp +
        settings.offsetYDp

    return WindowManager.LayoutParams(
      width,
      height,
      WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
      touchAndFocusFlags or blurFlag,
      PixelFormat.TRANSLUCENT,
    ).apply {
      gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
      if (expanded || !visible) {
        x = 0
        y = 0
      } else {
        // Strictly constrain collapsed capsule window to the centered capsule bounds below the top bezel
        // so Control Center & Notification Shade pull-down gestures on left/right/top edge are NEVER blocked.
        x = ((cutoutMetrics.cutoutCenterOffsetXDp + settings.offsetXDp) * density).toInt()
        y = (collapsedTopDp.coerceAtLeast(4f) * density).toInt()
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        layoutInDisplayCutoutMode =
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
          } else {
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
          }
      }
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && (blurFlag != 0)) {
        blurBehindRadius = (settings.panelBlurRadiusDp * density * 0.45f).toInt().coerceIn(0, 60)
      }
      softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
    }
  }

  private data class WindowUpdateSpec(
    val expanded: Boolean,
    val shouldShow: Boolean,
    val hiddenFullscreen: Boolean,
    val inputFocused: Boolean,
    val touchable: Boolean,
    val settings: IslandSettings,
  )
}
