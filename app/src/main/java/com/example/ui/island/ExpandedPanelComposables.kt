package com.example.ui.island

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.MicOff
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.accessibility.SystemAccessibilityState
import com.example.core.model.IslandNotification
import com.example.core.model.IslandSettings
import com.example.core.model.MuteDuration
import com.example.core.model.MuteTarget
import com.example.core.model.NotificationActionSpec
import com.example.core.model.NotificationCategory
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.resolveIslandFontFamily
import com.example.ui.theme.resolveIslandFontWeight
import com.example.ui.theme.resolveIslandLetterSpacing
import kotlinx.coroutines.delay

@Composable
fun ExpandedNotificationPanel(
  notification: IslandNotification,
  settings: IslandSettings,
  accessibility: SystemAccessibilityState,
  onOpenApp: (IslandNotification) -> Unit,
  onSendReply: (IslandNotification, String) -> Unit,
  onMarkAsRead: (IslandNotification) -> Unit,
  onMute: (IslandNotification, MuteTarget, MuteDuration) -> Unit,
  onExecuteAction: (IslandNotification, NotificationActionSpec) -> Unit,
  onClose: () -> Unit,
  onInputFocusChanged: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
) {
  var isReplying by remember(notification.key) { mutableStateOf(false) }
  var showMutePicker by remember(notification.key) { mutableStateOf(false) }
  var replyText by remember(notification.key) { mutableStateOf("") }
  var micMuted by remember(notification.key) { mutableStateOf(false) }

  val textScale = (settings.panelTextScalePercent / 100f).coerceIn(0.8f, 2.0f)
  val fontFamily = resolveIslandFontFamily(settings.islandFontFamily)
  val titleWeight =
    if (settings.forceBoldText) FontWeight.Black
    else resolveIslandFontWeight(settings.islandFontWeight)
  val bodyWeight =
    if (settings.forceBoldText || titleWeight == FontWeight.Black) FontWeight.Medium
    else FontWeight.Normal
  val letterSpacing = resolveIslandLetterSpacing(settings.islandFontFamily, settings.islandFontWeight)

  val accent = Color(notification.accentColorArgb)
  val panelPad = settings.panelPaddingDp.coerceIn(10f, 24f).dp
  val minHeightMod =
    if (settings.panelMinHeightDp > 0f) Modifier.heightIn(min = settings.panelMinHeightDp.dp)
    else Modifier

  val panelModifier =
    modifier
      .fillMaxWidth()
      .then(minHeightMod)
      .liquidGlassPanel(
        settings = settings,
        accessibility = accessibility,
        cornerRadius = settings.panelCornerRadiusDp.dp,
      )
      .islandPanelSemantics(
        notification = notification,
        replyLabel = stringResource(R.string.action_reply),
        markReadLabel = stringResource(R.string.action_mark_read),
        muteLabel = stringResource(R.string.action_mute),
        closeLabel = stringResource(R.string.action_close),
        onReply =
          if (notification.category == NotificationCategory.CHAT) {
            {
              isReplying = true
              onInputFocusChanged(true)
            }
          } else null,
        onMarkRead = { onMarkAsRead(notification) },
        onMute = { showMutePicker = !showMutePicker },
        onClose = onClose,
      )
      .clickable { onOpenApp(notification) }
      .padding(horizontal = panelPad, vertical = (panelPad.value * 0.85f).dp)

  when (notification.category) {
    NotificationCategory.CALL -> {
      var elapsedSec by remember(notification.key) {
        mutableLongStateOf(((System.currentTimeMillis() - notification.timestampMs) / 1000L).coerceAtLeast(1L))
      }
      LaunchedEffect(notification.key, notification.isOngoingCall) {
        while (notification.isOngoingCall) {
          delay(1000L)
          elapsedSec += 1L
        }
      }

      Row(
        modifier = panelModifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        AvatarCircleBadge(
          avatar = notification.avatarBitmap,
          appIcon = notification.appIconBitmap,
          initials = notification.initials,
          accent = accent,
          size = 48.dp,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            SmallAppBadge(notification)
            Text(
              text =
                if (notification.isOngoingCall) {
                  "${notification.appName} · %d:%02d".format(elapsedSec / 60, elapsedSec % 60)
                } else {
                  notification.appName
                },
              color = Color.White.copy(alpha = 0.68f),
              fontSize = (12f * textScale).sp,
              fontFamily = JetBrainsMonoFamily,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          Text(
            text = notification.title,
            color = Color.White,
            fontSize = (17f * textScale).sp,
            fontFamily = fontFamily,
            fontWeight = titleWeight,
            letterSpacing = letterSpacing,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }

        IconButton(
          onClick = {
            micMuted = !micMuted
            notification.micMuteAction?.let { onExecuteAction(notification, it) }
          },
          modifier =
            Modifier.size(48.dp)
              .clip(CircleShape)
              .background(if (micMuted) Color(0xFFFF9F0A) else Color.White.copy(alpha = 0.18f))
              .testTag("call_mute_mic_btn"),
        ) {
          Icon(
            imageVector = Icons.Rounded.MicOff,
            contentDescription = stringResource(R.string.call_mute_mic),
            tint = Color.White,
          )
        }

        IconButton(
          onClick = {
            val action = notification.callRejectAction
            if (action != null) onExecuteAction(notification, action) else onClose()
          },
          modifier =
            Modifier.size(48.dp)
              .clip(CircleShape)
              .background(Color(0xFFFF453A))
              .testTag("call_end_btn"),
        ) {
          Icon(
            imageVector = Icons.Rounded.CallEnd,
            contentDescription = stringResource(R.string.call_end),
            tint = Color.White,
          )
        }

        if (notification.isIncomingCall && notification.callAcceptAction != null) {
          IconButton(
            onClick = { onExecuteAction(notification, notification.callAcceptAction) },
            modifier =
              Modifier.size(48.dp)
                .clip(CircleShape)
                .background(Color(0xFF30D158))
                .testTag("call_accept_btn"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Call,
              contentDescription = stringResource(R.string.call_accept),
              tint = Color.White,
            )
          }
        }
      }
    }

    NotificationCategory.CHAT -> {
      Column(modifier = panelModifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          AvatarCircleBadge(
            avatar = notification.avatarBitmap,
            appIcon = notification.appIconBitmap,
            initials = notification.initials,
            accent = accent,
            size = 44.dp,
          )
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = notification.title,
              color = Color.White,
              fontSize = (16.5f * textScale).sp,
              fontFamily = fontFamily,
              fontWeight = titleWeight,
              letterSpacing = letterSpacing,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              SmallAppBadge(notification)
              Text(
                text = notification.appName,
                color = accent,
                fontSize = (12f * textScale).sp,
                fontFamily = fontFamily,
                fontWeight = titleWeight,
              )
            }
          }
          if (notification.isMuted) {
            Icon(
              imageVector = Icons.Rounded.NotificationsOff,
              contentDescription = stringResource(R.string.status_muted),
              tint = Color(0xFFFF9F0A),
              modifier = Modifier.size(18.dp),
            )
          }
        }

        if (notification.text.isNotBlank()) {
          Text(
            text = notification.text,
            color = Color.White.copy(alpha = 0.92f),
            fontSize = (14.5f * textScale).sp,
            fontFamily = fontFamily,
            fontWeight = bodyWeight,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
          )
        }

        if (isReplying) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier =
                Modifier.weight(1f)
                  .height(44.dp)
                  .clip(RoundedCornerShape(22.dp))
                  .background(Color.White.copy(alpha = 0.14f))
                  .padding(horizontal = 16.dp),
              contentAlignment = Alignment.CenterStart,
            ) {
              if (replyText.isEmpty()) {
                Text(
                  text = stringResource(R.string.reply_hint, notification.title),
                  color = Color.White.copy(alpha = 0.5f),
                  fontSize = (14f * textScale).sp,
                  fontFamily = fontFamily,
                  maxLines = 1,
                )
              }
              BasicTextField(
                value = replyText,
                onValueChange = { replyText = it },
                singleLine = true,
                textStyle =
                  TextStyle(
                    color = Color.White,
                    fontSize = (14f * textScale).sp,
                    fontFamily = fontFamily,
                  ),
                cursorBrush = SolidColor(Color.White),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions =
                  KeyboardActions(
                    onSend = {
                      if (replyText.isNotBlank()) {
                        onSendReply(notification, replyText)
                        isReplying = false
                        onInputFocusChanged(false)
                      }
                    }
                  ),
                modifier =
                  Modifier.fillMaxWidth()
                    .onFocusChanged { onInputFocusChanged(it.isFocused) }
                    .testTag("chat_reply_input"),
              )
            }
            IconButton(
              onClick = {
                if (replyText.isNotBlank()) {
                  onSendReply(notification, replyText)
                  isReplying = false
                  onInputFocusChanged(false)
                }
              },
              modifier =
                Modifier.size(48.dp)
                  .clip(CircleShape)
                  .background(Color(0xFF30D158))
                  .testTag("chat_send_btn"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.Send,
                contentDescription = stringResource(R.string.action_send),
                tint = Color.White,
                modifier = Modifier.size(20.dp),
              )
            }
          }
        } else {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            PanelActionPill(
              label = stringResource(R.string.action_reply),
              primary = true,
              onClick = {
                isReplying = true
                onInputFocusChanged(true)
              },
              modifier = Modifier.testTag("chat_reply_btn"),
            )
            PanelActionPill(
              label = stringResource(R.string.action_mark_read),
              onClick = { onMarkAsRead(notification) },
              modifier = Modifier.testTag("chat_mark_read_btn"),
            )
            PanelActionPill(
              label = stringResource(R.string.action_mute),
              onClick = { showMutePicker = !showMutePicker },
              modifier = Modifier.testTag("chat_mute_btn"),
            )
          }
        }

        if (showMutePicker) {
          MutePickerBar(
            onSelect = { target, duration ->
              showMutePicker = false
              onMute(notification, target, duration)
            }
          )
        }
      }
    }

    else -> {
      Column(modifier = panelModifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Box(
            modifier =
              Modifier.size(46.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(accent.copy(alpha = 0.24f)),
            contentAlignment = Alignment.Center,
          ) {
            SlotNotificationIcon(
              notification = notification,
              iconMode = settings.capsuleIconMode,
              size = 28.dp,
            )
          }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              SmallAppBadge(notification)
              Text(
                text = notification.appName,
                color = Color.White.copy(alpha = 0.65f),
                fontSize = (12f * textScale).sp,
                fontFamily = fontFamily,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Text(
              text = notification.title,
              color = Color.White,
              fontSize = (17f * textScale).sp,
              fontFamily = fontFamily,
              fontWeight = titleWeight,
              letterSpacing = letterSpacing,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          if (notification.shortValue.isNotBlank()) {
            Text(
              text = notification.shortValue,
              color = accent,
              fontFamily = JetBrainsMonoFamily,
              fontWeight = titleWeight,
              fontSize = (16f * textScale).sp,
            )
          }
        }

        if (notification.text.isNotBlank()) {
          Text(
            text = notification.text,
            color = Color.White.copy(alpha = 0.85f),
            fontSize = (13.5f * textScale).sp,
            fontFamily = fontFamily,
            fontWeight = bodyWeight,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }

        if (notification.progressPercent != null) {
          Box(
            modifier =
              Modifier.fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.18f))
          ) {
            Box(
              modifier =
                Modifier.fillMaxWidth(notification.progressPercent / 100f)
                  .height(6.dp)
                  .clip(RoundedCornerShape(3.dp))
                  .background(accent)
            )
          }
        }

        if (notification.extraActions.isNotEmpty()) {
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            notification.extraActions.take(2).forEach { act ->
              PanelActionPill(
                label = act.title,
                onClick = { onExecuteAction(notification, act) },
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SmallAppBadge(notification: IslandNotification) {
  if (notification.appIconBitmap != null) {
    Image(
      bitmap = notification.appIconBitmap.asImageBitmap(),
      contentDescription = notification.appName,
      modifier = Modifier.size(16.dp).clip(CircleShape),
    )
  } else {
    Icon(
      imageVector = categoryVectorIcon(notification.category),
      contentDescription = notification.appName,
      tint = Color(notification.accentColorArgb),
      modifier = Modifier.size(14.dp),
    )
  }
}

@Composable
private fun PanelActionPill(
  label: String,
  primary: Boolean = false,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(99.dp),
    color = if (primary) Color.White else Color.White.copy(alpha = 0.17f),
    contentColor = if (primary) Color.Black else Color.White,
    modifier = modifier.minimumInteractiveComponentSize(),
  ) {
    Text(
      text = label,
      fontSize = 12.5.sp,
      fontWeight = FontWeight.SemiBold,
      maxLines = 1,
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
    )
  }
}

@Composable
private fun MutePickerBar(onSelect: (MuteTarget, MuteDuration) -> Unit) {
  var target by remember { mutableStateOf(MuteTarget.CONVERSATION) }
  Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      PanelActionPill(
        label = stringResource(R.string.mute_target_chat),
        primary = target == MuteTarget.CONVERSATION,
        onClick = { target = MuteTarget.CONVERSATION },
      )
      PanelActionPill(
        label = stringResource(R.string.mute_target_app),
        primary = target == MuteTarget.APP,
        onClick = { target = MuteTarget.APP },
      )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      PanelActionPill(
        label = stringResource(R.string.mute_1h),
        onClick = { onSelect(target, MuteDuration.ONE_HOUR) },
      )
      PanelActionPill(
        label = stringResource(R.string.mute_today),
        onClick = { onSelect(target, MuteDuration.TODAY) },
      )
      PanelActionPill(
        label = stringResource(R.string.mute_forever),
        onClick = { onSelect(target, MuteDuration.FOREVER) },
      )
    }
  }
}
