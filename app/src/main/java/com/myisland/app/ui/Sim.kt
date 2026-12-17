package com.myisland.app.ui

import com.myisland.app.core.Category
import com.myisland.app.core.IslandEvent
import com.myisland.app.core.IslandModel
import com.myisland.app.core.Sys

/** Contoh notifikasi untuk simulasi. Hanya dipakai di dalam aplikasi, tidak pernah masuk ke island asli. */
object Sim {
    class Kind(val label: String, val make: () -> IslandEvent)

    private fun ev(
        id: String, cat: Category, app: String, title: String, text: String, accent: Long,
        ongoing: Boolean = false, sys: Sys? = null, value: String = "", short: String = ""
    ) = IslandEvent(
        id = "sim:$id", pkg = "sim.$id", app = app, cat = cat, title = title, text = text, accent = accent,
        ongoing = ongoing, sys = sys, value = value, short = short, time = System.currentTimeMillis()
    )

    val kinds = listOf(
        Kind("Panggilan") { ev("call", Category.CALL, "Telepon", "Tania Castillo", "Panggilan masuk", 0xFF30D158, true) },
        Kind("WhatsApp") { ev("wa", Category.CHAT, "WhatsApp", "Rina Safitri", "Udah sampai? Aku udah di depan ya, tadi macet banget.", 0xFF25D366) },
        Kind("Telegram") { ev("tg", Category.CHAT, "Telegram", "Dev Roblox ID", "Update terbaru map udah aku push, coba cek bagian lobby.", 0xFF29A9EB) },
        Kind("Discord") { ev("dc", Category.CHAT, "Discord", "Bagas", "Jadi push rank malam ini? Yang lain udah masuk voice.", 0xFF5865F2) },
        Kind("SMS") { ev("sms", Category.CHAT, "Pesan", "+62 812-3456-7890", "Kode verifikasi kamu 482913. Jangan bagikan ke siapa pun.", 0xFF0A84FF) },
        Kind("Musik") { ev("media", Category.MEDIA, "Musik", "Glow", "Echo", 0xFFFF6A8A, true, value = "playing") },
        Kind("Timer") { ev("timer", Category.ACTIVITY, "Jam", "Timer", "00:21 tersisa", 0xFFFF9F0A, true, short = "0:21") },
        Kind("Navigasi") { ev("nav", Category.ACTIVITY, "Peta", "Belok kanan", "Page St", 0xFF30D158, true, short = "900 ft") },
        Kind("Kalender") { ev("cal", Category.INFO, "Kalender", "Rapat desain", "10 menit lagi · Ruang 3", 0xFFFF453A, short = "10 mnt") },
        Kind("Charging") { ev("s1", Category.SYSTEM, "Sistem", "Mengisi daya", "82%", 0xFF8E8E93, sys = Sys.CHARGING, value = "82%") },
        Kind("Buka kunci") { ev("s2", Category.SYSTEM, "Sistem", "Terbuka", "", 0xFF8E8E93, sys = Sys.UNLOCK) },
        Kind("Wi-Fi") { ev("s3", Category.SYSTEM, "Sistem", "Wi-Fi aktif", "", 0xFF8E8E93, sys = Sys.WIFI_ON) },
        Kind("Hotspot") { ev("s4", Category.SYSTEM, "Sistem", "Hotspot aktif", "", 0xFF8E8E93, sys = Sys.HOTSPOT_ON) },
        Kind("DND") { ev("s5", Category.SYSTEM, "Sistem", "Jangan ganggu aktif", "", 0xFF8E8E93, sys = Sys.DND_ON) },
        Kind("Pesawat") { ev("s6", Category.SYSTEM, "Sistem", "Mode pesawat aktif", "", 0xFF8E8E93, sys = Sys.AIRPLANE_ON) }
    )

    /** Isi awal: kiri chat, tengah panggilan, kanan musik. */
    fun seed(m: IslandModel) {
        if (m.events.isNotEmpty()) return
        listOf("WhatsApp", "Panggilan", "Musik").forEach { n -> kinds.first { it.label == n }.let { m.post(it.make()) } }
    }
}
