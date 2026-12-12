package com.example.ui.island

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.model.EqualizerStyle

@Composable
fun IslandEqualizer(
  style: EqualizerStyle,
  color: Color,
  isPlaying: Boolean,
  animationsActive: Boolean,
  modifier: Modifier = Modifier,
  maxHeight: Dp = 16.dp,
) {
  if (style == EqualizerStyle.OFF) return

  val animate = isPlaying && animationsActive
  val infinite = rememberInfiniteTransition(label = "island_eq")

  val phases =
    if (animate) {
      listOf(
        infinite.animateFloat(
          initialValue = 0.25f,
          targetValue = 1.0f,
          animationSpec =
            infiniteRepeatable(
              animation = tween(420, easing = LinearEasing),
              repeatMode = RepeatMode.Reverse,
            ),
          label = "eq0",
        ),
        infinite.animateFloat(
          initialValue = 0.9f,
          targetValue = 0.28f,
          animationSpec =
            infiniteRepeatable(
              animation = tween(520, easing = LinearEasing),
              repeatMode = RepeatMode.Reverse,
            ),
          label = "eq1",
        ),
        infinite.animateFloat(
          initialValue = 0.35f,
          targetValue = 0.95f,
          animationSpec =
            infiniteRepeatable(
              animation = tween(380, easing = LinearEasing),
              repeatMode = RepeatMode.Reverse,
            ),
          label = "eq2",
        ),
        infinite.animateFloat(
          initialValue = 0.75f,
          targetValue = 0.22f,
          animationSpec =
            infiniteRepeatable(
              animation = tween(470, easing = LinearEasing),
              repeatMode = RepeatMode.Reverse,
            ),
          label = "eq3",
        ),
      )
    } else {
      null
    }

  val fractions =
    if (phases != null) {
      phases.map { it.value }
    } else if (isPlaying) {
      listOf(0.55f, 0.9f, 0.45f, 0.75f)
    } else {
      listOf(0.25f, 0.25f, 0.25f, 0.25f)
    }

  when (style) {
    EqualizerStyle.BARS -> {
      Row(
        modifier = modifier.height(maxHeight),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
      ) {
        fractions.forEach { f ->
          Box(
            modifier =
              Modifier.width(2.5.dp)
                .height((maxHeight.value * f).dp.coerceAtLeast(3.dp))
                .clip(RoundedCornerShape(2.dp))
                .background(color)
          )
        }
      }
    }
    EqualizerStyle.WAVE -> {
      val waveFractions = listOf(fractions[0], fractions[1], fractions[2], fractions[3], fractions[1])
      Row(
        modifier = modifier.height(maxHeight),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        waveFractions.forEach { f ->
          Box(
            modifier =
              Modifier.width(2.dp)
                .height((maxHeight.value * f).dp.coerceAtLeast(3.dp))
                .clip(RoundedCornerShape(2.dp))
                .background(color)
          )
        }
      }
    }
    EqualizerStyle.DOTS -> {
      Row(
        modifier = modifier.height(maxHeight),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        fractions.forEach { f ->
          Box(
            modifier =
              Modifier.size(4.dp)
                .alpha(0.35f + 0.65f * f)
                .clip(CircleShape)
                .background(color)
          )
        }
      }
    }
    EqualizerStyle.OFF -> Unit
  }
}
