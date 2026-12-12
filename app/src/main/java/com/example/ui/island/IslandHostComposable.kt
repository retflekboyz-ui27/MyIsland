package com.example.ui.island

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.core.accessibility.CutoutMetrics
import com.example.core.accessibility.SystemAccessibilityState
import com.example.core.model.IslandNotification
import com.example.core.model.IslandSettings
import com.example.core.model.IslandSlotState
import com.example.core.model.MuteDuration
import com.example.core.model.MuteTarget
import com.example.core.model.NotificationActionSpec
import com.example.core.model.SlotKey
import com.example.service.slot.SlotManager
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

@Composable
fun IslandHost(
  slotState: IslandSlotState,
  settings: IslandSettings,
  cutout: CutoutMetrics,
  accessibility: SystemAccessibilityState,
  onOpenSlot: (SlotKey) -> Unit,
  onCloseExpanded: () -> Unit,
  onOpenApp: (IslandNotification) -> Unit,
  onSendReply: (IslandNotification, String) -> Unit,
  onMarkAsRead: (IslandNotification) -> Unit,
  onMute: (IslandNotification, MuteTarget, MuteDuration) -> Unit,
  onExecuteAction: (IslandNotification, NotificationActionSpec) -> Unit,
  onPlayPauseMedia: () -> Unit,
  onSkipPrevMedia: () -> Unit,
  onSkipNextMedia: () -> Unit,
  onSeekMedia: (Long) -> Unit,
  onOpenOutputSwitcher: () -> Unit,
  onInputFocusChanged: (Boolean) -> Unit,
  modifier: Modifier = Modifier,
  topBasePadding: Dp = 6.dp,
  showOutsideScrim: Boolean = true,
) {
  val motion = remember(settings, accessibility) { IslandMotionSpecs.resolve(settings, accessibility) }
  val expandedSlot = slotState.expandedSlot
  val isExpanded = expandedSlot != null
  val visibleRow =
    remember(slotState, settings.expandedCapsuleBehavior) {
      SlotManager.computeVisibleRow(slotState, settings.expandedCapsuleBehavior)
    }

  // Auto-close expanded panel timer (3s to never)
  LaunchedEffect(expandedSlot, settings.panelTimeoutSeconds) {
    if (expandedSlot != null && settings.panelTimeoutSeconds > 0) {
      delay(settings.panelTimeoutSeconds * 1000L)
      onCloseExpanded()
    }
  }

  val shouldShowIdlePill = !slotState.hasAnySlot && !settings.idleModeHidden
  val showCapsuleRow =
    (slotState.hasAnySlot || shouldShowIdlePill) &&
      (visibleRow.longSlot != null || visibleRow.leftRoundSlot != null || visibleRow.rightRoundSlot != null)

  val offsetX = (cutout.cutoutCenterOffsetXDp + settings.offsetXDp).dp
  val offsetY = topBasePadding + settings.capsuleStatusBarOffsetDp.dp + settings.offsetYDp.dp
  val scale = settings.scale.coerceIn(0.75f, 1.35f)
  val cutoutWidth = cutout.cutoutWidthDp.coerceAtLeast(settings.cutoutWidthDp).dp

  var dragOffsetY by remember { mutableFloatStateOf(0f) }

  Box(modifier = modifier.fillMaxSize()) {
    // Full-screen transparent tap-outside catcher when panel is open
    if (isExpanded && showOutsideScrim) {
      Box(
        modifier =
          Modifier.fillMaxSize()
            .clickable(
              interactionSource = remember { MutableInteractionSource() },
              indication = null,
              onClick = {
                onInputFocusChanged(false)
                onCloseExpanded()
              },
            )
            .testTag("island_backdrop_scrim")
      )
    }

    Column(
      modifier =
        Modifier.align(Alignment.TopCenter)
          .offset(x = offsetX, y = offsetY)
          .graphicsLayer {
            scaleX = scale
            scaleY = scale
            transformOrigin = TransformOrigin(0.5f, 0f)
          },
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Top Capsule Row (aligned with status bar / camera cutout)
      AnimatedVisibility(
        visible = showCapsuleRow,
        enter =
          if (motion.animationsActive) {
            fadeIn(motion.contentTween()) +
              scaleIn(
                initialScale = 0.85f,
                animationSpec = motion.floatSpec(),
                transformOrigin = TransformOrigin(0.5f, 0f),
              )
          } else fadeIn(),
        exit =
          if (motion.animationsActive) {
            fadeOut(motion.contentTween()) +
              scaleOut(
                targetScale = 0.82f,
                animationSpec = motion.floatSpec(),
                transformOrigin = TransformOrigin(0.5f, 0f),
              )
          } else fadeOut(),
      ) {
        if (shouldShowIdlePill && !isExpanded) {
          IdleLensCapsule(
            settings = settings,
            modifier = Modifier.testTag("island_idle_pill"),
          )
        } else {
          Row(
            horizontalArrangement = Arrangement.spacedBy(settings.capsuleGapDp.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            val leftItem = visibleRow.leftRoundSlot?.let { slotState.itemAt(it) }
            if (leftItem != null && visibleRow.leftRoundSlot != null) {
              RoundSlotCapsule(
                notification = leftItem,
                mediaState = if (slotState.mediaSlotKey == visibleRow.leftRoundSlot) slotState.activeMedia else null,
                settings = settings,
                animationsActive = motion.animationsActive,
                onClick = { onOpenSlot(visibleRow.leftRoundSlot) },
                modifier = Modifier.testTag("island_capsule_left"),
              )
            }

            val longSlot = visibleRow.longSlot
            val longItem = longSlot?.let { slotState.itemAt(it) }
            if (longItem != null && longSlot != null) {
              CenterSlotCapsule(
                notification = longItem,
                mediaState = if (slotState.mediaSlotKey == longSlot) slotState.activeMedia else null,
                settings = settings,
                cutoutWidthDp = cutoutWidth,
                animationsActive = motion.animationsActive,
                onClick = { onOpenSlot(longSlot) },
                modifier = Modifier.testTag("island_capsule_center"),
              )
            } else if (longSlot != null && (leftItem != null || visibleRow.rightRoundSlot != null)) {
              IdleLensCapsule(
                settings = settings,
                widthDp = cutoutWidth + 32.dp,
                modifier = Modifier.testTag("island_capsule_center_lens"),
              )
            }

            val rightItem = visibleRow.rightRoundSlot?.let { slotState.itemAt(it) }
            if (rightItem != null && visibleRow.rightRoundSlot != null) {
              RoundSlotCapsule(
                notification = rightItem,
                mediaState = if (slotState.mediaSlotKey == visibleRow.rightRoundSlot) slotState.activeMedia else null,
                settings = settings,
                animationsActive = motion.animationsActive,
                onClick = { onOpenSlot(visibleRow.rightRoundSlot) },
                modifier = Modifier.testTag("island_capsule_right"),
              )
            }
          }
        }
      }

      // Expanded Liquid Glass Panel (strictly BELOW status bar, emerges from capsule)
      AnimatedVisibility(
        visible = isExpanded,
        enter =
          if (motion.animationsActive) {
            fadeIn(motion.contentTween()) +
              slideInVertically(initialOffsetY = { -it / 3 }) +
              scaleIn(
                initialScale = 0.72f,
                animationSpec = motion.floatSpec(),
                transformOrigin = TransformOrigin(0.5f, 0f),
              )
          } else fadeIn(),
        exit =
          if (motion.animationsActive) {
            fadeOut(motion.contentTween()) +
              slideOutVertically(targetOffsetY = { -it / 3 }) +
              scaleOut(
                targetScale = 0.72f,
                animationSpec = motion.floatSpec(),
                transformOrigin = TransformOrigin(0.5f, 0f),
              )
          } else fadeOut(),
      ) {
        val activeItem = slotState.expandedItem
        val isMediaPanel = expandedSlot != null && slotState.mediaSlotKey == expandedSlot && slotState.activeMedia != null
        val topGap = if (showCapsuleRow) 10.dp else (cutout.statusBarHeightDp.dp - topBasePadding).coerceAtLeast(24.dp)

        Column {
          Spacer(modifier = Modifier.height(topGap))
          if (activeItem != null || isMediaPanel) {
            AnimatedContent(
              targetState = expandedSlot,
              transitionSpec = { fadeIn() togetherWith fadeOut() },
              label = "expanded_panel_switch",
            ) { targetSlot ->
              val panelBoxMod =
                Modifier.widthIn(max = 368.dp)
                  .padding(horizontal = 10.dp)
                  .offset { IntOffset(0, dragOffsetY.roundToInt()) }
                  .pointerInput(targetSlot) {
                    detectVerticalDragGestures(
                      onDragEnd = {
                        if (dragOffsetY < -60f) {
                          onInputFocusChanged(false)
                          onCloseExpanded()
                        }
                        dragOffsetY = 0f
                      },
                      onDragCancel = { dragOffsetY = 0f },
                    ) { _, dragAmount ->
                      dragOffsetY = (dragOffsetY + dragAmount).coerceIn(-140f, 16f)
                    }
                  }
                  .testTag("island_expanded_panel")

              if (targetSlot == slotState.mediaSlotKey && slotState.activeMedia != null) {
                ExpandedMediaPanel(
                  media = slotState.activeMedia,
                  settings = settings,
                  accessibility = accessibility,
                  animationsActive = motion.animationsActive,
                  onPlayPause = onPlayPauseMedia,
                  onSkipPrev = onSkipPrevMedia,
                  onSkipNext = onSkipNextMedia,
                  onSeekTo = onSeekMedia,
                  onOpenOutputSwitcher = onOpenOutputSwitcher,
                  modifier = panelBoxMod,
                )
              } else {
                val notif = targetSlot?.let { slotState.itemAt(it) }
                if (notif != null) {
                  ExpandedNotificationPanel(
                    notification = notif,
                    settings = settings,
                    accessibility = accessibility,
                    onOpenApp = onOpenApp,
                    onSendReply = onSendReply,
                    onMarkAsRead = onMarkAsRead,
                    onMute = onMute,
                    onExecuteAction = onExecuteAction,
                    onClose = {
                      onInputFocusChanged(false)
                      onCloseExpanded()
                    },
                    onInputFocusChanged = onInputFocusChanged,
                    modifier = panelBoxMod,
                  )
                }
              }
            }
          }
        }
      }
    }
  }
}
