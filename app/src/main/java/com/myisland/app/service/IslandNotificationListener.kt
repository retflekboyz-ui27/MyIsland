package com.myisland.app.service

import android.app.NotificationManager
import android.content.ComponentName
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.myisland.app.core.Hub
import com.myisland.app.core.MediaTracker
import com.myisland.app.core.NotifParser

class IslandNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        Hub.listener = this
        MediaTracker.start(this, ComponentName(this, IslandNotificationListener::class.java))
        val list = try { activeNotifications } catch (e: Exception) { null }
        list?.forEach { handle(it, initial = true) }
    }

    override fun onListenerDisconnected() {
        if (Hub.listener === this) Hub.listener = null
        MediaTracker.stop()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) = handle(sbn, initial = false)

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        Hub.model.remove(NotifParser.idOf(sbn))
    }

    private fun handle(sbn: StatusBarNotification, initial: Boolean) {
        var importance = NotificationManager.IMPORTANCE_DEFAULT
        try {
            val ranking = Ranking()
            if (currentRanking.getRanking(sbn.key, ranking)) importance = ranking.importance
        } catch (_: Exception) { }
        val e = try { NotifParser.parse(this, sbn, importance) } catch (_: Exception) { null } ?: return
        // saat tersambung ulang, hanya tampilkan yang berjalan terus (panggilan, aktivitas)
        if (initial && !e.persistent) return
        Hub.postNotif(e)
    }
}
