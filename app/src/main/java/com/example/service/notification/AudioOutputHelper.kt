package com.example.service.notification

import android.content.Context
import android.content.Intent
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.provider.Settings
import com.example.core.permissions.PermissionChecker

object AudioOutputHelper {

  fun getActiveOutputLabel(context: Context): String {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return "Speaker"
    val outputs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
    val bluetooth =
      outputs.firstOrNull {
        it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
          (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            (it.type == AudioDeviceInfo.TYPE_BLE_HEADSET ||
              it.type == AudioDeviceInfo.TYPE_BLE_SPEAKER))
      }
    if (bluetooth != null) {
      return bluetooth.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Bluetooth"
    }
    val wired =
      outputs.firstOrNull {
        it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
          it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
          it.type == AudioDeviceInfo.TYPE_USB_HEADSET
      }
    if (wired != null) {
      return wired.productName?.toString()?.takeIf { it.isNotBlank() } ?: "Headset"
    }
    return "Speaker"
  }

  fun openSystemOutputSwitcher(context: Context) {
    val intent =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        Intent(Settings.Panel.ACTION_VOLUME)
      } else {
        Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
      }
    if (!PermissionChecker.launchSafely(context, intent)) {
      PermissionChecker.launchSafely(context, Intent(Settings.ACTION_SOUND_SETTINGS))
    }
  }
}
