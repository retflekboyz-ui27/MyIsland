package com.example.ui.island

import android.os.SystemClock
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Cast
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.accessibility.SystemAccessibilityState
import com.example.core.model.IslandSettings
import com.example.core.model.MediaPlaybackState
import com.example.core.model.MusicColorMode
import com.example.core.model.MusicCoverShape
import com.example.ui.theme.JetBrainsMonoFamily
import kotlinx.coroutines.delay

@Composable
fun ExpandedMediaPanel(
  media: MediaPlaybackState,
  settings: IslandSettings,
  accessibility: SystemAccessibilityState,
  animationsActive: Boolean,
  onPlayPause: () -> Unit,
  onSkipPrev: () -> Unit,
  onSkipNext: () -> Unit,
  onSeekTo: (Long) -> Unit,
  onOpenOutputSwitcher: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val textScale = (settings.panelTextScalePercent / 100f).coerceIn(0.8f, 2.0f)
  val fontWeightPrimary = if (settings.forceBoldText) FontWeight.Bold else FontWeight.SemiBold
  val accent = resolveMusicAccent(media, settings)

  val gradientOverride =
    when (settings.musicColorMode) {
      MusicColorMode.GRADIENT ->
        Color(media.dominantColorArgb).copy(alpha = 0.55f) to
          Color(media.secondaryColorArgb).copy(alpha = 0.78f)
      MusicColorMode.FIXED ->
        Color(settings.musicFixedColorArgb).copy(alpha = 0.55f) to Color(0xFF0A0A0E)
      MusicColorMode.FROM_COVER -> null
    }

  var nowElapsed by remember(media.id) { mutableLongStateOf(SystemClock.elapsedRealtime()) }
  LaunchedEffect(media.id, media.isPlaying) {
    while (media.isPlaying) {
      nowElapsed = SystemClock.elapsedRealtime()
      delay(500L)
    }
  }

  val livePositionMs = media.estimatedPositionMs(nowElapsed)
  val durationMs = media.durationMs.coerceAtLeast(1L)
  var isDragging by remember { mutableStateOf(false) }
  var dragFraction by remember { mutableFloatStateOf(0f) }
  val sliderFraction =
    if (isDragging) dragFraction else (livePositionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
  val displayedPosMs = if (isDragging) (dragFraction * durationMs).toLong() else livePositionMs
  val remainingMs = (media.durationMs - displayedPosMs).coerceAtLeast(0L)

  val coverShape =
    when (settings.musicCoverShape) {
      MusicCoverShape.CIRCLE, MusicCoverShape.VINYL_DISC -> CircleShape
      MusicCoverShape.ROUNDED_SQUARE -> RoundedCornerShape(14.dp)
    }

  Column(
    modifier =
      modifier
        .fillMaxWidth()
        .liquidGlassPanel(
          settings = settings,
          accessibility = accessibility,
          cornerRadius = 32.dp,
          overrideGradientColors = gradientOverride,
        )
        .padding(horizontal = 18.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // Top app indicator
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      if (media.appIcon != null) {
        Image(
          bitmap = media.appIcon.asImageBitmap(),
          contentDescription = media.appName,
          modifier = Modifier.size(16.dp).clip(CircleShape),
        )
      } else {
        Icon(
          imageVector = Icons.Rounded.MusicNote,
          contentDescription = media.appName,
          tint = accent,
          modifier = Modifier.size(16.dp),
        )
      }
      Text(
        text = media.appName,
        color = Color.White.copy(alpha = 0.72f),
        fontSize = (11.5f * textScale).sp,
        fontWeight = FontWeight.Medium,
      )
    }

    // Main Album + Title + Equalizer Row
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Box(
        modifier =
          Modifier.size(56.dp)
            .clip(coverShape)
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
            modifier = Modifier.size(56.dp),
          )
        } else {
          Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = media.title,
            tint = Color.White,
            modifier = Modifier.size(28.dp),
          )
        }
      }

      Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = media.title,
          color = Color.White,
          fontSize = (17f * textScale).sp,
          fontWeight = fontWeightPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (media.artist.isNotBlank()) {
          Text(
            text = media.artist,
            color = Color.White.copy(alpha = 0.68f),
            fontSize = (13f * textScale).sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }

      IslandEqualizer(
        style = settings.musicEqualizerStyle,
        color = accent,
        isPlaying = media.isPlaying,
        animationsActive = animationsActive,
        maxHeight = 18.dp,
      )
    }

    // Draggable Progress Seekbar + Timestamps
    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
      Slider(
        value = sliderFraction,
        onValueChange = {
          isDragging = true
          dragFraction = it
        },
        onValueChangeFinished = {
          val targetMs = (dragFraction * durationMs).toLong()
          isDragging = false
          onSeekTo(targetMs)
        },
        colors =
          SliderDefaults.colors(
            thumbColor = Color.White,
            activeTrackColor = Color.White,
            inactiveTrackColor = Color.White.copy(alpha = 0.22f),
          ),
        modifier = Modifier.fillMaxWidth().height(26.dp).testTag("media_seek_slider"),
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = formatTrackTime(displayedPosMs),
          fontFamily = JetBrainsMonoFamily,
          color = Color.White.copy(alpha = 0.65f),
          fontSize = 11.5.sp,
        )
        Text(
          text = "-${formatTrackTime(remainingMs)}",
          fontFamily = JetBrainsMonoFamily,
          color = Color.White.copy(alpha = 0.65f),
          fontSize = 11.5.sp,
        )
      }
    }

    // Controls + Output Switcher
    Box(modifier = Modifier.fillMaxWidth()) {
      Row(
        modifier = Modifier.align(Alignment.Center),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        if (settings.musicShowPrevNext) {
          IconButton(
            onClick = onSkipPrev,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("media_prev_btn"),
          ) {
            Icon(
              imageVector = Icons.Rounded.SkipPrevious,
              contentDescription = stringResource(R.string.media_previous),
              tint = Color.White,
              modifier = Modifier.size(30.dp),
            )
          }
        }

        IconButton(
          onClick = onPlayPause,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("media_play_pause_btn"),
        ) {
          Icon(
            imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
            contentDescription =
              stringResource(if (media.isPlaying) R.string.media_pause else R.string.media_play),
            tint = Color.White,
            modifier = Modifier.size(36.dp),
          )
        }

        if (settings.musicShowPrevNext) {
          IconButton(
            onClick = onSkipNext,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("media_next_btn"),
          ) {
            Icon(
              imageVector = Icons.Rounded.SkipNext,
              contentDescription = stringResource(R.string.media_next),
              tint = Color.White,
              modifier = Modifier.size(30.dp),
            )
          }
        }
      }

      if (settings.musicShowOutputButton) {
        IconButton(
          onClick = onOpenOutputSwitcher,
          modifier =
            Modifier.align(Alignment.CenterEnd)
              .minimumInteractiveComponentSize()
              .testTag("media_output_btn"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Cast,
            contentDescription = "${stringResource(R.string.media_output)}: ${media.outputDeviceName}",
            tint = Color.White.copy(alpha = 0.78f),
            modifier = Modifier.size(22.dp),
          )
        }
      }
    }
  }
}

private fun formatTrackTime(ms: Long): String {
  val totalSec = (ms / 1000L).coerceAtLeast(0L)
  val min = totalSec / 60L
  val sec = totalSec % 60L
  return "%d:%02d".format(min, sec)
}
