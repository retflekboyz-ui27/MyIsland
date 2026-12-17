package com.myisland.app.core

import android.app.Notification
import android.content.Context
import android.graphics.Bitmap
import android.media.session.MediaSession
import android.os.Bundle
import android.service.notification.StatusBarNotification
import androidx.core.graphics.drawable.toBitmap
import kotlin.math.abs

object AppInfo {
    private val icons = HashMap<String, Bitmap?>()
    private val labels = HashMap<String, String>()
    private val palette = longArrayOf(0xFF0A84FF, 0xFF30D158, 0xFFFF9F0A, 0xFFBF5AF2, 0xFFFF375F, 0xFF64D2FF, 0xFFFFD60A)

    fun label(ctx: Context, pkg: String): String = labels.getOrPut(pkg) {
        try {
            val pm = ctx.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
        } catch (e: Exception) { pkg }
    }

    fun icon(ctx: Context, pkg: String): Bitmap? {
        if (icons.containsKey(pkg)) return icons[pkg]
        val b = try { ctx.packageManager.getApplicationIcon(pkg).toBitmap(96, 96) } catch (e: Exception) { null }
        icons[pkg] = b
        return b
    }

    fun accent(pkg: String): Long = palette[abs(pkg.hashCode()) % palette.size]
}

object NotifParser {
    /** Notifikasi dari paket sistem Android tidak ikut (kecuali panggilan). */
    private val SYSTEM_PKGS = setOf(
        "android", "com.android.systemui", "com.android.settings", "com.android.bluetooth",
        "com.android.nfc", "com.android.providers.downloads", "com.android.providers.media",
        "com.android.vending", "com.google.android.gms", "com.google.android.packageinstaller",
        "com.android.packageinstaller", "com.android.permissioncontroller"
    )
    private val ACTIVITY_CATS = setOf("progress", "alarm", "navigation", "stopwatch", "transport")

    fun idOf(sbn: StatusBarNotification) = "${sbn.packageName}|${sbn.tag}|${sbn.id}"

    @Suppress("DEPRECATION")
    fun parse(ctx: Context, sbn: StatusBarNotification, importance: Int): IslandEvent? {
        val pkg = sbn.packageName
        if (pkg == ctx.packageName) return null
        val n = sbn.notification
        val ex: Bundle = n.extras
        val cat = n.category
        val template = ex.getString(Notification.EXTRA_TEMPLATE)

        // sesi media diurus MediaTracker
        if (template != null && template.endsWith("MediaStyle")) {
            val token = ex.getParcelable<MediaSession.Token>(Notification.EXTRA_MEDIA_SESSION)
            if (token != null) MediaTracker.addToken(ctx, token)
            return null
        }

        val isCall = cat == Notification.CATEGORY_CALL || (template != null && template.endsWith("CallStyle"))
        if (pkg in SYSTEM_PKGS && !isCall) return null
        if (cat == Notification.CATEGORY_SYSTEM && !isCall) return null
        if (cat == "promo" || cat == "recommendation") return null
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return null

        val reply = n.actions?.firstOrNull { a -> a.remoteInputs?.any { it.allowFreeFormInput } == true }
        val isChat = !isCall && (cat == Notification.CATEGORY_MESSAGE || cat == Notification.CATEGORY_EMAIL ||
            (template != null && template.endsWith("MessagingStyle")) || reply != null)
        val isActivity = !isCall && !isChat && (cat in ACTIVITY_CATS || sbn.isOngoing)
        val category = when { isCall -> Category.CALL; isChat -> Category.CHAT; isActivity -> Category.ACTIVITY; else -> Category.INFO }

        if (!isCall && !isActivity && importance < android.app.NotificationManager.IMPORTANCE_DEFAULT) return null
        if (isActivity && !sbn.isOngoing && importance < android.app.NotificationManager.IMPORTANCE_DEFAULT) return null

        val title = (ex.getCharSequence(Notification.EXTRA_TITLE) ?: ex.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE))?.toString().orEmpty()
        val lastMsg = (ex.getParcelableArray(Notification.EXTRA_MESSAGES)?.lastOrNull() as? Bundle)?.getCharSequence("text")?.toString()
        val text = (lastMsg ?: (ex.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: ex.getCharSequence(Notification.EXTRA_TEXT))?.toString()).orEmpty()
        if (title.isBlank() && text.isBlank()) return null

        val avatar = try { n.getLargeIcon()?.loadDrawable(ctx)?.toBitmap(128, 128) } catch (e: Exception) { null }
        val actions = (n.actions?.toList() ?: emptyList()).filter { it.actionIntent != null && it.title != null }
        val markRead = actions.firstOrNull {
            it.semanticAction == Notification.Action.SEMANTIC_ACTION_MARK_AS_READ ||
                it.title.toString().contains("dibaca", true) || it.title.toString().contains("mark as read", true)
        }
        val max = ex.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val short = if (max > 0) "${ex.getInt(Notification.EXTRA_PROGRESS, 0) * 100 / max}%"
        else (ex.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString() ?: text).substringBefore(' ').take(6)

        return IslandEvent(
            id = idOf(sbn), pkg = pkg, app = AppInfo.label(ctx, pkg), cat = category,
            title = title, text = text, time = sbn.postTime,
            sig = (title + "|" + text + "|" + n.`when`).hashCode().let { if (it == 0) 1 else it },
            appIcon = AppInfo.icon(ctx, pkg), avatar = avatar,
            accent = if (n.color != 0) (0xFF000000L or (n.color.toLong() and 0xFFFFFF)) else AppInfo.accent(pkg),
            ongoing = sbn.isOngoing, key = sbn.key, contentIntent = n.contentIntent,
            actions = actions, replyAction = reply, markReadAction = markRead, short = short
        )
    }
}
