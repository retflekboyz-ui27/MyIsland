package com.example.ui.customize

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.BorderStyle
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.model.CapsuleIconMode
import com.example.core.model.IslandFontFamily
import com.example.core.model.IslandFontWeight
import com.example.core.model.IslandOrientation
import com.example.core.model.IslandSettings
import com.example.core.model.LiquidMorphStyle
import com.example.core.model.MotionPreset
import com.example.ui.components.GroupDivider
import com.example.ui.components.GroupedSettingsCard
import com.example.ui.components.SettingChipSelectorRow
import com.example.ui.components.SettingSliderRow
import com.example.ui.components.SettingToggleRow
import com.example.ui.components.SettingsSectionHeader
import kotlin.math.roundToInt

enum class TargetLayer {
  CAPSULE,
  PANEL,
}

@Composable
fun LayerSwitcherBar(
  selected: TargetLayer,
  onSelect: (TargetLayer) -> Unit,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant)
        .padding(4.dp),
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    listOf(TargetLayer.CAPSULE to "Kapsul", TargetLayer.PANEL to "Panel").forEach { (layer, label) ->
      val active = selected == layer
      Surface(
        onClick = { onSelect(layer) },
        shape = RoundedCornerShape(12.dp),
        color = if (active) MaterialTheme.colorScheme.surface else Color.Transparent,
        shadowElevation = if (active) 2.dp else 0.dp,
        modifier = Modifier.weight(1f).minimumInteractiveComponentSize(),
      ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
          Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color =
              if (active) MaterialTheme.colorScheme.onSurface
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
fun ShapePositionEditor(
  settings: IslandSettings,
  onUpdate: ((IslandSettings) -> IslandSettings) -> Unit,
) {
  var target by remember { mutableStateOf(TargetLayer.CAPSULE) }

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    LayerSwitcherBar(selected = target, onSelect = { target = it })

    if (target == TargetLayer.CAPSULE) {
      SettingsSectionHeader("Ukuran & Bentuk Kapsul")
      GroupedSettingsCard {
        SettingSliderRow(
          title = "Tinggi kapsul",
          valueText = "${settings.capsuleHeightDp.roundToInt()} dp",
          value = settings.capsuleHeightDp,
          valueRange = 28f..48f,
          onValueChange = { v -> onUpdate { it.copy(capsuleHeightDp = v) } },
        )
        GroupDivider()
        SettingSliderRow(
          title = "Lebar sayap kapsul",
          valueText = "${(settings.capsuleWidthScale * 100).roundToInt()}%",
          value = settings.capsuleWidthScale,
          valueRange = 0.8f..1.4f,
          onValueChange = { v -> onUpdate { it.copy(capsuleWidthScale = v) } },
        )
        GroupDivider()
        SettingSliderRow(
          title = "Jarak antar kapsul",
          valueText = "${settings.capsuleGapDp.roundToInt()} dp",
          value = settings.capsuleGapDp,
          valueRange = 2f..18f,
          onValueChange = { v -> onUpdate { it.copy(capsuleGapDp = v) } },
        )
        GroupDivider()
        SettingSliderRow(
          title = "Radius sudut kapsul",
          valueText = "${settings.capsuleCornerRadiusDp.roundToInt()} dp",
          value = settings.capsuleCornerRadiusDp,
          valueRange = 8f..99f,
          onValueChange = { v -> onUpdate { it.copy(capsuleCornerRadiusDp = v) } },
        )
      }

      SettingsSectionHeader("Posisi Kapsul & Kamera")
      GroupedSettingsCard {
        SettingSliderRow(
          title = "Posisi Horizontal Kapsul (X)",
          valueText = "${settings.offsetXDp.roundToInt()} dp",
          value = settings.offsetXDp,
          valueRange = -48f..48f,
          onValueChange = { v -> onUpdate { it.copy(offsetXDp = v) } },
        )
        GroupDivider()
        SettingSliderRow(
          title = "Posisi Vertikal Kapsul (Y)",
          valueText = "${settings.offsetYDp.roundToInt()} dp",
          value = settings.offsetYDp,
          valueRange = -14f..36f,
          onValueChange = { v -> onUpdate { it.copy(offsetYDp = v) } },
        )
        GroupDivider()
        SettingSliderRow(
          title = "Jarak ke status bar",
          valueText = "${settings.capsuleStatusBarOffsetDp.roundToInt()} dp",
          value = settings.capsuleStatusBarOffsetDp,
          valueRange = -6f..18f,
          onValueChange = { v -> onUpdate { it.copy(capsuleStatusBarOffsetDp = v) } },
        )
        GroupDivider()
        SettingSliderRow(
          title = "Skala kapsul",
          valueText = "${(settings.scale * 100).roundToInt()}%",
          value = settings.scale,
          valueRange = 0.75f..1.35f,
          onValueChange = { v -> onUpdate { it.copy(scale = v) } },
        )
        GroupDivider()
        SettingSliderRow(
          title = "Lebar ruang kamera",
          valueText = "${settings.cutoutWidthDp.roundToInt()} dp",
          value = settings.cutoutWidthDp,
          valueRange = 18f..64f,
          onValueChange = { v -> onUpdate { it.copy(cutoutWidthDp = v) } },
        )
        GroupDivider()
        SettingChipSelectorRow(
          title = "Orientasi",
          options =
            listOf(
              IslandOrientation.FOLLOW_CUTOUT to "Ikuti Cutout",
              IslandOrientation.PORTRAIT_TOP to "Atas Potret",
            ),
          selected = settings.orientation,
          onSelect = { o -> onUpdate { it.copy(orientation = o) } },
        )
        GroupDivider()
        SettingChipSelectorRow(
          title = "Ikon di kapsul",
          options =
            listOf(
              CapsuleIconMode.APP_ICON to "Ikon Aplikasi",
              CapsuleIconMode.CATEGORY_ICON to "Ikon Jenis",
            ),
          selected = settings.capsuleIconMode,
          onSelect = { m -> onUpdate { it.copy(capsuleIconMode = m) } },
        )
      }
    } else {
      SettingsSectionHeader("Ukuran & Bentuk Panel")
      GroupedSettingsCard {
        SettingSliderRow(
          title = "Lebar panel terhadap layar",
          valueText = "${settings.panelWidthPercent}%",
          value = settings.panelWidthPercent.toFloat(),
          valueRange = 72f..98f,
          onValueChange = { v -> onUpdate { it.copy(panelWidthPercent = v.roundToInt()) } },
        )
        GroupDivider()
        SettingSliderRow(
          title = "Radius sudut panel",
          valueText = "${settings.panelCornerRadiusDp.roundToInt()} dp",
          value = settings.panelCornerRadiusDp,
          valueRange = 16f..46f,
          onValueChange = { v -> onUpdate { it.copy(panelCornerRadiusDp = v) } },
        )
        GroupDivider()
        SettingSliderRow(
          title = "Padding isi panel",
          valueText = "${settings.panelPaddingDp.roundToInt()} dp",
          value = settings.panelPaddingDp,
          valueRange = 10f..24f,
          onValueChange = { v -> onUpdate { it.copy(panelPaddingDp = v) } },
        )
        GroupDivider()
        SettingSliderRow(
          title = "Tinggi minimal panel",
          valueText = if (settings.panelMinHeightDp <= 0f) "Otomatis" else "${settings.panelMinHeightDp.roundToInt()} dp",
          value = settings.panelMinHeightDp,
          valueRange = 0f..180f,
          onValueChange = { v -> onUpdate { it.copy(panelMinHeightDp = v) } },
        )
      }

      SettingsSectionHeader("Posisi & Skala Panel")
      GroupedSettingsCard {
        SettingSliderRow(
          title = "Offset Horizontal Panel (X)",
          valueText = "${settings.panelOffsetXDp.roundToInt()} dp",
          value = settings.panelOffsetXDp,
          valueRange = -40f..40f,
          onValueChange = { v -> onUpdate { it.copy(panelOffsetXDp = v) } },
        )
        GroupDivider()
        SettingSliderRow(
          title = "Jarak Panel dari Kapsul (Y)",
          valueText = "${settings.panelOffsetYDp.roundToInt()} dp",
          value = settings.panelOffsetYDp,
          valueRange = 0f..48f,
          onValueChange = { v -> onUpdate { it.copy(panelOffsetYDp = v) } },
        )
        GroupDivider()
        SettingSliderRow(
          title = "Skala Panel",
          valueText = "${(settings.panelScale * 100).roundToInt()}%",
          value = settings.panelScale,
          valueRange = 0.80f..1.15f,
          onValueChange = { v -> onUpdate { it.copy(panelScale = v) } },
        )
      }
    }
  }
}

@Composable
fun AnimationEditor(
  settings: IslandSettings,
  onSelectCapsulePreset: (MotionPreset) -> Unit,
  onSelectPanelPreset: (MotionPreset) -> Unit,
  onTriggerMorphTest: () -> Unit,
  onUpdate: ((IslandSettings) -> IslandSettings) -> Unit,
) {
  var target by remember { mutableStateOf(TargetLayer.CAPSULE) }

  val morphOptions =
    listOf(
      LiquidMorphStyle.LIQUID_SQUEEZY to "Liquid Squeezy",
      LiquidMorphStyle.METABALL_DROP to "Metaball Tetes",
      LiquidMorphStyle.ELASTIC_POP to "Elastis Kenyal",
      LiquidMorphStyle.SMOOTH_FLOW to "Aliran Halus",
      LiquidMorphStyle.NONE to "Mati",
    )

  val presetOptions =
    listOf(
      MotionPreset.BOUNCY to "Memantul",
      MotionPreset.SMOOTH to "Halus",
      MotionPreset.FAST to "Cepat",
      MotionPreset.MINIMAL to "Minimal",
    )

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    GroupedSettingsCard {
      SettingToggleRow(
        icon = Icons.Rounded.Animation,
        title = "Aktifkan semua animasi",
        checked = settings.animationsEnabled,
        onCheckedChange = { on -> onUpdate { it.copy(animationsEnabled = on) } },
      )
    }

    Button(
      onClick = onTriggerMorphTest,
      modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
    ) {
      Text("Uji Animasi Liquid Squeezy Morph Sekarang")
    }

    LayerSwitcherBar(selected = target, onSelect = { target = it })

    if (target == TargetLayer.CAPSULE) {
      SettingsSectionHeader("Animasi & Morph Kapsul")
      GroupedSettingsCard {
        SettingChipSelectorRow(
          title = "Gaya morph kapsul",
          options = morphOptions,
          selected = settings.capsuleMorphStyle,
          onSelect = { m ->
            onUpdate { it.copy(capsuleMorphStyle = m) }
            onTriggerMorphTest()
          },
        )
        GroupDivider()
        SettingChipSelectorRow(
          title = "Preset pegas kapsul",
          options = presetOptions,
          selected = settings.capsuleMotionPreset,
          onSelect = {
            onSelectCapsulePreset(it)
            onTriggerMorphTest()
          },
        )
        GroupDivider()
        SettingSliderRow(
          title = "Kekenyalan kapsul",
          valueText = "${settings.capsuleBouncinessPercent}%",
          value = settings.capsuleBouncinessPercent.toFloat(),
          valueRange = 0f..100f,
          onValueChange = { v -> onUpdate { it.copy(capsuleBouncinessPercent = v.roundToInt()) } },
        )
        GroupDivider()
        SettingSliderRow(
          title = "Kekakuan pegas kapsul",
          valueText = "${settings.capsuleStiffness.roundToInt()}",
          value = settings.capsuleStiffness,
          valueRange = 120f..700f,
          onValueChange = { v -> onUpdate { it.copy(capsuleStiffness = v) } },
        )
        GroupDivider()
        SettingSliderRow(
          title = "Durasi animasi kapsul",
          valueText = "${settings.capsuleDurationMs} ms",
          value = settings.capsuleDurationMs.toFloat(),
          valueRange = 100f..650f,
          onValueChange = { v -> onUpdate { it.copy(capsuleDurationMs = v.roundToInt()) } },
        )
        GroupDivider()
        SettingSliderRow(
          title = "Squeezy kapsul (gepeng-melar)",
          valueText = "${(settings.capsuleSquashStretch * 100).roundToInt()}%",
          value = settings.capsuleSquashStretch,
          valueRange = 0f..1.5f,
          onValueChange = { v -> onUpdate { it.copy(capsuleSquashStretch = v) } },
        )
      }
    } else {
      SettingsSectionHeader("Animasi & Morph Panel")
      GroupedSettingsCard {
        SettingChipSelectorRow(
          title = "Gaya morph panel",
          options = morphOptions,
          selected = settings.panelMorphStyle,
          onSelect = { m ->
            onUpdate { it.copy(panelMorphStyle = m) }
            onTriggerMorphTest()
          },
        )
        GroupDivider()
        SettingChipSelectorRow(
          title = "Preset pegas panel",
          options = presetOptions,
          selected = settings.panelMotionPreset,
          onSelect = {
            onSelectPanelPreset(it)
            onTriggerMorphTest()
          },
        )
        GroupDivider()
        SettingSliderRow(
          title = "Kekenyalan panel",
          valueText = "${settings.panelBouncinessPercent}%",
          value = settings.panelBouncinessPercent.toFloat(),
          valueRange = 0f..100f,
          onValueChange = { v -> onUpdate { it.copy(panelBouncinessPercent = v.roundToInt()) } },
        )
        GroupDivider()
        SettingSliderRow(
          title = "Kekakuan pegas panel",
          valueText = "${settings.panelStiffness.roundToInt()}",
          value = settings.panelStiffness,
          valueRange = 120f..700f,
          onValueChange = { v -> onUpdate { it.copy(panelStiffness = v) } },
        )
        GroupDivider()
        SettingSliderRow(
          title = "Durasi animasi panel",
          valueText = "${settings.panelDurationMs} ms",
          value = settings.panelDurationMs.toFloat(),
          valueRange = 100f..700f,
          onValueChange = { v -> onUpdate { it.copy(panelDurationMs = v.roundToInt()) } },
        )
        GroupDivider()
        SettingSliderRow(
          title = "Squeezy panel (gepeng-melar)",
          valueText = "${(settings.panelSquashStretch * 100).roundToInt()}%",
          value = settings.panelSquashStretch,
          valueRange = 0f..1.5f,
          onValueChange = { v -> onUpdate { it.copy(panelSquashStretch = v) } },
        )
      }
    }

    SettingsSectionHeader("Fisika Cairan (Liquid Squeezy & Metaball)")
    GroupedSettingsCard {
      SettingToggleRow(
        icon = Icons.Rounded.WaterDrop,
        title = "Jembatan cairan metaball (kapsul ↔ panel)",
        subtitle = "Menampilkan tarikan tetesan cair saat panel keluar atau masuk",
        checked = settings.liquidGooEnabled,
        onCheckedChange = { on -> onUpdate { it.copy(liquidGooEnabled = on) } },
      )
      GroupDivider()
      SettingSliderRow(
        title = "Kekentalan cairan (viscosity)",
        valueText = "${settings.liquidViscosityPercent}%",
        value = settings.liquidViscosityPercent.toFloat(),
        valueRange = 0f..100f,
        onValueChange = { v -> onUpdate { it.copy(liquidViscosityPercent = v.roundToInt()) } },
      )
      GroupDivider()
      SettingSliderRow(
        title = "Tarikan jembatan cairan",
        valueText = "${settings.liquidStretchPercent}%",
        value = settings.liquidStretchPercent.toFloat(),
        valueRange = 0f..100f,
        onValueChange = { v -> onUpdate { it.copy(liquidStretchPercent = v.roundToInt()) } },
      )
    }
  }
}

@Composable
fun VisualStyleEditor(
  settings: IslandSettings,
  onUpdate: ((IslandSettings) -> IslandSettings) -> Unit,
) {
  val capsuleColorOptions =
    listOf(
      0xFF000000L to "Hitam Pekat",
      0xFF101016L to "Obsidian",
      0xFF161332L to "Midnight Indigo",
      0xFF1F2026L to "Graphite",
    )
  val panelTintOptions =
    listOf(
      0xFF1A1A22L to "Kaca Gelap",
      0xFF050507L to "iOS Pekat",
      0xFF1C2030L to "OneUI Slate",
      0xFF231F44L to "Indigo Tint",
    )

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    SettingsSectionHeader("Font Dynamic Island (Gaya iPhone)")
    GroupedSettingsCard {
      SettingChipSelectorRow(
        title = "Gaya huruf Island",
        options =
          listOf(
            IslandFontFamily.SF_PRO_STYLE to "iPhone (SF Style)",
            IslandFontFamily.INTER to "Inter Modern",
            IslandFontFamily.PLUS_JAKARTA to "Plus Jakarta",
            IslandFontFamily.MONO to "Mono",
          ),
        selected = settings.islandFontFamily,
        onSelect = { f -> onUpdate { it.copy(islandFontFamily = f) } },
      )
      GroupDivider()
      SettingChipSelectorRow(
        title = "Ketebalan huruf",
        options =
          listOf(
            IslandFontWeight.MEDIUM to "Medium",
            IslandFontWeight.BOLD to "Bold (iPhone)",
            IslandFontWeight.BLACK to "Black",
          ),
        selected = settings.islandFontWeight,
        onSelect = { w -> onUpdate { it.copy(islandFontWeight = w) } },
      )
    }

    SettingsSectionHeader("Kapsul (Solid — Tanpa Efek Kaca)")
    GroupedSettingsCard {
      ColorPaletteRow(
        title = "Warna isi kapsul",
        colors = capsuleColorOptions,
        selectedArgb = settings.capsuleFillColorArgb,
        onSelect = { argb -> onUpdate { it.copy(capsuleFillColorArgb = argb) } },
      )
      GroupDivider()
      SettingToggleRow(
        icon = Icons.Rounded.BorderStyle,
        title = "Garis tepi kapsul",
        checked = settings.capsuleBorderEnabled,
        onCheckedChange = { on -> onUpdate { it.copy(capsuleBorderEnabled = on) } },
      )
    }

    SettingsSectionHeader("Panel (Liquid Glass)")
    GroupedSettingsCard {
      ColorPaletteRow(
        title = "Warna tint kaca",
        colors = panelTintOptions,
        selectedArgb = settings.panelTintColorArgb,
        onSelect = { argb -> onUpdate { it.copy(panelTintColorArgb = argb) } },
      )
      GroupDivider()
      SettingSliderRow(
        title = "Blur latar belakang",
        valueText = "${settings.panelBlurRadiusDp.roundToInt()} dp",
        value = settings.panelBlurRadiusDp,
        valueRange = 0f..50f,
        onValueChange = { v -> onUpdate { it.copy(panelBlurRadiusDp = v) } },
      )
      GroupDivider()
      SettingSliderRow(
        title = "Transparansi panel",
        valueText = "${settings.panelTransparencyPercent}%",
        value = settings.panelTransparencyPercent.toFloat(),
        valueRange = 20f..100f,
        onValueChange = { v -> onUpdate { it.copy(panelTransparencyPercent = v.roundToInt()) } },
      )
      GroupDivider()
      SettingSliderRow(
        title = "Saturasi kaca",
        valueText = "${settings.panelSaturationPercent}%",
        value = settings.panelSaturationPercent.toFloat(),
        valueRange = 0f..200f,
        onValueChange = { v -> onUpdate { it.copy(panelSaturationPercent = v.roundToInt()) } },
      )
      GroupDivider()
      SettingToggleRow(
        icon = Icons.Rounded.AutoAwesome,
        title = "Refleksi sorotan",
        checked = settings.panelReflectionEnabled,
        onCheckedChange = { on -> onUpdate { it.copy(panelReflectionEnabled = on) } },
      )
      if (settings.panelReflectionEnabled) {
        SettingSliderRow(
          title = "Sudut refleksi",
          valueText = "${settings.panelReflectionAngleDeg.roundToInt()}°",
          value = settings.panelReflectionAngleDeg,
          valueRange = 0f..90f,
          onValueChange = { v -> onUpdate { it.copy(panelReflectionAngleDeg = v) } },
        )
      }
      GroupDivider()
      SettingToggleRow(
        icon = Icons.Rounded.BlurOn,
        title = "Refraksi tepi (AGSL Android 13+)",
        checked = settings.panelRefractionEnabled,
        onCheckedChange = { on -> onUpdate { it.copy(panelRefractionEnabled = on) } },
      )
      GroupDivider()
      SettingToggleRow(
        icon = Icons.Rounded.BorderStyle,
        title = "Garis tepi & bayangan panel",
        checked = settings.panelBorderEnabled,
        onCheckedChange = { on -> onUpdate { it.copy(panelBorderEnabled = on, panelShadowEnabled = on) } },
      )
      GroupDivider()
      SettingToggleRow(
        icon = Icons.Rounded.Opacity,
        title = "Mode kontras otomatis ke solid",
        checked = settings.panelContrastAutoSolid,
        onCheckedChange = { on -> onUpdate { it.copy(panelContrastAutoSolid = on) } },
      )
    }
  }
}

@Composable
private fun ColorPaletteRow(
  title: String,
  colors: List<Pair<Long, String>>,
  selectedArgb: Long,
  onSelect: (Long) -> Unit,
) {
  Column(
    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurface,
    )
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
      colors.forEach { (argb, label) ->
        val selected = argb == selectedArgb
        Box(
          modifier =
            Modifier.size(40.dp)
              .clip(CircleShape)
              .background(Color(argb))
              .border(
                width = if (selected) 2.5.dp else 1.dp,
                color =
                  if (selected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.outline,
                shape = CircleShape,
              )
              .clickable { onSelect(argb) }
              .testTag("color_swatch_${label.lowercase()}"),
        )
      }
    }
  }
}
