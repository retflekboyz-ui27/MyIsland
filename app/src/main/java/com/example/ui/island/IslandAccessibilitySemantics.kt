package com.example.ui.island

import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.example.core.model.IslandNotification
import com.example.core.model.NotificationCategory

fun Modifier.islandCapsuleSemantics(
  notification: IslandNotification,
  announceLive: Boolean = false,
): Modifier = semantics {
  contentDescription = "${notification.appName}: ${notification.title}. ${notification.text}".trim()
  if (announceLive) {
    liveRegion = LiveRegionMode.Polite
  }
}

fun Modifier.islandPanelSemantics(
  notification: IslandNotification,
  replyLabel: String,
  markReadLabel: String,
  muteLabel: String,
  closeLabel: String,
  onReply: (() -> Unit)? = null,
  onMarkRead: (() -> Unit)? = null,
  onMute: (() -> Unit)? = null,
  onClose: () -> Unit,
): Modifier = semantics {
  contentDescription = "${notification.appName}, ${notification.title}. ${notification.text}".trim()
  val actions = mutableListOf<CustomAccessibilityAction>()
  if (notification.category == NotificationCategory.CHAT && onReply != null) {
    actions += CustomAccessibilityAction(label = replyLabel) { onReply(); true }
  }
  if (onMarkRead != null) {
    actions += CustomAccessibilityAction(label = markReadLabel) { onMarkRead(); true }
  }
  if (onMute != null) {
    actions += CustomAccessibilityAction(label = muteLabel) { onMute(); true }
  }
  actions += CustomAccessibilityAction(label = closeLabel) { onClose(); true }
  customActions = actions
}
