package com.example.ui.settings

import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.IslandSettings
import com.example.core.model.SuppressMode
import com.example.core.permissions.OemGuideProvider
import com.example.core.permissions.PermissionChecker
import com.example.ui.components.GroupDivider
import com.example.ui.components.GroupedSettingsCard
import com.example.ui.components.SettingChipSelectorRow
import com.example.ui.components.SettingSliderRow
import com.example.ui.components.SettingToggleRow
import com.example.ui.components.SettingValueRow
import com.example.ui.components.SettingsSectionHeader
import com.example.ui.navigation.AppUiState
import kotlin.math.roundToInt

@Composable
fun BehaviorSettingsPage(
  state: AppUiState,
  onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
  onUnmuteRule: (String) -> Unit,
) {
  val s = state.settings
  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    SettingsSectionHeader("Interaksi Panel")
    GroupedSettingsCard {
      SettingChipSelectorRow(
        title = "Batas waktu panel terbuka",
        options = listOf(0 to "Tidak pernah", 3 to "3 dtk", 8 to "8 dtk", 15 to "15 dtk"),
        selected = s.panelTimeoutSeconds,
        onSelect = { sec -> onUpdateSettings { it.copy(panelTimeoutSeconds = sec) } },
      )
      GroupDivider()
      SettingToggleRow(
        icon = Icons.Rounded.Vibration,
        title = "Getaran halus saat menyentuh",
        checked = s.hapticsEnabled,
        onCheckedChange = { on -> onUpdateSettings { it.copy(hapticsEnabled = on) } },
      )
      GroupDivider()
      SettingToggleRow(
        icon = Icons.Rounded.Fullscreen,
        title = "Sembunyikan di game / layar penuh",
        checked = s.hideInFullscreenGames,
        onCheckedChange = { on -> onUpdateSettings { it.copy(hideInFullscreenGames = on) } },
      )
    }

    SettingsSectionHeader("Notifikasi Bawaan & Riwayat")
    GroupedSettingsCard {
      SettingChipSelectorRow(
        title = "Penanganan notifikasi asli",
        options =
          listOf(
            SuppressMode.NONE to "Standar (tetap di shade)",
            SuppressMode.SNOOZE_AND_LOG to "Tunda & catat riwayat",
            SuppressMode.CANCEL_AND_LOG to "Hapus & catat riwayat",
          ),
        selected = s.suppressMode,
        onSelect = { mode -> onUpdateSettings { it.copy(suppressMode = mode) } },
      )
    }

    if (state.muteRules.isNotEmpty()) {
      SettingsSectionHeader("Sedang Dibisukan (${state.muteRules.size})")
      GroupedSettingsCard {
        state.muteRules.forEachIndexed { idx, rule ->
          if (idx > 0) GroupDivider()
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.NotificationsOff,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.tertiary,
            )
            Text(
              text = rule.label.ifBlank { rule.key },
              style = MaterialTheme.typography.bodyLarge,
              modifier = Modifier.weight(1f),
            )
            IconButton(
              onClick = { onUnmuteRule(rule.key) },
              modifier = Modifier.minimumInteractiveComponentSize(),
            ) {
              Icon(imageVector = Icons.Rounded.Delete, contentDescription = "Bunyikan kembali")
            }
          }
        }
      }
    }

    if (state.historyItems.isNotEmpty()) {
      SettingsSectionHeader("Riwayat Internal Terbaru")
      GroupedSettingsCard {
        state.historyItems.take(10).forEachIndexed { idx, item ->
          if (idx > 0) GroupDivider()
          Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
            Text(
              text = "${item.appName} · ${item.title}",
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            if (item.text.isNotBlank()) {
              Text(
                text = item.text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun AccessibilitySettingsPage(
  state: AppUiState,
  onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
) {
  val s = state.settings
  val sys = state.accessibility
  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    SettingsSectionHeader("Aksesibilitas Island")
    GroupedSettingsCard {
      SettingToggleRow(
        icon = Icons.Rounded.AccessibilityNew,
        title = "Ikuti pengaturan \"Hapus animasi\" Android",
        subtitle = if (sys.reduceMotion) "Sistem aktif mengurangi gerakan" else "Animasi normal",
        checked = s.followSystemReduceMotion,
        onCheckedChange = { on -> onUpdateSettings { it.copy(followSystemReduceMotion = on) } },
      )
      GroupDivider()
      SettingSliderRow(
        title = "Skala teks panel",
        valueText = "${s.panelTextScalePercent}%",
        value = s.panelTextScalePercent.toFloat(),
        valueRange = 80f..200f,
        onValueChange = { v -> onUpdateSettings { it.copy(panelTextScalePercent = v.roundToInt()) } },
      )
      GroupDivider()
      SettingToggleRow(
        icon = Icons.Rounded.Contrast,
        title = "Kontras tinggi (panel jadi solid)",
        checked = s.forceHighContrastSolid,
        onCheckedChange = { on -> onUpdateSettings { it.copy(forceHighContrastSolid = on) } },
      )
      GroupDivider()
      SettingToggleRow(
        icon = Icons.Rounded.FormatBold,
        title = "Teks tebal di panel",
        checked = s.forceBoldText,
        onCheckedChange = { on -> onUpdateSettings { it.copy(forceBoldText = on) } },
      )
      GroupDivider()
      SettingToggleRow(
        icon = Icons.Rounded.Contrast,
        title = "Mode monokrom",
        checked = s.monochromeMode,
        onCheckedChange = { on -> onUpdateSettings { it.copy(monochromeMode = on) } },
      )
      GroupDivider()
      SettingToggleRow(
        icon = Icons.Rounded.VolumeUp,
        title = "Umpan balik suara",
        checked = s.soundFeedbackEnabled,
        onCheckedChange = { on -> onUpdateSettings { it.copy(soundFeedbackEnabled = on) } },
      )
    }

    GroupedSettingsCard {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
          text = "Status TalkBack & Sistem",
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
          text =
            "TalkBack: ${if (sys.talkBackEnabled) "Aktif" else "Nonaktif"} • Skala Font Sistem: ${(sys.systemFontScale * 100).roundToInt()}% • Aksi khusus TalkBack (Balas, Tandai dibaca, Bisukan, Tutup) aktif otomatis di setiap panel.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
  }
}

@Composable
fun PermissionsAndResiliencePage(
  state: AppUiState,
  onSetForegroundService: (Boolean) -> Unit,
  onSetWatchdog: (Boolean) -> Unit,
  onReplayOnboarding: () -> Unit,
) {
  val context = LocalContext.current
  Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
    SettingsSectionHeader(stringResource(R.string.section_core_permissions))
    GroupedSettingsCard {
      SettingValueRow(
        icon = Icons.Rounded.NotificationsActive,
        title = stringResource(R.string.perm_notif_listener_title),
        value =
          if (state.permissions.notificationListenerGranted) stringResource(R.string.status_granted)
          else stringResource(R.string.status_not_granted),
        subtitle =
          if (state.permissions.listenerBound) "${stringResource(R.string.status_service_bound)} (${state.activeAppNotifCount})"
          else stringResource(R.string.status_service_waiting),
        onClick = {
          PermissionChecker.launchSafely(
            context,
            PermissionChecker.notificationListenerSettingsIntent(context),
          )
        },
      )
      GroupDivider()
      SettingValueRow(
        icon = Icons.Rounded.AccessibilityNew,
        title = stringResource(R.string.perm_accessibility_title),
        value =
          if (state.permissions.accessibilityGranted) stringResource(R.string.status_granted)
          else stringResource(R.string.status_not_granted),
        subtitle =
          stringResource(
            if (state.permissions.accessibilityBound) R.string.status_service_bound
            else R.string.status_service_waiting
          ),
        onClick = {
          PermissionChecker.launchSafely(context, PermissionChecker.accessibilitySettingsIntent())
        },
      )
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        GroupDivider()
        SettingValueRow(
          icon = Icons.Rounded.LockOpen,
          title = stringResource(R.string.restricted_settings_title),
          onClick = {
            PermissionChecker.launchSafely(context, PermissionChecker.appInfoSettingsIntent(context))
          },
        )
      }
    }

    SettingsSectionHeader(stringResource(R.string.section_resilience_permissions))
    GroupedSettingsCard {
      SettingValueRow(
        icon = Icons.Rounded.NotificationsNone,
        title = stringResource(R.string.perm_post_notif_title),
        value =
          if (state.permissions.postNotificationsGranted) stringResource(R.string.status_granted)
          else stringResource(R.string.status_not_granted),
        onClick = {
          PermissionChecker.launchSafely(context, PermissionChecker.appInfoSettingsIntent(context))
        },
      )
      GroupDivider()
      SettingValueRow(
        icon = Icons.Rounded.BatteryChargingFull,
        title = stringResource(R.string.perm_battery_title),
        value =
          if (state.permissions.ignoreBatteryOptimizations) stringResource(R.string.status_granted)
          else stringResource(R.string.status_not_granted),
        onClick = {
          PermissionChecker.launchSafely(
            context,
            PermissionChecker.batteryOptimizationIntent(context),
          )
        },
      )
      GroupDivider()
      SettingValueRow(
        icon = Icons.Rounded.Layers,
        title = stringResource(R.string.perm_overlay_title),
        value =
          if (state.permissions.overlayFallbackGranted) stringResource(R.string.status_granted)
          else stringResource(R.string.status_optional),
        onClick = {
          PermissionChecker.launchSafely(context, PermissionChecker.overlaySettingsIntent(context))
        },
      )
      GroupDivider()
      SettingValueRow(
        icon = Icons.Rounded.PhoneAndroid,
        title = stringResource(R.string.perm_oem_title),
        subtitle = stringResource(state.oemBrand.displayNameRes),
        onClick = {
          if (!OemGuideProvider.openOemBackgroundSettings(context)) {
            Toast.makeText(
                context,
                context.getString(R.string.intent_unavailable_notice),
                Toast.LENGTH_SHORT,
              )
              .show()
          }
        },
      )
    }

    SettingsSectionHeader("Ketahanan Layanan Latar Belakang")
    GroupedSettingsCard {
      SettingToggleRow(
        icon = Icons.Rounded.Shield,
        title = "Layanan Latar Depan Opsional (Keep-Alive)",
        subtitle = "Membantu menjaga layanan tetap hidup di ROM agresif setelah Clear Recent Apps",
        checked = state.settings.foregroundServiceEnabled,
        onCheckedChange = onSetForegroundService,
      )
      GroupDivider()
      SettingToggleRow(
        icon = Icons.Rounded.Security,
        title = "Watchdog WorkManager Otomatis",
        subtitle = "Meminta rebind layanan pendengar notifikasi secara berkala",
        checked = state.settings.watchdogEnabled,
        onCheckedChange = onSetWatchdog,
      )
    }

    OutlinedButton(
      onClick = onReplayOnboarding,
      shape = MaterialTheme.shapes.medium,
      modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize(),
    ) {
      Text(text = stringResource(R.string.action_open_onboarding))
    }
  }
}

@Composable
fun AboutPage() {
  GroupedSettingsCard {
    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Info,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Text(
          text = "MyIsland 1.0",
          style = MaterialTheme.typography.titleLarge,
          color = MaterialTheme.colorScheme.onSurface,
        )
      }
      Text(
        text =
          "Aplikasi native Kotlin + Jetpack Compose Material 3 untuk menampilkan kapsul dinamis dan panel Liquid Glass di atas status bar.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text =
          "• 100% lokal: tanpa izin INTERNET, tanpa analitik, tanpa pelacakan.\n• Layanan aksesibilitas tidak membaca konten layar Anda (canRetrieveWindowContent=false).\n• Simulasi di tab Preview sepenuhnya terisolasi dari overlay layanan.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
