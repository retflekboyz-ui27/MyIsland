package com.example.service.notification

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.core.model.SuppressMode
import com.example.service.slot.DynamicIslandEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class DynamicNotificationListenerService : NotificationListenerService() {

  private val engine: DynamicIslandEngine by lazy { DynamicIslandEngine.get(applicationContext) }

  override fun onListenerConnected() {
    super.onListenerConnected()
    _isConnected.value = true
    engine.startMediaSessionTracking()
    engine.attachNotificationSuppressHook { key, mode ->
      when (mode) {
        SuppressMode.SNOOZE_AND_LOG -> runCatching { snoozeNotification(key, 60_000L) }
        SuppressMode.CANCEL_AND_LOG -> runCatching { cancelNotification(key) }
        SuppressMode.NONE -> Unit
      }
    }
    syncActiveNotifications()
    engine.refreshMediaSessions()
  }

  override fun onListenerDisconnected() {
    _isConnected.value = false
    engine.attachNotificationSuppressHook(null)
    engine.stopMediaSessionTracking()
    super.onListenerDisconnected()
    requestRebindSafely(applicationContext)
  }

  override fun onNotificationPosted(sbn: StatusBarNotification?) {
    if (sbn == null || isExcludedSystemNotification(sbn)) return
    refreshActiveCount()
    engine.onNotificationPosted(sbn)
  }

  override fun onNotificationRemoved(sbn: StatusBarNotification?) {
    if (sbn == null || isExcludedSystemNotification(sbn)) return
    refreshActiveCount()
    engine.onNotificationRemoved(sbn.key)
  }

  private fun syncActiveNotifications() {
    val active = runCatching { activeNotifications?.toList().orEmpty() }.getOrDefault(emptyList())
    val valid = active.filterNot { isExcludedSystemNotification(it) }
    _activeAppNotificationsCount.value = valid.size
    valid.forEach { engine.onNotificationPosted(it) }
  }

  private fun refreshActiveCount() {
    val active = runCatching { activeNotifications?.toList().orEmpty() }.getOrDefault(emptyList())
    _activeAppNotificationsCount.value = active.count { !isExcludedSystemNotification(it) }
  }

  private fun isExcludedSystemNotification(sbn: StatusBarNotification): Boolean {
    val pkg = sbn.packageName ?: return true
    if (NotificationParser.isExcludedSystemPackage(pkg, packageName, engine.latestSettings.excludedSystemPackages)) {
      return true
    }
    if ((sbn.notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return true
    return false
  }

  companion object {
    private val _isConnected = MutableStateFlow(false)
    val isConnected: StateFlow<Boolean> = _isConnected.asStateFlow()

    private val _activeAppNotificationsCount = MutableStateFlow(0)
    val activeAppNotificationsCount: StateFlow<Int> = _activeAppNotificationsCount.asStateFlow()

    fun requestRebindSafely(context: Context) {
      runCatching {
        requestRebind(
          ComponentName(context.applicationContext, DynamicNotificationListenerService::class.java)
        )
      }
    }
  }
}
