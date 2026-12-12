package com.example.core.accessibility

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.util.DisplayMetrics
import android.view.WindowManager

data class CutoutMetrics(
  val screenWidthDp: Float = 380f,
  val statusBarHeightDp: Float = 32f,
  val hasCutout: Boolean = true,
  val cutoutWidthDp: Float = 28f,
  val cutoutHeightDp: Float = 28f,
  val cutoutCenterOffsetXDp: Float = 0f,
)

object DisplayCutoutHelper {

  fun inspect(context: Context, fallbackCutoutWidthDp: Float = 32f): CutoutMetrics {
    val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
    val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
    val statusBarPx = readStatusBarHeightPx(context)

    if (wm != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val metrics = wm.currentWindowMetrics
      val bounds = metrics.bounds
      val widthPx = bounds.width().coerceAtLeast(1)
      val cutout = metrics.windowInsets.displayCutout
      val topRect = cutout?.boundingRectTop
      val hasCutout = topRect != null && !topRect.isEmpty
      val cutoutW =
        if (hasCutout && topRect != null) (topRect.width() / density).coerceIn(18f, 120f)
        else fallbackCutoutWidthDp
      val cutoutH =
        if (hasCutout && topRect != null) (topRect.height() / density).coerceIn(18f, 48f)
        else 28f
      val centerOffsetPx =
        if (hasCutout && topRect != null) (topRect.centerX() - widthPx / 2f) else 0f

      return CutoutMetrics(
        screenWidthDp = widthPx / density,
        statusBarHeightDp = (statusBarPx / density).coerceIn(24f, 56f),
        hasCutout = hasCutout,
        cutoutWidthDp = cutoutW,
        cutoutHeightDp = cutoutH,
        cutoutCenterOffsetXDp = centerOffsetPx / density,
      )
    }

    @Suppress("DEPRECATION")
    val dm = DisplayMetrics().also { wm?.defaultDisplay?.getRealMetrics(it) }
    val widthPx = if (dm.widthPixels > 0) dm.widthPixels else context.resources.displayMetrics.widthPixels
    return CutoutMetrics(
      screenWidthDp = (widthPx / density).coerceAtLeast(320f),
      statusBarHeightDp = (statusBarPx / density).coerceIn(24f, 56f),
      hasCutout = true,
      cutoutWidthDp = fallbackCutoutWidthDp,
      cutoutHeightDp = 28f,
      cutoutCenterOffsetXDp = 0f,
    )
  }

  @SuppressLint("InternalInsetResource", "DiscouragedApi")
  private fun readStatusBarHeightPx(context: Context): Int {
    val id = context.resources.getIdentifier("status_bar_height", "dimen", "android")
    return if (id > 0) context.resources.getDimensionPixelSize(id) else (28 * context.resources.displayMetrics.density).toInt()
  }
}
