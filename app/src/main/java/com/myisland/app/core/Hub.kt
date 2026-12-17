package com.myisland.app.core

import android.app.Application
import android.app.Notification
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Intent
import android.os.Bundle
import android.service.notification.NotificationListenerService
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import com.myisland.app.data.Store
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.Calendar

/** Pusat aplikasi: menyimpan model island ASLI dan jembatan ke layanan. */
object Hub {
    lateinit var app: Application
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    lateinit var model: IslandModel
    var listener: NotificationListenerService? = null
    var configVersion by mutableIntStateOf(0)

    private val muted = HashMap<String, Long>()

    fun init(a: Application) {
        app = a
        model = IslandModel(scope) { Store.cfg.value }
    }

    fun cfg() = Store.cfg.value

    fun isBlocked(pkg: String): Boolean {
        if (pkg in cfg().blocked) return true
        val until = muted[pkg]
        return until != null && until > System.currentTimeMillis()
    }

    fun muteApp(pkg: String, ms: Long) {
        if (ms == Long.MAX_VALUE) Store.set("blocked", (cfg().blocked + pkg).joinToString(","))
        else muted[pkg] = System.currentTimeMillis() + ms
    }

    fun msUntilMidnight(): Long {
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, 1)
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0)
        return c.timeInMillis - System.currentTimeMillis()
    }

    fun postNotif(e: IslandEvent) {
        if (!cfg().enabled || isBlocked(e.pkg)) return
        scope.launch { model.post(e) }
    }

    fun postMedia(e: IslandEvent) {
        if (!cfg().enabled || isBlocked(e.pkg)) { scope.launch { model.remove("media") }; return }
        scope.launch { model.post(e) }
    }

    private fun opposite(s: Sys): Sys? = when (s) {
        Sys.WIFI_ON -> Sys.WIFI_OFF; Sys.WIFI_OFF -> Sys.WIFI_ON
        Sys.HOTSPOT_ON -> Sys.HOTSPOT_OFF; Sys.HOTSPOT_OFF -> Sys.HOTSPOT_ON
        Sys.DND_ON -> Sys.DND_OFF; Sys.DND_OFF -> Sys.DND_ON
        Sys.AIRPLANE_ON -> Sys.AIRPLANE_OFF; Sys.AIRPLANE_OFF -> Sys.AIRPLANE_ON
        Sys.BLUETOOTH_ON -> Sys.BLUETOOTH_OFF; Sys.BLUETOOTH_OFF -> Sys.BLUETOOTH_ON
        Sys.SILENT, Sys.VIBRATE, Sys.RING -> null
        else -> null
    }

    fun postSystem(sys: Sys, title: String, value: String = "") {
        val c = cfg()
        if (!c.enabled) return
        val on = when (sys) {
            Sys.CHARGING -> c.evCharging
            Sys.UNLOCK -> c.evUnlock
            Sys.WIFI_ON, Sys.WIFI_OFF -> c.evWifi
            Sys.HOTSPOT_ON, Sys.HOTSPOT_OFF -> c.evHotspot
            Sys.DND_ON, Sys.DND_OFF -> c.evDnd
            Sys.AIRPLANE_ON, Sys.AIRPLANE_OFF -> c.evAirplane
            Sys.BLUETOOTH_ON, Sys.BLUETOOTH_OFF -> c.evBluetooth
            Sys.SILENT, Sys.VIBRATE, Sys.RING -> c.evRinger
            Sys.LOW_BATTERY -> c.evLowBattery
        }
        if (!on) return
        val e = IslandEvent(
            id = "sys:" + (if (sys == Sys.SILENT || sys == Sys.VIBRATE || sys == Sys.RING) "RINGER" else sys.name.substringBefore('_')),
            pkg = app.packageName, app = "Sistem", cat = Category.SYSTEM,
            title = title, text = value, sys = sys, value = value
        )
        scope.launch {
            opposite(sys)?.let { model.remove("sys:" + it.name.substringBefore('_')) }
            model.remove(e.id)
            model.post(e)
        }
    }

    fun fire(pi: PendingIntent?) { try { pi?.send() } catch (_: Exception) { } }

    fun reply(a: Notification.Action, text: String) {
        val ri = a.remoteInputs?.firstOrNull { it.allowFreeFormInput } ?: return
        val intent = Intent()
        val b = Bundle()
        b.putCharSequence(ri.resultKey, text)
        RemoteInput.addResultsToIntent(arrayOf(ri), intent, b)
        try { a.actionIntent.send(app, 0, intent) } catch (_: Exception) { }
    }

    fun markRead(e: IslandEvent) {
        val a = e.markReadAction
        if (a != null) fire(a.actionIntent) else e.key?.let { try { listener?.cancelNotification(it) } catch (_: Exception) { } }
        model.dismiss(e.id)
    }
}
