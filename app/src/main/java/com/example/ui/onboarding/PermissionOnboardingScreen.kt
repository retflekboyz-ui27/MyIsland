package com.example.ui.onboarding

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.model.AppLanguage
import com.example.core.model.AppThemeMode
import com.example.core.permissions.OemGuideProvider
import com.example.core.permissions.PermissionChecker

@Composable
fun FoundationRootScreen(
  state: PermissionUiState,
  onNextStep: () -> Unit,
  onPrevStep: () -> Unit,
  onCompleteOnboarding: () -> Unit,
  onReplayOnboarding: () -> Unit,
  onRecheck: () -> Unit,
  onConfirmOem: (Boolean) -> Unit,
  onSelectTheme: (AppThemeMode) -> Unit,
  onSelectLanguage: (AppLanguage) -> Unit,
) {
  val context = LocalContext.current
  val notifPermissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
      onRecheck()
    }

  val launchNotificationAccess = {
    PermissionChecker.launchSafely(
      context,
      PermissionChecker.notificationListenerSettingsIntent(context),
    )
  }
  val launchAccessibility = {
    PermissionChecker.launchSafely(context, PermissionChecker.accessibilitySettingsIntent())
  }
  val launchAppInfo = {
    PermissionChecker.launchSafely(context, PermissionChecker.appInfoSettingsIntent(context))
  }
  val launchPostNotifications: () -> Unit = {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    } else {
      onRecheck()
    }
  }
  val launchBattery = {
    PermissionChecker.launchSafely(context, PermissionChecker.batteryOptimizationIntent(context))
  }
  val launchOverlay = {
    PermissionChecker.launchSafely(context, PermissionChecker.overlaySettingsIntent(context))
  }
  val launchOemAutostart = {
    val openedSpecific = OemGuideProvider.openOemBackgroundSettings(context)
    if (!openedSpecific) {
      Toast.makeText(
          context,
          context.getString(R.string.intent_unavailable_notice),
          Toast.LENGTH_SHORT,
        )
        .show()
    }
  }

  Box(
    modifier =
      Modifier.fillMaxSize()
        .background(MaterialTheme.colorScheme.background)
        .windowInsetsPadding(WindowInsets.safeDrawing),
    contentAlignment = Alignment.TopCenter,
  ) {
    Column(
      modifier =
        Modifier.widthIn(max = 600.dp)
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
      AnimatedContent(
        targetState = state.showDashboard,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "foundation_mode_switch",
      ) { showDashboard ->
        if (!showDashboard) {
          OnboardingWizardContent(
            state = state,
            onLaunchNotificationAccess = { launchNotificationAccess() },
            onLaunchAccessibility = { launchAccessibility() },
            onLaunchAppInfo = { launchAppInfo() },
            onLaunchPostNotifications = launchPostNotifications,
            onLaunchBattery = { launchBattery() },
            onLaunchOverlay = { launchOverlay() },
            onLaunchOemAutostart = { launchOemAutostart() },
            onConfirmOem = onConfirmOem,
            onNextStep = onNextStep,
            onPrevStep = onPrevStep,
            onCompleteOnboarding = onCompleteOnboarding,
            onRecheck = onRecheck,
          )
        } else {
          PermissionDashboardContent(
            state = state,
            onLaunchNotificationAccess = { launchNotificationAccess() },
            onLaunchAccessibility = { launchAccessibility() },
            onLaunchAppInfo = { launchAppInfo() },
            onLaunchPostNotifications = launchPostNotifications,
            onLaunchBattery = { launchBattery() },
            onLaunchOverlay = { launchOverlay() },
            onLaunchOemAutostart = { launchOemAutostart() },
            onReplayOnboarding = onReplayOnboarding,
            onRecheck = onRecheck,
            onSelectTheme = onSelectTheme,
            onSelectLanguage = onSelectLanguage,
          )
        }
      }
      Spacer(modifier = Modifier.height(24.dp))
    }
  }
}

@Composable
private fun OnboardingWizardContent(
  state: PermissionUiState,
  onLaunchNotificationAccess: () -> Unit,
  onLaunchAccessibility: () -> Unit,
  onLaunchAppInfo: () -> Unit,
  onLaunchPostNotifications: () -> Unit,
  onLaunchBattery: () -> Unit,
  onLaunchOverlay: () -> Unit,
  onLaunchOemAutostart: () -> Unit,
  onConfirmOem: (Boolean) -> Unit,
  onNextStep: () -> Unit,
  onPrevStep: () -> Unit,
  onCompleteOnboarding: () -> Unit,
  onRecheck: () -> Unit,
) {
  val step = state.currentStep
  val stepNumber = state.currentStepIndex + 1
  val totalSteps = state.steps.size

  val isStepGranted =
    when (step) {
      PermissionStep.NOTIFICATION_LISTENER -> state.permissions.notificationListenerGranted
      PermissionStep.ACCESSIBILITY_OVERLAY -> state.permissions.accessibilityGranted
      PermissionStep.POST_NOTIFICATIONS -> state.permissions.postNotificationsGranted
      PermissionStep.BATTERY_OPTIMIZATION -> state.permissions.ignoreBatteryOptimizations
      PermissionStep.OVERLAY_FALLBACK -> state.permissions.overlayFallbackGranted
      PermissionStep.OEM_AUTOSTART -> state.settings.oemAutostartConfirmed
    }

  val isOptionalStep =
    step == PermissionStep.OVERLAY_FALLBACK || step == PermissionStep.OEM_AUTOSTART

  Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
    // Header Badge + Title
    Surface(
      color = MaterialTheme.colorScheme.primaryContainer,
      shape = RoundedCornerShape(100.dp),
    ) {
      Text(
        text = stringResource(R.string.onboarding_badge),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
      )
    }

    Text(
      text = stringResource(R.string.onboarding_title),
      style = MaterialTheme.typography.displaySmall,
      color = MaterialTheme.colorScheme.onBackground,
    )

    Text(
      text = stringResource(R.string.onboarding_subtitle),
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    // Step Progress Indicator
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.step_counter_format, stepNumber, totalSteps),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        StatusPill(granted = isStepGranted, optional = isOptionalStep && !isStepGranted)
      }
      LinearProgressIndicator(
        progress = { stepNumber.toFloat() / totalSteps.toFloat() },
        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(100.dp)),
        color = MaterialTheme.colorScheme.primary,
        trackColor = MaterialTheme.colorScheme.surfaceVariant,
      )
    }

    // Active Step Card
    val (icon, titleRes, descRes, buttonRes, onLaunch) =
      when (step) {
        PermissionStep.NOTIFICATION_LISTENER ->
          StepMeta(
            Icons.Rounded.NotificationsActive,
            R.string.perm_notif_listener_title,
            R.string.perm_notif_listener_desc,
            R.string.perm_notif_listener_btn,
            onLaunchNotificationAccess,
          )
        PermissionStep.ACCESSIBILITY_OVERLAY ->
          StepMeta(
            Icons.Rounded.AccessibilityNew,
            R.string.perm_accessibility_title,
            R.string.perm_accessibility_desc,
            R.string.perm_accessibility_btn,
            onLaunchAccessibility,
          )
        PermissionStep.POST_NOTIFICATIONS ->
          StepMeta(
            Icons.Rounded.NotificationsNone,
            R.string.perm_post_notif_title,
            R.string.perm_post_notif_desc,
            R.string.perm_post_notif_btn,
            onLaunchPostNotifications,
          )
        PermissionStep.BATTERY_OPTIMIZATION ->
          StepMeta(
            Icons.Rounded.BatteryChargingFull,
            R.string.perm_battery_title,
            R.string.perm_battery_desc,
            R.string.perm_battery_btn,
            onLaunchBattery,
          )
        PermissionStep.OVERLAY_FALLBACK ->
          StepMeta(
            Icons.Rounded.Layers,
            R.string.perm_overlay_title,
            R.string.perm_overlay_desc,
            R.string.perm_overlay_btn,
            onLaunchOverlay,
          )
        PermissionStep.OEM_AUTOSTART ->
          StepMeta(
            Icons.Rounded.RocketLaunch,
            R.string.perm_oem_title,
            state.oemBrand.guideRes,
            R.string.perm_oem_btn,
            onLaunchOemAutostart,
          )
      }

    Card(
      shape = MaterialTheme.shapes.large,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          Box(
            modifier =
              Modifier.size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = icon,
              contentDescription = stringResource(titleRes),
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
              modifier = Modifier.size(26.dp),
            )
          }
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(titleRes),
              style = MaterialTheme.typography.titleLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            if (step == PermissionStep.OEM_AUTOSTART) {
              Text(
                text =
                  stringResource(
                    R.string.oem_detected_format,
                    stringResource(state.oemBrand.displayNameRes),
                  ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }

        Text(
          text = stringResource(descRes),
          style = MaterialTheme.typography.bodyLarge,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Button(
          onClick = onLaunch,
          shape = MaterialTheme.shapes.medium,
          modifier =
            Modifier.fillMaxWidth()
              .minimumInteractiveComponentSize()
              .testTag("grant_permission_button"),
        ) {
          Text(
            text = stringResource(buttonRes),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(vertical = 4.dp),
          )
        }

        if (step == PermissionStep.OEM_AUTOSTART) {
          OutlinedButton(
            onClick = { onConfirmOem(!state.settings.oemAutostartConfirmed) },
            shape = MaterialTheme.shapes.medium,
            modifier =
              Modifier.fillMaxWidth()
                .minimumInteractiveComponentSize()
                .testTag("confirm_oem_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Check,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(R.string.perm_oem_done_btn))
          }
        }
      }
    }

    // Android 13+ Restricted Settings Guide Card on Step 1 & 2
    if (
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        (step == PermissionStep.NOTIFICATION_LISTENER || step == PermissionStep.ACCESSIBILITY_OVERLAY)
    ) {
      RestrictedSettingsGuideCard(onOpenAppInfo = onLaunchAppInfo)
    }

    // Privacy Note
    Card(
      shape = MaterialTheme.shapes.medium,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Rounded.Security,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = stringResource(R.string.onboarding_privacy_note),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // Step Navigation Bar
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      if (state.currentStepIndex > 0) {
        OutlinedButton(
          onClick = onPrevStep,
          shape = MaterialTheme.shapes.medium,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("prev_step_button"),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = stringResource(R.string.action_prev_step),
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(text = stringResource(R.string.action_prev_step))
        }
      } else {
        TextButton(
          onClick = onRecheck,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("recheck_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Refresh,
            contentDescription = stringResource(R.string.action_recheck),
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(text = stringResource(R.string.action_recheck))
        }
      }

      Button(
        onClick = onNextStep,
        shape = MaterialTheme.shapes.medium,
        colors =
          ButtonDefaults.buttonColors(
            containerColor =
              if (isStepGranted) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.surfaceVariant,
            contentColor =
              if (isStepGranted) MaterialTheme.colorScheme.onPrimary
              else MaterialTheme.colorScheme.onSurface,
          ),
        modifier = Modifier.minimumInteractiveComponentSize().testTag("next_step_button"),
      ) {
        val nextLabel =
          if (stepNumber == totalSteps) R.string.action_continue_setup
          else if (isStepGranted) R.string.action_next_step
          else R.string.action_skip_step
        Text(text = stringResource(nextLabel))
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
      }
    }

    TextButton(
      onClick = onCompleteOnboarding,
      modifier =
        Modifier.align(Alignment.CenterHorizontally)
          .minimumInteractiveComponentSize()
          .testTag("jump_dashboard_button"),
    ) {
      Text(text = stringResource(R.string.action_continue_setup))
    }
  }
}

@Composable
private fun PermissionDashboardContent(
  state: PermissionUiState,
  onLaunchNotificationAccess: () -> Unit,
  onLaunchAccessibility: () -> Unit,
  onLaunchAppInfo: () -> Unit,
  onLaunchPostNotifications: () -> Unit,
  onLaunchBattery: () -> Unit,
  onLaunchOverlay: () -> Unit,
  onLaunchOemAutostart: () -> Unit,
  onReplayOnboarding: () -> Unit,
  onRecheck: () -> Unit,
  onSelectTheme: (AppThemeMode) -> Unit,
  onSelectLanguage: (AppLanguage) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Column {
        Text(
          text = stringResource(R.string.onboarding_title),
          style = MaterialTheme.typography.displaySmall,
          color = MaterialTheme.colorScheme.onBackground,
        )
        Text(
          text = stringResource(R.string.dashboard_title),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      OutlinedButton(
        onClick = onRecheck,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("dashboard_recheck_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Refresh,
          contentDescription = stringResource(R.string.action_recheck),
          modifier = Modifier.size(18.dp),
        )
      }
    }

    // Overall Readiness Card
    val coreReady = state.permissions.allCoreGranted
    Card(
      shape = MaterialTheme.shapes.large,
      colors =
        CardDefaults.cardColors(
          containerColor =
            if (coreReady) MaterialTheme.colorScheme.secondaryContainer
            else MaterialTheme.colorScheme.tertiaryContainer
        ),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.padding(18.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = if (coreReady) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
          contentDescription = null,
          tint =
            if (coreReady) MaterialTheme.colorScheme.onSecondaryContainer
            else MaterialTheme.colorScheme.onTertiaryContainer,
          modifier = Modifier.size(28.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            text =
              stringResource(
                if (coreReady) R.string.dashboard_ready_title else R.string.dashboard_warning_title
              ),
            style = MaterialTheme.typography.titleMedium,
            color =
              if (coreReady) MaterialTheme.colorScheme.onSecondaryContainer
              else MaterialTheme.colorScheme.onTertiaryContainer,
          )
          Text(
            text =
              stringResource(
                if (coreReady) R.string.dashboard_ready_desc else R.string.dashboard_warning_desc
              ),
            style = MaterialTheme.typography.bodyMedium,
            color =
              if (coreReady) MaterialTheme.colorScheme.onSecondaryContainer
              else MaterialTheme.colorScheme.onTertiaryContainer,
          )
        }
      }
    }

    // Appearance Selector matching visual reference (System / Light / Dark cards)
    SectionTitle(text = stringResource(R.string.section_appearance))
    Card(
      shape = MaterialTheme.shapes.large,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          ThemePreviewTile(
            label = stringResource(R.string.theme_system),
            mode = AppThemeMode.SYSTEM,
            selected = state.settings.themeMode == AppThemeMode.SYSTEM,
            onClick = { onSelectTheme(AppThemeMode.SYSTEM) },
            modifier = Modifier.weight(1f).testTag("theme_system_card"),
          )
          ThemePreviewTile(
            label = stringResource(R.string.theme_light),
            mode = AppThemeMode.LIGHT,
            selected = state.settings.themeMode == AppThemeMode.LIGHT,
            onClick = { onSelectTheme(AppThemeMode.LIGHT) },
            modifier = Modifier.weight(1f).testTag("theme_light_card"),
          )
          ThemePreviewTile(
            label = stringResource(R.string.theme_dark),
            mode = AppThemeMode.DARK,
            selected = state.settings.themeMode == AppThemeMode.DARK,
            onClick = { onSelectTheme(AppThemeMode.DARK) },
            modifier = Modifier.weight(1f).testTag("theme_dark_card"),
          )
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = Icons.Rounded.Translate,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = stringResource(R.string.language_label),
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            LanguageChip(
              label = stringResource(R.string.language_id),
              selected = state.settings.language == AppLanguage.INDONESIAN,
              onClick = { onSelectLanguage(AppLanguage.INDONESIAN) },
              modifier = Modifier.testTag("lang_id_chip"),
            )
            LanguageChip(
              label = stringResource(R.string.language_en),
              selected = state.settings.language == AppLanguage.ENGLISH,
              onClick = { onSelectLanguage(AppLanguage.ENGLISH) },
              modifier = Modifier.testTag("lang_en_chip"),
            )
          }
        }
      }
    }

    // Core Permissions Group
    SectionTitle(text = stringResource(R.string.section_core_permissions))
    Card(
      shape = MaterialTheme.shapes.large,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column {
        PermissionRow(
          icon = Icons.Rounded.NotificationsActive,
          title = stringResource(R.string.perm_notif_listener_title),
          granted = state.permissions.notificationListenerGranted,
          subtitle =
            if (state.permissions.listenerBound) {
              "${stringResource(R.string.status_service_bound)} (${state.activeAppNotifCount})"
            } else {
              stringResource(R.string.status_service_waiting)
            },
          onClick = onLaunchNotificationAccess,
          modifier = Modifier.testTag("row_notif_listener"),
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(horizontal = 16.dp))
        PermissionRow(
          icon = Icons.Rounded.AccessibilityNew,
          title = stringResource(R.string.perm_accessibility_title),
          granted = state.permissions.accessibilityGranted,
          subtitle =
            stringResource(
              if (state.permissions.accessibilityBound) R.string.status_service_bound
              else R.string.status_service_waiting
            ),
          onClick = onLaunchAccessibility,
          modifier = Modifier.testTag("row_accessibility"),
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(horizontal = 16.dp))
          PermissionRow(
            icon = Icons.Rounded.LockOpen,
            title = stringResource(R.string.restricted_settings_title),
            granted = state.permissions.allCoreGranted,
            optional = !state.permissions.allCoreGranted,
            onClick = onLaunchAppInfo,
            modifier = Modifier.testTag("row_restricted_settings"),
          )
        }
      }
    }

    // Resilience & System Group
    SectionTitle(text = stringResource(R.string.section_resilience_permissions))
    Card(
      shape = MaterialTheme.shapes.large,
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column {
        PermissionRow(
          icon = Icons.Rounded.NotificationsNone,
          title = stringResource(R.string.perm_post_notif_title),
          granted = state.permissions.postNotificationsGranted,
          onClick = onLaunchPostNotifications,
          modifier = Modifier.testTag("row_post_notifications"),
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(horizontal = 16.dp))
        PermissionRow(
          icon = Icons.Rounded.BatteryChargingFull,
          title = stringResource(R.string.perm_battery_title),
          granted = state.permissions.ignoreBatteryOptimizations,
          onClick = onLaunchBattery,
          modifier = Modifier.testTag("row_battery"),
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(horizontal = 16.dp))
        PermissionRow(
          icon = Icons.Rounded.Layers,
          title = stringResource(R.string.perm_overlay_title),
          granted = state.permissions.overlayFallbackGranted,
          optional = !state.permissions.overlayFallbackGranted,
          onClick = onLaunchOverlay,
          modifier = Modifier.testTag("row_overlay"),
        )
        HorizontalDivider(color = MaterialTheme.colorScheme.outline, modifier = Modifier.padding(horizontal = 16.dp))
        PermissionRow(
          icon = Icons.Rounded.PhoneAndroid,
          title = stringResource(R.string.perm_oem_title),
          granted = state.settings.oemAutostartConfirmed,
          optional = !state.settings.oemAutostartConfirmed,
          subtitle = stringResource(state.oemBrand.displayNameRes),
          onClick = onLaunchOemAutostart,
          modifier = Modifier.testTag("row_oem_autostart"),
        )
      }
    }

    OutlinedButton(
      onClick = onReplayOnboarding,
      shape = MaterialTheme.shapes.medium,
      modifier =
        Modifier.fillMaxWidth()
          .minimumInteractiveComponentSize()
          .testTag("replay_onboarding_button"),
    ) {
      Text(text = stringResource(R.string.action_open_onboarding))
    }
  }
}

@Composable
private fun RestrictedSettingsGuideCard(onOpenAppInfo: () -> Unit) {
  Card(
    shape = MaterialTheme.shapes.medium,
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = Icons.Rounded.LockOpen,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onTertiaryContainer,
        )
        Text(
          text = stringResource(R.string.restricted_settings_title),
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onTertiaryContainer,
        )
      }
      Text(
        text = stringResource(R.string.restricted_settings_desc),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onTertiaryContainer,
      )
      OutlinedButton(
        onClick = onOpenAppInfo,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("open_app_info_button"),
      ) {
        Text(text = stringResource(R.string.restricted_settings_btn))
      }
    }
  }
}

@Composable
private fun ThemePreviewTile(
  label: String,
  mode: AppThemeMode,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val borderColor =
    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline

  Column(
    modifier =
      modifier
        .clip(MaterialTheme.shapes.medium)
        .clickable(onClick = onClick)
        .padding(vertical = 4.dp),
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
      // Mini Dynamic Island capsule preview inside tile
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
private fun LanguageChip(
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
    modifier = modifier.minimumInteractiveComponentSize(),
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.labelLarge,
      modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
    )
  }
}

@Composable
private fun SectionTitle(text: String) {
  Text(
    text = text,
    style = MaterialTheme.typography.titleMedium,
    color = MaterialTheme.colorScheme.onBackground,
    modifier = Modifier.padding(horizontal = 4.dp),
  )
}

@Composable
private fun PermissionRow(
  icon: ImageVector,
  title: String,
  granted: Boolean,
  optional: Boolean = false,
  subtitle: String? = null,
  onClick: () -> Unit,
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
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }
    StatusPill(granted = granted, optional = optional)
    Icon(
      imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
private fun StatusPill(granted: Boolean, optional: Boolean = false) {
  val containerColor =
    when {
      granted -> MaterialTheme.colorScheme.secondaryContainer
      optional -> MaterialTheme.colorScheme.surfaceVariant
      else -> MaterialTheme.colorScheme.tertiaryContainer
    }
  val contentColor =
    when {
      granted -> MaterialTheme.colorScheme.onSecondaryContainer
      optional -> MaterialTheme.colorScheme.onSurfaceVariant
      else -> MaterialTheme.colorScheme.onTertiaryContainer
    }
  val textRes =
    when {
      granted -> R.string.status_granted
      optional -> R.string.status_optional
      else -> R.string.status_not_granted
    }

  Surface(color = containerColor, shape = RoundedCornerShape(100.dp)) {
    Text(
      text = stringResource(textRes),
      style = MaterialTheme.typography.labelSmall,
      color = contentColor,
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
    )
  }
}

private data class StepMeta(
  val icon: ImageVector,
  val titleRes: Int,
  val descRes: Int,
  val buttonRes: Int,
  val action: () -> Unit,
)
