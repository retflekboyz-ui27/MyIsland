package com.example.ui.customize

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.BorderStyle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import com.example.core.model.EqualizerStyle
import com.example.core.model.ExpandedCapsuleBehavior
import com.example.core.model.IslandOrientation
import com.example.core.model.IslandSettings
import com.example.core.model.MotionPreset
import com.example.core.model.MusicColorMode
import com.example.core.model.MusicCoverShape
import com.example.core.model.NotificationCategory
import com.example.ui.components.GroupDivider
import com.example.ui.components.GroupedSettingsCard
import com.example.ui.components.SettingChipSelectorRow
import com.example.ui.components.SettingSliderRow
import com.example.ui.components.SettingToggleRow
import com.example.ui.components.SettingsSectionHeader
import com.example.ui.navigation.InstalledAppEntry
import kotlin.math.roundToInt

@Composable
fun ShapePositionEditor(
  settings: IslandSettings,
  onUpdate: ((IslandSettings) -> IslandSettings) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    SettingsSectionHeader("Ukuran & Bentuk Kapsul")
    GroupedSettingsCard {
      SettingSliderRow(
        title = "Tinggi kapsul",
        valueText = "${settings.capsuleHeightDp.roundToInt()} dp",
        value = settings.capsuleHeightDp,
        valueRange = 28f..46f,
        onValueChange = { v -> onUpdate { it.copy(capsuleHeightDp = v) } },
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
        title = "Jarak ke status bar",
        valueText = "${settings.capsuleStatusBarOffsetDp.roundToInt()} dp",
        value = settings.capsuleStatusBarOffsetDp,
        valueRange = -6f..18f,
        onValueChange = { v -> onUpdate { it.copy(capsuleStatusBarOffsetDp = v) } },
      )
      GroupDivider()
      SettingSliderRow(
        title = "Radius sudut",
        valueText = "${settings.capsuleCornerRadiusDp.roundToInt()} dp",
        value = settings.capsuleCornerRadiusDp,
        valueRange = 8f..28f,
        onValueChange = { v -> onUpdate { it.copy(capsuleCornerRadiusDp = v) } },
      )
    }

    SettingsSectionHeader("Posisi & Kamera")
    GroupedSettingsCard {
      SettingSliderRow(
        title = "Offset Horizontal (X)",
        valueText = "${settings.offsetXDp.roundToInt()} dp",
        value = settings.offsetXDp,
        valueRange = -48f..48f,
        onValueChange = { v -> onUpdate { it.copy(offsetXDp = v) } },
      )
      GroupDivider()
      SettingSliderRow(
        title = "Offset Vertikal (Y)",
        valueText = "${settings.offsetYDp.roundToInt()} dp",
        value = settings.offsetYDp,
        valueRange = -14f..36f,
        onValueChange = { v -> onUpdate { it.copy(offsetYDp = v) } },
      )
      GroupDivider()
      SettingSliderRow(
        title = "Skala keseluruhan",
        valueText = "${(settings.scale * 100).roundToInt()}%",
        value = settings.scale,
        valueRange = 0.75f..1.3f,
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
  }
}

@Composable
fun AnimationEditor(
  settings: IslandSettings,
  onSelectPreset: (MotionPreset) -> Unit,
  onUpdate: ((IslandSettings) -> IslandSettings) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    SettingsSectionHeader("Preset & Fisika")
    GroupedSettingsCard {
      SettingToggleRow(
        icon = Icons.Rounded.Animation,
        title = "Aktifkan animasi pegas",
        checked = settings.animationsEnabled,
        onCheckedChange = { on -> onUpdate { it.copy(animationsEnabled = on) } },
      )
      GroupDivider()
      SettingChipSelectorRow(
        title = "Preset gerakan",
        options =
          listOf(
            MotionPreset.BOUNCY to "Memantul",
            MotionPreset.SMOOTH to "Halus",
            MotionPreset.FAST to "Cepat",
            MotionPreset.MINIMAL to "Minimal",
          ),
        selected = settings.motionPreset,
        onSelect = onSelectPreset,
      )
      GroupDivider()
      SettingSliderRow(
        title = "Kekenyalan",
        valueText = "${settings.bouncinessPercent}%",
        value = settings.bouncinessPercent.toFloat(),
        valueRange = 0f..100f,
        onValueChange = { v -> onUpdate { it.copy(bouncinessPercent = v.roundToInt()) } },
      )
      GroupDivider()
      SettingSliderRow(
        title = "Kekakuan pegas",
        valueText = "${settings.stiffness.roundToInt()}",
        value = settings.stiffness,
        valueRange = 140f..650f,
        onValueChange = { v -> onUpdate { it.copy(stiffness = v) } },
      )
      GroupDivider()
      SettingSliderRow(
        title = "Durasi transisi",
        valueText = "${settings.durationMs} ms",
        value = settings.durationMs.toFloat(),
        valueRange = 120f..600f,
        onValueChange = { v -> onUpdate { it.copy(durationMs = v.roundToInt()) } },
      )
      GroupDivider()
      SettingSliderRow(
        title = "Gepeng-melar (squash-stretch)",
        valueText = "${(settings.squashStretchIntensity * 100).roundToInt()}%",
        value = settings.squashStretchIntensity,
        valueRange = 0f..1.2f,
        onValueChange = { v -> onUpdate { it.copy(squashStretchIntensity = v) } },
      )
      GroupDivider()
      SettingToggleRow(
        icon = Icons.Rounded.WaterDrop,
        title = "Efek cair saat bentuk berubah",
        subtitle = "Saat diam, kapsul digambar tajam tanpa efek tambahan",
        checked = settings.liquidGooEnabled,
        onCheckedChange = { on -> onUpdate { it.copy(liquidGooEnabled = on) } },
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
      0xFF231F44L to "Indigo Tint",
      0xFF0E1D28L to "Ocean Tint",
      0xFF2B2B30L to "Monokrom",
    )

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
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
fun SlotsPriorityEditor(
  settings: IslandSettings,
  onUpdate: ((IslandSettings) -> IslandSettings) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    SettingsSectionHeader("Aturan Slot & Panel Terbuka")
    GroupedSettingsCard {
      SettingChipSelectorRow(
        title = "Kapsul saat panel terbuka",
        options =
          listOf(
            ExpandedCapsuleBehavior.HIDE_ALL to "Sembunyikan (bawaan)",
            ExpandedCapsuleBehavior.KEEP_ONE_LONG_ONE_ROUND to "Sisakan 1 panjang + 1 bulat",
          ),
        selected = settings.expandedCapsuleBehavior,
        onSelect = { b -> onUpdate { it.copy(expandedCapsuleBehavior = b) } },
      )
      GroupDivider()
      SettingToggleRow(
        icon = Icons.Rounded.PriorityHigh,
        title = "Prioritaskan panggilan & media ke tengah",
        checked = settings.prioritizeCallsAndMedia,
        onCheckedChange = { on -> onUpdate { it.copy(prioritizeCallsAndMedia = on) } },
      )
      GroupDivider()
      SettingToggleRow(
        icon = Icons.Rounded.MusicNote,
        title = "Musik prioritas di atas panggilan",
        checked = settings.musicPriorityOverCalls,
        onCheckedChange = { on -> onUpdate { it.copy(musicPriorityOverCalls = on) } },
      )
    }
  }
}

@Composable
fun PerAppNotificationsEditor(
  settings: IslandSettings,
  installedApps: List<InstalledAppEntry>,
  onToggleCategory: (NotificationCategory, Boolean) -> Unit,
  onToggleApp: (String, Boolean) -> Unit,
  onTogglePriority: (String, Boolean) -> Unit,
  onAddExcludedSystem: (String) -> Unit,
  onRemoveExcludedSystem: (String) -> Unit,
) {
  var customExcludeInput by remember { mutableStateOf("") }

  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    SettingsSectionHeader("Kategori Notifikasi")
    GroupedSettingsCard {
      NotificationCategory.entries.forEachIndexed { idx, cat ->
        if (idx > 0) GroupDivider()
        SettingToggleRow(
          icon = Icons.Rounded.NotificationsActive,
          title = cat.name.lowercase().replaceFirstChar { it.uppercase() },
          checked = cat !in settings.disabledCategories,
          onCheckedChange = { enabled -> onToggleCategory(cat, enabled) },
        )
      }
    }

    SettingsSectionHeader("Pengecualian Sistem (Bawaan Diblokir)")
    GroupedSettingsCard {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        settings.excludedSystemPackages.forEach { pkg ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = pkg,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
            IconButton(
              onClick = { onRemoveExcludedSystem(pkg) },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = "Hapus $pkg",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = customExcludeInput,
            onValueChange = { customExcludeInput = it },
            placeholder = { Text("com.example.pkg") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          Button(
            onClick = {
              onAddExcludedSystem(customExcludeInput)
              customExcludeInput = ""
            },
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Icon(imageVector = Icons.Rounded.Add, contentDescription = "Tambah")
          }
        }
      }
    }

    SettingsSectionHeader("Aplikasi Terpasang (${installedApps.size})")
    GroupedSettingsCard {
      if (installedApps.isEmpty()) {
        Text(
          text = "Memuat daftar aplikasi...",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(16.dp),
        )
      } else {
        installedApps.take(40).forEachIndexed { idx, app ->
          if (idx > 0) GroupDivider()
          val enabled = app.packageName !in settings.disabledPackages
          val prioritized = app.packageName in settings.priorityPackages
          Row(
            modifier =
              Modifier.fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = app.label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = app.packageName,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(
              onClick = { onTogglePriority(app.packageName, !prioritized) },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = "Prioritas ${app.label}",
                tint =
                  if (prioritized) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
              )
            }
            Switch(
              checked = enabled,
              onCheckedChange = { onToggleApp(app.packageName, it) },
            )
          }
        }
      }
    }
  }
}

@Composable
fun MusicEditor(
  settings: IslandSettings,
  onUpdate: ((IslandSettings) -> IslandSettings) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    SettingsSectionHeader("Pemutar Musik & Equalizer")
    GroupedSettingsCard {
      SettingToggleRow(
        icon = Icons.Rounded.MusicNote,
        title = "Aktifkan modul Musik (MediaSession)",
        checked = settings.musicEnabled,
        onCheckedChange = { on -> onUpdate { it.copy(musicEnabled = on) } },
      )
      GroupDivider()
      SettingChipSelectorRow(
        title = "Bentuk cover album",
        options =
          listOf(
            MusicCoverShape.VINYL_DISC to "Piringan",
            MusicCoverShape.CIRCLE to "Bulat",
            MusicCoverShape.ROUNDED_SQUARE to "Persegi membulat",
          ),
        selected = settings.musicCoverShape,
        onSelect = { shape -> onUpdate { it.copy(musicCoverShape = shape) } },
      )
      GroupDivider()
      SettingChipSelectorRow(
        title = "Gaya equalizer",
        options =
          listOf(
            EqualizerStyle.BARS to "Batang",
            EqualizerStyle.WAVE to "Gelombang",
            EqualizerStyle.DOTS to "Titik",
            EqualizerStyle.OFF to "Mati",
          ),
        selected = settings.musicEqualizerStyle,
        onSelect = { eq -> onUpdate { it.copy(musicEqualizerStyle = eq) } },
      )
      GroupDivider()
      SettingChipSelectorRow(
        title = "Warna musik",
        options =
          listOf(
            MusicColorMode.FROM_COVER to "Dari cover",
            MusicColorMode.FIXED to "Tetap",
            MusicColorMode.GRADIENT to "Gradien",
          ),
        selected = settings.musicColorMode,
        onSelect = { cm -> onUpdate { it.copy(musicColorMode = cm) } },
      )
      GroupDivider()
      SettingChipSelectorRow(
        title = "Hilang otomatis saat dijeda",
        options =
          listOf(
            0 to "0 dtk",
            15 to "15 dtk",
            60 to "1 mnt",
            300 to "5 mnt",
            -1 to "Tidak pernah",
          ),
        selected = settings.musicPauseTimeoutSeconds,
        onSelect = { sec -> onUpdate { it.copy(musicPauseTimeoutSeconds = sec) } },
      )
      GroupDivider()
      SettingToggleRow(
        icon = Icons.Rounded.SkipNext,
        title = "Tampilkan tombol Sebelumnya & Berikutnya",
        checked = settings.musicShowPrevNext,
        onCheckedChange = { on -> onUpdate { it.copy(musicShowPrevNext = on) } },
      )
      GroupDivider()
      SettingToggleRow(
        icon = Icons.Rounded.Speaker,
        title = "Tampilkan tombol Pemilih Output",
        checked = settings.musicShowOutputButton,
        onCheckedChange = { on -> onUpdate { it.copy(musicShowOutputButton = on) } },
      )
    }
  }
}

@Composable
fun IdleModeEditor(
  settings: IslandSettings,
  onUpdate: ((IslandSettings) -> IslandSettings) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    SettingsSectionHeader("Idle Mode")
    GroupedSettingsCard {
      SettingToggleRow(
        icon = Icons.Rounded.VisibilityOff,
        title = "Sembunyikan total saat tidak ada notifikasi",
        subtitle =
          if (settings.idleModeHidden) "Aktif: layar bersih ketika kosong"
          else "Nonaktif: pill kecil tetap tampil di sekitar kamera",
        checked = settings.idleModeHidden,
        onCheckedChange = { on -> onUpdate { it.copy(idleModeHidden = on) } },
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
