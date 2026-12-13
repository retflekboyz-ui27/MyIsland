package com.example.ui.island

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.core.accessibility.SystemAccessibilityState
import com.example.core.model.IslandSettings
import kotlin.math.cos
import kotlin.math.sin

private const val LIQUID_GLASS_AGSL = """
uniform float2 uSize;
uniform float4 uTintColor;
uniform float uAngleRad;
uniform float uRefraction;
uniform float uReflection;
uniform float uSaturation;

half4 main(float2 fragCoord) {
    float2 uv = fragCoord / max(uSize, float2(1.0, 1.0));
    float2 centered = uv - float2(0.5, 0.5);

    // Distance to edge for Fresnel-like glass rim refraction sheen
    float edgeX = min(uv.x, 1.0 - uv.x);
    float edgeY = min(uv.y, 1.0 - uv.y);
    float edgeDist = min(edgeX * (uSize.x / max(uSize.y, 1.0)), edgeY);
    float rim = smoothstep(0.18, 0.0, edgeDist) * uRefraction;

    // Angled specular highlight reflection across top-left glass curve
    float2 dir = float2(cos(uAngleRad), sin(uAngleRad));
    float sweep = clamp(1.0 - (dot(centered + float2(0.32, 0.32), dir) * 1.45 + 0.45), 0.0, 1.0);
    float spec = pow(sweep, 2.2) * 0.24 * uReflection;

    // Subtle chromatic edge tint boost proportional to saturation
    float satBoost = clamp(uSaturation, 0.0, 2.0);
    half3 base = mix(uTintColor.rgb, uTintColor.rgb * half3(1.06, 1.04, 1.12), half(satBoost * 0.25));
    half3 col = base + half3(spec + rim * 0.22);

    float alpha = clamp(uTintColor.a + spec * 0.35 + rim * 0.18, 0.0, 0.98);
    return half4(col * alpha, alpha);
}
"""

@Composable
fun Modifier.liquidGlassPanel(
  settings: IslandSettings,
  accessibility: SystemAccessibilityState,
  cornerRadius: Dp,
  overrideGradientColors: Pair<Color, Color>? = null,
): Modifier {
  val shape = RoundedCornerShape(cornerRadius)
  val forceSolid =
    settings.forceHighContrastSolid ||
      (settings.panelContrastAutoSolid &&
        (accessibility.highTextContrast || accessibility.colorCorrectionOrInversion))

  val baseAlpha =
    if (forceSolid) 0.98f
    else (settings.panelTransparencyPercent.coerceIn(15, 100) / 100f)

  val tintColor = Color(settings.panelTintColorArgb).copy(alpha = baseAlpha)
  val shadowMod =
    if (settings.panelShadowEnabled) {
      Modifier.shadow(elevation = 18.dp, shape = shape, clip = false)
    } else {
      Modifier
    }

  val monoFilter =
    remember(settings.monochromeMode) {
      if (settings.monochromeMode && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val matrix = ColorMatrix().apply { setSaturation(0f) }
        RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(matrix)).asComposeRenderEffect()
      } else {
        null
      }
    }

  val graphicsMod =
    if (monoFilter != null) {
      Modifier.graphicsLayer { renderEffect = monoFilter }
    } else {
      Modifier
    }

  // Fallback gradient matching HTML `.grad` monochrome/tinted liquid glass aesthetic
  val cTop = overrideGradientColors?.first ?: Color(0xFF4A4A4F).copy(alpha = baseAlpha)
  val cMid = Color(0xFF232326).copy(alpha = baseAlpha)
  val cBot = overrideGradientColors?.second ?: Color(0xFF060607).copy(alpha = (baseAlpha + 0.08f).coerceAtMost(0.98f))

  val surfaceMod =
    if (forceSolid) {
      Modifier.background(Color(0xFF0D0D10), shape)
    } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && overrideGradientColors == null) {
      // Android 13+: Cached AGSL RuntimeShader refraction + angled specular reflection
      val angleRad = Math.toRadians(settings.panelReflectionAngleDeg.toDouble()).toFloat()
      val cachedShader = remember { RuntimeShader(LIQUID_GLASS_AGSL) }
      Modifier.drawWithCache {
        cachedShader.setFloatUniform("uSize", size.width.coerceAtLeast(1f), size.height.coerceAtLeast(1f))
        cachedShader.setFloatUniform(
          "uTintColor",
          tintColor.red,
          tintColor.green,
          tintColor.blue,
          baseAlpha,
        )
        cachedShader.setFloatUniform("uAngleRad", angleRad)
        cachedShader.setFloatUniform("uRefraction", if (settings.panelRefractionEnabled) 1f else 0f)
        cachedShader.setFloatUniform("uReflection", if (settings.panelReflectionEnabled) 1f else 0f)
        cachedShader.setFloatUniform("uSaturation", settings.panelSaturationPercent / 100f)

        val shaderBrush = androidx.compose.ui.graphics.ShaderBrush(cachedShader)
        onDrawBehind {
          drawRect(
            brush =
              Brush.verticalGradient(
                colors = listOf(cTop.copy(alpha = baseAlpha * 0.72f), cMid.copy(alpha = baseAlpha * 0.84f), cBot)
              )
          )
          drawRect(brush = shaderBrush)
          if (settings.panelRefractionEnabled) {
            drawRect(
              brush =
                Brush.linearGradient(
                  colors = listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
                  start = Offset.Zero,
                  end = Offset(size.width * 0.6f, size.height * 0.6f),
                ),
              style = Stroke(width = 1.5.dp.toPx()),
            )
          }
        }
      }
    } else {
      // Android 12 & <= 11 (or music gradient mode): layered highlight + vertical gradient
      val highlightAlpha = if (settings.panelReflectionEnabled) 0.22f else 0f
      val radPx = Math.toRadians(settings.panelReflectionAngleDeg.toDouble())
      Modifier.background(
        brush = Brush.verticalGradient(listOf(cTop, cMid, cBot)),
        shape = shape,
      ).drawWithCache {
        val endX = (cos(radPx) * size.width * 0.85).toFloat().coerceAtLeast(1f)
        val endY = (sin(radPx) * size.height * 0.85).toFloat().coerceAtLeast(1f)
        val sheen =
          Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = highlightAlpha), Color.Transparent),
            center = Offset(0f, 0f),
            radius = maxOf(endX, endY, 120f),
          )
        onDrawBehind {
          if (highlightAlpha > 0f) drawRect(brush = sheen)
        }
      }
    }

  val borderMod =
    if (settings.panelBorderEnabled) {
      val borderAlpha = if (forceSolid) 0.45f else 0.16f
      Modifier.border(width = 1.dp, color = Color.White.copy(alpha = borderAlpha), shape = shape)
    } else {
      Modifier
    }

  return this
    .then(shadowMod)
    .clip(shape)
    .then(graphicsMod)
    .then(surfaceMod)
    .then(borderMod)
}
