package com.example.ui.customize

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.ViewColumn
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.IslandSettings
import com.example.core.model.MotionPreset
import com.example.core.model.NotificationCategory
import com.example.core.model.SlotKey
import com.example.ui.components.GroupDivider
import com.example.ui.components.GroupedSettingsCard
import com.example.ui.components.SettingValueRow
import com.example.ui.components.StickyIslandPreviewCard
import com.example.ui.navigation.AppUiState

enum class CustomizeSection {
  SHAPE_POSITION,
  ANIMATION,
  STYLE_GLASS,
  SLOTS_PRIORITY,
  PER_APP,
  MUSIC,
  IDLE_MODE,
}

@Composable
fun CustomizeTabScreen(
  state: AppUiState,
  onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
  onSelectMotionPreset: (MotionPreset) -> Unit,
  onToggleCategory: (NotificationCategory, Boolean) -> Unit,
  onToggleApp: (String, Boolean) -> Unit,
  onTogglePriority: (String, Boolean) -> Unit,
  onAddExcludedSystem: (String) -> Unit,
  onRemoveExcludedSystem: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var activeSection by remember { mutableStateOf<CustomizeSection?>(null) }
  var previewExpandedSlot by remember { mutableStateOf<SlotKey?>(null) }

  if (activeSection != null) {
    BackHandler { activeSection = null }
  }

  Column(
    modifier = modifier.fillMaxSize().padding(horizontal = 20.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    // Header
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (activeSection != null) {
        IconButton(
          onClick = { activeSection = null },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("customize_back_btn"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.action_prev_step),
          )
        }
      }
      Text(
        text =
          when (activeSection) {
            null -> stringResource(R.string.customize_title)
            CustomizeSection.SHAPE_POSITION -> stringResource(R.string.cust_shape_pos)
            CustomizeSection.ANIMATION -> stringResource(R.string.cust_animation)
            CustomizeSection.STYLE_GLASS -> stringResource(R.string.cust_style)
            CustomizeSection.SLOTS_PRIORITY -> stringResource(R.string.cust_slots)
            CustomizeSection.PER_APP -> stringResource(R.string.cust_apps)
            CustomizeSection.MUSIC -> stringResource(R.string.cust_music)
            CustomizeSection.IDLE_MODE -> stringResource(R.string.cust_idle)
          },
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onBackground,
      )
    }

    // Sticky Live Island Preview (always pinned above scroll area!)
    StickyIslandPreviewCard(
      settings = state.settings,
      accessibility = state.accessibility,
      expandedSlot = previewExpandedSlot,
      onToggleExpand = { slot ->
        previewExpandedSlot = if (previewExpandedSlot == slot) null else slot
      },
      onCloseExpanded = { previewExpandedSlot = null },
    )

    // Scrollable controls below pinned preview
    Column(
      modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      when (activeSection) {
        null -> {
          GroupedSettingsCard {
            SettingValueRow(
              icon = Icons.Rounded.Tune,
              title = stringResource(R.string.cust_shape_pos),
              value = "${state.settings.capsuleHeightDp.toInt()}dp",
              onClick = { activeSection = CustomizeSection.SHAPE_POSITION },
              modifier = Modifier.testTag("cust_nav_shape"),
            )
            GroupDivider()
            SettingValueRow(
              icon = Icons.Rounded.Animation,
              title = stringResource(R.string.cust_animation),
              value = state.settings.motionPreset.name.lowercase().replaceFirstChar { it.uppercase() },
              onClick = { activeSection = CustomizeSection.ANIMATION },
              modifier = Modifier.testTag("cust_nav_animation"),
            )
            GroupDivider()
            SettingValueRow(
              icon = Icons.Rounded.BlurOn,
              title = stringResource(R.string.cust_style),
              value = "${state.settings.panelBlurRadiusDp.toInt()}dp",
              onClick = { activeSection = CustomizeSection.STYLE_GLASS },
              modifier = Modifier.testTag("cust_nav_style"),
            )
            GroupDivider()
            SettingValueRow(
              icon = Icons.Rounded.ViewColumn,
              title = stringResource(R.string.cust_slots),
              onClick = { activeSection = CustomizeSection.SLOTS_PRIORITY },
              modifier = Modifier.testTag("cust_nav_slots"),
            )
            GroupDivider()
            SettingValueRow(
              icon = Icons.Rounded.Apps,
              title = stringResource(R.string.cust_apps),
              value = "${state.installedApps.size}",
              onClick = { activeSection = CustomizeSection.PER_APP },
              modifier = Modifier.testTag("cust_nav_apps"),
            )
            GroupDivider()
            SettingValueRow(
              icon = Icons.Rounded.MusicNote,
              title = stringResource(R.string.cust_music),
              value = if (state.settings.musicEnabled) "On" else "Off",
              onClick = { activeSection = CustomizeSection.MUSIC },
              modifier = Modifier.testTag("cust_nav_music"),
            )
            GroupDivider()
            SettingValueRow(
              icon = Icons.Rounded.VisibilityOff,
              title = stringResource(R.string.cust_idle),
              value = if (state.settings.idleModeHidden) "Sembunyi" else "Tampil",
              onClick = { activeSection = CustomizeSection.IDLE_MODE },
              modifier = Modifier.testTag("cust_nav_idle"),
            )
          }
        }
        CustomizeSection.SHAPE_POSITION ->
          ShapePositionEditor(settings = state.settings, onUpdate = onUpdateSettings)
        CustomizeSection.ANIMATION ->
          AnimationEditor(
            settings = state.settings,
            onSelectPreset = onSelectMotionPreset,
            onUpdate = onUpdateSettings,
          )
        CustomizeSection.STYLE_GLASS ->
          VisualStyleEditor(settings = state.settings, onUpdate = onUpdateSettings)
        CustomizeSection.SLOTS_PRIORITY ->
          SlotsPriorityEditor(settings = state.settings, onUpdate = onUpdateSettings)
        CustomizeSection.PER_APP ->
          PerAppNotificationsEditor(
            settings = state.settings,
            installedApps = state.installedApps,
            onToggleCategory = onToggleCategory,
            onToggleApp = onToggleApp,
            onTogglePriority = onTogglePriority,
            onAddExcludedSystem = onAddExcludedSystem,
            onRemoveExcludedSystem = onRemoveExcludedSystem,
          )
        CustomizeSection.MUSIC ->
          MusicEditor(settings = state.settings, onUpdate = onUpdateSettings)
        CustomizeSection.IDLE_MODE ->
          IdleModeEditor(settings = state.settings, onUpdate = onUpdateSettings)
      }

      Spacer(modifier = Modifier.height(104.dp))
    }
  }
}
