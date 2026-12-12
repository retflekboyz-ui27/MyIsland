package com.example.service.notification

import android.app.Notification
import android.app.Person
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import com.example.core.model.IslandNotification
import com.example.core.model.NotificationActionSpec
import com.example.core.model.NotificationCategory

object NotificationParser {

  val DEFAULT_SYSTEM_EXCLUDED =
    setOf(
      "android",
      "com.android.systemui",
      "com.android.phone",
      "com.android.providers.downloads",
    )

  private val CALL_KEYWORDS =
    listOf("call", "panggilan", "telepon", "calling", "incoming", "voice chat", "video call")
  private val CHAT_PACKAGES =
    setOf(
      "com.whatsapp",
      "com.whatsapp.w4b",
      "org.telegram.messenger",
      "org.telegram.plus",
      "com.discord",
      "com.instagram.android",
      "com.facebook.orca",
      "org.thoughtcrime.securesms",
      "com.google.android.apps.messaging",
      "com.google.android.gm",
      "com.android.mms",
    )
  private val ACTIVITY_PACKAGES =
    setOf(
      "com.google.android.apps.maps",
      "com.waze",
      "com.gojek.app",
      "com.grabtaxi.passenger",
      "com.google.android.deskclock",
      "com.transsion.deskclock",
      "com.shopee.id",
      "com.tokopedia.tkpd",
    )
  private val INFO_PACKAGES =
    setOf(
      "com.google.android.calendar",
      "id.dana",
      "com.ovo.id",
      "com.gopay.app",
      "com.accuweather.android",
    )

  fun isExcludedSystemPackage(
    packageName: String,
    ownPackageName: String,
    excludedPackages: Set<String>,
  ): Boolean {
    return packageName == ownPackageName ||
      packageName == "android" ||
      packageName == "com.android.systemui" ||
      packageName in excludedPackages
  }

  fun classifyCategory(
    packageName: String,
    androidCategory: String?,
    isMediaSession: Boolean,
    hasRemoteInput: Boolean,
    hasMessagingStyle: Boolean,
    title: String,
    text: String,
  ): NotificationCategory {
    if (isMediaSession || androidCategory == Notification.CATEGORY_TRANSPORT) {
      return NotificationCategory.MEDIA
    }
    if (androidCategory == Notification.CATEGORY_CALL) {
      return NotificationCategory.CALL
    }
    val combined = "$title $text".lowercase()
    if (CALL_KEYWORDS.any { it in combined } && !hasRemoteInput) {
      return NotificationCategory.CALL
    }
    if (
      androidCategory == Notification.CATEGORY_MESSAGE ||
        androidCategory == Notification.CATEGORY_EMAIL ||
        hasMessagingStyle ||
        hasRemoteInput ||
        packageName in CHAT_PACKAGES
    ) {
      return NotificationCategory.CHAT
    }
    if (
      androidCategory == Notification.CATEGORY_NAVIGATION ||
        androidCategory == Notification.CATEGORY_PROGRESS ||
        androidCategory == Notification.CATEGORY_ALARM ||
        androidCategory == Notification.CATEGORY_STOPWATCH ||
        packageName in ACTIVITY_PACKAGES
    ) {
      return NotificationCategory.ACTIVITY
    }
    if (
      androidCategory == Notification.CATEGORY_EVENT ||
        androidCategory == Notification.CATEGORY_RECOMMENDATION ||
        packageName in INFO_PACKAGES
    ) {
      return NotificationCategory.INFO
    }
    return NotificationCategory.ACTIVITY
  }

  fun parse(
    context: Context,
    sbn: StatusBarNotification,
    excludedPackages: Set<String>,
    isMuted: Boolean,
  ): IslandNotification? {
    val pkg = sbn.packageName ?: return null
    if (isExcludedSystemPackage(pkg, context.packageName, excludedPackages)) return null

    val notif = sbn.notification ?: return null
    if ((notif.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return null
    if (notif.category == Notification.CATEGORY_SYSTEM ||
      notif.category == Notification.CATEGORY_STATUS ||
      notif.category == Notification.CATEGORY_SERVICE
    ) {
      // Skip pure foreground/system status notifications unless they are calls or media
      if (notif.extras?.containsKey(Notification.EXTRA_MEDIA_SESSION) != true) {
        return null
      }
    }

    val extras = notif.extras ?: Bundle.EMPTY
    val title = extractText(extras, Notification.EXTRA_TITLE).ifBlank { loadAppName(context, pkg) }
    val text =
      extractText(extras, Notification.EXTRA_BIG_TEXT)
        .ifBlank { extractText(extras, Notification.EXTRA_TEXT) }
        .ifBlank { extractText(extras, Notification.EXTRA_SUB_TEXT) }

    if (title.isBlank() && text.isBlank()) return null

    val actions = extractActions(notif)
    val replyAction = actions.firstOrNull { it.isReply }
    val markAsReadAction = actions.firstOrNull { it.isMarkAsRead }
    val callAccept = actions.firstOrNull { it.isCallAccept }
    val callReject = actions.firstOrNull { it.isCallReject }
    val micMute = actions.firstOrNull { it.isMicMute }

    val hasMessagingStyle =
      extras.containsKey(Notification.EXTRA_MESSAGES) ||
        extras.getString(Notification.EXTRA_TEMPLATE)?.contains("MessagingStyle") == true
    val isMediaSession = extras.containsKey(Notification.EXTRA_MEDIA_SESSION)

    val category =
      classifyCategory(
        packageName = pkg,
        androidCategory = notif.category,
        isMediaSession = isMediaSession,
        hasRemoteInput = replyAction != null,
        hasMessagingStyle = hasMessagingStyle,
        title = title,
        text = text,
      )

    // Media is managed via ActiveMediaRepository (MediaSession) so skip duplicate standard notif
    if (category == NotificationCategory.MEDIA) return null

    val appName = loadAppName(context, pkg)
    val appIconBitmap = loadAppIconBitmap(context, pkg)
    val avatarBitmap = extractAvatarBitmap(context, notif, extras)
    val progress =
      if (extras.containsKey(Notification.EXTRA_PROGRESS_MAX)) {
        val max = extras.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        val cur = extras.getInt(Notification.EXTRA_PROGRESS, 0)
        if (max > 0) ((cur * 100f) / max).toInt().coerceIn(0, 100) else null
      } else null

    val shortValue =
      deriveShortValue(
        category = category,
        text = text,
        progress = progress,
      )

    val isOngoingCall =
      category == NotificationCategory.CALL && ((notif.flags and Notification.FLAG_ONGOING_EVENT) != 0)
    val isIncomingCall = category == NotificationCategory.CALL && callAccept != null

    val convId =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        sbn.notification.shortcutId ?: title
      } else {
        title
      }

    val accent =
      if (notif.color != 0) (notif.color.toLong() or 0xFF000000L)
      else defaultAccentForCategory(category)

    return IslandNotification(
      key = sbn.key,
      packageName = pkg,
      appName = appName,
      category = category,
      title = title,
      text = text,
      shortValue = shortValue,
      initials = makeInitials(title),
      accentColorArgb = accent,
      appIconBitmap = appIconBitmap,
      avatarBitmap = avatarBitmap,
      timestampMs = sbn.postTime,
      isOngoingCall = isOngoingCall,
      isIncomingCall = isIncomingCall,
      conversationId = convId,
      isMuted = isMuted,
      isSimulation = false,
      contentIntent = notif.contentIntent,
      replyAction = replyAction,
      markAsReadAction = markAsReadAction,
      callAcceptAction = callAccept,
      callRejectAction = callReject,
      micMuteAction = micMute,
      extraActions = actions.filterNot { it == replyAction || it == markAsReadAction },
      progressPercent = progress,
    )
  }

  fun makeInitials(name: String): String {
    val parts = name.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
    return when {
      parts.isEmpty() -> "?"
      parts.size == 1 -> parts[0].take(2).uppercase()
      else -> "${parts[0].first()}${parts[1].first()}".uppercase()
    }
  }

  private fun deriveShortValue(
    category: NotificationCategory,
    text: String,
    progress: Int?,
  ): String {
    if (progress != null) return "$progress%"
    val timeRegex = Regex("\\b\\d{1,2}[:.]\\d{2}\\b")
    timeRegex.find(text)?.let { return it.value }
    val etaRegex = Regex("\\b\\d+\\s?(mnt|min|m|ft|km|rb)\\b", RegexOption.IGNORE_CASE)
    etaRegex.find(text)?.let { return it.value }
    return when (category) {
      NotificationCategory.CALL -> "Live"
      NotificationCategory.INFO -> text.take(8).trim()
      else -> ""
    }
  }

  private fun defaultAccentForCategory(category: NotificationCategory): Long =
    when (category) {
      NotificationCategory.CALL -> 0xFF30D158L
      NotificationCategory.CHAT -> 0xFF0A84FFL
      NotificationCategory.MEDIA -> 0xFFFF6A8AL
      NotificationCategory.ACTIVITY -> 0xFFFF9F0AL
      NotificationCategory.INFO -> 0xFFBF5AF2L
    }

  private fun extractText(extras: Bundle, key: String): String {
    return extras.getCharSequence(key)?.toString()?.trim().orEmpty()
  }

  private fun extractActions(notif: Notification): List<NotificationActionSpec> {
    val rawActions = notif.actions ?: return emptyList()
    return rawActions.map { action ->
      val title = action.title?.toString().orEmpty()
      val lower = title.lowercase()
      val remoteKey = action.remoteInputs?.firstOrNull()?.resultKey
      val semantic =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) action.semanticAction
        else NotificationCompat.Action.SEMANTIC_ACTION_NONE

      val isReply =
        remoteKey != null || semantic == NotificationCompat.Action.SEMANTIC_ACTION_REPLY
      val isMarkAsRead =
        semantic == NotificationCompat.Action.SEMANTIC_ACTION_MARK_AS_READ ||
          lower.contains("read") ||
          lower.contains("dibaca")
      val isCallAccept =
        semantic == NotificationCompat.Action.SEMANTIC_ACTION_CALL ||
          lower.contains("answer") ||
          lower.contains("accept") ||
          lower.contains("terima") ||
          lower.contains("jawab")
      val isCallReject =
        lower.contains("decline") ||
          lower.contains("reject") ||
          lower.contains("hang up") ||
          lower.contains("end") ||
          lower.contains("tolak") ||
          lower.contains("akhiri")
      val isMicMute =
        semantic == NotificationCompat.Action.SEMANTIC_ACTION_MUTE ||
          lower.contains("mute") ||
          lower.contains("bisukan")

      NotificationActionSpec(
        title = title,
        pendingIntent = action.actionIntent,
        remoteInputResultKey = remoteKey,
        isReply = isReply,
        isMarkAsRead = isMarkAsRead,
        isCallAccept = isCallAccept,
        isCallReject = isCallReject,
        isMicMute = isMicMute,
      )
    }
  }

  private fun loadAppName(context: Context, packageName: String): String {
    return runCatching {
        val pm = context.packageManager
        val info = pm.getApplicationInfo(packageName, 0)
        pm.getApplicationLabel(info).toString()
      }
      .getOrDefault(packageName.substringAfterLast('.'))
  }

  fun loadAppIconBitmap(context: Context, packageName: String): Bitmap? {
    return runCatching {
        val drawable = context.packageManager.getApplicationIcon(packageName)
        drawableToBitmap(drawable, 72)
      }
      .getOrNull()
  }

  @Suppress("DEPRECATION")
  private fun extractAvatarBitmap(
    context: Context,
    notif: Notification,
    extras: Bundle,
  ): Bitmap? {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
      val person = extras.getParcelable<Person>(Notification.EXTRA_MESSAGING_PERSON)
      person?.icon?.let { icon ->
        iconToBitmap(context, icon)?.let { return it }
      }
    }
    val largeIcon = notif.getLargeIcon()
    if (largeIcon != null) {
      iconToBitmap(context, largeIcon)?.let { return it }
    }
    return null
  }

  private fun iconToBitmap(context: Context, icon: Icon): Bitmap? {
    return runCatching {
        val drawable = icon.loadDrawable(context) ?: return null
        drawableToBitmap(drawable, 96)
      }
      .getOrNull()
  }

  private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
    if (drawable is BitmapDrawable && drawable.bitmap != null) {
      return Bitmap.createScaledBitmap(drawable.bitmap, sizePx, sizePx, true)
    }
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawable.setBounds(0, 0, canvas.width, canvas.height)
    drawable.draw(canvas)
    return bitmap
  }
}
