package com.example.service.notification

import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.core.model.NotificationActionSpec

object NotificationActionExecutor {

  fun triggerHaptic(context: Context, enabled: Boolean) {
    if (!enabled) return
    runCatching {
      val vibrator =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
          vm?.defaultVibrator
        } else {
          @Suppress("DEPRECATION")
          context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
      vibrator?.vibrate(VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE))
    }
  }

  fun sendReply(
    context: Context,
    action: NotificationActionSpec?,
    replyText: String,
  ): Boolean {
    val intent = action?.pendingIntent ?: return false
    val resultKey = action.remoteInputResultKey ?: return false
    if (replyText.isBlank()) return false

    return runCatching {
        val fillIn = Intent()
        val bundle = Bundle().apply { putCharSequence(resultKey, replyText.trim()) }
        val remoteInput = RemoteInput.Builder(resultKey).build()
        RemoteInput.addResultsToIntent(arrayOf(remoteInput), fillIn, bundle)
        intent.send(context.applicationContext, 0, fillIn)
        true
      }
      .getOrDefault(false)
  }

  fun executeAction(context: Context, pendingIntent: PendingIntent?): Boolean {
    if (pendingIntent == null) return false
    return runCatching {
        pendingIntent.send(context.applicationContext, 0, null)
        true
      }
      .getOrDefault(false)
  }
}
