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
import androidx.compose.material.icons.rounded.Bolt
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.IdleMode
import com.example.core.model.IslandSettings
import com.example.core.model.IslandStyleMode
import com.example.core.model.MotionPreset
import com.example.core.model.NotificationCategory
import com.example.core.model.SlotKey
import com.example.ui.components.GroupDivider
import com.example.ui.components.GroupedSettingsCard
import com.example.ui.components.SettingChipSelectorRow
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
  SYSTEM_EVENTS,
}

@Composable
fun CustomizeTabScreen(
  state: AppUiState,
  onSelectStyleMode: (IslandStyleMode) -> Unit,
  onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
  onSelectCapsulePreset: (MotionPreset) -> Unit,
  onSelectPanelPreset: (MotionPreset) -> Unit,
  onToggleCategory: (NotificationCategory, Boolean) -> Unit,
  onToggleApp: (String, Boolean) -> Unit,
  onTogglePriority: (String, Boolean) -> Unit,
  onAddExcludedSystem: (String) -> Unit,
  onRemoveExcludedSystem: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var activeSection by remember { mutableStateOf<CustomizeSection?>(null) }
  var previewExpandedSlot by remember { mutableStateOf<SlotKey?>(null) }
  var previewIdle by remember { mutableStateOf(false) }
  var morphTestNonce by remember { mutableIntStateOf(0) }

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
            CustomizeSection.SYSTEM_EVENTS -> stringResource(R.string.cust_system_events)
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
      previewIdle = previewIdle || activeSection == CustomizeSection.IDLE_MODE,
      morphTestNonce = morphTestNonce,
      onToggleExpand = { slot ->
        previewIdle = false
        previewExpandedSlot = if (previewExpandedSlot == slot) null else slot
      },
      onSwitchNextSlot = {
        val slots = listOf(SlotKey.CENTER, SlotKey.RIGHT, SlotKey.LEFT)
        val idx = previewExpandedSlot?.let { slots.indexOf(it) } ?: 0
        previewExpandedSlot = slots[(idx + 1) % slots.size]
      },
      onCloseExpanded = { previewExpandedSlot = null },
      onTogglePreviewIdle = { previewIdle = !previewIdle },
      onTriggerMorphTest = {
        previewIdle = false
        previewExpandedSlot = if (previewExpandedSlot == null) SlotKey.CENTER else null
        morphTestNonce++
      },
    )

    // Scrollable controls below pinned preview
    Column(
      modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      when (activeSection) {
        null -> {
          // Mode Default / iOS / OneUI Selector
          GroupedSettingsCard {
            SettingChipSelectorRow(
              title = stringResource(R.string.cust_mode_title),
              options =
                listOf(
                  IslandStyleMode.DEFAULT to stringResource(R.string.mode_style_default),
                  IslandStyleMode.IOS to stringResource(R.string.mode_style_ios),
                  IslandStyleMode.ONE_UI to stringResource(R.string.mode_style_oneui),
                ),
              selected = state.settings.islandStyleMode,
              onSelect = { mode ->
                onSelectStyleMode(mode)
                morphTestNonce++
              },
            )
          }

          GroupedSettingsCard {
            SettingValueRow(
              icon = Icons.Rounded.Tune,
              title = stringResource(R.string.cust_shape_pos),
              value = "${state.settings.capsuleHeightDp.toInt()}dp · ${state.settings.panelWidthPercent}%",
              onClick = { activeSection = CustomizeSection.SHAPE_POSITION },
              modifier = Modifier.testTag("cust_nav_shape"),
            )
            GroupDivider()
            SettingValueRow(
              icon = Icons.Rounded.Animation,
              title = stringResource(R.string.cust_animation),
              value = state.settings.capsuleMorphStyle.name.lowercase().replace('_', ' '),
              onClick = { activeSection = CustomizeSection.ANIMATION },
              modifier = Modifier.testTag("cust_nav_animation"),
            )
            GroupDivider()
            SettingValueRow(
              icon = Icons.Rounded.BlurOn,
              title = stringResource(R.string.cust_style),
              value = state.settings.islandFontWeight.name.lowercase().replaceFirstChar { it.uppercase() },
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
              value =
                when (state.settings.idleMode) {
                  IdleMode.HIDDEN -> "Hilang"
                  IdleMode.CAMERA_PILL -> "Pill"
                  IdleMode.WIDGET_CAPSULE -> "Widget"
                },
              onClick = { activeSection = CustomizeSection.IDLE_MODE },
              modifier = Modifier.testTag("cust_nav_idle"),
            )
            GroupDivider()
            SettingValueRow(
              icon = Icons.Rounded.Bolt,
              title = stringResource(R.string.cust_system_events),
              value = if (state.settings.systemEventsEnabled) "On" else "Off",
              onClick = { activeSection = CustomizeSection.SYSTEM_EVENTS },
              modifier = Modifier.testTag("cust_nav_system_events"),
            )
          }
        }
        CustomizeSection.SHAPE_POSITION ->
          ShapePositionEditor(settings = state.settings, onUpdate = onUpdateSettings)
        CustomizeSection.ANIMATION ->
          AnimationEditor(
            settings = state.settings,
            onSelectCapsulePreset = onSelectCapsulePreset,
            onSelectPanelPreset = onSelectPanelPreset,
            onTriggerMorphTest = { morphTestNonce++ },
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
          IdleModeEditor(
            settings = state.settings,
            installedApps = state.installedApps,
            onUpdate = onUpdateSettings,
          )
        CustomizeSection.SYSTEM_EVENTS ->
          SystemEventsEditor(settings = state.settings, onUpdate = onUpdateSettings)
      }

      Spacer(modifier = Modifier.height(104.dp))
    }
  }
}
