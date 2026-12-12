package com.example.core.permissions

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.service.notification.DynamicNotificationListenerService
import com.example.service.overlay.DynamicAccessibilityService

data class PermissionStatus(
  val notificationListenerGranted: Boolean = false,
  val accessibilityGranted: Boolean = false,
  val postNotificationsGranted: Boolean = false,
  val ignoreBatteryOptimizations: Boolean = false,
  val overlayFallbackGranted: Boolean = false,
  val listenerBound: Boolean = false,
  val accessibilityBound: Boolean = false,
) {
  val allCoreGranted: Boolean
    get() = notificationListenerGranted && accessibilityGranted

  val allRecommendedGranted: Boolean
    get() = allCoreGranted && postNotificationsGranted && ignoreBatteryOptimizations
}

object PermissionChecker {

  fun inspect(
    context: Context,
    listenerBound: Boolean,
    accessibilityBound: Boolean,
  ): PermissionStatus {
    val appContext = context.applicationContext
    return PermissionStatus(
      notificationListenerGranted = isNotificationListenerGranted(appContext),
      accessibilityGranted = isAccessibilityServiceGranted(appContext),
      postNotificationsGranted = isPostNotificationsGranted(appContext),
      ignoreBatteryOptimizations = isIgnoringBatteryOptimizations(appContext),
      overlayFallbackGranted = Settings.canDrawOverlays(appContext),
      listenerBound = listenerBound,
      accessibilityBound = accessibilityBound,
    )
  }

  fun isNotificationListenerGranted(context: Context): Boolean {
    val enabledPackages = NotificationManagerCompat.getEnabledListenerPackages(context)
    if (enabledPackages.contains(context.packageName)) return true

    val componentName =
      ComponentName(context, DynamicNotificationListenerService::class.java).flattenToString()
    val flat =
      Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        .orEmpty()
    return flat.split(':').any {
      it.equals(componentName, ignoreCase = true) ||
        it.contains(DynamicNotificationListenerService::class.java.simpleName)
    }
  }

  fun isAccessibilityServiceGranted(context: Context): Boolean {
    val manager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
    val enabledList =
      manager?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        .orEmpty()
    val serviceMatch =
      enabledList.any { info ->
        val si = info.resolveInfo?.serviceInfo
        si != null &&
          si.packageName == context.packageName &&
          si.name == DynamicAccessibilityService::class.java.name
      }
    if (serviceMatch) return true

    val component =
      ComponentName(context, DynamicAccessibilityService::class.java).flattenToString()
    val enabledSetting =
      Settings.Secure.getString(
          context.contentResolver,
          Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        )
        .orEmpty()
    return enabledSetting.split(':').any { it.equals(component, ignoreCase = true) }
  }

  fun isPostNotificationsGranted(context: Context): Boolean {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
    return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
      PackageManager.PERMISSION_GRANTED
  }

  fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
    return pm.isIgnoringBatteryOptimizations(context.packageName)
  }

  fun notificationListenerSettingsIntent(context: Context): Intent {
    val direct =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).apply {
          putExtra(
            Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
            ComponentName(context, DynamicNotificationListenerService::class.java).flattenToString(),
          )
        }
      } else {
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
      }
    return if (direct.resolveActivity(context.packageManager) != null) {
      direct
    } else {
      Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    }
  }

  fun accessibilitySettingsIntent(): Intent {
    return Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
  }

  fun appInfoSettingsIntent(context: Context): Intent {
    return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
      data = Uri.fromParts("package", context.packageName, null)
    }
  }

  @SuppressLint("BatteryLife")
  fun batteryOptimizationIntent(context: Context): Intent {
    val direct =
      Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
        data = Uri.fromParts("package", context.packageName, null)
      }
    return if (direct.resolveActivity(context.packageManager) != null) {
      direct
    } else {
      Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
    }
  }

  fun overlaySettingsIntent(context: Context): Intent {
    val direct =
      Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION).apply {
        data = Uri.fromParts("package", context.packageName, null)
      }
    return if (direct.resolveActivity(context.packageManager) != null) {
      direct
    } else {
      appInfoSettingsIntent(context)
    }
  }

  fun launchSafely(context: Context, intent: Intent): Boolean {
    return runCatching {
        val activity = generateSequence(context) { (it as? android.content.ContextWrapper)?.baseContext }
          .filterIsInstance<android.app.Activity>()
          .firstOrNull()
        val safeIntent =
          Intent(intent).apply {
            if (activity == null) {
              addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
          }
        (activity ?: context).startActivity(safeIntent)
        true
      }
      .getOrDefault(false)
  }
}
