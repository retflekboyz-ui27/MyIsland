package com.example.core.model

import android.app.PendingIntent
import android.graphics.Bitmap

enum class SlotKey {
  LEFT,
  CENTER,
  RIGHT,
}

enum class IslandDisplayMode {
  IDLE,
  CAPSULE,
  EXPANDED,
}

data class NotificationActionSpec(
  val title: String,
  val pendingIntent: PendingIntent? = null,
  val remoteInputResultKey: String? = null,
  val isReply: Boolean = false,
  val isMarkAsRead: Boolean = false,
  val isCallAccept: Boolean = false,
  val isCallReject: Boolean = false,
  val isMicMute: Boolean = false,
)

data class IslandNotification(
  val key: String,
  val packageName: String,
  val appName: String,
  val category: NotificationCategory,
  val title: String,
  val text: String,
  val shortValue: String = "",
  val initials: String = "",
  val accentColorArgb: Long = 0xFF6355F5L,
  val appIconBitmap: Bitmap? = null,
  val avatarBitmap: Bitmap? = null,
  val timestampMs: Long = System.currentTimeMillis(),
  val isOngoingCall: Boolean = false,
  val isIncomingCall: Boolean = false,
  val conversationId: String = "",
  val isMuted: Boolean = false,
  val isSimulation: Boolean = false,
  val contentIntent: PendingIntent? = null,
  val replyAction: NotificationActionSpec? = null,
  val markAsReadAction: NotificationActionSpec? = null,
  val callAcceptAction: NotificationActionSpec? = null,
  val callRejectAction: NotificationActionSpec? = null,
  val micMuteAction: NotificationActionSpec? = null,
  val extraActions: List<NotificationActionSpec> = emptyList(),
  val progressPercent: Int? = null,
)

enum class SystemEventType {
  CHARGING,
  UNLOCK,
  WIFI,
  HOTSPOT,
  DND,
  AIRPLANE,
  RINGER,
}

data class SystemIslandEvent(
  val id: String,
  val type: SystemEventType,
  val title: String,
  val subtitle: String,
  val badgeText: String,
  val isActiveState: Boolean = true,
  val accentColorArgb: Long = 0xFF30D158L,
  val progressPercent: Int? = null,
  val timestampMs: Long = System.currentTimeMillis(),
)

data class IslandSlotState(
  val left: IslandNotification? = null,
  val center: IslandNotification? = null,
  val right: IslandNotification? = null,
  val expandedSlot: SlotKey? = null,
  val isIdleWidgetExpanded: Boolean = false,
  val systemEvent: SystemIslandEvent? = null,
  val isSystemEventExpanded: Boolean = false,
  val activeMedia: MediaPlaybackState? = null,
  val mediaSlotKey: SlotKey? = null,
  val historyItems: List<IslandNotification> = emptyList(),
) {
  fun itemAt(slot: SlotKey): IslandNotification? =
    when (slot) {
      SlotKey.LEFT -> left
      SlotKey.CENTER -> center
      SlotKey.RIGHT -> right
    }

  val hasAnySlot: Boolean
    get() = left != null || center != null || right != null || systemEvent != null

  val expandedItem: IslandNotification?
    get() = expandedSlot?.let { itemAt(it) }
}
