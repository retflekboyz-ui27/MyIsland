package com.example.core.idle

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.BatteryManager
import android.os.SystemClock
import com.example.core.permissions.PermissionChecker
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class BatterySnapshot(
  val levelPercent: Int = 100,
  val isCharging: Boolean = false,
)

data class StopwatchState(
  val running: Boolean = false,
  val accumulatedMs: Long = 0L,
  val startedElapsedMs: Long = 0L,
) {
  fun currentElapsedMs(nowElapsedMs: Long = SystemClock.elapsedRealtime()): Long {
    return if (running) accumulatedMs + (nowElapsedMs - startedElapsedMs).coerceAtLeast(0L)
    else accumulatedMs
  }
}

object IdleWidgetManager {
  private val _stopwatch = MutableStateFlow(StopwatchState())
  val stopwatch: StateFlow<StopwatchState> = _stopwatch.asStateFlow()

  private val _torchEnabled = MutableStateFlow(false)
  val torchEnabled: StateFlow<Boolean> = _torchEnabled.asStateFlow()

  fun readBattery(context: Context): BatterySnapshot {
    val intent =
      runCatching {
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
      }.getOrNull()

    val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
    val pct =
      if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt().coerceIn(0, 100)
      else {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.coerceIn(0, 100) ?: 100
      }

    val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val charging =
      status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL
    return BatterySnapshot(levelPercent = pct, isCharging = charging)
  }

  fun currentTimeString(): String =
    SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

  fun currentShortDateString(): String =
    SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date())

  fun toggleStopwatch() {
    val now = SystemClock.elapsedRealtime()
    _stopwatch.update { cur ->
      if (cur.running) {
        cur.copy(
          running = false,
          accumulatedMs = cur.accumulatedMs + (now - cur.startedElapsedMs).coerceAtLeast(0L),
        )
      } else {
        cur.copy(running = true, startedElapsedMs = now)
      }
    }
  }

  fun resetStopwatch() {
    _stopwatch.value = StopwatchState()
  }

  fun toggleTorch(context: Context): Boolean {
    val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return false
    val next = !_torchEnabled.value
    val toggled =
      runCatching {
        val backCameraId =
          cm.cameraIdList.firstOrNull { id ->
            val chars = cm.getCameraCharacteristics(id)
            val flash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            val facing = chars.get(CameraCharacteristics.LENS_FACING)
            flash && facing == CameraCharacteristics.LENS_FACING_BACK
          } ?: cm.cameraIdList.firstOrNull()
        if (backCameraId != null) {
          cm.setTorchMode(backCameraId, next)
          _torchEnabled.value = next
          true
        } else {
          false
        }
      }.getOrDefault(false)
    return toggled
  }

  fun launchShortcutApp(context: Context, packageName: String) {
    val targetPkg = packageName.takeIf { it.isNotBlank() } ?: return
    val intent = context.packageManager.getLaunchIntentForPackage(targetPkg) ?: return
    PermissionChecker.launchSafely(context, intent)
  }
}
