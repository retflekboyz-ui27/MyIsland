package com.example.service.notification

import android.app.Notification
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Icon
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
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
  private val mainHandler = Handler(Looper.getMainLooper())

  private val _mediaState = MutableStateFlow<MediaPlaybackState?>(null)
  val mediaState: StateFlow<MediaPlaybackState?> = _mediaState.asStateFlow()

  private var disabledPackages: Set<String> = emptySet()
  private var musicEnabled: Boolean = true
  private var pauseTimeoutSec: Int = 15

  private data class TrackedController(
    val controller: MediaController,
    val callback: MediaController.Callback,
    val fromNotification: Boolean,
  )

  private data class MediaNotifFallback(
    val sbnKey: String,
    val packageName: String,
    val title: String,
    val artist: String,
    val albumArt: Bitmap?,
    val contentIntent: PendingIntent?,
    val lyricsTitleKey: String,
    val lyricsCandidate: String?,
  )

  // Track callbacks across ALL controllers so YouTube / video / secondary players trigger immediately when starting
  private val trackedControllers = linkedMapOf<MediaSession.Token, TrackedController>()
  private val notifFallbacksByPkg = linkedMapOf<String, MediaNotifFallback>()

  private val sessionListener =
    MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
      syncSystemControllers(controllers.orEmpty())
    }

  fun startListening() {
    val manager = sessionManager ?: return
    val component = ComponentName(appContext, DynamicNotificationListenerService::class.java)
    runCatching {
      manager.removeOnActiveSessionsChangedListener(sessionListener)
      manager.addOnActiveSessionsChangedListener(sessionListener, component, mainHandler)
      syncSystemControllers(manager.getActiveSessions(component))
    }
  }

  fun stopListening() {
    runCatching { sessionManager?.removeOnActiveSessionsChangedListener(sessionListener) }
    trackedControllers.values.forEach { entry ->
      runCatching { entry.controller.unregisterCallback(entry.callback) }
    }
    trackedControllers.clear()
    notifFallbacksByPkg.clear()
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
    if (changed) {
      if (!enabled) {
        _mediaState.value = null
      } else {
        refreshSessions()
      }
    }
  }

  /**
   * Inspects every posted notification for:
   * 1. Attached MediaSession.Token (catches YouTube, Chrome, TikTok, OEM players even if MediaSessionManager lags)
   * 2. Fallback title/artist/art/contentIntent when MediaMetadata is briefly empty
   * 3. Synchronized/embedded lyrics
   */
  @Suppress("DEPRECATION")
  fun inspectMediaNotification(sbn: StatusBarNotification) {
    val pkg = sbn.packageName ?: return
    val notif = sbn.notification ?: return
    val extras = notif.extras ?: Bundle.EMPTY

    val lyricCandidate = extractNotificationLyricCandidate(extras)
    val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
    val artist =
      extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim()
        ?: extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()?.trim().orEmpty()

    val token: MediaSession.Token? =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        extras.getParcelable(Notification.EXTRA_MEDIA_SESSION, MediaSession.Token::class.java)
      } else {
        extras.getParcelable(Notification.EXTRA_MEDIA_SESSION)
      }

    val template = extras.getString(Notification.EXTRA_TEMPLATE).orEmpty()
    val isMediaNotif =
      token != null ||
        notif.category == Notification.CATEGORY_TRANSPORT ||
        template.contains("MediaStyle", ignoreCase = true)

    if (isMediaNotif) {
      val art = extractLargeIconBitmap(notif)
      val existing = notifFallbacksByPkg[pkg]
      notifFallbacksByPkg[pkg] =
        MediaNotifFallback(
          sbnKey = sbn.key,
          packageName = pkg,
          title = title.ifBlank { existing?.title.orEmpty() },
          artist = artist.ifBlank { existing?.artist.orEmpty() },
          albumArt = art ?: existing?.albumArt,
          contentIntent = notif.contentIntent ?: existing?.contentIntent,
          lyricsTitleKey = if (lyricCandidate != null) title else existing?.lyricsTitleKey.orEmpty(),
          lyricsCandidate = lyricCandidate ?: existing?.lyricsCandidate,
        )

      if (token != null && token !in trackedControllers) {
        runCatching {
          val controller = MediaController(appContext, token)
          registerTrackedController(controller, fromNotification = true)
        }
      }
      refreshSessions()
      selectAndPublishBestController()
    } else if (lyricCandidate != null) {
      val existing = notifFallbacksByPkg[pkg]
      notifFallbacksByPkg[pkg] =
        MediaNotifFallback(
          sbnKey = existing?.sbnKey ?: sbn.key,
          packageName = pkg,
          title = existing?.title.orEmpty(),
          artist = existing?.artist.orEmpty(),
          albumArt = existing?.albumArt,
          contentIntent = existing?.contentIntent,
          lyricsTitleKey = title,
          lyricsCandidate = lyricCandidate,
        )
      selectAndPublishBestController()
    }
  }

  fun onNotificationRemoved(key: String) {
    val pkgToRemove = notifFallbacksByPkg.entries.firstOrNull { it.value.sbnKey == key }?.key ?: return
    notifFallbacksByPkg.remove(pkgToRemove)
    // Re-evaluate sessions; if the player's notification-bound controller is now stopped, clear it
    val iter = trackedControllers.entries.iterator()
    while (iter.hasNext()) {
      val entry = iter.next()
      if (entry.value.fromNotification && entry.value.controller.packageName == pkgToRemove) {
        val st = entry.value.controller.playbackState?.state
        if (!isPlayingState(st) && st != PlaybackState.STATE_PAUSED) {
          runCatching { entry.value.controller.unregisterCallback(entry.value.callback) }
          iter.remove()
        }
      }
    }
    selectAndPublishBestController()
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
    runCatching { syncSystemControllers(manager.getActiveSessions(component)) }
      .onFailure { selectAndPublishBestController() }
  }

  fun togglePlayPause() {
    val ctrl = findCurrentTargetController() ?: return
    val playing = isPlayingState(ctrl.playbackState?.state)
    if (playing) ctrl.transportControls.pause() else ctrl.transportControls.play()
  }

  fun skipNext() {
    findCurrentTargetController()?.transportControls?.skipToNext()
  }

  fun skipPrevious() {
    findCurrentTargetController()?.transportControls?.skipToPrevious()
  }

  fun seekTo(positionMs: Long) {
    findCurrentTargetController()?.transportControls?.seekTo(positionMs.coerceAtLeast(0L))
  }

  private fun syncSystemControllers(controllers: List<MediaController>) {
    val incomingTokens = controllers.mapTo(HashSet()) { it.sessionToken }

    val iter = trackedControllers.entries.iterator()
    while (iter.hasNext()) {
      val (tok, tracked) = iter.next()
      val keepNotificationSession =
        tracked.fromNotification && tracked.controller.packageName in notifFallbacksByPkg
      if (tok !in incomingTokens && !keepNotificationSession) {
        runCatching { tracked.controller.unregisterCallback(tracked.callback) }
        iter.remove()
      }
    }

    controllers.forEach { ctrl ->
      if (ctrl.sessionToken !in trackedControllers) {
        registerTrackedController(ctrl, fromNotification = false)
      }
    }

    selectAndPublishBestController()
  }

  private fun registerTrackedController(controller: MediaController, fromNotification: Boolean) {
    val callback =
      object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) {
          selectAndPublishBestController()
        }

        override fun onMetadataChanged(metadata: MediaMetadata?) {
          selectAndPublishBestController()
        }

        override fun onSessionDestroyed() {
          trackedControllers.remove(controller.sessionToken)
          selectAndPublishBestController()
        }
      }
    runCatching { controller.registerCallback(callback, mainHandler) }
    trackedControllers[controller.sessionToken] =
      TrackedController(controller = controller, callback = callback, fromNotification = fromNotification)
  }

  private fun findCurrentTargetController(): MediaController? {
    val curPkg = _mediaState.value?.packageName
    val candidates = trackedControllers.values.map { it.controller }.filterNot { it.packageName in disabledPackages }
    if (curPkg != null) {
      candidates.firstOrNull { it.packageName == curPkg && isPlayingState(it.playbackState?.state) }?.let { return it }
      candidates.firstOrNull { it.packageName == curPkg }?.let { return it }
    }
    return selectBestControllerInternal()
  }

  private fun selectBestControllerInternal(): MediaController? {
    val eligible =
      trackedControllers.values.map { it.controller }.filterNot { it.packageName in disabledPackages }
    return eligible.firstOrNull { isPlayingState(it.playbackState?.state) }
      ?: eligible.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PAUSED }
      ?: eligible.firstOrNull {
        it.packageName in notifFallbacksByPkg && it.playbackState?.state != PlaybackState.STATE_STOPPED
      }
  }

  private fun selectAndPublishBestController() {
    if (!musicEnabled) {
      _mediaState.value = null
      return
    }
    val chosen = selectBestControllerInternal()
    if (chosen != null) {
      publishFromController(chosen)
    } else {
      _mediaState.value = null
    }
  }

  private fun publishFromController(controller: MediaController) {
    if (!musicEnabled || controller.packageName in disabledPackages) {
      _mediaState.value = null
      return
    }
    val pb = controller.playbackState
    val meta = controller.metadata
    val fallback = notifFallbacksByPkg[controller.packageName]

    val isPlaying =
      isPlayingState(pb?.state) || (pb == null && fallback != null)
    val isPaused = pb?.state == PlaybackState.STATE_PAUSED

    if (!isPlaying && !isPaused) {
      _mediaState.value = null
      return
    }

    if (isPaused && pauseTimeoutSec == 0) {
      _mediaState.value = null
      return
    }

    val title =
      meta?.getString(MediaMetadata.METADATA_KEY_TITLE)?.takeIf { it.isNotBlank() }
        ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)?.takeIf { it.isNotBlank() }
        ?: fallback?.title.orEmpty()

    val artist =
      meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)?.takeIf { it.isNotBlank() }
        ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)?.takeIf { it.isNotBlank() }
        ?: meta?.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)?.takeIf { it.isNotBlank() }
        ?: fallback?.artist.orEmpty()

    val albumArt =
      meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
        ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        ?: fallback?.albumArt

    val duration = meta?.getLong(MediaMetadata.METADATA_KEY_DURATION)?.coerceAtLeast(0L) ?: 0L
    val position = pb?.position?.coerceAtLeast(0L) ?: 0L
    val speed = pb?.playbackSpeed?.takeIf { it > 0f } ?: 1f

    val metadataLyrics = extractLyricsFromMetadata(meta)
    val notifLyrics =
      if (fallback?.lyricsCandidate != null &&
        (fallback.lyricsTitleKey.isBlank() || fallback.lyricsTitleKey.equals(title, ignoreCase = true))
      ) {
        fallback.lyricsCandidate
      } else {
        null
      }
    val resolvedLyricsRaw = metadataLyrics ?: notifLyrics
    val resolvedLines = LyricsParser.parse(resolvedLyricsRaw)

    val colors = extractTwoColors(albumArt)
    val prev = _mediaState.value
    val sameTrack = prev?.packageName == controller.packageName && prev.title == title.ifBlank { controller.packageName }
    val nowElapsed = SystemClock.elapsedRealtime()
    val pausedAt =
      when {
        isPlaying -> null
        sameTrack && prev?.pausedAtElapsedMs != null -> prev.pausedAtElapsedMs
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
        contentIntent = controller.sessionActivity ?: fallback?.contentIntent,
        isSimulation = false,
      )
  }

  private fun isPlayingState(state: Int?): Boolean =
    state == PlaybackState.STATE_PLAYING ||
      state == PlaybackState.STATE_BUFFERING ||
      state == PlaybackState.STATE_FAST_FORWARDING ||
      state == PlaybackState.STATE_REWINDING ||
      state == PlaybackState.STATE_CONNECTING

  @Suppress("DEPRECATION")
  private fun extractLargeIconBitmap(notif: Notification): Bitmap? {
    val icon: Icon? = notif.getLargeIcon()
    if (icon != null) {
      val bmp =
        runCatching {
            val d = icon.loadDrawable(appContext) ?: return@runCatching null
            if (d is BitmapDrawable && d.bitmap != null) {
              d.bitmap
            } else {
              val b = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
              val c = Canvas(b)
              d.setBounds(0, 0, c.width, c.height)
              d.draw(c)
              b
            }
          }
          .getOrNull()
      if (bmp != null) return bmp
    }
    return notif.largeIcon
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
