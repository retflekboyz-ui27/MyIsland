package com.example.service.slot

import android.content.Context
import android.service.notification.StatusBarNotification
import com.example.core.accessibility.AccessibilitySettingsObserver
import com.example.core.accessibility.SystemAccessibilityState
import com.example.core.datastore.MuteRepository
import com.example.core.datastore.SettingsRepository
import com.example.core.idle.IdleWidgetManager
import com.example.core.model.IdleWidgetType
import com.example.core.model.IslandNotification
import com.example.core.model.IslandSettings
import com.example.core.model.IslandSlotState
import com.example.core.model.MuteDuration
import com.example.core.model.MuteTarget
import com.example.core.model.NotificationActionSpec
import com.example.core.model.SlotKey
import com.example.core.model.SuppressMode
import com.example.core.permissions.PermissionChecker
import com.example.service.notification.ActiveMediaRepository
import com.example.service.notification.AudioOutputHelper
import com.example.service.notification.NotificationActionExecutor
import com.example.service.notification.NotificationParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class DynamicIslandEngine private constructor(context: Context) {

  private val appContext = context.applicationContext
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  val settingsRepository = SettingsRepository(appContext)
  val muteRepository = MuteRepository(appContext)
  val accessibilityObserver = AccessibilitySettingsObserver(appContext)
  val slotManager = SlotManager()
  val mediaRepository = ActiveMediaRepository(appContext)

  val slotState: StateFlow<IslandSlotState> = slotManager.slotState
  val accessibilityState: StateFlow<SystemAccessibilityState> = accessibilityObserver.state

  @Volatile
  var latestSettings: IslandSettings = IslandSettings()
    private set

  private var suppressListenerHook: ((String, SuppressMode) -> Unit)? = null

  init {
    accessibilityObserver.start()

    scope.launch {
      settingsRepository.settingsFlow.collectLatest { settings ->
        latestSettings = settings
        slotManager.updateSettings(settings)
        mediaRepository.updateConfig(
          enabled = settings.musicEnabled,
          disabledMusicPkgs = settings.disabledMusicPackages,
          pauseTimeoutSeconds = settings.musicPauseTimeoutSeconds,
        )
      }
    }

    scope.launch {
      mediaRepository.mediaState.collectLatest { media ->
        slotManager.onMediaUpdated(media)
      }
    }

    scope.launch {
      while (true) {
        delay(2_000L)
        mediaRepository.checkPauseExpiration()
      }
    }
  }

  fun attachNotificationSuppressHook(hook: ((String, SuppressMode) -> Unit)?) {
    suppressListenerHook = hook
  }

  fun startMediaSessionTracking() {
    mediaRepository.startListening()
  }

  fun stopMediaSessionTracking() {
    mediaRepository.stopListening()
  }

  fun onNotificationPosted(sbn: StatusBarNotification) {
    mediaRepository.inspectMediaNotificationForLyrics(sbn)
    scope.launch {
      val settings = latestSettings
      val parsed =
        NotificationParser.parse(
          context = appContext,
          sbn = sbn,
          excludedPackages = settings.excludedSystemPackages,
          isMuted = false,
        ) ?: return@launch

      val muted = muteRepository.isMuted(parsed.packageName, parsed.conversationId)
      if (muted) return@launch

      slotManager.onNotificationPosted(parsed)

      if (settings.suppressMode != SuppressMode.NONE) {
        suppressListenerHook?.invoke(sbn.key, settings.suppressMode)
      }
    }
  }

  fun onNotificationRemoved(key: String) {
    slotManager.onNotificationRemoved(key)
  }

  fun openSlot(slot: SlotKey) {
    NotificationActionExecutor.triggerHaptic(appContext, latestSettings.hapticsEnabled)
    slotManager.openSlot(slot)
  }

  fun onIdleWidgetClick() {
    NotificationActionExecutor.triggerHaptic(appContext, latestSettings.hapticsEnabled)
    when (latestSettings.idleWidgetType) {
      IdleWidgetType.TORCH_SHORTCUT -> IdleWidgetManager.toggleTorch(appContext)
      IdleWidgetType.APP_SHORTCUT -> {
        if (latestSettings.idleShortcutPackage.isNotBlank()) {
          IdleWidgetManager.launchShortcutApp(appContext, latestSettings.idleShortcutPackage)
        } else {
          slotManager.openIdleWidget()
        }
      }
      else -> slotManager.openIdleWidget()
    }
  }

  fun switchToNextSlot() {
    if (slotManager.switchToNextSlot()) {
      NotificationActionExecutor.triggerHaptic(appContext, latestSettings.hapticsEnabled)
    }
  }

  fun dismissSlot(slot: SlotKey) {
    NotificationActionExecutor.triggerHaptic(appContext, latestSettings.hapticsEnabled)
    slotManager.dismissSlot(slot)
  }

  fun closeExpanded() {
    slotManager.closeExpanded()
  }

  fun openNotificationApp(notification: IslandNotification) {
    NotificationActionExecutor.triggerHaptic(appContext, latestSettings.hapticsEnabled)
    if (!NotificationActionExecutor.executeAction(appContext, notification.contentIntent)) {
      val launch = appContext.packageManager.getLaunchIntentForPackage(notification.packageName)
      if (launch != null) {
        PermissionChecker.launchSafely(appContext, launch)
      }
    }
    slotManager.closeExpanded()
  }

  fun sendReply(notification: IslandNotification, replyText: String) {
    NotificationActionExecutor.triggerHaptic(appContext, latestSettings.hapticsEnabled)
    val sent = NotificationActionExecutor.sendReply(appContext, notification.replyAction, replyText)
    if (sent) {
      slotManager.onNotificationRemoved(notification.key)
    } else {
      slotManager.closeExpanded()
    }
  }

  fun markAsRead(notification: IslandNotification) {
    NotificationActionExecutor.triggerHaptic(appContext, latestSettings.hapticsEnabled)
    NotificationActionExecutor.executeAction(appContext, notification.markAsReadAction?.pendingIntent)
    slotManager.onNotificationRemoved(notification.key)
  }

  fun mute(notification: IslandNotification, target: MuteTarget, duration: MuteDuration) {
    NotificationActionExecutor.triggerHaptic(appContext, latestSettings.hapticsEnabled)
    scope.launch {
      val key =
        if (target == MuteTarget.APP) MuteRepository.appKey(notification.packageName)
        else MuteRepository.conversationKey(notification.packageName, notification.conversationId)
      val label =
        if (target == MuteTarget.APP) notification.appName else "${notification.title} (${notification.appName})"
      muteRepository.mute(key = key, label = label, target = target, duration = duration)
      slotManager.onNotificationRemoved(notification.key)
    }
  }

  fun executeAction(notification: IslandNotification, action: NotificationActionSpec) {
    NotificationActionExecutor.triggerHaptic(appContext, latestSettings.hapticsEnabled)
    NotificationActionExecutor.executeAction(appContext, action.pendingIntent)
    if (action.isCallReject) {
      slotManager.onNotificationRemoved(notification.key)
    }
  }

  fun playPauseMedia() {
    NotificationActionExecutor.triggerHaptic(appContext, latestSettings.hapticsEnabled)
    mediaRepository.togglePlayPause()
  }

  fun skipPrevMedia() {
    NotificationActionExecutor.triggerHaptic(appContext, latestSettings.hapticsEnabled)
    mediaRepository.skipPrevious()
  }

  fun skipNextMedia() {
    NotificationActionExecutor.triggerHaptic(appContext, latestSettings.hapticsEnabled)
    mediaRepository.skipNext()
  }

  fun seekMedia(positionMs: Long) {
    mediaRepository.seekTo(positionMs)
  }

  fun openAudioOutputSwitcher() {
    AudioOutputHelper.openSystemOutputSwitcher(appContext)
    slotManager.closeExpanded()
  }

  companion object {
    @Volatile private var instance: DynamicIslandEngine? = null

    fun get(context: Context): DynamicIslandEngine {
      return instance
        ?: synchronized(this) {
          instance ?: DynamicIslandEngine(context.applicationContext).also { instance = it }
        }
    }
  }
}
