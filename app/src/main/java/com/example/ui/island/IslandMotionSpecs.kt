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
import com.example.core.model.LiquidMorphStyle
import com.example.core.model.MotionPreset
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

data class ChannelMotionSpec(
  val animationsActive: Boolean,
  val morphStyle: LiquidMorphStyle,
  val dampingRatio: Float,
  val stiffness: Float,
  val durationMs: Int,
  val squashStretch: Float,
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
    tween(durationMillis = if (animationsActive) (durationMs * 0.7f).toInt().coerceIn(80, 340) else 0)

  /**
   * Computes volume-conserving liquid squeezy scale (scaleX, scaleY) across a 0..1 morph impulse.
   */
  fun computeSqueezyScale(impulseProgress: Float, viscosity: Float): Pair<Float, Float> {
    if (!animationsActive || morphStyle == LiquidMorphStyle.NONE || squashStretch <= 0.01f) {
      return 1f to 1f
    }
    val t = impulseProgress.coerceIn(0f, 1f)
    if (t <= 0f || t >= 1f) return 1f to 1f

    val env = sin(t * PI).toFloat() * exp(-t * (1.8f + (1f - viscosity) * 1.6f))
    val osc = sin(t * PI * 2.5f).toFloat()
    val amp = squashStretch * (0.16f + viscosity * 0.14f) * env

    return when (morphStyle) {
      LiquidMorphStyle.LIQUID_SQUEEZY -> {
        val sx = (1f + osc * amp).coerceIn(0.76f, 1.28f)
        val sy = (1f - osc * amp * 0.85f).coerceIn(0.76f, 1.28f)
        sx to sy
      }
      LiquidMorphStyle.METABALL_DROP -> {
        val pull = sin(t * PI).toFloat() * amp * 1.15f
        val sx = (1f - pull * 0.72f + osc * amp * 0.3f).coerceIn(0.76f, 1.24f)
        val sy = (1f + pull * 1.05f).coerceIn(0.82f, 1.32f)
        sx to sy
      }
      LiquidMorphStyle.ELASTIC_POP -> {
        val pop = (1f + osc * amp * 0.8f).coerceIn(0.82f, 1.24f)
        pop to pop
      }
      LiquidMorphStyle.SMOOTH_FLOW -> {
        val flow = sin(t * PI).toFloat() * amp * 0.45f
        (1f + flow * 0.4f) to (1f - flow * 0.25f)
      }
      LiquidMorphStyle.NONE -> 1f to 1f
    }
  }
}

data class ResolvedMotionConfig(
  val animationsActive: Boolean,
  val capsule: ChannelMotionSpec,
  val panel: ChannelMotionSpec,
  val liquidViscosity: Float,
  val liquidStretch: Float,
  val liquidGooActive: Boolean,
)

object IslandMotionSpecs {
  fun resolve(
    settings: IslandSettings,
    accessibility: SystemAccessibilityState,
  ): ResolvedMotionConfig {
    val reducedBySystem = settings.followSystemReduceMotion && accessibility.reduceMotion
    val globalActive = settings.animationsEnabled && !reducedBySystem

    fun buildChannel(
      preset: MotionPreset,
      morphStyle: LiquidMorphStyle,
      bouncinessPercent: Int,
      stiffness: Float,
      durationMs: Int,
      squashStretch: Float,
    ): ChannelMotionSpec {
      val active = globalActive && preset != MotionPreset.MINIMAL
      val damping =
        if (!active) Spring.DampingRatioNoBouncy
        else (0.95f - 0.50f * (bouncinessPercent.coerceIn(0, 100) / 100f)).coerceIn(0.38f, 1.0f)
      return ChannelMotionSpec(
        animationsActive = active,
        morphStyle = if (active) morphStyle else LiquidMorphStyle.NONE,
        dampingRatio = damping,
        stiffness = stiffness.coerceIn(110f, 820f),
        durationMs = durationMs.coerceIn(80, 750),
        squashStretch = if (active) squashStretch.coerceIn(0f, 1.5f) else 0f,
      )
    }

    val capsuleMotion =
      buildChannel(
        preset = settings.capsuleMotionPreset,
        morphStyle = settings.capsuleMorphStyle,
        bouncinessPercent = settings.capsuleBouncinessPercent,
        stiffness = settings.capsuleStiffness,
        durationMs = settings.capsuleDurationMs,
        squashStretch = settings.capsuleSquashStretch,
      )

    val panelMotion =
      buildChannel(
        preset = settings.panelMotionPreset,
        morphStyle = settings.panelMorphStyle,
        bouncinessPercent = settings.panelBouncinessPercent,
        stiffness = settings.panelStiffness,
        durationMs = settings.panelDurationMs,
        squashStretch = settings.panelSquashStretch,
      )

    return ResolvedMotionConfig(
      animationsActive = capsuleMotion.animationsActive || panelMotion.animationsActive,
      capsule = capsuleMotion,
      panel = panelMotion,
      liquidViscosity = (settings.liquidViscosityPercent / 100f).coerceIn(0f, 1f),
      liquidStretch = (settings.liquidStretchPercent / 100f).coerceIn(0f, 1f),
      liquidGooActive = globalActive && settings.liquidGooEnabled,
    )
  }
}
