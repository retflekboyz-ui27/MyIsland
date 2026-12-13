package com.example.ui.island

import android.graphics.Bitmap
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.model.CapsuleIconMode
import com.example.core.model.EqualizerStyle
import com.example.core.model.IslandNotification
import com.example.core.model.IslandSettings
import com.example.core.model.IslandStyleMode
import com.example.core.model.MediaPlaybackState
import com.example.core.model.MusicColorMode
import com.example.core.model.MusicCoverShape
import com.example.core.model.NotificationCategory
import com.example.ui.theme.resolveIslandFontFamily
import com.example.ui.theme.resolveIslandFontWeight
import com.example.ui.theme.resolveIslandLetterSpacing

@Composable
fun IdleLensCapsule(
  settings: IslandSettings,
  widthDp: Dp = 112.dp,
  onClick: (() -> Unit)? = null,
  modifier: Modifier = Modifier,
) {
  val shape = RoundedCornerShape(settings.capsuleCornerRadiusDp.dp)
  val borderMod =
    if (settings.capsuleBorderEnabled || settings.islandStyleMode == IslandStyleMode.IOS) {
      val col =
        if (settings.capsuleBorderEnabled) Color(settings.capsuleBorderColorArgb)
        else Color.White.copy(alpha = 0.16f)
      Modifier.border(1.dp, col, shape)
    } else {
      Modifier
    }

  Box(
    modifier =
      modifier
        .width(widthDp)
        .height(settings.capsuleHeightDp.dp)
        .clip(shape)
        .background(Color(settings.capsuleFillColorArgb))
        .then(borderMod)
        .then(
          if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick)
          else Modifier
        ),
    contentAlignment = Alignment.Center,
  ) {
    CameraLensDot()
  }
}

@Composable
fun CameraLensDot(size: Dp = 12.dp) {
  Box(
    modifier =
      Modifier.size(size)
        .clip(CircleShape)
        .background(
          Brush.radialGradient(
            colors = listOf(Color(0xFF3A4A70), Color(0xFF0C1020), Color(0xFF000000))
          )
        )
        .border(1.5.dp, Color(0xFF141418), CircleShape)
  )
}

@Composable
fun RoundSlotCapsule(
  notification: IslandNotification,
  mediaState: MediaPlaybackState?,
  settings: IslandSettings,
  animationsActive: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val sizeDp = settings.capsuleHeightDp.dp
  val shape =
    if (settings.islandStyleMode == IslandStyleMode.ONE_UI) {
      RoundedCornerShape((settings.capsuleCornerRadiusDp * 0.72f).coerceIn(10f, 99f).dp)
    } else {
      CircleShape
    }
  val borderMod =
    if (settings.capsuleBorderEnabled || settings.islandStyleMode == IslandStyleMode.IOS) {
      val col =
        if (settings.capsuleBorderEnabled) Color(settings.capsuleBorderColorArgb)
        else Color.White.copy(alpha = 0.16f)
      Modifier.border(1.dp, col, shape)
    } else {
      Modifier
    }

  Box(
    modifier =
      modifier
        .size(sizeDp)
        .clip(shape)
        .background(Color(settings.capsuleFillColorArgb))
        .then(borderMod)
        .islandCapsuleSemantics(notification)
        .clickable(role = Role.Button, onClick = onClick),
    contentAlignment = Alignment.Center,
  ) {
    when {
      notification.category == NotificationCategory.MEDIA && mediaState != null -> {
        MusicCoverBadge(
          media = mediaState,
          shapeMode = settings.musicCoverShape,
          size = sizeDp - 8.dp,
          animationsActive = animationsActive,
        )
      }
      notification.category == NotificationCategory.CALL -> {
        Box(
          modifier =
            Modifier.size(sizeDp - 6.dp)
              .clip(CircleShape)
              .background(Color(notification.accentColorArgb)),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Call,
            contentDescription = notification.appName,
            tint = Color.White,
            modifier = Modifier.size((sizeDp.value * 0.45f).dp),
          )
        }
      }
      notification.category == NotificationCategory.CHAT -> {
        AvatarCircleBadge(
          avatar = notification.avatarBitmap,
          appIcon = notification.appIconBitmap,
          initials = notification.initials,
          accent = Color(notification.accentColorArgb),
          size = sizeDp - 6.dp,
          preferAppIcon = settings.capsuleIconMode == CapsuleIconMode.APP_ICON && notification.avatarBitmap == null,
        )
      }
      else -> {
        SlotNotificationIcon(
          notification = notification,
          iconMode = settings.capsuleIconMode,
          size = sizeDp - 10.dp,
        )
      }
    }
  }
}

@Composable
fun CenterSlotCapsule(
  notification: IslandNotification,
  mediaState: MediaPlaybackState?,
  settings: IslandSettings,
  cutoutWidthDp: Dp,
  animationsActive: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val heightDp = settings.capsuleHeightDp.dp
  val shape = RoundedCornerShape(settings.capsuleCornerRadiusDp.dp)
  val borderMod =
    when {
      settings.capsuleBorderEnabled ->
        Modifier.border(1.dp, Color(settings.capsuleBorderColorArgb), shape)
      settings.islandStyleMode == IslandStyleMode.IOS ->
        Modifier.border(1.dp, Color.White.copy(alpha = 0.16f), shape)
      settings.islandStyleMode == IslandStyleMode.ONE_UI ->
        Modifier.border(1.dp, Color(notification.accentColorArgb).copy(alpha = 0.35f), shape)
      else -> Modifier
    }

  val fontFamily = resolveIslandFontFamily(settings.islandFontFamily)
  val fontWeight = resolveIslandFontWeight(settings.islandFontWeight)
  val letterSpacing = resolveIslandLetterSpacing(settings.islandFontFamily, settings.islandFontWeight)

  val isCall = notification.category == NotificationCategory.CALL
  val isMedia = notification.category == NotificationCategory.MEDIA && mediaState != null

  val rightText =
    when {
      isCall -> ""
      isMedia -> ""
      notification.shortValue.isNotBlank() -> notification.shortValue
      else -> notification.initials.take(4)
    }

  val widthScale = settings.capsuleWidthScale.coerceIn(0.8f, 1.4f)
  val baseSide = if (isCall || isMedia) 36f else (36f + rightText.length * 5f).coerceIn(36f, 72f)
  val sideWidth = (baseSide * widthScale).dp
  val totalWidth = (sideWidth * 2) + cutoutWidthDp + (16f * widthScale).dp

  Row(
    modifier =
      modifier
        .width(totalWidth)
        .height(heightDp)
        .clip(shape)
        .background(Color(settings.capsuleFillColorArgb))
        .then(borderMod)
        .islandCapsuleSemantics(notification)
        .clickable(role = Role.Button, onClick = onClick)
        .padding(horizontal = 8.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    // Left Wing
    Box(modifier = Modifier.width(sideWidth), contentAlignment = Alignment.CenterStart) {
      when {
        isCall -> {
          Icon(
            imageVector = Icons.Rounded.Call,
            contentDescription = notification.appName,
            tint = Color(notification.accentColorArgb),
            modifier = Modifier.size(18.dp),
          )
        }
        isMedia -> {
          MusicCoverBadge(
            media = mediaState,
            shapeMode = settings.musicCoverShape,
            size = heightDp - 10.dp,
            animationsActive = animationsActive,
          )
        }
        else -> {
          SlotNotificationIcon(
            notification = notification,
            iconMode = settings.capsuleIconMode,
            size = heightDp - 12.dp,
          )
        }
      }
    }

    // Center Camera Cutout Void
    Box(modifier = Modifier.width(cutoutWidthDp), contentAlignment = Alignment.Center) {
      CameraLensDot(size = 11.dp)
    }

    // Right Wing
    Box(modifier = Modifier.width(sideWidth), contentAlignment = Alignment.CenterEnd) {
      when {
        isCall -> {
          IslandEqualizer(
            style = EqualizerStyle.BARS,
            color = Color(notification.accentColorArgb),
            isPlaying = true,
            animationsActive = animationsActive,
            maxHeight = 14.dp,
          )
        }
        isMedia -> {
          val eqColor = resolveMusicAccent(mediaState, settings)
          IslandEqualizer(
            style = settings.musicEqualizerStyle,
            color = eqColor,
            isPlaying = mediaState.isPlaying,
            animationsActive = animationsActive,
            maxHeight = 14.dp,
          )
        }
        notification.category == NotificationCategory.CHAT && notification.avatarBitmap != null -> {
          AvatarCircleBadge(
            avatar = notification.avatarBitmap,
            appIcon = null,
            initials = notification.initials,
            accent = Color(notification.accentColorArgb),
            size = heightDp - 12.dp,
            preferAppIcon = false,
          )
        }
        else -> {
          Text(
            text = rightText,
            color = Color(notification.accentColorArgb),
            fontSize = 12.sp,
            fontFamily = fontFamily,
            fontWeight = fontWeight,
            letterSpacing = letterSpacing,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
fun SlotNotificationIcon(
  notification: IslandNotification,
  iconMode: CapsuleIconMode,
  size: Dp,
) {
  val useAppIcon = iconMode == CapsuleIconMode.APP_ICON && notification.appIconBitmap != null
  if (useAppIcon) {
    Image(
      bitmap = notification.appIconBitmap!!.asImageBitmap(),
      contentDescription = notification.appName,
      contentScale = ContentScale.Crop,
      modifier = Modifier.size(size).clip(CircleShape),
    )
  } else {
    Icon(
      imageVector = categoryVectorIcon(notification.category),
      contentDescription = notification.appName,
      tint = Color(notification.accentColorArgb),
      modifier = Modifier.size(size),
    )
  }
}

@Composable
fun AvatarCircleBadge(
  avatar: Bitmap?,
  appIcon: Bitmap?,
  initials: String,
  accent: Color,
  size: Dp,
  preferAppIcon: Boolean = false,
) {
  when {
    preferAppIcon && appIcon != null -> {
      Image(
        bitmap = appIcon.asImageBitmap(),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.size(size).clip(CircleShape),
      )
    }
    avatar != null -> {
      Image(
        bitmap = avatar.asImageBitmap(),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.size(size).clip(CircleShape).border(1.5.dp, accent, CircleShape),
      )
    }
    else -> {
      Box(
        modifier =
          Modifier.size(size)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(accent, accent.copy(alpha = 0.65f)))),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = initials.ifBlank { "?" },
          color = Color.White,
          fontSize = (size.value * 0.36f).sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
fun MusicCoverBadge(
  media: MediaPlaybackState,
  shapeMode: MusicCoverShape,
  size: Dp,
  animationsActive: Boolean,
) {
  val rotateTransition = rememberInfiniteTransition(label = "vinyl_spin")
  val angle by
    if (media.isPlaying && animationsActive && shapeMode == MusicCoverShape.VINYL_DISC) {
      rotateTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing)),
        label = "disc_angle",
      )
    } else {
      rotateTransition.animateFloat(
        initialValue = 0f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(1000)),
        label = "disc_idle",
      )
    }

  val clipShape =
    when (shapeMode) {
      MusicCoverShape.CIRCLE, MusicCoverShape.VINYL_DISC -> CircleShape
      MusicCoverShape.ROUNDED_SQUARE -> RoundedCornerShape((size.value * 0.25f).dp)
    }

  Box(
    modifier =
      Modifier.size(size)
        .rotate(angle)
        .clip(clipShape)
        .background(
          Brush.linearGradient(
            listOf(Color(media.dominantColorArgb), Color(media.secondaryColorArgb))
          )
        ),
    contentAlignment = Alignment.Center,
  ) {
    if (media.albumArt != null) {
      Image(
        bitmap = media.albumArt.asImageBitmap(),
        contentDescription = media.title,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
    } else {
      Icon(
        imageVector = Icons.Rounded.MusicNote,
        contentDescription = media.title,
        tint = Color.White,
        modifier = Modifier.size(size * 0.55f),
      )
    }
    if (shapeMode == MusicCoverShape.VINYL_DISC) {
      Canvas(modifier = Modifier.size(size * 0.28f)) {
        drawCircle(color = Color.Black)
      }
    }
  }
}

fun resolveMusicAccent(media: MediaPlaybackState, settings: IslandSettings): Color {
  return when (settings.musicColorMode) {
    MusicColorMode.FROM_COVER -> Color(media.dominantColorArgb)
    MusicColorMode.FIXED -> Color(settings.musicFixedColorArgb)
    MusicColorMode.GRADIENT -> Color(media.secondaryColorArgb)
  }
}

fun categoryVectorIcon(category: NotificationCategory): ImageVector =
  when (category) {
    NotificationCategory.CALL -> Icons.Rounded.Call
    NotificationCategory.CHAT -> Icons.AutoMirrored.Rounded.Message
    NotificationCategory.MEDIA -> Icons.Rounded.MusicNote
    NotificationCategory.ACTIVITY -> Icons.Rounded.Bolt
    NotificationCategory.INFO -> Icons.Rounded.Info
  }
