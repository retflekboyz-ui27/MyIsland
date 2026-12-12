package com.example.ui.onboarding

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.datastore.SettingsRepository
import com.example.core.model.AppLanguage
import com.example.core.model.AppThemeMode
import com.example.core.model.IslandSettings
import com.example.core.permissions.OemBrand
import com.example.core.permissions.OemGuideProvider
import com.example.core.permissions.PermissionChecker
import com.example.core.permissions.PermissionStatus
import com.example.service.notification.DynamicNotificationListenerService
import com.example.service.overlay.DynamicAccessibilityService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class PermissionStep {
  NOTIFICATION_LISTENER,
  ACCESSIBILITY_OVERLAY,
  POST_NOTIFICATIONS,
  BATTERY_OPTIMIZATION,
  OVERLAY_FALLBACK,
  OEM_AUTOSTART,
}

data class PermissionUiState(
  val settings: IslandSettings = IslandSettings(),
  val permissions: PermissionStatus = PermissionStatus(),
  val activeAppNotifCount: Int = 0,
  val oemBrand: OemBrand = OemGuideProvider.detectBrand(),
  val currentStepIndex: Int = 0,
  val showDashboard: Boolean = false,
) {
  val steps: List<PermissionStep> = PermissionStep.entries
  val currentStep: PermissionStep
    get() = steps[currentStepIndex.coerceIn(0, steps.lastIndex)]
}

class PermissionViewModel(application: Application) : AndroidViewModel(application) {

  private val appContext = application.applicationContext
  private val settingsRepository = SettingsRepository(appContext)

  private val permissionTrigger = MutableStateFlow(0)
  private val stepIndexFlow = MutableStateFlow(0)
  private val manualDashboardFlow = MutableStateFlow<Boolean?>(null)

  val uiState: StateFlow<PermissionUiState> =
    combine(
      settingsRepository.settingsFlow,
      DynamicNotificationListenerService.isConnected,
      DynamicAccessibilityService.isConnected,
      DynamicNotificationListenerService.activeAppNotificationsCount,
      permissionTrigger,
      stepIndexFlow,
      manualDashboardFlow,
    ) { values ->
      val settings = values[0] as IslandSettings
      val listenerBound = values[1] as Boolean
      val accessibilityBound = values[2] as Boolean
      val notifCount = values[3] as Int
      val stepIndex = values[5] as Int
      val manualDashboard = values[6] as Boolean?

      val status =
        PermissionChecker.inspect(
          context = appContext,
          listenerBound = listenerBound,
          accessibilityBound = accessibilityBound,
        )

      PermissionUiState(
        settings = settings,
        permissions = status,
        activeAppNotifCount = notifCount,
        oemBrand = OemGuideProvider.detectBrand(),
        currentStepIndex = stepIndex,
        showDashboard = manualDashboard ?: settings.onboardingCompleted,
      )
    }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PermissionUiState(),
      )

  fun refreshPermissions() {
    permissionTrigger.value += 1
    if (PermissionChecker.isNotificationListenerGranted(appContext) &&
      !DynamicNotificationListenerService.isConnected.value
    ) {
      DynamicNotificationListenerService.requestRebindSafely(appContext)
    }
  }

  fun nextStep() {
    val maxIndex = PermissionStep.entries.lastIndex
    if (stepIndexFlow.value < maxIndex) {
      stepIndexFlow.value += 1
    } else {
      completeOnboarding()
    }
  }

  fun prevStep() {
    if (stepIndexFlow.value > 0) {
      stepIndexFlow.value -= 1
    }
  }

  fun completeOnboarding() {
    viewModelScope.launch {
      settingsRepository.setOnboardingCompleted(true)
      manualDashboardFlow.value = true
    }
  }

  fun openOnboardingWizard() {
    stepIndexFlow.value = 0
    manualDashboardFlow.value = false
  }

  fun confirmOemAutostart(confirmed: Boolean) {
    viewModelScope.launch { settingsRepository.setOemAutostartConfirmed(confirmed) }
  }

  fun setThemeMode(mode: AppThemeMode) {
    viewModelScope.launch { settingsRepository.setThemeMode(mode) }
  }

  fun setLanguage(language: AppLanguage) {
    viewModelScope.launch { settingsRepository.setLanguage(language) }
  }
}
