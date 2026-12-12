package com.example.service.overlay

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.core.datastore.SettingsRepository
import com.example.core.permissions.PermissionChecker
import com.example.service.notification.DynamicNotificationListenerService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context?, intent: Intent?) {
    val appCtx = context?.applicationContext ?: return
    val action = intent?.action ?: return
    if (action != Intent.ACTION_BOOT_COMPLETED &&
      action != Intent.ACTION_LOCKED_BOOT_COMPLETED &&
      action != Intent.ACTION_MY_PACKAGE_REPLACED
    ) {
      return
    }

    if (PermissionChecker.isNotificationListenerGranted(appCtx)) {
      DynamicNotificationListenerService.requestRebindSafely(appCtx)
    }

    if (action == Intent.ACTION_LOCKED_BOOT_COMPLETED) {
      // Credential-encrypted DataStore isn't unlocked yet during direct boot.
      return
    }

    val pending = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val settings = SettingsRepository(appCtx).settingsFlow.first()
        ServiceWatchdogWorker.syncSchedule(appCtx, settings.watchdogEnabled)
        if (settings.foregroundServiceEnabled) {
          KeepAliveForegroundService.syncState(appCtx, true)
        }
      } finally {
        pending.finish()
      }
    }
  }
}
