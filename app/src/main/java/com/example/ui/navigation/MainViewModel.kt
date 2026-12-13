package com.example.ui.navigation

import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.accessibility.SystemAccessibilityState
import com.example.core.datastore.ProfileBackupManager
import com.example.core.model.AppLanguage
import com.example.core.model.AppThemeMode
import com.example.core.model.IslandNotification
import com.example.core.model.IslandSettings
import com.example.core.model.MotionPreset
import com.example.core.model.MuteRule
import com.example.core.model.NotificationCategory
import com.example.core.permissions.OemBrand
import com.example.core.permissions.OemGuideProvider
import com.example.core.permissions.PermissionChecker
import com.example.core.permissions.PermissionStatus
import com.example.service.notification.DynamicNotificationListenerService
import com.example.service.overlay.DynamicAccessibilityService
import com.example.service.overlay.KeepAliveForegroundService
import com.example.service.overlay.ServiceWatchdogWorker
import com.example.service.slot.DynamicIslandEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class InstalledAppEntry(
  val packageName: String,
  val label: String,
)

data class AppUiState(
  val settings: IslandSettings = IslandSettings(),
  val permissions: PermissionStatus = PermissionStatus(),
  val accessibility: SystemAccessibilityState = SystemAccessibilityState(),
  val muteRules: List<MuteRule> = emptyList(),
  val historyItems: List<IslandNotification> = emptyList(),
  val activeAppNotifCount: Int = 0,
  val oemBrand: OemBrand = OemGuideProvider.detectBrand(),
  val installedApps: List<InstalledAppEntry> = emptyList(),
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

  private val appContext = application.applicationContext
  private val engine = DynamicIslandEngine.get(appContext)
  private val settingsRepository = engine.settingsRepository
  private val muteRepository = engine.muteRepository
  private val backupManager = ProfileBackupManager(appContext, settingsRepository)

  private val permissionTrigger = MutableStateFlow(0)
  private val installedAppsFlow = MutableStateFlow<List<InstalledAppEntry>>(emptyList())

  val uiState: StateFlow<AppUiState> =
    combine(
      settingsRepository.settingsFlow,
      DynamicNotificationListenerService.isConnected,
      DynamicAccessibilityService.isConnected,
      DynamicNotificationListenerService.activeAppNotificationsCount,
      engine.accessibilityState,
      muteRepository.rulesFlow,
      engine.slotState,
      installedAppsFlow,
      permissionTrigger,
    ) { values ->
      val settings = values[0] as IslandSettings
      val listenerBound = values[1] as Boolean
      val accessibilityBound = values[2] as Boolean
      val activeNotifCount = values[3] as Int
      val accessibility = values[4] as SystemAccessibilityState
      @Suppress("UNCHECKED_CAST")
      val mutes = values[5] as List<MuteRule>
      val slotState = values[6] as com.example.core.model.IslandSlotState
      @Suppress("UNCHECKED_CAST")
      val apps = values[7] as List<InstalledAppEntry>

      AppUiState(
        settings = settings,
        permissions =
          PermissionChecker.inspect(
            context = appContext,
            listenerBound = listenerBound,
            accessibilityBound = accessibilityBound,
          ),
        accessibility = accessibility,
        muteRules = mutes,
        historyItems = slotState.historyItems,
        activeAppNotifCount = activeNotifCount,
        oemBrand = OemGuideProvider.detectBrand(),
        installedApps = apps,
      )
    }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AppUiState(),
      )

  init {
    loadInstalledApps()
  }

  fun refreshPermissions() {
    permissionTrigger.value += 1
    if (PermissionChecker.isNotificationListenerGranted(appContext) &&
      !DynamicNotificationListenerService.isConnected.value
    ) {
      DynamicNotificationListenerService.requestRebindSafely(appContext)
    }
  }

  fun loadInstalledApps() {
    viewModelScope.launch {
      val list =
        withContext(Dispatchers.IO) {
          val pm = appContext.packageManager
          val mainIntent = Intent(Intent.ACTION_MAIN, null).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
          pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
            .mapNotNull { ri ->
              val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
              if (pkg == appContext.packageName) return@mapNotNull null
              val label = ri.loadLabel(pm)?.toString().orEmpty().ifBlank { pkg }
              InstalledAppEntry(packageName = pkg, label = label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
        }
      installedAppsFlow.value = list
    }
  }

  fun updateSettings(transform: (IslandSettings) -> IslandSettings) {
    viewModelScope.launch { settingsRepository.update(transform) }
  }

  fun applyIslandStyleMode(mode: com.example.core.model.IslandStyleMode) {
    updateSettings { IslandSettings.applyStyleMode(it, mode) }
  }

  fun applyCapsuleMotionPreset(preset: MotionPreset) {
    updateSettings {
      it.copy(
        capsuleMotionPreset = preset,
        animationsEnabled = true,
        capsuleBouncinessPercent = preset.defaultBounciness,
        capsuleStiffness = preset.defaultStiffness,
        capsuleDurationMs = preset.defaultDurationMs,
        capsuleSquashStretch = preset.defaultSquashStretch,
      )
    }
  }

  fun applyPanelMotionPreset(preset: MotionPreset) {
    updateSettings {
      it.copy(
        panelMotionPreset = preset,
        animationsEnabled = true,
        panelBouncinessPercent = preset.defaultBounciness,
        panelStiffness = preset.defaultStiffness,
        panelDurationMs = preset.defaultDurationMs,
        panelSquashStretch = preset.defaultSquashStretch,
      )
    }
  }

  fun applyMotionPreset(preset: MotionPreset) {
    updateSettings {
      it.copy(
        motionPreset = preset,
        animationsEnabled = preset != MotionPreset.MINIMAL,
        bouncinessPercent = preset.defaultBounciness,
        stiffness = preset.defaultStiffness,
        durationMs = preset.defaultDurationMs,
        squashStretchIntensity = preset.defaultSquashStretch,
        capsuleMotionPreset = preset,
        capsuleBouncinessPercent = preset.defaultBounciness,
        capsuleStiffness = preset.defaultStiffness,
        capsuleDurationMs = preset.defaultDurationMs,
        capsuleSquashStretch = preset.defaultSquashStretch,
        panelMotionPreset = preset,
        panelBouncinessPercent = preset.defaultBounciness,
        panelStiffness = preset.defaultStiffness,
        panelDurationMs = preset.defaultDurationMs,
        panelSquashStretch = preset.defaultSquashStretch,
      )
    }
  }

  fun setThemeMode(mode: AppThemeMode) {
    viewModelScope.launch { settingsRepository.setThemeMode(mode) }
  }

  fun setLanguage(language: AppLanguage) {
    viewModelScope.launch { settingsRepository.setLanguage(language) }
  }

  fun setOnboardingCompleted(completed: Boolean) {
    viewModelScope.launch { settingsRepository.setOnboardingCompleted(completed) }
  }

  fun confirmOemAutostart(confirmed: Boolean) {
    viewModelScope.launch { settingsRepository.setOemAutostartConfirmed(confirmed) }
  }

  fun toggleCategoryDisabled(category: NotificationCategory, enabled: Boolean) {
    updateSettings { s ->
      val next =
        if (enabled) s.disabledCategories - category else s.disabledCategories + category
      s.copy(disabledCategories = next)
    }
  }

  fun toggleAppEnabled(packageName: String, enabled: Boolean) {
    updateSettings { s ->
      val next = if (enabled) s.disabledPackages - packageName else s.disabledPackages + packageName
      s.copy(disabledPackages = next)
    }
  }

  fun toggleAppPriority(packageName: String, priority: Boolean) {
    updateSettings { s ->
      val next = if (priority) s.priorityPackages + packageName else s.priorityPackages - packageName
      s.copy(priorityPackages = next)
    }
  }

  fun toggleMusicAppEnabled(packageName: String, enabled: Boolean) {
    updateSettings { s ->
      val next =
        if (enabled) s.disabledMusicPackages - packageName else s.disabledMusicPackages + packageName
      s.copy(disabledMusicPackages = next)
    }
  }

  fun addExcludedSystemPackage(packageName: String) {
    val clean = packageName.trim()
    if (clean.isEmpty()) return
    updateSettings { it.copy(excludedSystemPackages = it.excludedSystemPackages + clean) }
  }

  fun removeExcludedSystemPackage(packageName: String) {
    updateSettings { it.copy(excludedSystemPackages = it.excludedSystemPackages - packageName) }
  }

  fun unmuteRule(key: String) {
    viewModelScope.launch { muteRepository.unmute(key) }
  }

  fun setForegroundServiceEnabled(enabled: Boolean) {
    updateSettings { it.copy(foregroundServiceEnabled = enabled) }
    KeepAliveForegroundService.syncState(appContext, enabled)
  }

  fun setWatchdogEnabled(enabled: Boolean) {
    updateSettings { it.copy(watchdogEnabled = enabled) }
    ServiceWatchdogWorker.syncSchedule(appContext, enabled)
  }

  fun exportProfile(uri: Uri, onResult: (Boolean) -> Unit) {
    viewModelScope.launch {
      val res = backupManager.exportToUri(uri)
      onResult(res.isSuccess)
    }
  }

  fun importProfile(uri: Uri, onResult: (Boolean) -> Unit) {
    viewModelScope.launch {
      val res = backupManager.importFromUri(uri)
      onResult(res.isSuccess)
    }
  }

  fun resetAllSettings(onDone: () -> Unit) {
    viewModelScope.launch {
      settingsRepository.resetAll()
      KeepAliveForegroundService.syncState(appContext, false)
      ServiceWatchdogWorker.syncSchedule(appContext, true)
      onDone()
    }
  }
}
