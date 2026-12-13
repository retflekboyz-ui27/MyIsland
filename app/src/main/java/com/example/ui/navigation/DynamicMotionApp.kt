package com.example.ui.navigation

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.R
import com.example.ui.components.FloatingPillBottomBar
import com.example.ui.components.MainTab
import com.example.ui.components.NavTabSpec
import com.example.ui.customize.CustomizeTabScreen
import com.example.ui.onboarding.FoundationRootScreen
import com.example.ui.onboarding.PermissionViewModel
import com.example.ui.preview.PreviewTabScreen
import com.example.ui.preview.SimulatorViewModel
import com.example.ui.settings.SettingsTabScreen

@Composable
fun DynamicMotionApp(
  mainViewModel: MainViewModel,
  permissionViewModel: PermissionViewModel,
  simulatorViewModel: SimulatorViewModel = viewModel(),
) {
  val appState by mainViewModel.uiState.collectAsStateWithLifecycle()
  val permState by permissionViewModel.uiState.collectAsStateWithLifecycle()

  var forceWizard by rememberSaveable { mutableStateOf(false) }
  var selectedTab by rememberSaveable { mutableStateOf(MainTab.PREVIEW) }

  if (!appState.settings.onboardingCompleted || forceWizard) {
    FoundationRootScreen(
      state = permState.copy(showDashboard = false),
      onNextStep = permissionViewModel::nextStep,
      onPrevStep = permissionViewModel::prevStep,
      onCompleteOnboarding = {
        permissionViewModel.completeOnboarding()
        forceWizard = false
      },
      onReplayOnboarding = { forceWizard = true },
      onRecheck = {
        permissionViewModel.refreshPermissions()
        mainViewModel.refreshPermissions()
      },
      onConfirmOem = permissionViewModel::confirmOemAutostart,
      onSelectTheme = mainViewModel::setThemeMode,
      onSelectLanguage = mainViewModel::setLanguage,
    )
    return
  }

  val tabs =
    listOf(
      NavTabSpec(
        tab = MainTab.PREVIEW,
        label = stringResource(R.string.tab_preview),
        icon = Icons.Rounded.PhoneAndroid,
        testTag = "nav_tab_preview",
      ),
      NavTabSpec(
        tab = MainTab.CUSTOMIZE,
        label = stringResource(R.string.tab_customize),
        icon = Icons.Rounded.Layers,
        testTag = "nav_tab_customize",
      ),
      NavTabSpec(
        tab = MainTab.SETTINGS,
        label = stringResource(R.string.tab_settings),
        icon = Icons.Rounded.Settings,
        testTag = "nav_tab_settings",
      ),
    )

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .windowInsetsPadding(WindowInsets.statusBars),
    contentAlignment = Alignment.TopCenter,
  ) {
    Box(
      modifier =
        Modifier.widthIn(max = 620.dp)
          .fillMaxSize()
          .padding(top = 12.dp)
    ) {
      Crossfade(targetState = selectedTab, label = "main_tab_crossfade") { tab ->
        when (tab) {
          MainTab.PREVIEW ->
            PreviewTabScreen(
              viewModel = simulatorViewModel,
              settings = appState.settings,
              accessibility = appState.accessibility,
            )
          MainTab.CUSTOMIZE ->
            CustomizeTabScreen(
              state = appState,
              onSelectStyleMode = mainViewModel::applyIslandStyleMode,
              onUpdateSettings = mainViewModel::updateSettings,
              onSelectCapsulePreset = mainViewModel::applyCapsuleMotionPreset,
              onSelectPanelPreset = mainViewModel::applyPanelMotionPreset,
              onToggleCategory = mainViewModel::toggleCategoryDisabled,
              onToggleApp = mainViewModel::toggleAppEnabled,
              onTogglePriority = mainViewModel::toggleAppPriority,
              onAddExcludedSystem = mainViewModel::addExcludedSystemPackage,
              onRemoveExcludedSystem = mainViewModel::removeExcludedSystemPackage,
            )
          MainTab.SETTINGS ->
            SettingsTabScreen(
              state = appState,
              onSelectTheme = mainViewModel::setThemeMode,
              onSelectLanguage = mainViewModel::setLanguage,
              onUpdateSettings = mainViewModel::updateSettings,
              onUnmuteRule = mainViewModel::unmuteRule,
              onSetForegroundService = mainViewModel::setForegroundServiceEnabled,
              onSetWatchdog = mainViewModel::setWatchdogEnabled,
              onReplayOnboarding = {
                permissionViewModel.openOnboardingWizard()
                forceWizard = true
              },
              onExportProfile = mainViewModel::exportProfile,
              onImportProfile = mainViewModel::importProfile,
              onResetAll = mainViewModel::resetAllSettings,
            )
        }
      }
    }

    FloatingPillBottomBar(
      selectedTab = selectedTab,
      tabs = tabs,
      onSelectTab = { selectedTab = it },
      modifier = Modifier.align(Alignment.BottomCenter),
    )
  }
}
