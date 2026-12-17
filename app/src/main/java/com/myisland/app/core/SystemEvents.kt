package com.myisland.app.core

import android.app.NotificationManager
import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.os.BatteryManager
import androidx.core.content.ContextCompat

/** Peristiwa sistem (charging, kunci layar, Wi-Fi, hotspot, DND, mode pesawat, dll) dibaca lewat broadcast. */
object SystemEvents {
    private var receiver: BroadcastReceiver? = null

    fun register(ctx: Context) {
        if (receiver != null) return
        val app = ctx.applicationContext
        val r = object : BroadcastReceiver() {
            override fun onReceive(c: Context, i: Intent) { handle(app, i) }
        }
        val f = IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
            addAction(Intent.ACTION_BATTERY_LOW)
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction("android.net.wifi.WIFI_AP_STATE_CHANGED")
            addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
            addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
        }
        ContextCompat.registerReceiver(app, r, f, ContextCompat.RECEIVER_NOT_EXPORTED)
        receiver = r
    }

    fun unregister(ctx: Context) {
        receiver?.let { try { ctx.applicationContext.unregisterReceiver(it) } catch (_: Exception) { } }
        receiver = null
    }

    private fun batteryPct(ctx: Context): Int {
        val i = ctx.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return -1
        val level = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
        return if (level < 0) -1 else level * 100 / scale
    }

    private fun handle(ctx: Context, i: Intent) {
        when (i.action) {
            Intent.ACTION_POWER_CONNECTED -> Hub.postSystem(Sys.CHARGING, "Mengisi daya", batteryPct(ctx).let { if (it >= 0) "$it%" else "" })
            Intent.ACTION_USER_PRESENT -> Hub.postSystem(Sys.UNLOCK, "Terbuka")
            Intent.ACTION_BATTERY_LOW -> Hub.postSystem(Sys.LOW_BATTERY, "Baterai lemah", batteryPct(ctx).let { if (it >= 0) "$it%" else "" })
            Intent.ACTION_AIRPLANE_MODE_CHANGED -> {
                val on = i.getBooleanExtra("state", false)
                Hub.postSystem(if (on) Sys.AIRPLANE_ON else Sys.AIRPLANE_OFF, if (on) "Mode pesawat aktif" else "Mode pesawat mati")
            }
            WifiManager.WIFI_STATE_CHANGED_ACTION -> when (i.getIntExtra(WifiManager.EXTRA_WIFI_STATE, -1)) {
                WifiManager.WIFI_STATE_ENABLED -> Hub.postSystem(Sys.WIFI_ON, "Wi-Fi aktif")
                WifiManager.WIFI_STATE_DISABLED -> Hub.postSystem(Sys.WIFI_OFF, "Wi-Fi mati")
            }
            "android.net.wifi.WIFI_AP_STATE_CHANGED" -> when (i.getIntExtra("wifi_state", -1)) {
                13 -> Hub.postSystem(Sys.HOTSPOT_ON, "Hotspot aktif")
                11 -> Hub.postSystem(Sys.HOTSPOT_OFF, "Hotspot mati")
            }
            NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED -> {
                val nm = ctx.getSystemService(NotificationManager::class.java)
                val on = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL &&
                    nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
                Hub.postSystem(if (on) Sys.DND_ON else Sys.DND_OFF, if (on) "Jangan ganggu aktif" else "Jangan ganggu mati")
            }
            BluetoothAdapter.ACTION_STATE_CHANGED -> when (i.getIntExtra(BluetoothAdapter.EXTRA_STATE, -1)) {
                BluetoothAdapter.STATE_ON -> Hub.postSystem(Sys.BLUETOOTH_ON, "Bluetooth aktif")
                BluetoothAdapter.STATE_OFF -> Hub.postSystem(Sys.BLUETOOTH_OFF, "Bluetooth mati")
            }
            AudioManager.RINGER_MODE_CHANGED_ACTION -> {
                val am = ctx.getSystemService(AudioManager::class.java)
                when (am.ringerMode) {
                    AudioManager.RINGER_MODE_SILENT -> Hub.postSystem(Sys.SILENT, "Mode senyap")
                    AudioManager.RINGER_MODE_VIBRATE -> Hub.postSystem(Sys.VIBRATE, "Mode getar")
                    else -> Hub.postSystem(Sys.RING, "Dering aktif")
                }
            }
        }
    }
}
