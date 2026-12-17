package com.myisland.app.core

import android.app.Notification
import android.app.PendingIntent
import android.graphics.Bitmap
import android.media.session.MediaController
import androidx.compose.runtime.Immutable

enum class Category { CALL, CHAT, MEDIA, ACTIVITY, INFO, SYSTEM }

enum class Sys {
    CHARGING, UNLOCK, WIFI_ON, WIFI_OFF, HOTSPOT_ON, HOTSPOT_OFF, DND_ON, DND_OFF,
    AIRPLANE_ON, AIRPLANE_OFF, BLUETOOTH_ON, BLUETOOTH_OFF, SILENT, VIBRATE, RING, LOW_BATTERY
}

@Immutable
data class IslandEvent(
    val id: String,
    val pkg: String,
    val app: String,
    val cat: Category,
    val title: String,
    val text: String,
    val time: Long = System.currentTimeMillis(),
    val sig: Int = 0,
    val appIcon: Bitmap? = null,
    val avatar: Bitmap? = null,
    val accent: Long = 0xFF8E8E93,
    val ongoing: Boolean = false,
    val key: String? = null,
    val contentIntent: PendingIntent? = null,
    val actions: List<Notification.Action> = emptyList(),
    val replyAction: Notification.Action? = null,
    val markReadAction: Notification.Action? = null,
    val sys: Sys? = null,
    val value: String = "",
    val media: MediaController? = null,
    val short: String = ""
) {
    val persistent: Boolean get() = ongoing || cat == Category.CALL || cat == Category.MEDIA
    val priority: Int get() = when (cat) { Category.CALL -> 3; Category.MEDIA -> 2; else -> 1 }

    /** Lebar bagian kanan kapsul tengah (dp), dipakai untuk menghitung lebar kapsul. */
    val rightW: Float
        get() = when (cat) {
            Category.CALL, Category.MEDIA -> 20f
            Category.CHAT -> 28f
            Category.SYSTEM -> if (value.isEmpty()) 18f else value.length * 7.5f + 4f
            else -> (short.length * 7.2f).coerceIn(24f, 64f)
        }
}
