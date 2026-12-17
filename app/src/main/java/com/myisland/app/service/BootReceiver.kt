package com.myisland.app.service

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.service.notification.NotificationListenerService
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.myisland.app.core.Perms
import java.util.concurrent.TimeUnit

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        Watchdog.rebind(c)
        Watchdog.schedule(c)
    }
}

object Watchdog {
    fun rebind(c: Context) {
        if (!Perms.listenerEnabled(c)) return
        try { NotificationListenerService.requestRebind(ComponentName(c, IslandNotificationListener::class.java)) } catch (_: Exception) { }
    }

    fun schedule(c: Context) {
        val req = PeriodicWorkRequestBuilder<WatchdogWorker>(15, TimeUnit.MINUTES).build()
        WorkManager.getInstance(c).enqueueUniquePeriodicWork("myisland_watchdog", ExistingPeriodicWorkPolicy.KEEP, req)
    }
}

class WatchdogWorker(c: Context, p: WorkerParameters) : Worker(c, p) {
    override fun doWork(): Result {
        Watchdog.rebind(applicationContext)
        return Result.success()
    }
}
