package com.example.service.notification

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Bundle
import android.os.SystemClock
import android.service.notification.StatusBarNotification
import com.example.core.model.LyricsParser
import com.example.core.model.MediaPlaybackState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ActiveMediaRepository(context: Context) {

  private val appContext = context.applicationContext
  private val sessionManager =
    appContext.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager

  private val _mediaState = MutableStateFlow<MediaPlaybackState?>(null)
  val mediaState: StateFlow<MediaPlaybackState?> = _mediaState.asStateFlow()

  private var activeController: MediaController? = null
  private var disabledPackages: Set<String> = emptySet()
  private var musicEnabled: Boolean = true
  private var pauseTimeoutSec: Int = 15

  // Notification-supplied lyrics keyed by packageName when media players broadcast synced lyrics via notification extras/text
  private val notificationLyricsByPackage = mutableMapOf<String, Pair<String, String>>()

  private val sessionListener =
    MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
      bindBestController(controllers.orEmpty())
    }

  private val controllerCallback =
    object : MediaController.Callback() {
      override fun onPlaybackStateChanged(state: PlaybackState?) {
        publishFromController(activeController)
      }

      override fun onMetadataChanged(metadata: MediaMetadata?) {
        publishFromController(activeController)
      }

      override fun onSessionDestroyed() {
        refreshSessions()
      }
    }

  fun startListening() {
    val manager = sessionManager ?: return
    val component = ComponentName(appContext, DynamicNotificationListenerService::class.java)
    runCatching {
      manager.removeOnActiveSessionsChangedListener(sessionListener)
      manager.addOnActiveSessionsChangedListener(sessionListener, component)
      bindBestController(manager.getActiveSessions(component))
    }
  }

  fun stopListening() {
    runCatching { sessionManager?.removeOnActiveSessionsChangedListener(sessionListener) }
    detachController()
    notificationLyricsByPackage.clear()
    _mediaState.value = null
  }

  fun updateConfig(enabled: Boolean, disabledMusicPkgs: Set<String>, pauseTimeoutSeconds: Int) {
    val changed =
      musicEnabled != enabled ||
        disabledPackages != disabledMusicPkgs ||
        pauseTimeoutSec != pauseTimeoutSeconds
    musicEnabled = enabled
    disabledPackages = disabledMusicPkgs
    pauseTimeoutSec = pauseTimeoutSeconds
    if (changed) refreshSessions()
  }

  /**
   * Captures real lyrics exposed by music players or lyric helper notifications.
   */
  fun inspectMediaNotificationForLyrics(sbn: StatusBarNotification) {
    val pkg = sbn.packageName ?: return
    val notif = sbn.notification ?: return
    val extras = notif.extras ?: Bundle.EMPTY
    val candidate = extractNotificationLyricCandidate(extras) ?: return
    val titleKey = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
    notificationLyricsByPackage[pkg] = titleKey to candidate

    val active = activeController
    if (active != null && active.packageName == pkg) {
      publishFromController(active)
    }
  }

  fun checkPauseExpiration(nowElapsedMs: Long = SystemClock.elapsedRealtime()) {
    val current = _mediaState.value ?: return
    if (current.isPlaying || pauseTimeoutSec < 0) return
    val pausedAt = current.pausedAtElapsedMs ?: return
    if (nowElapsedMs - pausedAt >= pauseTimeoutSec * 1000L) {
      _mediaState.value = null
    }
  }

  fun refreshSessions() {
    val manager = sessionManager ?: return
    val component = ComponentName(appContext, DynamicNotificationListenerService::class.java)
    runCatching { bindBestController(manager.getActiveSessions(component)) }
  }

  fun togglePlayPause() {
    val ctrl = activeController ?: return
    val playing = ctrl.playbackState?.state == PlaybackState.STATE_PLAYING
    if (playing) ctrl.transportControls.pause() else ctrl.transportControls.play()
  }

  fun skipNext() {
    activeController?.transportControls?.skipToNext()
  }

  fun skipPrevious() {
    activeController?.transportControls?.skipToPrevious()
  }

  fun seekTo(positionMs: Long) {
    activeController?.transportControls?.seekTo(positionMs.coerceAtLeast(0L))
  }

  private fun bindBestController(controllers: List<MediaController>) {
    if (!musicEnabled) {
      detachController()
      _mediaState.value = null
      return
    }

    val eligible = controllers.filterNot { it.packageName in disabledPackages }
    val chosen =
      eligible.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
        ?: eligible.firstOrNull {
          val st = it.playbackState?.state
          st == PlaybackState.STATE_PAUSED || st == PlaybackState.STATE_BUFFERING
        }

    if (chosen?.sessionToken == activeController?.sessionToken) {
      publishFromController(activeController)
      return
    }

    detachController()
    activeController = chosen
    chosen?.registerCallback(controllerCallback)
    publishFromController(chosen)
  }

  private fun detachController() {
    runCatching { activeController?.unregisterCallback(controllerCallback) }
    activeController = null
  }

  private fun publishFromController(controller: MediaController?) {
    if (controller == null || !musicEnabled || controller.packageName in disabledPackages) {
      _mediaState.value = null
      return
    }
    val pb = controller.playbackState
    val meta = controller.metadata
    val isPlaying =
      pb?.state == PlaybackState.STATE_PLAYING || pb?.state == PlaybackState.STATE_BUFFERING
    val isPaused = pb?.state == PlaybackState.STATE_PAUSED

    if (!isPlaying && !isPaused) {
      _mediaState.value = null
      return
    }

    if (isPaused && pauseTimeoutSec == 0) {
      _mediaState.value = null
      return
    }

    val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
      ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE).orEmpty()
    val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }
      ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST).orEmpty()
    val albumArt =
      meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
        ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
    val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
    val position = pb?.position?.coerceAtLeast(0L) ?: 0L
    val speed = pb?.playbackSpeed?.takeIf { it > 0f } ?: 1f

    val metadataLyrics = extractLyricsFromMetadata(meta)
    val notifLyricsEntry = notificationLyricsByPackage[controller.packageName]
    val notifLyrics =
      if (notifLyricsEntry != null && (notifLyricsEntry.first.isBlank() || notifLyricsEntry.first.equals(title, ignoreCase = true))) {
        notifLyricsEntry.second
      } else {
        null
      }
    val resolvedLyricsRaw = metadataLyrics ?: notifLyrics
    val resolvedLines = LyricsParser.parse(resolvedLyricsRaw)

    val colors = extractTwoColors(albumArt)
    val prevPausedAt = _mediaState.value?.pausedAtElapsedMs
    val nowElapsed = SystemClock.elapsedRealtime()
    val pausedAt =
      when {
        isPlaying -> null
        prevPausedAt != null -> prevPausedAt
        else -> nowElapsed
      }

    val actions = pb?.actions ?: 0L
    val appIcon = NotificationParser.loadAppIconBitmap(appContext, controller.packageName)
    val appLabel =
      runCatching {
          val info = appContext.packageManager.getApplicationInfo(controller.packageName, 0)
          appContext.packageManager.getApplicationLabel(info).toString()
        }
        .getOrDefault(controller.packageName.substringAfterLast('.'))

    _mediaState.value =
      MediaPlaybackState(
        id = "media:${controller.packageName}",
        packageName = controller.packageName,
        appName = appLabel,
        title = title.ifBlank { appLabel },
        artist = artist,
        albumArt = albumArt,
        appIcon = appIcon,
        dominantColorArgb = colors.first,
        secondaryColorArgb = colors.second,
        isPlaying = isPlaying,
        positionMs = position,
        durationMs = duration,
        playbackSpeed = speed,
        lastUpdatedElapsedMs = nowElapsed,
        pausedAtElapsedMs = pausedAt,
        outputDeviceName = AudioOutputHelper.getActiveOutputLabel(appContext),
        hasSkipPrevious = (actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS) != 0L,
        hasSkipNext = (actions and PlaybackState.ACTION_SKIP_TO_NEXT) != 0L,
        lyricsText = resolvedLyricsRaw,
        lyricsLines = resolvedLines,
        isSimulation = false,
      )
  }

  private fun extractLyricsFromMetadata(meta: MediaMetadata?): String? {
    if (meta == null) return null
    val knownKeys =
      listOf(
        "android.media.metadata.LYRICS",
        "lyrics",
        "LYRICS",
        "com.apple.music.lyrics",
        "synced_lyrics",
        "lrc",
      )
    for (k in knownKeys) {
      val v = meta.getString(k)?.trim()
      if (!v.isNullOrBlank()) return v
    }
    for (k in meta.keySet()) {
      if (k.contains("lyric", ignoreCase = true) || k.endsWith("lrc", ignoreCase = true)) {
        val v = meta.getString(k)?.trim()
        if (!v.isNullOrBlank()) return v
      }
    }
    return null
  }

  private fun extractNotificationLyricCandidate(extras: Bundle): String? {
    for (key in listOf("lyrics", "LYRICS", "android.lyrics", "lyric", "lrc")) {
      val value = extras.getCharSequence(key)?.toString()?.trim()
      if (!value.isNullOrBlank()) return value
    }
    val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
    // Only treat multi-line BIG_TEXT with LRC timestamps or 3+ lines as embedded song lyrics
    if (bigText.contains(Regex("""\[\d{1,2}:\d{2}""")) || bigText.lines().count { it.isNotBlank() } >= 3) {
      return bigText
    }
    return null
  }

  private fun extractTwoColors(bitmap: Bitmap?): Pair<Long, Long> {
    if (bitmap == null) return 0xFFFF6A8AL to 0xFF9B5CFFL
    val scaled = Bitmap.createScaledBitmap(bitmap, 6, 6, true)
    val c1 = scaled.getPixel(1, 1).toLong() or 0xFF000000L
    val c2 = scaled.getPixel(4, 4).toLong() or 0xFF000000L
    if (scaled != bitmap) scaled.recycle()
    return c1 to c2
  }
}
