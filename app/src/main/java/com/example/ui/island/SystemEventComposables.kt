package com.example.ui.island

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.AirplanemodeInactive
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material.icons.rounded.WifiTetheringOff
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.accessibility.SystemAccessibilityState
import com.example.core.model.IslandSettings
import com.example.core.model.IslandStyleMode
import com.example.core.model.SystemEventType
import com.example.core.model.SystemIslandEvent
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.resolveIslandFontFamily
import com.example.ui.theme.resolveIslandFontWeight
import com.example.ui.theme.resolveIslandLetterSpacing

@Composable
fun SystemEventCapsule(
  event: SystemIslandEvent,
  settings: IslandSettings,
  cutoutWidthDp: Dp,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val heightDp = settings.capsuleHeightDp.dp
  val shape = RoundedCornerShape(settings.capsuleCornerRadiusDp.dp)
  val accent = Color(event.accentColorArgb)
  val fontFamily = resolveIslandFontFamily(settings.islandFontFamily)
  val fontWeight = resolveIslandFontWeight(settings.islandFontWeight)
  val letterSpacing = resolveIslandLetterSpacing(settings.islandFontFamily, settings.islandFontWeight)

  val borderMod =
    when {
      settings.capsuleBorderEnabled ->
        Modifier.border(1.dp, Color(settings.capsuleBorderColorArgb), shape)
      settings.islandStyleMode == IslandStyleMode.IOS ->
        Modifier.border(1.dp, Color.White.copy(alpha = 0.16f), shape)
      else ->
        Modifier.border(1.dp, accent.copy(alpha = 0.35f), shape)
    }

  val widthScale = settings.capsuleWidthScale.coerceIn(0.8f, 1.4f)
  val sideWidth = ((40f + event.badgeText.length * 5f).coerceIn(40f, 76f) * widthScale).dp
  val totalWidth = (sideWidth * 2) + cutoutWidthDp + (16f * widthScale).dp

  Row(
    modifier =
      modifier
        .width(totalWidth)
        .height(heightDp)
        .clip(shape)
        .background(Color(settings.capsuleFillColorArgb))
        .then(borderMod)
        .clickable(role = Role.Button, onClick = onClick)
        .padding(horizontal = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Box(modifier = Modifier.width(sideWidth), contentAlignment = Alignment.CenterStart) {
      Icon(
        imageVector = systemEventIcon(event),
        contentDescription = event.title,
        tint = accent,
        modifier = Modifier.size(18.dp),
      )
    }
    Box(modifier = Modifier.width(cutoutWidthDp), contentAlignment = Alignment.Center) {
      CameraLensDot(size = 11.dp)
    }
    Box(modifier = Modifier.width(sideWidth), contentAlignment = Alignment.CenterEnd) {
      Text(
        text = event.badgeText,
        color = accent,
        fontFamily = fontFamily,
        fontWeight = fontWeight,
        letterSpacing = letterSpacing,
        fontSize = 12.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
fun ExpandedSystemEventPanel(
  event: SystemIslandEvent,
  settings: IslandSettings,
  accessibility: SystemAccessibilityState,
  onAction: (SystemIslandEvent) -> Unit,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val accent = Color(event.accentColorArgb)
  val fontFamily = resolveIslandFontFamily(settings.islandFontFamily)
  val titleWeight =
    if (settings.forceBoldText) FontWeight.Black
    else resolveIslandFontWeight(settings.islandFontWeight)
  val letterSpacing = resolveIslandLetterSpacing(settings.islandFontFamily, settings.islandFontWeight)
  val textScale = (settings.panelTextScalePercent / 100f).coerceIn(0.8f, 2.0f)

  val iconPulse = remember(event.id) { Animatable(0.72f) }
  LaunchedEffect(event.id) {
    iconPulse.animateTo(1.12f, animationSpec = tween(220))
    iconPulse.animateTo(1.0f, animationSpec = tween(200))
  }

  val panelPad = settings.panelPaddingDp.coerceIn(10f, 22f).dp

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .liquidGlassPanel(
          settings = settings,
          accessibility = accessibility,
          cornerRadius = settings.panelCornerRadiusDp.dp,
        )
        .clickable { onAction(event) }
        .padding(horizontal = panelPad, vertical = (panelPad.value * 0.85f).dp)
        .testTag("island_system_event_panel"),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(44.dp)
            .graphicsLayer {
              scaleX = iconPulse.value
              scaleY = iconPulse.value
            }
            .clip(CircleShape)
            .background(accent.copy(alpha = 0.22f))
            .border(1.2.dp, accent.copy(alpha = 0.65f), CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = systemEventIcon(event),
          contentDescription = event.title,
          tint = accent,
          modifier = Modifier.size(22.dp),
        )
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = event.title,
          color = Color.White,
          fontFamily = fontFamily,
          fontWeight = titleWeight,
          letterSpacing = letterSpacing,
          fontSize = (16f * textScale).sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = event.subtitle,
          color = Color.White.copy(alpha = 0.72f),
          fontFamily = fontFamily,
          fontSize = (12.5f * textScale).sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Surface(
        onClick = onDismiss,
        shape = RoundedCornerShape(99.dp),
        color = accent.copy(alpha = 0.24f),
        contentColor = accent,
      ) {
        Text(
          text = event.badgeText,
          fontFamily = if (event.type == SystemEventType.CHARGING) JetBrainsMonoFamily else fontFamily,
          fontWeight = titleWeight,
          fontSize = (13.5f * textScale).sp,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
      }
    }

    if (event.progressPercent != null) {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(3.dp))
            .background(Color.White.copy(alpha = 0.16f))
      ) {
        Box(
          modifier =
            Modifier.fillMaxWidth(event.progressPercent.coerceIn(0, 100) / 100f)
              .height(6.dp)
              .clip(RoundedCornerShape(3.dp))
              .background(accent)
        )
      }
    }
  }
}

private fun systemEventIcon(event: SystemIslandEvent): ImageVector =
  when (event.type) {
    SystemEventType.CHARGING ->
      if (event.isActiveState) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryStd
    SystemEventType.UNLOCK -> Icons.Rounded.LockOpen
    SystemEventType.WIFI ->
      if (event.isActiveState) Icons.Rounded.Wifi else Icons.Rounded.WifiOff
    SystemEventType.HOTSPOT ->
      if (event.isActiveState) Icons.Rounded.WifiTethering else Icons.Rounded.WifiTetheringOff
    SystemEventType.DND -> Icons.Rounded.DoNotDisturbOn
    SystemEventType.AIRPLANE ->
      if (event.isActiveState) Icons.Rounded.AirplanemodeActive else Icons.Rounded.AirplanemodeInactive
    SystemEventType.RINGER ->
      when {
        event.badgeText.equals("Senyap", ignoreCase = true) || event.badgeText.equals("Silent", ignoreCase = true) ->
          Icons.Rounded.NotificationsOff
        event.badgeText.equals("Getar", ignoreCase = true) || event.badgeText.equals("Vibrate", ignoreCase = true) ->
          Icons.Rounded.Vibration
        else -> Icons.Rounded.NotificationsActive
      }
  }
