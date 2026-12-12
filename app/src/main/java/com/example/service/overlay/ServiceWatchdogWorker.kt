package com.example.service.overlay

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.core.permissions.PermissionChecker
import com.example.service.notification.DynamicNotificationListenerService
import java.util.concurrent.TimeUnit

class ServiceWatchdogWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    if (PermissionChecker.isNotificationListenerGranted(applicationContext) &&
      !DynamicNotificationListenerService.isConnected.value
    ) {
      DynamicNotificationListenerService.requestRebindSafely(applicationContext)
    }
    return Result.success()
  }

  companion object {
    private const val WORK_NAME = "dynamic_motion_service_watchdog"

    fun syncSchedule(context: Context, enabled: Boolean) {
      val wm = WorkManager.getInstance(context.applicationContext)
      if (enabled) {
        val req =
          PeriodicWorkRequestBuilder<ServiceWatchdogWorker>(15, TimeUnit.MINUTES)
            .build()
        wm.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, req)
      } else {
        wm.cancelUniqueWork(WORK_NAME)
      }
    }
  }
}
