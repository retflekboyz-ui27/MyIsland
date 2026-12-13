package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.accessibility.CutoutMetrics
import com.example.core.accessibility.SystemAccessibilityState
import com.example.core.model.IdleMode
import com.example.core.model.IslandNotification
import com.example.core.model.IslandSettings
import com.example.core.model.IslandSlotState
import com.example.core.model.MediaPlaybackState
import com.example.core.model.NotificationCategory
import com.example.core.model.SlotKey
import com.example.ui.island.IslandHost
import com.example.ui.theme.JetBrainsMonoFamily

enum class MainTab {
  PREVIEW,
  CUSTOMIZE,
  SETTINGS,
}

@Composable
fun SettingsSectionHeader(title: String, modifier: Modifier = Modifier) {
  Text(
    text = title,
    style = MaterialTheme.typography.titleMedium,
    color = MaterialTheme.colorScheme.onBackground,
    modifier = modifier.padding(horizontal = 4.dp, vertical = 2.dp),
  )
}

@Composable
fun GroupedSettingsCard(
  modifier: Modifier = Modifier,
  content: @Composable ColumnScope.() -> Unit,
) {
  Card(
    shape = MaterialTheme.shapes.large,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = modifier.fillMaxWidth(),
    content = content,
  )
}

@Composable
fun GroupDivider() {
  HorizontalDivider(
    color = MaterialTheme.colorScheme.outline,
    modifier = Modifier.padding(horizontal = 16.dp),
  )
}

@Composable
fun SettingToggleRow(
  icon: ImageVector,
  title: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  subtitle: String? = null,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clickable { onCheckedChange(!checked) }
        .padding(horizontal = 16.dp, vertical = 12.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(22.dp),
    )
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = Color.White,
          checkedTrackColor = MaterialTheme.colorScheme.primary,
        ),
    )
  }
}

@Composable
fun SettingValueRow(
  icon: ImageVector,
  title: String,
  value: String = "",
  onClick: () -> Unit,
  subtitle: String? = null,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier =
      modifier
        .fillMaxWidth()
        .minimumInteractiveComponentSize()
        .clickable(onClick = onClick)
        .padding(horizontal = 16.dp, vertical = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(22.dp),
    )
    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      if (!subtitle.isNullOrBlank()) {
        Text(
          text = subtitle,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    if (value.isNotEmpty()) {
      Text(
        text = value,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    Icon(
      imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
fun SettingSliderRow(
  title: String,
  valueText: String,
  value: Float,
  valueRange: ClosedFloatingPointRange<Float>,
  onValueChange: (Float) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
    verticalArrangement = Arrangement.spacedBy(4.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(8.dp),
      ) {
        Text(
          text = valueText,
          fontFamily = JetBrainsMonoFamily,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.primary,
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
      }
    }
    Slider(
      value = value.coerceIn(valueRange.start, valueRange.endInclusive),
      onValueChange = onValueChange,
      valueRange = valueRange,
      colors =
        SliderDefaults.colors(
          thumbColor = MaterialTheme.colorScheme.primary,
          activeTrackColor = MaterialTheme.colorScheme.primary,
        ),
    )
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> SettingChipSelectorRow(
  title: String,
  options: List<Pair<T, String>>,
  selected: T,
  onSelect: (T) -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurface,
    )
    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      options.forEach { (item, label) ->
        val active = item == selected
        Surface(
          onClick = { onSelect(item) },
          shape = RoundedCornerShape(100.dp),
          color =
            if (active) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.surfaceVariant,
          contentColor =
            if (active) MaterialTheme.colorScheme.onPrimary
            else MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.minimumInteractiveComponentSize(),
        ) {
          Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
          )
        }
      }
    }
  }
}

data class NavTabSpec(
  val tab: MainTab,
  val label: String,
  val icon: ImageVector,
  val testTag: String,
)

@Composable
fun FloatingPillBottomBar(
  selectedTab: MainTab,
  tabs: List<NavTabSpec>,
  onSelectTab: (MainTab) -> Unit,
  modifier: Modifier = Modifier,
) {
  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.navigationBars)
        .padding(horizontal = 24.dp, vertical = 14.dp),
    contentAlignment = Alignment.Center,
  ) {
    Surface(
      shape = RoundedCornerShape(100.dp),
      color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      shadowElevation = 14.dp,
      modifier = Modifier.shadow(16.dp, RoundedCornerShape(100.dp), clip = false),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        tabs.forEach { item ->
          val selected = item.tab == selectedTab
          Surface(
            onClick = { onSelectTab(item.tab) },
            shape = RoundedCornerShape(100.dp),
            color =
              if (selected) MaterialTheme.colorScheme.surfaceVariant
              else Color.Transparent,
            contentColor =
              if (selected) MaterialTheme.colorScheme.onSurface
              else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.minimumInteractiveComponentSize().testTag(item.testTag),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Icon(
                imageVector = item.icon,
                contentDescription = item.label,
                modifier = Modifier.size(20.dp),
              )
              if (selected) {
                Text(
                  text = item.label,
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }
    }
  }
}

/**
 * Sticky live preview card shown at the top of Customize pages.
 * Uses the exact same IslandHost composable as the system overlay, strictly with synthetic preview items.
 */
@Composable
fun StickyIslandPreviewCard(
  settings: IslandSettings,
  accessibility: SystemAccessibilityState,
  expandedSlot: SlotKey?,
  previewIdle: Boolean = false,
  morphTestNonce: Int = 0,
  onToggleExpand: (SlotKey) -> Unit,
  onSwitchNextSlot: () -> Unit = {},
  onCloseExpanded: () -> Unit,
  onTogglePreviewIdle: () -> Unit = {},
  onTriggerMorphTest: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  val sampleLeft =
    IslandNotification(
      key = "prev_l",
      packageName = "com.whatsapp",
      appName = "WhatsApp",
      category = NotificationCategory.CHAT,
      title = "Rina",
      text = "Udah sampai? Aku udah di depan ya.",
      initials = "RS",
      accentColorArgb = 0xFF25D366L,
      isSimulation = true,
    )
  val sampleLrc =
    """
    [01:17.50]Neon shadows dancing on the glass
    [01:20.00]Every echo pulls me back to you
    [01:26.00]Floating weightless through the midnight blue
    """.trimIndent()
  val sampleCenterMedia =
    MediaPlaybackState(
      id = "prev_media",
      appName = "Musik",
      title = "Glow",
      artist = "Echo",
      dominantColorArgb = 0xFFFF6A8AL,
      secondaryColorArgb = 0xFF9B5CFFL,
      isPlaying = true,
      positionMs = 80_000L,
      durationMs = 215_000L,
      lyricsText = sampleLrc,
      lyricsLines = com.example.core.model.LyricsParser.parse(sampleLrc),
      isSimulation = true,
    )
  val sampleCenterItem =
    IslandNotification(
      key = "__active_media_session__",
      packageName = "com.spotify.music",
      appName = "Musik",
      category = NotificationCategory.MEDIA,
      title = "Glow",
      text = "Echo",
      shortValue = "Playing",
      accentColorArgb = 0xFFFF6A8AL,
      isSimulation = true,
    )
  val sampleRight =
    IslandNotification(
      key = "prev_r",
      packageName = "com.google.android.deskclock",
      appName = "Timer",
      category = NotificationCategory.ACTIVITY,
      title = "Timer",
      text = "Sisa waktu 0:21",
      shortValue = "0:21",
      initials = "TM",
      accentColorArgb = 0xFFFF9F0AL,
      isSimulation = true,
    )

  val previewState =
    if (previewIdle) {
      IslandSlotState()
    } else {
      IslandSlotState(
        left = sampleLeft,
        center = sampleCenterItem,
        right = sampleRight,
        expandedSlot = expandedSlot,
        activeMedia = sampleCenterMedia,
        mediaSlotKey = SlotKey.CENTER,
      )
    }

  val heightDp = if (expandedSlot != null && !previewIdle) 292.dp else 94.dp

  Box(
    modifier =
      modifier
        .fillMaxWidth()
        .height(heightDp)
        .clip(MaterialTheme.shapes.large)
        .background(
          Brush.linearGradient(
            listOf(Color(0xFF4A3D70), Color(0xFF2B355C), Color(0xFF231F35))
          )
        )
        .padding(top = 6.dp)
        .testTag("sticky_live_preview_card")
  ) {
    IslandHost(
      slotState = previewState,
      settings = settings,
      cutout = CutoutMetrics(screenWidthDp = 360f, statusBarHeightDp = 32f, cutoutWidthDp = settings.cutoutWidthDp),
      accessibility = accessibility,
      onOpenSlot = onToggleExpand,
      onCloseExpanded = onCloseExpanded,
      onDismissSlot = { onCloseExpanded() },
      onSwitchNextSlot = onSwitchNextSlot,
      onIdleWidgetClick = onTriggerMorphTest,
      onOpenApp = { onCloseExpanded() },
      onSendReply = { _, _ -> onCloseExpanded() },
      onMarkAsRead = { onCloseExpanded() },
      onMute = { _, _, _ -> onCloseExpanded() },
      onExecuteAction = { _, _ -> onCloseExpanded() },
      onPlayPauseMedia = {},
      onSkipPrevMedia = {},
      onSkipNextMedia = {},
      onSeekMedia = {},
      onOpenOutputSwitcher = {},
      onInputFocusChanged = {},
      topBasePadding = 6.dp,
      showOutsideScrim = expandedSlot != null && !previewIdle,
      morphTestNonce = morphTestNonce,
    )

    if (previewIdle && settings.idleMode == IdleMode.HIDDEN) {
      Text(
        text = "Idle: Hilang Total (kapsul disembunyikan)",
        color = Color.White.copy(alpha = 0.6f),
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier.align(Alignment.TopCenter).padding(top = 18.dp),
      )
    }

    Row(
      modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Surface(
        onClick = onTogglePreviewIdle,
        shape = RoundedCornerShape(99.dp),
        color = Color.Black.copy(alpha = 0.45f),
        contentColor = Color.White,
      ) {
        Text(
          text = if (previewIdle) "Preview: Idle" else "Preview: Aktif",
          style = MaterialTheme.typography.labelSmall,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
      }
      Surface(
        onClick = onTriggerMorphTest,
        shape = RoundedCornerShape(99.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
        contentColor = Color.White,
      ) {
        Text(
          text = "Tes Morph",
          style = MaterialTheme.typography.labelSmall,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
        )
      }
    }
  }
}
