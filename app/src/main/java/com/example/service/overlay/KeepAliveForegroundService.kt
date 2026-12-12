package com.example.service.overlay

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import com.example.MainActivity
import com.example.R
import com.example.service.notification.DynamicNotificationListenerService

class KeepAliveForegroundService : Service() {

  override fun onCreate() {
    super.onCreate()
    ensureChannel()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    val notification = buildNotification()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      startForeground(
        NOTIFICATION_ID,
        notification,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
      )
    } else {
      startForeground(NOTIFICATION_ID, notification)
    }
    DynamicNotificationListenerService.requestRebindSafely(applicationContext)
    return START_STICKY
  }

  override fun onBind(intent: Intent?): IBinder? = null

  private fun ensureChannel() {
    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    if (nm.getNotificationChannel(CHANNEL_ID) == null) {
      val channel =
        NotificationChannel(
            CHANNEL_ID,
            getString(R.string.keep_alive_channel_name),
            NotificationManager.IMPORTANCE_MIN,
          )
          .apply {
            setShowBadge(false)
            enableLights(false)
            enableVibration(false)
          }
      nm.createNotificationChannel(channel)
    }
  }

  private fun buildNotification(): Notification {
    val openApp =
      PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
      )
    return Notification.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.mipmap.ic_launcher)
      .setContentTitle(getString(R.string.app_name))
      .setContentText(getString(R.string.keep_alive_notif_text))
      .setContentIntent(openApp)
      .setOngoing(true)
      .build()
  }

  companion object {
    private const val CHANNEL_ID = "dynamic_motion_keep_alive"
    private const val NOTIFICATION_ID = 4401

    fun syncState(context: Context, enabled: Boolean) {
      val appCtx = context.applicationContext
      val intent = Intent(appCtx, KeepAliveForegroundService::class.java)
      if (enabled) {
        runCatching { appCtx.startForegroundService(intent) }
      } else {
        runCatching { appCtx.stopService(intent) }
      }
    }
  }
}
