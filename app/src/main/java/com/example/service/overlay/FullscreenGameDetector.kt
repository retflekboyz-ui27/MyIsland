package com.example.service.overlay

import android.content.Context
import android.os.Build
import android.view.WindowInsets
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent

object FullscreenGameDetector {

  private val KNOWN_GAME_PACKAGES =
    setOf(
      "com.mobile.legends",
      "com.tencent.ig",
      "com.pubg.imobile",
      "com.dts.freefireth",
      "com.dts.freefiremax",
      "com.roblox.client",
      "com.miHoYo.GenshinImpact",
      "com.HoYoverse.hkrpgoversea",
      "com.activision.callofduty.shooter",
      "com.mojang.minecraftpe",
    )

  fun isFullscreenOrGame(
    context: Context,
    foregroundPackage: String?,
    event: AccessibilityEvent? = null,
  ): Boolean {
    if (foregroundPackage != null && foregroundPackage in KNOWN_GAME_PACKAGES) {
      return true
    }
    if (event != null && event.isFullScreen) {
      val pkg = event.packageName?.toString().orEmpty()
      if (pkg.isNotEmpty() && pkg != context.packageName && pkg != "com.android.systemui") {
        // Distinguish landscape/immersive fullscreen from normal launcher/activities
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
        if (wm != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
          val metrics = wm.currentWindowMetrics
          val bounds = metrics.bounds
          val isLandscape = bounds.width() > bounds.height()
          val statusHidden = !metrics.windowInsets.isVisible(WindowInsets.Type.statusBars())
          if (isLandscape || statusHidden) return true
        }
      }
    }
    return false
  }
}
