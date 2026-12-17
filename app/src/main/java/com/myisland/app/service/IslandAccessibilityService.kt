package com.myisland.app.service

import android.accessibilityservice.AccessibilityService
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.myisland.app.core.Hub
import com.myisland.app.core.PAD_Y
import com.myisland.app.core.SystemEvents
import com.myisland.app.data.Cfg
import com.myisland.app.data.Store
import com.myisland.app.ui.IslandCanvas
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

private class OverlayOwner : LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {
    private val registry = LifecycleRegistry(this)
    private val ssc = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = registry
    override val savedStateRegistry: SavedStateRegistry get() = ssc.savedStateRegistry
    override val viewModelStore = ViewModelStore()
    fun start() { ssc.performRestore(null); registry.currentState = Lifecycle.State.RESUMED }
    fun stop() { registry.currentState = Lifecycle.State.DESTROYED; viewModelStore.clear() }
}

/**
 * Menggambar island sebagai jendela overlay kecil (hanya selebar island) agar gestur sistem
 * seperti menarik control center dari atas tidak terhalang. Saat panel terbuka ada satu lapisan
 * penangkap ketukan yang dimulai DI BAWAH status bar.
 */
class IslandAccessibilityService : AccessibilityService() {
    private val owner = OverlayOwner()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private lateinit var wm: WindowManager
    private var island: ComposeView? = null
    private var islandLp: WindowManager.LayoutParams? = null
    private var catcher: View? = null
    private var catcherLp: WindowManager.LayoutParams? = null
    private var hideJob: Job? = null
    private var panelOpen = false

    override fun onServiceConnected() {
        super.onServiceConnected()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager
        owner.start()
        SystemEvents.register(this)

        scope.launch {
            combine(Store.cfg, snapshotFlow { Hub.model.events.isNotEmpty() }) { c, has ->
                c.enabled && (has || c.idleMode == "widget")
            }.distinctUntilChanged().collect { show -> if (show) showIsland() else scheduleHide() }
        }
        scope.launch {
            snapshotFlow { Hub.model.openId != null }.distinctUntilChanged().collect { open ->
                panelOpen = open
                catcherLp?.let { lp ->
                    lp.flags = if (open) lp.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
                    else lp.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                    catcher?.let { v -> if (v.isAttachedToWindow) wm.updateViewLayout(v, lp) }
                }
                updateIslandWindow(Store.cfg.value)
            }
        }
        scope.launch { Store.cfg.collect { updateIslandWindow(it) } }
    }

    private fun statusBarDp(): Float {
        val id = resources.getIdentifier("status_bar_height", "dimen", "android")
        val px = if (id > 0) resources.getDimensionPixelSize(id) else (24 * resources.displayMetrics.density).toInt()
        return px / resources.displayMetrics.density
    }

    private fun dp(v: Float) = (v * resources.displayMetrics.density).toInt()

    private fun showIsland() {
        hideJob?.cancel()
        if (island != null) return
        val dm = resources.displayMetrics

        // lapisan penangkap ketukan di luar panel (dimulai di bawah status bar), ditambah PERTAMA agar berada di bawah island
        val v = View(this)
        v.setOnTouchListener { _, e -> if (e.action == MotionEvent.ACTION_DOWN) Hub.model.close(); true }
        val clp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, dm.heightPixels - dp(statusBarDp()),
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                (if (panelOpen) 0 else WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE),
            PixelFormat.TRANSPARENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 0; y = dp(statusBarDp()) }
        try { wm.addView(v, clp) } catch (e: Exception) { return }
        catcher = v; catcherLp = clp

        val cv = ComposeView(this).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent { OverlayContent() }
        }
        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            if (Build.VERSION.SDK_INT >= 28) layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        islandLp = lp
        island = cv
        updateIslandWindow(Store.cfg.value, attach = true)
    }

    private fun updateIslandWindow(c: Cfg, attach: Boolean = false) {
        val v = island ?: return
        val lp = islandLp ?: return
        val sb = statusBarDp()
        val originY = (sb - c.capH * c.capScale) / 2f + c.capY
        lp.x = dp(c.capX)
        lp.y = dp(originY - PAD_Y).coerceAtLeast(0)
        if (Build.VERSION.SDK_INT >= 31 && panelOpen && c.glassOn && c.glassBlur > 0 && wm.isCrossWindowBlurEnabled) {
            lp.flags = lp.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            lp.blurBehindRadius = dp(c.glassBlur)
        } else if (Build.VERSION.SDK_INT >= 31) {
            lp.flags = lp.flags and WindowManager.LayoutParams.FLAG_BLUR_BEHIND.inv()
            lp.blurBehindRadius = 0
        }
        try {
            if (attach || !v.isAttachedToWindow) wm.addView(v, lp) else wm.updateViewLayout(v, lp)
        } catch (_: Exception) { }
    }

    /** Beri waktu animasi menutup, lalu lepas jendela sepenuhnya (idle "hilang total"). */
    private fun scheduleHide() {
        hideJob?.cancel()
        hideJob = scope.launch {
            delay(700)
            removeWindows()
        }
    }

    private fun removeWindows() {
        island?.let { v ->
            try { v.disposeComposition() } catch (_: Exception) { }
            try { wm.removeViewImmediate(v) } catch (_: Exception) { }
        }
        catcher?.let { try { wm.removeViewImmediate(it) } catch (_: Exception) { } }
        island = null; islandLp = null; catcher = null; catcherLp = null
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        Hub.configVersion++
        updateIslandWindow(Store.cfg.value)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) { /* tidak dipakai */ }
    override fun onInterrupt() { }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        SystemEvents.unregister(this)
        removeWindows()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        SystemEvents.unregister(this)
        removeWindows()
        owner.stop()
        scope.cancel()
        super.onDestroy()
    }

    @Composable
    private fun OverlayContent() {
        val cfg by Store.cfg.collectAsState()
        @Suppress("UNUSED_VARIABLE") val tick = Hub.configVersion
        val dm = resources.displayMetrics
        MaterialTheme(colorScheme = darkColorScheme()) {
            IslandCanvas(
                model = Hub.model, cfg = cfg, screenW = dm.widthPixels / dm.density,
                sbH = statusBarDp(), showLens = false, live = true
            )
        }
    }
}
