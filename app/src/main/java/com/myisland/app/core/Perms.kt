package com.myisland.app.core

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.myisland.app.service.IslandAccessibilityService

object Perms {
    fun listenerEnabled(c: Context) = NotificationManagerCompat.getEnabledListenerPackages(c).contains(c.packageName)

    fun accessibilityEnabled(c: Context): Boolean {
        val me = ComponentName(c, IslandAccessibilityService::class.java).flattenToString()
        val s = Settings.Secure.getString(c.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        return s.split(':').any { it.equals(me, true) }
    }

    fun postNotifGranted(c: Context) =
        Build.VERSION.SDK_INT < 33 || ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun batteryIgnored(c: Context) = c.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(c.packageName)

    fun allOk(c: Context) = listenerEnabled(c) && accessibilityEnabled(c)

    private fun newTask(i: Intent) = i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun openListener(c: Context) = c.startActivity(newTask(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)))
    fun openAccessibility(c: Context) = c.startActivity(newTask(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)))
    fun openAppDetails(c: Context) = c.startActivity(newTask(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + c.packageName))))
    fun requestBattery(c: Context) = try {
        c.startActivity(newTask(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + c.packageName))))
    } catch (e: Exception) {
        c.startActivity(newTask(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)))
    }
}
