package com.example.ui.island

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.ui.unit.Dp
import com.example.core.accessibility.SystemAccessibilityState
import com.example.core.model.IslandSettings
import com.example.core.model.MotionPreset

data class ResolvedMotionConfig(
  val animationsActive: Boolean,
  val dampingRatio: Float,
  val stiffness: Float,
  val durationMs: Int,
  val squashStretch: Float,
  val liquidGooActive: Boolean,
) {
  fun floatSpec(): FiniteAnimationSpec<Float> =
    if (!animationsActive) {
      snap()
    } else if (dampingRatio >= 0.98f) {
      tween(durationMillis = durationMs)
    } else {
      spring(dampingRatio = dampingRatio, stiffness = stiffness)
    }

  fun dpSpec(): FiniteAnimationSpec<Dp> =
    if (!animationsActive) {
      snap()
    } else if (dampingRatio >= 0.98f) {
      tween(durationMillis = durationMs)
    } else {
      spring(dampingRatio = dampingRatio, stiffness = stiffness)
    }

  fun contentTween(): TweenSpec<Float> =
    tween(durationMillis = if (animationsActive) (durationMs * 0.7f).toInt().coerceIn(80, 320) else 0)
}

object IslandMotionSpecs {
  fun resolve(
    settings: IslandSettings,
    accessibility: SystemAccessibilityState,
  ): ResolvedMotionConfig {
    val reducedBySystem = settings.followSystemReduceMotion && accessibility.reduceMotion
    val animationsActive = settings.animationsEnabled && !reducedBySystem && settings.motionPreset != MotionPreset.MINIMAL

    // Map bouncinessPercent (0..100) to damping ratio (0.95 down to 0.48)
    val damping =
      if (settings.motionPreset == MotionPreset.MINIMAL || !animationsActive) {
        Spring.DampingRatioNoBouncy
      } else {
        (0.95f - 0.47f * (settings.bouncinessPercent.coerceIn(0, 100) / 100f)).coerceIn(0.42f, 1.0f)
      }

    return ResolvedMotionConfig(
      animationsActive = animationsActive,
      dampingRatio = damping,
      stiffness = settings.stiffness.coerceIn(120f, 800f),
      durationMs = settings.durationMs.coerceIn(80, 700),
      squashStretch = if (animationsActive) settings.squashStretchIntensity.coerceIn(0f, 1.2f) else 0f,
      liquidGooActive = animationsActive && settings.liquidGooEnabled,
    )
  }
}
