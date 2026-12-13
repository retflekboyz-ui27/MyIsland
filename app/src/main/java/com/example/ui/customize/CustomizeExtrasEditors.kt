package com.example.ui.customize

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Speaker
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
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
import androidx.compose.ui.unit.dp
import com.example.core.model.EqualizerStyle
import com.example.core.model.ExpandedCapsuleBehavior
import com.example.core.model.IdleMode
import com.example.core.model.IdleWidgetType
import com.example.core.model.IslandSettings
import com.example.core.model.MusicColorMode
import com.example.core.model.MusicCoverShape
import com.example.core.model.NotificationCategory
import com.example.ui.components.GroupDivider
import com.example.ui.components.GroupedSettingsCard
import com.example.ui.components.SettingChipSelectorRow
import com.example.ui.components.SettingToggleRow
import com.example.ui.components.SettingsSectionHeader
import com.example.ui.navigation.InstalledAppEntry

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
    SettingsSectionHeader("Pemutar Musik, Equalizer & Lirik")
    GroupedSettingsCard {
      SettingToggleRow(
        icon = Icons.Rounded.MusicNote,
        title = "Aktifkan modul Musik (MediaSession)",
        checked = settings.musicEnabled,
        onCheckedChange = { on -> onUpdate { it.copy(musicEnabled = on) } },
      )
      GroupDivider()
      SettingToggleRow(
        icon = Icons.Rounded.Subtitles,
        title = "Tampilkan lirik lagu (jika tersedia)",
        subtitle = "Otomatis membaca lirik tersinkronisasi dari lagu atau pemutar musik",
        checked = settings.musicShowLyrics,
        onCheckedChange = { on -> onUpdate { it.copy(musicShowLyrics = on) } },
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
  installedApps: List<InstalledAppEntry>,
  onUpdate: ((IslandSettings) -> IslandSettings) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    SettingsSectionHeader("Mode saat Idle (Tidak Ada Notifikasi)")
    GroupedSettingsCard {
      SettingChipSelectorRow(
        title = "Perilaku kapsul saat idle",
        options =
          listOf(
            IdleMode.HIDDEN to "Hilang Total (Bawaan)",
            IdleMode.CAMERA_PILL to "Pill Kamera",
            IdleMode.WIDGET_CAPSULE to "Kapsul + Widget",
          ),
        selected = settings.idleMode,
        onSelect = { mode -> onUpdate { it.copy(idleMode = mode) } },
      )
    }

    if (settings.idleMode == IdleMode.WIDGET_CAPSULE) {
      SettingsSectionHeader("Pilih Widget Kapsul Idle")
      GroupedSettingsCard {
        SettingChipSelectorRow(
          title = "Isi widget saat tidak ada notifikasi",
          options =
            listOf(
              IdleWidgetType.CLOCK_AND_BATTERY to "Jam + Baterai",
              IdleWidgetType.CLOCK to "Jam",
              IdleWidgetType.BATTERY to "Baterai",
              IdleWidgetType.DATE to "Tanggal",
              IdleWidgetType.STOPWATCH to "Stopwatch",
              IdleWidgetType.TORCH_SHORTCUT to "Senter",
              IdleWidgetType.APP_SHORTCUT to "Pintasan App",
            ),
          selected = settings.idleWidgetType,
          onSelect = { w -> onUpdate { it.copy(idleWidgetType = w) } },
        )
      }

      if (settings.idleWidgetType == IdleWidgetType.APP_SHORTCUT && installedApps.isNotEmpty()) {
        SettingsSectionHeader("Pilih Aplikasi Pintasan")
        GroupedSettingsCard {
          installedApps.take(20).forEachIndexed { idx, app ->
            if (idx > 0) GroupDivider()
            val selected = settings.idleShortcutPackage == app.packageName
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .minimumInteractiveComponentSize()
                  .clickable { onUpdate { it.copy(idleShortcutPackage = app.packageName) } }
                  .padding(horizontal = 16.dp, vertical = 12.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text(
                text = app.label,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              if (selected) {
                Icon(
                  imageVector = Icons.Rounded.Check,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun SystemEventsEditor(
  settings: IslandSettings,
  onUpdate: ((IslandSettings) -> IslandSettings) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    SettingsSectionHeader("Notifikasi Sistem & Animasi Kapsul")
    GroupedSettingsCard {
      SettingToggleRow(
        icon = Icons.Rounded.NotificationsActive,
        title = "Aktifkan event sistem di Island",
        subtitle = "Menampilkan kapsul animasi untuk charging, buka kunci, Wi-Fi, hotspot, DND, & mode pesawat",
        checked = settings.systemEventsEnabled,
        onCheckedChange = { on -> onUpdate { it.copy(systemEventsEnabled = on) } },
      )
      GroupDivider()
      SettingToggleRow(
        icon = Icons.Rounded.Animation,
        title = "Animasi buka kapsul otomatis",
        subtitle = "Saat aktif, kapsul event sistem langsung terbuka dengan efek Liquid Morph",
        checked = settings.systemEventAutoExpand,
        onCheckedChange = { on -> onUpdate { it.copy(systemEventAutoExpand = on) } },
      )
      GroupDivider()
      SettingChipSelectorRow(
        title = "Durasi tampil event sistem",
        options = listOf(2 to "2 dtk", 3 to "3 dtk", 4 to "4 dtk", 6 to "6 dtk"),
        selected = settings.systemEventDurationSeconds,
        onSelect = { sec -> onUpdate { it.copy(systemEventDurationSeconds = sec) } },
      )
    }

    SettingsSectionHeader("Pilih Event yang Ditampilkan")
    GroupedSettingsCard {
      SettingToggleRow(
        icon = Icons.Rounded.BatteryChargingFull,
        title = "Charging (Pengisian Daya)",
        checked = settings.sysEventCharging,
        onCheckedChange = { on -> onUpdate { it.copy(sysEventCharging = on) } },
      )
      GroupDivider()
      SettingToggleRow(
        icon = Icons.Rounded.LockOpen,
        title = "Buka Layar Kunci (Unlock)",
        checked = settings.sysEventUnlock,
        onCheckedChange = { on -> onUpdate { it.copy(sysEventUnlock = on) } },
      )
      GroupDivider()
      SettingToggleRow(
        icon = Icons.Rounded.Wifi,
        title = "Wi-Fi Aktif / Mati",
        checked = settings.sysEventWifi,
        onCheckedChange = { on -> onUpdate { it.copy(sysEventWifi = on) } },
      )
      GroupDivider()
      SettingToggleRow(
        icon = Icons.Rounded.WifiTethering,
        title = "Hotspot Pribadi",
        checked = settings.sysEventHotspot,
        onCheckedChange = { on -> onUpdate { it.copy(sysEventHotspot = on) } },
      )
      GroupDivider()
      SettingToggleRow(
        icon = Icons.Rounded.DoNotDisturbOn,
        title = "Jangan Ganggu (DND)",
        checked = settings.sysEventDnd,
        onCheckedChange = { on -> onUpdate { it.copy(sysEventDnd = on) } },
      )
      GroupDivider()
      SettingToggleRow(
        icon = Icons.Rounded.AirplanemodeActive,
        title = "Mode Pesawat (Flight Mode)",
        checked = settings.sysEventAirplane,
        onCheckedChange = { on -> onUpdate { it.copy(sysEventAirplane = on) } },
      )
      GroupDivider()
      SettingToggleRow(
        icon = Icons.Rounded.NotificationsOff,
        title = "Mode Senyap / Getar / Suara",
        checked = settings.sysEventRinger,
        onCheckedChange = { on -> onUpdate { it.copy(sysEventRinger = on) } },
      )
    }
  }
}
