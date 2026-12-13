package com.example.ui.island

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.core.accessibility.CutoutMetrics
import com.example.core.accessibility.SystemAccessibilityState
import com.example.core.model.IdleMode
import com.example.core.model.IslandNotification
import com.example.core.model.IslandSettings
import com.example.core.model.IslandSlotState
import com.example.core.model.LiquidMorphStyle
import com.example.core.model.MediaPlaybackState
import com.example.core.model.MuteDuration
import com.example.core.model.MuteTarget
import com.example.core.model.NotificationActionSpec
import com.example.core.model.SlotKey
import com.example.core.model.SystemIslandEvent
import com.example.service.slot.SlotManager
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.delay

@Composable
fun IslandHost(
  slotState: IslandSlotState,
  settings: IslandSettings,
  cutout: CutoutMetrics,
  accessibility: SystemAccessibilityState,
  onOpenSlot: (SlotKey) -> Unit,
  onCloseExpanded: () -> Unit,
  onDismissSlot: (SlotKey) -> Unit = { onCloseExpanded() },
  onSwitchNextSlot: () -> Unit = {},
  onIdleWidgetClick: () -> Unit = {},
  onSystemEventClick: () -> Unit = {},
  onSystemEventAction: (SystemIslandEvent) -> Unit = {},
  onDismissSystemEvent: () -> Unit = {},
  onOpenApp: (IslandNotification) -> Unit,
  onOpenMediaApp: () -> Unit = {},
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
  fillScreen: Boolean = true,
  applyCapsuleOffsetsInCompose: Boolean = true,
  morphTestNonce: Int = 0,
) {
  val motion = remember(settings, accessibility) { IslandMotionSpecs.resolve(settings, accessibility) }
  val expandedSlot = slotState.expandedSlot
  val isIdleExpanded = slotState.isIdleWidgetExpanded
  val isSystemExpanded = slotState.isSystemEventExpanded && slotState.systemEvent != null
  val isExpanded = expandedSlot != null || isIdleExpanded || isSystemExpanded
  val visibleRow =
    remember(slotState, settings.expandedCapsuleBehavior) {
      SlotManager.computeVisibleRow(slotState, settings.expandedCapsuleBehavior)
    }

  // Keep last non-null payload briefly for smooth AnimatedVisibility exit without blanking/freezing
  var cachedSlot by remember { mutableStateOf<SlotKey?>(null) }
  var cachedNotif by remember { mutableStateOf<IslandNotification?>(null) }
  var cachedMedia by remember { mutableStateOf<MediaPlaybackState?>(null) }
  var cachedWasMedia by remember { mutableStateOf(false) }
  var cachedSysEvent by remember { mutableStateOf<SystemIslandEvent?>(null) }

  if (expandedSlot != null) {
    cachedSlot = expandedSlot
    val isMed = slotState.mediaSlotKey == expandedSlot && slotState.activeMedia != null
    cachedWasMedia = isMed
    if (isMed) {
      cachedMedia = slotState.activeMedia
    } else {
      slotState.itemAt(expandedSlot)?.let { cachedNotif = it }
    }
  }
  if (slotState.systemEvent != null) {
    cachedSysEvent = slotState.systemEvent
  }

  // Auto-close user-expanded notification panel timer (3s to never)
  LaunchedEffect(expandedSlot, isIdleExpanded, settings.panelTimeoutSeconds) {
    if ((expandedSlot != null || isIdleExpanded) && settings.panelTimeoutSeconds > 0) {
      delay(settings.panelTimeoutSeconds * 1000L)
      onInputFocusChanged(false)
      onCloseExpanded()
    }
  }

  // Real Liquid Squeezy Morph animatables
  val capsuleMorphImpulse = remember { Animatable(1f) }
  val panelMorphImpulse = remember { Animatable(1f) }

  LaunchedEffect(
    slotState.left?.key,
    slotState.center?.key,
    slotState.right?.key,
    slotState.systemEvent?.id,
    motion.capsule.morphStyle,
    morphTestNonce,
  ) {
    if (motion.capsule.animationsActive && motion.capsule.morphStyle != LiquidMorphStyle.NONE) {
      capsuleMorphImpulse.snapTo(0f)
      capsuleMorphImpulse.animateTo(1f, animationSpec = motion.capsule.floatSpec())
    } else {
      capsuleMorphImpulse.snapTo(1f)
    }
  }

  LaunchedEffect(isExpanded, expandedSlot, slotState.systemEvent?.id, motion.panel.morphStyle, morphTestNonce) {
    if (motion.panel.animationsActive && motion.panel.morphStyle != LiquidMorphStyle.NONE) {
      panelMorphImpulse.snapTo(0f)
      panelMorphImpulse.animateTo(1f, animationSpec = motion.panel.floatSpec())
    } else {
      panelMorphImpulse.snapTo(1f)
    }
  }

  val hasRegularSlots = slotState.left != null || slotState.center != null || slotState.right != null
  val showSystemCapsule = slotState.systemEvent != null && !isExpanded
  val shouldShowIdleCapsule = !slotState.hasAnySlot && settings.idleMode != IdleMode.HIDDEN
  val showCapsuleRow =
    showSystemCapsule ||
      ((hasRegularSlots || (shouldShowIdleCapsule && !isIdleExpanded)) &&
        !isSystemExpanded &&
        (visibleRow.longSlot != null || visibleRow.leftRoundSlot != null || visibleRow.rightRoundSlot != null))

  // Separated Capsule Position vs Panel Position
  val capsuleOffsetX =
    if (applyCapsuleOffsetsInCompose) (cutout.cutoutCenterOffsetXDp + settings.offsetXDp).dp else 0.dp
  val capsuleOffsetY =
    if (applyCapsuleOffsetsInCompose) (topBasePadding + settings.capsuleStatusBarOffsetDp.dp + settings.offsetYDp.dp)
    else 0.dp
  val capsuleScale = settings.scale.coerceIn(0.75f, 1.35f)
  val cutoutWidth = cutout.cutoutWidthDp.coerceAtLeast(settings.cutoutWidthDp).dp

  val panelOffsetX = if (fillScreen) settings.panelOffsetXDp.dp else 0.dp
  val panelOffsetY = settings.panelOffsetYDp.dp
  val panelScale = settings.panelScale.coerceIn(0.8f, 1.15f)

  val (capSquishX, capSquishY) =
    motion.capsule.computeSqueezyScale(capsuleMorphImpulse.value, motion.liquidViscosity)
  val (panSquishX, panSquishY) =
    motion.panel.computeSqueezyScale(panelMorphImpulse.value, motion.liquidViscosity)

  var dragOffsetX by remember(expandedSlot, isIdleExpanded, isSystemExpanded) { mutableFloatStateOf(0f) }
  var dragOffsetY by remember(expandedSlot, isIdleExpanded, isSystemExpanded) { mutableFloatStateOf(0f) }

  val rootMod = if (fillScreen) modifier.fillMaxSize() else modifier.wrapContentSize()

  BoxWithConstraints(modifier = rootMod) {
    val availableWidthDp =
      if (fillScreen && maxWidth.value.isFinite() && maxWidth > 0.dp) maxWidth
      else cutout.screenWidthDp.coerceAtLeast(320f).dp
    val computedPanelWidth =
      (availableWidthDp * (settings.panelWidthPercent.coerceIn(72, 98) / 100f))
        .coerceIn(220.dp, 600.dp)

    // Full-screen transparent tap-outside catcher ONLY when user expanded a notification/idle panel
    if ((expandedSlot != null || isIdleExpanded) && showOutsideScrim) {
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

    // Use Box(Alignment.TopCenter) so CapsuleRow exit NEVER causes ExpandedPanel to jump vertically!
    Box(
      modifier = Modifier.align(Alignment.TopCenter),
      contentAlignment = Alignment.TopCenter,
    ) {
      // Top Capsule Row
      AnimatedVisibility(
        visible = showCapsuleRow,
        enter =
          if (motion.capsule.animationsActive) {
            fadeIn(motion.capsule.contentTween()) +
              scaleIn(
                initialScale = 0.80f,
                animationSpec = motion.capsule.floatSpec(),
                transformOrigin = TransformOrigin(0.5f, 0f),
              )
          } else fadeIn(),
        exit =
          if (motion.capsule.animationsActive) {
            fadeOut(motion.capsule.contentTween()) +
              scaleOut(
                targetScale = 0.78f,
                animationSpec = motion.capsule.floatSpec(),
                transformOrigin = TransformOrigin(0.5f, 0f),
              )
          } else fadeOut(),
      ) {
        Box(
          modifier =
            Modifier.padding(top = capsuleOffsetY.coerceAtLeast(0.dp))
              .offset(x = capsuleOffsetX)
              .graphicsLayer {
                scaleX = capsuleScale * capSquishX
                scaleY = capsuleScale * capSquishY
                transformOrigin = TransformOrigin(0.5f, 0.5f)
              }
        ) {
          when {
            showSystemCapsule && slotState.systemEvent != null -> {
              SystemEventCapsule(
                event = slotState.systemEvent,
                settings = settings,
                cutoutWidthDp = cutoutWidth,
                onClick = onSystemEventClick,
                modifier = Modifier.testTag("island_system_capsule"),
              )
            }
            shouldShowIdleCapsule && !isExpanded -> {
              IdleWidgetCapsule(
                settings = settings,
                cutoutWidthDp = cutoutWidth,
                onClick = onIdleWidgetClick,
                modifier = Modifier.testTag("island_idle_pill"),
              )
            }
            else -> {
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
                    animationsActive = motion.capsule.animationsActive,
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
                    animationsActive = motion.capsule.animationsActive,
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
                    animationsActive = motion.capsule.animationsActive,
                    onClick = { onOpenSlot(visibleRow.rightRoundSlot) },
                    modifier = Modifier.testTag("island_capsule_right"),
                  )
                }
              }
            }
          }
        }
      }

      // Expanded Liquid Glass Panel (pinned independently below capsule/cutout line — zero jump)
      val panelTopOffset =
        if (!fillScreen) {
          0.dp
        } else if (settings.expandedCapsuleBehavior == com.example.core.model.ExpandedCapsuleBehavior.KEEP_ONE_LONG_ONE_ROUND && !isSystemExpanded && !isIdleExpanded) {
          (capsuleOffsetY + settings.capsuleHeightDp.dp + panelOffsetY).coerceAtLeast(0.dp)
        } else {
          ((cutout.statusBarHeightDp * 0.85f).coerceAtLeast(22f).dp + panelOffsetY).coerceAtLeast(0.dp)
        }

      AnimatedVisibility(
        visible = isExpanded,
        enter =
          if (motion.panel.animationsActive) {
            fadeIn(motion.panel.contentTween()) +
              slideInVertically(initialOffsetY = { -it / 3 }) +
              scaleIn(
                initialScale = 0.68f,
                animationSpec = motion.panel.floatSpec(),
                transformOrigin = TransformOrigin(0.5f, 0f),
              )
          } else fadeIn(),
        exit =
          if (motion.panel.animationsActive) {
            fadeOut(motion.panel.contentTween()) +
              slideOutVertically(targetOffsetY = { -it / 3 }) +
              scaleOut(
                targetScale = 0.68f,
                animationSpec = motion.panel.floatSpec(),
                transformOrigin = TransformOrigin(0.5f, 0f),
              )
          } else fadeOut(),
      ) {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          modifier = Modifier.padding(top = panelTopOffset).offset(x = panelOffsetX),
        ) {
          // Liquid Metaball Droplet Bridge visible during morph expansion
          val bridgeStrength =
            if (motion.liquidGooActive && motion.panel.morphStyle != LiquidMorphStyle.NONE) {
              sin(panelMorphImpulse.value.coerceIn(0f, 1f) * Math.PI).toFloat() * motion.liquidStretch
            } else {
              0f
            }

          if (bridgeStrength > 0.04f && fillScreen) {
            LiquidMorphBridge(
              strength = bridgeStrength,
              viscosity = motion.liquidViscosity,
              color = Color(settings.capsuleFillColorArgb),
              heightDp = 14.dp,
            )
          }

          val sysEventToRender = slotState.systemEvent ?: cachedSysEvent
          if (isSystemExpanded && sysEventToRender != null) {
            val sysMod =
              Modifier.width(computedPanelWidth)
                .graphicsLayer {
                  scaleX = panelScale * panSquishX
                  scaleY = panelScale * panSquishY
                  alpha = (1f - (abs(dragOffsetX) / 320f)).coerceIn(0.45f, 1f)
                  transformOrigin = TransformOrigin(0.5f, 0f)
                }
                .offset { IntOffset(dragOffsetX.roundToInt(), dragOffsetY.roundToInt()) }
                .pointerInput(sysEventToRender.id) {
                  detectDragGestures(
                    onDragEnd = {
                      if (dragOffsetY < -44f || abs(dragOffsetX) > 64f) {
                        onDismissSystemEvent()
                      }
                      dragOffsetX = 0f
                      dragOffsetY = 0f
                    },
                    onDragCancel = {
                      dragOffsetX = 0f
                      dragOffsetY = 0f
                    },
                  ) { _, dragAmount ->
                    if (abs(dragAmount.x) >= abs(dragAmount.y)) {
                      dragOffsetX = (dragOffsetX + dragAmount.x).coerceIn(-200f, 200f)
                    } else {
                      dragOffsetY = (dragOffsetY + dragAmount.y).coerceIn(-120f, 20f)
                    }
                  }
                }

            ExpandedSystemEventPanel(
              event = sysEventToRender,
              settings = settings,
              accessibility = accessibility,
              onAction = onSystemEventAction,
              onDismiss = onDismissSystemEvent,
              modifier = sysMod,
            )
          } else if (isIdleExpanded) {
            val idleMod =
              Modifier.width(computedPanelWidth)
                .graphicsLayer {
                  scaleX = panelScale * panSquishX
                  scaleY = panelScale * panSquishY
                  transformOrigin = TransformOrigin(0.5f, 0f)
                }
                .offset { IntOffset(dragOffsetX.roundToInt(), dragOffsetY.roundToInt()) }
                .pointerInput("idle_panel") {
                  detectDragGestures(
                    onDragEnd = {
                      if (dragOffsetY < -56f || dragOffsetX < -76f) {
                        onCloseExpanded()
                      }
                      dragOffsetX = 0f
                      dragOffsetY = 0f
                    },
                    onDragCancel = {
                      dragOffsetX = 0f
                      dragOffsetY = 0f
                    },
                  ) { _, dragAmount ->
                    if (abs(dragAmount.x) > abs(dragAmount.y)) {
                      dragOffsetX = (dragOffsetX + dragAmount.x).coerceIn(-160f, 40f)
                    } else {
                      dragOffsetY = (dragOffsetY + dragAmount.y).coerceIn(-140f, 20f)
                    }
                  }
                }
                .testTag("island_idle_expanded_panel")

            ExpandedIdleWidgetPanel(
              settings = settings,
              accessibility = accessibility,
              onClose = onCloseExpanded,
              modifier = idleMod,
            )
          } else {
            val renderSlot = expandedSlot ?: cachedSlot
            AnimatedContent(
              targetState = renderSlot,
              transitionSpec = { fadeIn() togetherWith fadeOut() },
              label = "expanded_panel_switch",
            ) { targetSlot ->
              val panelBoxMod =
                Modifier.width(computedPanelWidth)
                  .graphicsLayer {
                    scaleX = panelScale * panSquishX
                    scaleY = panelScale * panSquishY
                    val dragAlpha = (1f - (abs(dragOffsetX) / 360f)).coerceIn(0.45f, 1f)
                    alpha = dragAlpha
                    transformOrigin = TransformOrigin(0.5f, 0f)
                  }
                  .offset { IntOffset(dragOffsetX.roundToInt(), dragOffsetY.roundToInt()) }
                  .pointerInput(targetSlot) {
                    var axisLock = 0 // 0=none, 1=horizontal, 2=vertical
                    detectDragGestures(
                      onDragStart = { axisLock = 0 },
                      onDragEnd = {
                        when {
                          dragOffsetY < -56f -> {
                            onInputFocusChanged(false)
                            onCloseExpanded()
                          }
                          dragOffsetX < -80f && targetSlot != null -> {
                            onInputFocusChanged(false)
                            onDismissSlot(targetSlot)
                          }
                          dragOffsetX > 80f -> {
                            onInputFocusChanged(false)
                            onSwitchNextSlot()
                          }
                        }
                        dragOffsetX = 0f
                        dragOffsetY = 0f
                        axisLock = 0
                      },
                      onDragCancel = {
                        dragOffsetX = 0f
                        dragOffsetY = 0f
                        axisLock = 0
                      },
                    ) { _, dragAmount ->
                      if (axisLock == 0) {
                        axisLock = if (abs(dragAmount.x) >= abs(dragAmount.y)) 1 else 2
                      }
                      if (axisLock == 1) {
                        dragOffsetX = (dragOffsetX + dragAmount.x).coerceIn(-240f, 240f)
                      } else {
                        dragOffsetY = (dragOffsetY + dragAmount.y).coerceIn(-150f, 20f)
                      }
                    }
                  }
                  .testTag("island_expanded_panel")

              val isLiveMedia = targetSlot != null && targetSlot == slotState.mediaSlotKey && slotState.activeMedia != null
              val mediaToRender = if (isLiveMedia) slotState.activeMedia else if (cachedWasMedia) cachedMedia else null
              val notifToRender = targetSlot?.let { slotState.itemAt(it) } ?: cachedNotif

              if ((isLiveMedia || (expandedSlot == null && cachedWasMedia)) && mediaToRender != null) {
                ExpandedMediaPanel(
                  media = mediaToRender,
                  settings = settings,
                  accessibility = accessibility,
                  animationsActive = motion.panel.animationsActive,
                  onPlayPause = onPlayPauseMedia,
                  onSkipPrev = onSkipPrevMedia,
                  onSkipNext = onSkipNextMedia,
                  onSeekTo = onSeekMedia,
                  onOpenOutputSwitcher = onOpenOutputSwitcher,
                  onOpenApp = onOpenMediaApp,
                  modifier = panelBoxMod,
                )
              } else if (notifToRender != null) {
                ExpandedNotificationPanel(
                  notification = notifToRender,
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

@Composable
private fun LiquidMorphBridge(
  strength: Float,
  viscosity: Float,
  color: Color,
  heightDp: Dp,
) {
  Canvas(
    modifier = Modifier.width(120.dp).height(heightDp)
  ) {
    val w = size.width
    val h = size.height
    val cx = w / 2f
    val topHalf = (28f + viscosity * 20f) * strength
    val waistHalf = (8f + viscosity * 14f) * strength
    val bottomHalf = (36f + viscosity * 26f) * strength

    val path =
      Path().apply {
        moveTo(cx - topHalf, 0f)
        cubicTo(
          cx - waistHalf,
          h * 0.35f,
          cx - waistHalf,
          h * 0.65f,
          cx - bottomHalf,
          h,
        )
        lineTo(cx + bottomHalf, h)
        cubicTo(
          cx + waistHalf,
          h * 0.65f,
          cx + waistHalf,
          h * 0.35f,
          cx + topHalf,
          0f,
        )
        close()
      }
    drawPath(path = path, color = color.copy(alpha = (0.65f * strength).coerceIn(0f, 0.85f)))
  }
}
