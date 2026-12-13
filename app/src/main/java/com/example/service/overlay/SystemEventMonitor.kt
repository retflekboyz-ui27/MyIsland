package com.example.service.overlay

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.example.core.model.IslandSettings
import com.example.core.model.SystemEventType
import com.example.core.model.SystemIslandEvent

class SystemEventMonitor(
  context: Context,
  private val getSettings: () -> IslandSettings,
  private val onEvent: (SystemIslandEvent) -> Unit,
) {

  private val appContext = context.applicationContext
  private var isRegistered = false

  private var lastPlugged: Boolean? = null
  private var lastWifiState: Int? = null
  private var lastHotspotEnabled: Boolean? = null
  private var lastDndActive: Boolean? = null
  private var lastAirplaneOn: Boolean? = null
  private var lastRingerMode: Int? = null

  private val receiver =
    object : BroadcastReceiver() {
      override fun onReceive(context: Context?, intent: Intent?) {
        val action = intent?.action ?: return
        val settings = getSettings()
        if (!settings.systemEventsEnabled) return

        when (action) {
          Intent.ACTION_POWER_CONNECTED -> {
            if (lastPlugged != true) {
              lastPlugged = true
              emitChargingEvent(connected = true, settings = settings)
            }
          }
          Intent.ACTION_POWER_DISCONNECTED -> {
            if (lastPlugged != false) {
              lastPlugged = false
              emitChargingEvent(connected = false, settings = settings)
            }
          }
          Intent.ACTION_BATTERY_CHANGED -> {
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
            val isCharging =
              plugged != 0 || status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
            if (lastPlugged == null) {
              lastPlugged = isCharging
            } else if (lastPlugged != isCharging) {
              lastPlugged = isCharging
              emitChargingEvent(connected = isCharging, settings = settings, batteryIntent = intent)
            }
          }
          Intent.ACTION_USER_PRESENT -> {
            if (settings.sysEventUnlock) {
              onEvent(
                SystemIslandEvent(
                  id = "sys_unlock_${System.currentTimeMillis()}",
                  type = SystemEventType.UNLOCK,
                  title = "Layar Terbuka",
                  subtitle = "Keamanan perangkat terverifikasi",
                  badgeText = "Terbuka",
                  isActiveState = true,
                  accentColorArgb = 0xFF30D158L,
                )
              )
            }
          }
          WifiManager.WIFI_STATE_CHANGED_ACTION -> {
            val state = intent.getIntExtra(WifiManager.EXTRA_WIFI_STATE, WifiManager.WIFI_STATE_UNKNOWN)
            if (state == WifiManager.WIFI_STATE_ENABLED || state == WifiManager.WIFI_STATE_DISABLED) {
              if (lastWifiState == null) {
                lastWifiState = state
              } else if (lastWifiState != state) {
                lastWifiState = state
                if (settings.sysEventWifi) {
                  val enabled = state == WifiManager.WIFI_STATE_ENABLED
                  onEvent(
                    SystemIslandEvent(
                      id = "sys_wifi_${System.currentTimeMillis()}",
                      type = SystemEventType.WIFI,
                      title = "Wi-Fi",
                      subtitle = if (enabled) "Jaringan nirkabel aktif" else "Wi-Fi dimatikan",
                      badgeText = if (enabled) "Aktif" else "Mati",
                      isActiveState = enabled,
                      accentColorArgb = if (enabled) 0xFF0A84FFL else 0xFF8E8E93L,
                    )
                  )
                }
              }
            }
          }
          ACTION_WIFI_AP_STATE_CHANGED -> {
            val state = intent.getIntExtra("wifi_state", -1)
            if (state == WIFI_AP_STATE_ENABLED || state == WIFI_AP_STATE_DISABLED) {
              val enabled = state == WIFI_AP_STATE_ENABLED
              if (lastHotspotEnabled == null) {
                lastHotspotEnabled = enabled
              } else if (lastHotspotEnabled != enabled) {
                lastHotspotEnabled = enabled
                if (settings.sysEventHotspot) {
                  onEvent(
                    SystemIslandEvent(
                      id = "sys_hotspot_${System.currentTimeMillis()}",
                      type = SystemEventType.HOTSPOT,
                      title = "Hotspot Pribadi",
                      subtitle = if (enabled) "Berbagi koneksi aktif" else "Hotspot dimatikan",
                      badgeText = if (enabled) "Aktif" else "Mati",
                      isActiveState = enabled,
                      accentColorArgb = if (enabled) 0xFF30D158L else 0xFF8E8E93L,
                    )
                  )
                }
              }
            }
          }
          NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED -> {
            val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val dndActive = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
            if (lastDndActive == null) {
              lastDndActive = dndActive
            } else if (lastDndActive != dndActive) {
              lastDndActive = dndActive
              if (settings.sysEventDnd) {
                onEvent(
                  SystemIslandEvent(
                    id = "sys_dnd_${System.currentTimeMillis()}",
                    type = SystemEventType.DND,
                    title = "Jangan Ganggu",
                    subtitle = if (dndActive) "Notifikasi hening aktif" else "Jangan Ganggu dimatikan",
                    badgeText = if (dndActive) "Aktif" else "Mati",
                    isActiveState = dndActive,
                    accentColorArgb = if (dndActive) 0xFF8E7CFFL else 0xFF8E8E93L,
                  )
                )
              }
            }
          }
          Intent.ACTION_AIRPLANE_MODE_CHANGED -> {
            val on =
              intent.getBooleanExtra(
                "state",
                Settings.Global.getInt(appContext.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0,
              )
            if (lastAirplaneOn == null || lastAirplaneOn != on) {
              lastAirplaneOn = on
              if (settings.sysEventAirplane) {
                onEvent(
                  SystemIslandEvent(
                    id = "sys_airplane_${System.currentTimeMillis()}",
                    type = SystemEventType.AIRPLANE,
                    title = "Mode Pesawat",
                    subtitle = if (on) "Semua koneksi radio nonaktif" else "Mode Pesawat dimatikan",
                    badgeText = if (on) "Aktif" else "Mati",
                    isActiveState = on,
                    accentColorArgb = if (on) 0xFFFF9F0AL else 0xFF8E8E93L,
                  )
                )
              }
            }
          }
          AudioManager.RINGER_MODE_CHANGED_ACTION -> {
            val mode = intent.getIntExtra(AudioManager.EXTRA_RINGER_MODE, AudioManager.RINGER_MODE_NORMAL)
            if (lastRingerMode == null) {
              lastRingerMode = mode
            } else if (lastRingerMode != mode) {
              lastRingerMode = mode
              if (settings.sysEventRinger) {
                val (badge, sub, color, active) =
                  when (mode) {
                    AudioManager.RINGER_MODE_SILENT -> Quad("Senyap", "Semua nada dering dibisukan", 0xFFFF453AL, true)
                    AudioManager.RINGER_MODE_VIBRATE -> Quad("Getar", "Mode getar aktif", 0xFFFF9F0AL, true)
                    else -> Quad("Suara", "Nada dering normal aktif", 0xFF30D158L, false)
                  }
                onEvent(
                  SystemIslandEvent(
                    id = "sys_ringer_${System.currentTimeMillis()}",
                    type = SystemEventType.RINGER,
                    title = "Mode Dering",
                    subtitle = sub,
                    badgeText = badge,
                    isActiveState = active,
                    accentColorArgb = color,
                  )
                )
              }
            }
          }
        }
      }
    }

  private fun emitChargingEvent(
    connected: Boolean,
    settings: IslandSettings,
    batteryIntent: Intent? = null,
  ) {
    if (!settings.sysEventCharging) return
    val info = batteryIntent ?: appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = info?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = info?.getIntExtra(BatteryManager.EXTRA_SCALE, 100)?.coerceAtLeast(1) ?: 100
    val pct = if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else null
    val plugged = info?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
    val source =
      when (plugged) {
        BatteryManager.BATTERY_PLUGGED_AC -> "Daya AC / Cepat"
        BatteryManager.BATTERY_PLUGGED_USB -> "Daya USB"
        BatteryManager.BATTERY_PLUGGED_WIRELESS -> "Pengisian Nirkabel"
        else -> if (connected) "Pengisi daya terhubung" else "Pengisi daya dilepas"
      }

    onEvent(
      SystemIslandEvent(
        id = "sys_charge_${System.currentTimeMillis()}",
        type = SystemEventType.CHARGING,
        title = if (connected) "Mengisi Daya" else "Pengisian Berhenti",
        subtitle = source,
        badgeText = pct?.let { "$it%" } ?: if (connected) "Cas" else "Lepas",
        isActiveState = connected,
        accentColorArgb = if (connected) 0xFF30D158L else 0xFFFF9F0AL,
        progressPercent = pct,
      )
    )
  }

  fun start() {
    if (isRegistered) return
    seedInitialStates()

    val filter =
      IntentFilter().apply {
        addAction(Intent.ACTION_POWER_CONNECTED)
        addAction(Intent.ACTION_POWER_DISCONNECTED)
        addAction(Intent.ACTION_BATTERY_CHANGED)
        addAction(Intent.ACTION_USER_PRESENT)
        addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
        addAction(ACTION_WIFI_AP_STATE_CHANGED)
        addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
        addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
        addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
      }

    runCatching {
      ContextCompat.registerReceiver(appContext, receiver, filter, ContextCompat.RECEIVER_EXPORTED)
      isRegistered = true
    }
  }

  fun stop() {
    if (!isRegistered) return
    runCatching { appContext.unregisterReceiver(receiver) }
    isRegistered = false
  }

  private fun seedInitialStates() {
    runCatching {
      val battery = appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
      val plugged = battery?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
      lastPlugged = plugged != 0
    }
    runCatching {
      val wm = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
      if (wm != null) lastWifiState = wm.wifiState
    }
    runCatching {
      val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
      if (nm != null) lastDndActive = nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
    }
    runCatching {
      lastAirplaneOn = Settings.Global.getInt(appContext.contentResolver, Settings.Global.AIRPLANE_MODE_ON, 0) != 0
    }
    runCatching {
      val am = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
      if (am != null) lastRingerMode = am.ringerMode
    }
  }

  private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

  companion object {
    private const val ACTION_WIFI_AP_STATE_CHANGED = "android.net.wifi.WIFI_AP_STATE_CHANGED"
    private const val WIFI_AP_STATE_ENABLED = 13
    private const val WIFI_AP_STATE_DISABLED = 11
  }
}
