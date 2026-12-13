package com.example.ui.preview

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.accessibility.CutoutMetrics
import com.example.core.accessibility.SystemAccessibilityState
import com.example.core.model.IslandDisplayMode
import com.example.core.model.IslandSettings
import com.example.core.model.NotificationCategory
import com.example.core.model.SlotKey
import com.example.core.model.SystemEventType
import com.example.ui.components.GroupedSettingsCard
import com.example.ui.island.IslandHost
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PreviewTabScreen(
  viewModel: SimulatorViewModel,
  settings: IslandSettings,
  accessibility: SystemAccessibilityState,
  modifier: Modifier = Modifier,
) {
  val simState by viewModel.uiState.collectAsStateWithLifecycle()

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Text(
      text = stringResource(R.string.app_name),
      style = MaterialTheme.typography.displaySmall,
      color = MaterialTheme.colorScheme.onBackground,
    )

    // Interactive Phone Frame (inspired by HTML reference)
    PhonePreviewFrame(
      simState = simState,
      settings = settings,
      accessibility = accessibility,
      onOpenSlot = viewModel::openSlotFromIsland,
      onCloseExpanded = viewModel::closeExpandedFromIsland,
      onDismissSlot = viewModel::dismissSlot,
      onSwitchNextSlot = viewModel::switchNextSlotFromIsland,
      onIdleWidgetClick = viewModel::openIdleWidgetFromIsland,
      onSystemEventClick = viewModel::openSystemEventFromIsland,
      onDismissSystemEvent = viewModel::dismissSystemEventFromIsland,
      onToggleMute = viewModel::toggleMuteForSlot,
      onPlayPauseMedia = viewModel::toggleSimPlayPause,
      onSeekMedia = viewModel::seekSimMedia,
      modifier = Modifier.align(Alignment.CenterHorizontally),
    )

    Text(
      text = simState.statusCaption,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.align(Alignment.CenterHorizontally),
    )

    // Control Panel Card
    GroupedSettingsCard {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(
          text = stringResource(R.string.preview_isolated_note),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // Mode Segmented Switch (Idle / Kapsul / Terbuka)
        Text(
          text = stringResource(R.string.preview_mode_label),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SegmentedThreeWay(
          options =
            listOf(
              IslandDisplayMode.IDLE to stringResource(R.string.mode_idle),
              IslandDisplayMode.CAPSULE to stringResource(R.string.mode_capsule),
              IslandDisplayMode.EXPANDED to stringResource(R.string.mode_expanded),
            ),
          selected = simState.mode,
          onSelect = viewModel::setMode,
          testTagPrefix = "sim_mode",
        )

        // Slot Segmented Switch (Kiri / Tengah / Kanan)
        Text(
          text = stringResource(R.string.preview_slot_label),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        SegmentedThreeWay(
          options =
            listOf(
              SlotKey.LEFT to stringResource(R.string.slot_left),
              SlotKey.CENTER to stringResource(R.string.slot_center),
              SlotKey.RIGHT to stringResource(R.string.slot_right),
            ),
          selected = simState.selectedSlot,
          onSelect = viewModel::selectSlot,
          testTagPrefix = "sim_slot",
        )

        // Category Filter Chips
        Text(
          text = stringResource(R.string.preview_fill_slot),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          NotificationCategory.entries.forEach { cat ->
            val selected = simState.selectedCategory == cat
            SimChip(
              label = cat.name.lowercase().replaceFirstChar { it.uppercase() },
              selected = selected,
              onClick = { viewModel.selectCategory(cat) },
              modifier = Modifier.testTag("sim_cat_${cat.name.lowercase()}"),
            )
          }
        }

        // Items in Selected Category + Empty Chip
        val currentAssignedId =
          when (simState.selectedSlot) {
            SlotKey.LEFT -> simState.leftItemId
            SlotKey.CENTER -> simState.centerItemId
            SlotKey.RIGHT -> simState.rightItemId
          }

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          SimChip(
            label = stringResource(R.string.preview_empty),
            selected = currentAssignedId == null,
            onClick = { viewModel.assignItemToSelectedSlot(null) },
            modifier = Modifier.testTag("sim_item_empty"),
          )
          viewModel.catalog
            .filter { it.category == simState.selectedCategory }
            .forEach { item ->
              SimChip(
                label = item.label,
                selected = currentAssignedId == item.id,
                dotColor = Color(item.accentArgb),
                onClick = { viewModel.assignItemToSelectedSlot(item.id) },
                modifier = Modifier.testTag("sim_item_${item.id}"),
              )
            }
        }

        // Quick Combinations
        Text(
          text = stringResource(R.string.preview_quick_combos),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          viewModel.combos.forEach { combo ->
            SimChip(
              label = combo.title,
              selected = false,
              onClick = { viewModel.applyCombo(combo) },
              modifier = Modifier.testTag("sim_combo_${combo.id}"),
            )
          }
        }

        // System Event Triggers
        Text(
          text = stringResource(R.string.preview_system_events),
          style = MaterialTheme.typography.labelLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          val sysOptions =
            listOf(
              SystemEventType.CHARGING to "Charging",
              SystemEventType.UNLOCK to "Unlock",
              SystemEventType.WIFI to "Wi-Fi",
              SystemEventType.HOTSPOT to "Hotspot",
              SystemEventType.DND to "DND",
              SystemEventType.AIRPLANE to "Flight Mode",
              SystemEventType.RINGER to "Silent",
            )
          sysOptions.forEach { (type, label) ->
            SimChip(
              label = label,
              selected = simState.systemEvent?.type == type,
              onClick = {
                viewModel.triggerSystemEvent(
                  type = type,
                  autoExpand = settings.systemEventAutoExpand,
                  durationSeconds = settings.systemEventDurationSeconds,
                )
              },
              modifier = Modifier.testTag("sim_sys_${type.name.lowercase()}"),
            )
          }
        }

        // Auto-play Switch
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.PlayCircle,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Text(
              text = stringResource(R.string.preview_autoplay),
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Switch(
            checked = simState.autoPlay,
            onCheckedChange = viewModel::toggleAutoPlay,
            colors =
              SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MaterialTheme.colorScheme.primary,
              ),
            modifier = Modifier.testTag("sim_autoplay_switch"),
          )
        }
      }
    }

    Spacer(modifier = Modifier.height(104.dp))
  }
}

@Composable
private fun PhonePreviewFrame(
  simState: SimulatorUiState,
  settings: IslandSettings,
  accessibility: SystemAccessibilityState,
  onOpenSlot: (SlotKey) -> Unit,
  onCloseExpanded: () -> Unit,
  onDismissSlot: (SlotKey) -> Unit,
  onSwitchNextSlot: () -> Unit,
  onIdleWidgetClick: () -> Unit,
  onSystemEventClick: () -> Unit,
  onDismissSystemEvent: () -> Unit,
  onToggleMute: (SlotKey) -> Unit,
  onPlayPauseMedia: () -> Unit,
  onSeekMedia: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val now = Date()
  val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
  val dateStr = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(now)

  Box(
    modifier =
      modifier
        .widthIn(max = 396.dp)
        .fillMaxWidth()
        .height(430.dp)
        .clip(RoundedCornerShape(46.dp))
        .background(Color(0xFF050505))
        .border(1.5.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(46.dp))
        .padding(7.dp)
  ) {
    // Lockscreen Wallpaper Gradient matching HTML preview (#FFD7A6 / #9FB1FF / #FF9DB8 / #343A5C)
    Box(
      modifier =
        Modifier.fillMaxSize()
          .clip(RoundedCornerShape(40.dp))
          .background(
            Brush.verticalGradient(
              listOf(
                Color(0xFFD99F8D),
                Color(0xFF5D6A9E),
                Color(0xFF343A5C),
                Color(0xFF7B5478),
              )
            )
          )
    ) {
      // Status Bar
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = timeStr,
          color = Color.White,
          fontSize = 14.sp,
          fontWeight = FontWeight.SemiBold,
        )
        Row(
          horizontalArrangement = Arrangement.spacedBy(5.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.Wifi,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(15.dp),
          )
          Icon(
            imageVector = Icons.Rounded.BatteryFull,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(16.dp),
          )
        }
      }

      // Lockscreen Clock
      Column(
        modifier = Modifier.align(Alignment.TopCenter).padding(top = 86.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(
          text = dateStr,
          color = Color.White.copy(alpha = 0.9f),
          fontSize = 15.sp,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = timeStr,
          color = Color.White,
          fontSize = 64.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = (-2).sp,
        )
      }

      // Simulation Watermark Badge & Hint
      Row(
        modifier =
          Modifier.align(Alignment.BottomCenter)
            .padding(bottom = 18.dp, start = 16.dp, end = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Surface(
          color = Color.Black.copy(alpha = 0.45f),
          shape = RoundedCornerShape(99.dp),
          border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
        ) {
          Text(
            text = stringResource(R.string.preview_badge),
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
        Surface(
          color = Color.White.copy(alpha = 0.22f),
          shape = RoundedCornerShape(99.dp),
        ) {
          Text(
            text = stringResource(R.string.preview_hint),
            color = Color.White,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
          )
        }
      }

      // Unified IslandHost inside phone frame
      IslandHost(
        slotState = simState.slotState,
        settings = settings,
        cutout =
          CutoutMetrics(
            screenWidthDp = 382f,
            statusBarHeightDp = 34f,
            cutoutWidthDp = settings.cutoutWidthDp,
          ),
        accessibility = accessibility,
        onOpenSlot = onOpenSlot,
        onCloseExpanded = onCloseExpanded,
        onDismissSlot = onDismissSlot,
        onSwitchNextSlot = onSwitchNextSlot,
        onIdleWidgetClick = onIdleWidgetClick,
        onSystemEventClick = onSystemEventClick,
        onSystemEventAction = { onDismissSystemEvent() },
        onDismissSystemEvent = onDismissSystemEvent,
        onOpenApp = { onCloseExpanded() },
        onOpenMediaApp = { onCloseExpanded() },
        onSendReply = { _, _ -> onDismissSlot(simState.selectedSlot) },
        onMarkAsRead = { onDismissSlot(simState.selectedSlot) },
        onMute = { _, _, _ -> onToggleMute(simState.selectedSlot) },
        onExecuteAction = { _, _ -> onDismissSlot(simState.selectedSlot) },
        onPlayPauseMedia = onPlayPauseMedia,
        onSkipPrevMedia = {},
        onSkipNextMedia = {},
        onSeekMedia = onSeekMedia,
        onOpenOutputSwitcher = {},
        onInputFocusChanged = {},
        topBasePadding = 8.dp,
        showOutsideScrim =
          simState.mode == IslandDisplayMode.EXPANDED ||
            simState.slotState.isIdleWidgetExpanded ||
            simState.isSystemEventExpanded,
      )
    }
  }
}

@Composable
private fun <T> SegmentedThreeWay(
  options: List<Pair<T, String>>,
  selected: T,
  onSelect: (T) -> Unit,
  testTagPrefix: String,
) {
  Row(
    modifier =
      Modifier.fillMaxWidth()
        .clip(RoundedCornerShape(16.dp))
        .background(MaterialTheme.colorScheme.surfaceVariant)
        .padding(4.dp),
    horizontalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    options.forEachIndexed { idx, (value, label) ->
      val active = value == selected
      Surface(
        onClick = { onSelect(value) },
        shape = RoundedCornerShape(12.dp),
        color = if (active) MaterialTheme.colorScheme.surface else Color.Transparent,
        shadowElevation = if (active) 2.dp else 0.dp,
        modifier =
          Modifier.weight(1f)
            .minimumInteractiveComponentSize()
            .testTag("${testTagPrefix}_$idx"),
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
private fun SimChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  dotColor: Color? = null,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(99.dp),
    color =
      if (selected) MaterialTheme.colorScheme.onSurface
      else MaterialTheme.colorScheme.surfaceVariant,
    contentColor =
      if (selected) MaterialTheme.colorScheme.surface
      else MaterialTheme.colorScheme.onSurface,
    modifier = modifier.minimumInteractiveComponentSize(),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      if (dotColor != null && !selected) {
        Box(
          modifier =
            Modifier.size(8.dp)
              .clip(RoundedCornerShape(4.dp))
              .background(dotColor)
        )
      }
      Text(
        text = label,
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
      )
    }
  }
}
