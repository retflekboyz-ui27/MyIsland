package com.example.ui.island

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryStd
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.accessibility.SystemAccessibilityState
import com.example.core.idle.IdleWidgetManager
import com.example.core.model.IdleMode
import com.example.core.model.IdleWidgetType
import com.example.core.model.IslandSettings
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.resolveIslandFontFamily
import com.example.ui.theme.resolveIslandFontWeight
import com.example.ui.theme.resolveIslandLetterSpacing
import kotlinx.coroutines.delay

@Composable
fun IdleWidgetCapsule(
  settings: IslandSettings,
  cutoutWidthDp: Dp,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  if (settings.idleMode == IdleMode.CAMERA_PILL) {
    IdleLensCapsule(
      settings = settings,
      widthDp = (106f * settings.capsuleWidthScale.coerceIn(0.8f, 1.4f)).dp,
      modifier = modifier,
    )
    return
  }

  val context = LocalContext.current
  var battery by remember { mutableStateOf(IdleWidgetManager.readBattery(context)) }
  var timeStr by remember { mutableStateOf(IdleWidgetManager.currentTimeString()) }
  var dateStr by remember { mutableStateOf(IdleWidgetManager.currentShortDateString()) }
  val stopwatch by IdleWidgetManager.stopwatch.collectAsStateWithLifecycle()
  val torchOn by IdleWidgetManager.torchEnabled.collectAsStateWithLifecycle()
  var nowElapsed by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

  LaunchedEffect(settings.idleWidgetType) {
    while (true) {
      battery = IdleWidgetManager.readBattery(context)
      timeStr = IdleWidgetManager.currentTimeString()
      dateStr = IdleWidgetManager.currentShortDateString()
      delay(15_000L)
    }
  }

  LaunchedEffect(stopwatch.running) {
    while (stopwatch.running) {
      nowElapsed = SystemClock.elapsedRealtime()
      delay(250L)
    }
    nowElapsed = SystemClock.elapsedRealtime()
  }

  val fontFamily = resolveIslandFontFamily(settings.islandFontFamily)
  val fontWeight = resolveIslandFontWeight(settings.islandFontWeight)
  val letterSpacing = resolveIslandLetterSpacing(settings.islandFontFamily, settings.islandFontWeight)

  val heightDp = settings.capsuleHeightDp.dp
  val shape = RoundedCornerShape(settings.capsuleCornerRadiusDp.dp)
  val borderMod =
    if (settings.capsuleBorderEnabled) {
      Modifier.border(1.dp, Color(settings.capsuleBorderColorArgb), shape)
    } else {
      Modifier
    }

  val widthScale = settings.capsuleWidthScale.coerceIn(0.8f, 1.4f)
  val wingWidth = (56f * widthScale).dp
  val totalWidth = (wingWidth * 2) + cutoutWidthDp + 16.dp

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
    when (settings.idleWidgetType) {
      IdleWidgetType.CLOCK_AND_BATTERY -> {
        Text(
          text = timeStr,
          color = Color.White,
          fontFamily = fontFamily,
          fontWeight = fontWeight,
          letterSpacing = letterSpacing,
          fontSize = 12.sp,
          maxLines = 1,
        )
        CameraLensDot(size = 11.dp)
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
          Icon(
            imageVector =
              if (battery.isCharging) Icons.Rounded.BatteryChargingFull
              else Icons.Rounded.BatteryStd,
            contentDescription = null,
            tint = if (battery.isCharging) Color(0xFF30D158) else Color(0xFF8CE99A),
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = "${battery.levelPercent}%",
            color = if (battery.isCharging) Color(0xFF30D158) else Color.White,
            fontFamily = fontFamily,
            fontWeight = fontWeight,
            letterSpacing = letterSpacing,
            fontSize = 11.5.sp,
            maxLines = 1,
          )
        }
      }

      IdleWidgetType.CLOCK -> {
        Text(
          text = timeStr,
          color = Color.White,
          fontFamily = fontFamily,
          fontWeight = fontWeight,
          letterSpacing = letterSpacing,
          fontSize = 12.sp,
          maxLines = 1,
        )
        CameraLensDot(size = 11.dp)
        Text(
          text = dateStr.substringBefore(","),
          color = Color.White.copy(alpha = 0.72f),
          fontFamily = fontFamily,
          fontWeight = fontWeight,
          fontSize = 11.sp,
          maxLines = 1,
        )
      }

      IdleWidgetType.BATTERY -> {
        Icon(
          imageVector =
            if (battery.isCharging) Icons.Rounded.BatteryChargingFull
            else Icons.Rounded.BatteryStd,
          contentDescription = null,
          tint = if (battery.levelPercent <= 20 && !battery.isCharging) Color(0xFFFF453A) else Color(0xFF30D158),
          modifier = Modifier.size(16.dp),
        )
        CameraLensDot(size = 11.dp)
        Text(
          text = "${battery.levelPercent}%",
          color = if (battery.isCharging) Color(0xFF30D158) else Color.White,
          fontFamily = fontFamily,
          fontWeight = fontWeight,
          letterSpacing = letterSpacing,
          fontSize = 12.sp,
          maxLines = 1,
        )
      }

      IdleWidgetType.DATE -> {
        Icon(
          imageVector = Icons.Rounded.CalendarToday,
          contentDescription = null,
          tint = Color(0xFFFF453A),
          modifier = Modifier.size(14.dp),
        )
        CameraLensDot(size = 11.dp)
        Text(
          text = dateStr,
          color = Color.White,
          fontFamily = fontFamily,
          fontWeight = fontWeight,
          letterSpacing = letterSpacing,
          fontSize = 11.sp,
          maxLines = 1,
        )
      }

      IdleWidgetType.STOPWATCH -> {
        val elapsedSec = stopwatch.currentElapsedMs(nowElapsed) / 1000L
        Icon(
          imageVector = Icons.Rounded.Timer,
          contentDescription = null,
          tint = if (stopwatch.running) Color(0xFFFF9F0A) else Color.White.copy(alpha = 0.75f),
          modifier = Modifier.size(15.dp),
        )
        CameraLensDot(size = 11.dp)
        Text(
          text = "%d:%02d".format(elapsedSec / 60L, elapsedSec % 60L),
          color = if (stopwatch.running) Color(0xFFFF9F0A) else Color.White,
          fontFamily = JetBrainsMonoFamily,
          fontWeight = fontWeight,
          fontSize = 11.5.sp,
          maxLines = 1,
        )
      }

      IdleWidgetType.TORCH_SHORTCUT -> {
        Icon(
          imageVector = if (torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
          contentDescription = null,
          tint = if (torchOn) Color(0xFFFFD60A) else Color.White.copy(alpha = 0.8f),
          modifier = Modifier.size(15.dp),
        )
        CameraLensDot(size = 11.dp)
        Text(
          text = if (torchOn) "ON" else "OFF",
          color = if (torchOn) Color(0xFFFFD60A) else Color.White.copy(alpha = 0.72f),
          fontFamily = fontFamily,
          fontWeight = fontWeight,
          fontSize = 11.5.sp,
          maxLines = 1,
        )
      }

      IdleWidgetType.APP_SHORTCUT -> {
        Icon(
          imageVector = Icons.Rounded.Apps,
          contentDescription = null,
          tint = Color(0xFF7B86FF),
          modifier = Modifier.size(15.dp),
        )
        CameraLensDot(size = 11.dp)
        Text(
          text = settings.idleShortcutPackage.substringAfterLast('.').ifBlank { "App" }.take(6),
          color = Color.White,
          fontFamily = fontFamily,
          fontWeight = fontWeight,
          fontSize = 11.sp,
          maxLines = 1,
        )
      }
    }
  }
}

@Composable
fun ExpandedIdleWidgetPanel(
  settings: IslandSettings,
  accessibility: SystemAccessibilityState,
  onClose: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val battery = remember(settings.idleWidgetType) { IdleWidgetManager.readBattery(context) }
  val stopwatch by IdleWidgetManager.stopwatch.collectAsStateWithLifecycle()
  val torchOn by IdleWidgetManager.torchEnabled.collectAsStateWithLifecycle()
  var nowElapsed by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

  LaunchedEffect(stopwatch.running) {
    while (stopwatch.running) {
      nowElapsed = SystemClock.elapsedRealtime()
      delay(120L)
    }
    nowElapsed = SystemClock.elapsedRealtime()
  }

  val fontFamily = resolveIslandFontFamily(settings.islandFontFamily)
  val fontWeight = resolveIslandFontWeight(settings.islandFontWeight)
  val letterSpacing = resolveIslandLetterSpacing(settings.islandFontFamily, settings.islandFontWeight)
  val panelPad = settings.panelPaddingDp.dp
  val minHeightMod = if (settings.panelMinHeightDp > 0f) Modifier.heightIn(min = settings.panelMinHeightDp.dp) else Modifier

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .then(minHeightMod)
        .liquidGlassPanel(
          settings = settings,
          accessibility = accessibility,
          cornerRadius = settings.panelCornerRadiusDp.dp,
        )
        .padding(horizontal = panelPad, vertical = panelPad),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text =
            when (settings.idleWidgetType) {
              IdleWidgetType.STOPWATCH -> "Stopwatch"
              IdleWidgetType.BATTERY, IdleWidgetType.CLOCK_AND_BATTERY ->
                "${IdleWidgetManager.currentTimeString()} · ${IdleWidgetManager.currentShortDateString()}"
              IdleWidgetType.TORCH_SHORTCUT -> "Senter"
              IdleWidgetType.APP_SHORTCUT -> "Pintasan Aplikasi"
              else -> IdleWidgetManager.currentShortDateString()
            },
          color = Color.White,
          fontFamily = fontFamily,
          fontWeight = fontWeight,
          letterSpacing = letterSpacing,
          fontSize = 17.sp,
        )
        Text(
          text =
            if (battery.isCharging) "Baterai ${battery.levelPercent}% · Mengisi daya"
            else "Baterai ${battery.levelPercent}%",
          color = Color.White.copy(alpha = 0.72f),
          fontFamily = fontFamily,
          fontSize = 13.sp,
        )
      }

      val elapsedMs = stopwatch.currentElapsedMs(nowElapsed)
      val sec = elapsedMs / 1000L
      val tenths = (elapsedMs % 1000L) / 100L
      if (settings.idleWidgetType == IdleWidgetType.STOPWATCH) {
        Text(
          text = "%02d:%02d.%d".format(sec / 60L, sec % 60L, tenths),
          color = Color(0xFFFF9F0A),
          fontFamily = JetBrainsMonoFamily,
          fontWeight = FontWeight.Bold,
          fontSize = 22.sp,
        )
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (settings.idleWidgetType == IdleWidgetType.STOPWATCH) {
        Surface(
          onClick = { IdleWidgetManager.toggleStopwatch() },
          shape = RoundedCornerShape(99.dp),
          color = Color(0xFFFF9F0A),
          contentColor = Color.Black,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("idle_stopwatch_toggle"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = if (stopwatch.running) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = if (stopwatch.running) stringResource(R.string.media_pause) else stringResource(R.string.media_play),
              fontFamily = fontFamily,
              fontWeight = fontWeight,
              fontSize = 13.sp,
            )
          }
        }
        IconButton(
          onClick = { IdleWidgetManager.resetStopwatch() },
          modifier = Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.16f)),
        ) {
          Icon(imageVector = Icons.Rounded.Refresh, contentDescription = "Reset", tint = Color.White)
        }
      } else {
        Surface(
          onClick = { IdleWidgetManager.toggleTorch(context) },
          shape = RoundedCornerShape(99.dp),
          color = if (torchOn) Color(0xFFFFD60A) else Color.White.copy(alpha = 0.16f),
          contentColor = if (torchOn) Color.Black else Color.White,
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = if (torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = if (torchOn) "Matikan Senter" else "Senter",
              fontFamily = fontFamily,
              fontWeight = fontWeight,
              fontSize = 13.sp,
            )
          }
        }
        if (settings.idleShortcutPackage.isNotBlank()) {
          Surface(
            onClick = {
              IdleWidgetManager.launchShortcutApp(context, settings.idleShortcutPackage)
              onClose()
            },
            shape = RoundedCornerShape(99.dp),
            color = Color.White.copy(alpha = 0.16f),
            contentColor = Color.White,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Text(
              text = "Buka App",
              fontFamily = fontFamily,
              fontWeight = fontWeight,
              fontSize = 13.sp,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            )
          }
        }
      }
      Spacer(modifier = Modifier.weight(1f))
      Surface(
        onClick = onClose,
        shape = RoundedCornerShape(99.dp),
        color = Color.White.copy(alpha = 0.14f),
        contentColor = Color.White,
        modifier = Modifier.minimumInteractiveComponentSize(),
      ) {
        Text(
          text = stringResource(R.string.action_close),
          fontFamily = fontFamily,
          fontWeight = FontWeight.SemiBold,
          fontSize = 12.5.sp,
          modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
        )
      }
    }
  }
}
