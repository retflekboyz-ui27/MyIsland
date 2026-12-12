package com.example.ui.settings

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.AppLanguage
import com.example.core.model.AppThemeMode
import com.example.core.model.IslandSettings
import com.example.ui.components.GroupDivider
import com.example.ui.components.GroupedSettingsCard
import com.example.ui.components.SettingValueRow
import com.example.ui.components.SettingsSectionHeader
import com.example.ui.navigation.AppUiState

enum class SettingsPage {
  BEHAVIOR,
  PERMISSIONS,
  ACCESSIBILITY,
  ABOUT,
}

@Composable
fun SettingsTabScreen(
  state: AppUiState,
  onSelectTheme: (AppThemeMode) -> Unit,
  onSelectLanguage: (AppLanguage) -> Unit,
  onUpdateSettings: ((IslandSettings) -> IslandSettings) -> Unit,
  onUnmuteRule: (String) -> Unit,
  onSetForegroundService: (Boolean) -> Unit,
  onSetWatchdog: (Boolean) -> Unit,
  onReplayOnboarding: () -> Unit,
  onExportProfile: (android.net.Uri, (Boolean) -> Unit) -> Unit,
  onImportProfile: (android.net.Uri, (Boolean) -> Unit) -> Unit,
  onResetAll: (() -> Unit) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var activePage by remember { mutableStateOf<SettingsPage?>(null) }

  if (activePage != null) {
    BackHandler { activePage = null }
  }

  val exportLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
      if (uri != null) {
        onExportProfile(uri) { ok ->
          Toast.makeText(
              context,
              context.getString(if (ok) R.string.settings_export_ok else R.string.settings_import_err),
              Toast.LENGTH_SHORT,
            )
            .show()
        }
      }
    }

  val importLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        onImportProfile(uri) { ok ->
          Toast.makeText(
              context,
              context.getString(if (ok) R.string.settings_import_ok else R.string.settings_import_err),
              Toast.LENGTH_SHORT,
            )
            .show()
        }
      }
    }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      if (activePage != null) {
        IconButton(
          onClick = { activePage = null },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("settings_back_btn"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.action_prev_step),
          )
        }
      }
      Text(
        text =
          when (activePage) {
            null -> stringResource(R.string.tab_settings)
            SettingsPage.BEHAVIOR -> stringResource(R.string.settings_behavior)
            SettingsPage.PERMISSIONS -> stringResource(R.string.dashboard_title)
            SettingsPage.ACCESSIBILITY -> stringResource(R.string.settings_accessibility)
            SettingsPage.ABOUT -> stringResource(R.string.settings_about)
          },
        style = MaterialTheme.typography.displaySmall,
        color = MaterialTheme.colorScheme.onBackground,
      )
    }

    when (activePage) {
      null -> {
        // Appearance Selector Card (matching reference screenshot)
        SettingsSectionHeader(stringResource(R.string.section_appearance))
        GroupedSettingsCard {
          Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            ThemeTile(
              label = stringResource(R.string.theme_system),
              mode = AppThemeMode.SYSTEM,
              selected = state.settings.themeMode == AppThemeMode.SYSTEM,
              onClick = { onSelectTheme(AppThemeMode.SYSTEM) },
              modifier = Modifier.weight(1f).testTag("settings_theme_system"),
            )
            ThemeTile(
              label = stringResource(R.string.theme_light),
              mode = AppThemeMode.LIGHT,
              selected = state.settings.themeMode == AppThemeMode.LIGHT,
              onClick = { onSelectTheme(AppThemeMode.LIGHT) },
              modifier = Modifier.weight(1f).testTag("settings_theme_light"),
            )
            ThemeTile(
              label = stringResource(R.string.theme_dark),
              mode = AppThemeMode.DARK,
              selected = state.settings.themeMode == AppThemeMode.DARK,
              onClick = { onSelectTheme(AppThemeMode.DARK) },
              modifier = Modifier.weight(1f).testTag("settings_theme_dark"),
            )
          }
        }

        // Main Preferences Group
        SettingsSectionHeader(stringResource(R.string.tab_settings))
        GroupedSettingsCard {
          SettingValueRow(
            icon = Icons.Rounded.Tune,
            title = stringResource(R.string.settings_behavior),
            onClick = { activePage = SettingsPage.BEHAVIOR },
            modifier = Modifier.testTag("settings_row_behavior"),
          )
          GroupDivider()
          SettingValueRow(
            icon = Icons.Rounded.Security,
            title = stringResource(R.string.dashboard_title),
            value =
              if (state.permissions.allCoreGranted) stringResource(R.string.status_granted)
              else stringResource(R.string.status_not_granted),
            onClick = { activePage = SettingsPage.PERMISSIONS },
            modifier = Modifier.testTag("settings_row_permissions"),
          )
          GroupDivider()
          SettingValueRow(
            icon = Icons.Rounded.AccessibilityNew,
            title = stringResource(R.string.settings_accessibility),
            value = "${state.settings.panelTextScalePercent}%",
            onClick = { activePage = SettingsPage.ACCESSIBILITY },
            modifier = Modifier.testTag("settings_row_accessibility"),
          )
          GroupDivider()
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Translate,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(22.dp),
            )
            Text(
              text = stringResource(R.string.language_label),
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier.weight(1f),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              LangPill(
                label = stringResource(R.string.language_id),
                selected = state.settings.language == AppLanguage.INDONESIAN,
                onClick = { onSelectLanguage(AppLanguage.INDONESIAN) },
                modifier = Modifier.testTag("settings_lang_id"),
              )
              LangPill(
                label = stringResource(R.string.language_en),
                selected = state.settings.language == AppLanguage.ENGLISH,
                onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
                modifier = Modifier.testTag("settings_lang_en"),
              )
            }
          }
        }

        // Backup, Reset & About Group
        SettingsSectionHeader(stringResource(R.string.settings_backup))
        GroupedSettingsCard {
          SettingValueRow(
            icon = Icons.Rounded.Upload,
            title = stringResource(R.string.settings_export_btn),
            onClick = { exportLauncher.launch("dynamic_motion_profile.json") },
            modifier = Modifier.testTag("settings_export_btn"),
          )
          GroupDivider()
          SettingValueRow(
            icon = Icons.Rounded.Download,
            title = stringResource(R.string.settings_import_btn),
            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
            modifier = Modifier.testTag("settings_import_btn"),
          )
          GroupDivider()
          SettingValueRow(
            icon = Icons.Rounded.RestartAlt,
            title = stringResource(R.string.settings_reset),
            onClick = {
              onResetAll {
                Toast.makeText(
                    context,
                    context.getString(R.string.settings_reset_ok),
                    Toast.LENGTH_SHORT,
                  )
                  .show()
              }
            },
            modifier = Modifier.testTag("settings_reset_btn"),
          )
          GroupDivider()
          SettingValueRow(
            icon = Icons.Rounded.Info,
            title = stringResource(R.string.settings_about),
            value = "1.0",
            onClick = { activePage = SettingsPage.ABOUT },
            modifier = Modifier.testTag("settings_row_about"),
          )
        }
      }
      SettingsPage.BEHAVIOR ->
        BehaviorSettingsPage(
          state = state,
          onUpdateSettings = onUpdateSettings,
          onUnmuteRule = onUnmuteRule,
        )
      SettingsPage.PERMISSIONS ->
        PermissionsAndResiliencePage(
          state = state,
          onSetForegroundService = onSetForegroundService,
          onSetWatchdog = onSetWatchdog,
          onReplayOnboarding = onReplayOnboarding,
        )
      SettingsPage.ACCESSIBILITY ->
        AccessibilitySettingsPage(state = state, onUpdateSettings = onUpdateSettings)
      SettingsPage.ABOUT -> AboutPage()
    }

    Spacer(modifier = Modifier.height(104.dp))
  }
}

@Composable
private fun ThemeTile(
  label: String,
  mode: AppThemeMode,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val borderColor =
    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline

  Column(
    modifier = modifier.clip(MaterialTheme.shapes.medium).clickable(onClick = onClick),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(74.dp)
          .clip(RoundedCornerShape(16.dp))
          .border(width = if (selected) 2.dp else 1.dp, color = borderColor, shape = RoundedCornerShape(16.dp))
          .background(
            when (mode) {
              AppThemeMode.SYSTEM ->
                Brush.horizontalGradient(listOf(Color(0xFFEBEBF3), Color(0xFF15151A)))
              AppThemeMode.LIGHT ->
                Brush.verticalGradient(listOf(Color(0xFFF6F6FC), Color(0xFFE6E6F0)))
              AppThemeMode.DARK ->
                Brush.verticalGradient(listOf(Color(0xFF1E1E26), Color(0xFF101014)))
            }
          )
          .padding(8.dp)
    ) {
      Box(
        modifier =
          Modifier.align(Alignment.TopCenter)
            .padding(top = 4.dp)
            .width(34.dp)
            .height(9.dp)
            .clip(RoundedCornerShape(100.dp))
            .background(Color.Black)
      )
      if (selected) {
        Box(
          modifier =
            Modifier.align(Alignment.BottomStart)
              .size(20.dp)
              .clip(CircleShape)
              .background(MaterialTheme.colorScheme.primary),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.size(13.dp),
          )
        }
      }
    }
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
      color =
        if (selected) MaterialTheme.colorScheme.onSurface
        else MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun LangPill(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    shape = RoundedCornerShape(100.dp),
    color =
      if (selected) MaterialTheme.colorScheme.primary
      else MaterialTheme.colorScheme.surfaceVariant,
    contentColor =
      if (selected) MaterialTheme.colorScheme.onPrimary
      else MaterialTheme.colorScheme.onSurfaceVariant,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    modifier = modifier.minimumInteractiveComponentSize(),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
    )
  }
}
