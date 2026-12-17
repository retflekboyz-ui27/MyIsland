package com.myisland.app.core

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock

/**
 * Membaca semua sesi media aktif (YouTube, Spotify, dll) lewat izin akses notifikasi.
 * Sumber: daftar sesi aktif + token MediaStyle dari notifikasi, supaya pemutar yang tidak
 * muncul di daftar sesi tetap terdeteksi.
 */
object MediaTracker {
    private lateinit var appCtx: Context
    private var msm: MediaSessionManager? = null
    private val handler = Handler(Looper.getMainLooper())
    private val ctrls = LinkedHashMap<String, MediaController>()
    private val cbs = HashMap<String, MediaController.Callback>()
    private var pausedSince = 0L

    private val sessionsListener = MediaSessionManager.OnActiveSessionsChangedListener { list -> sync(list.orEmpty()) }

    fun start(ctx: Context, comp: ComponentName) {
        appCtx = ctx.applicationContext
        msm = appCtx.getSystemService(MediaSessionManager::class.java)
        try {
            msm?.addOnActiveSessionsChangedListener(sessionsListener, comp, handler)
            sync(msm?.getActiveSessions(comp).orEmpty())
        } catch (e: SecurityException) { /* izin akses notifikasi belum aktif */ }
    }

    fun stop() {
        try { msm?.removeOnActiveSessionsChangedListener(sessionsListener) } catch (_: Exception) { }
        ctrls.forEach { (k, c) -> cbs[k]?.let { try { c.unregisterCallback(it) } catch (_: Exception) { } } }
        ctrls.clear(); cbs.clear()
        Hub.model.remove("media")
    }

    fun addToken(ctx: Context, token: MediaSession.Token) {
        if (!::appCtx.isInitialized) appCtx = ctx.applicationContext
        val c = try { MediaController(appCtx, token) } catch (e: Exception) { return }
        add(c)
        recompute()
    }

    private fun keyOf(c: MediaController) = c.packageName + "#" + c.sessionToken.hashCode()

    private fun add(c: MediaController) {
        val k = keyOf(c)
        if (ctrls.containsKey(k)) return
        val cb = object : MediaController.Callback() {
            override fun onPlaybackStateChanged(state: PlaybackState?) = recompute()
            override fun onMetadataChanged(metadata: MediaMetadata?) = recompute()
            override fun onSessionDestroyed() { ctrls.remove(k); cbs.remove(k); recompute() }
        }
        try { c.registerCallback(cb, handler) } catch (e: Exception) { return }
        ctrls[k] = c
        cbs[k] = cb
    }

    private fun sync(list: List<MediaController>) {
        list.forEach { add(it) }
        recompute()
    }

    private fun usable(c: MediaController): Boolean {
        val s = c.playbackState?.state ?: return false
        return c.metadata != null && s != PlaybackState.STATE_NONE && s != PlaybackState.STATE_STOPPED && s != PlaybackState.STATE_ERROR
    }

    fun recompute() {
        val list = ctrls.values.filter { usable(it) }
        val playing = list.firstOrNull {
            val s = it.playbackState?.state
            s == PlaybackState.STATE_PLAYING || s == PlaybackState.STATE_BUFFERING
        }
        val pick = playing ?: list.firstOrNull()
        if (pick == null) { Hub.model.remove("media"); return }
        val limit = Hub.cfg().mediaHideSec
        if (playing == null) {
            if (pausedSince == 0L) pausedSince = SystemClock.elapsedRealtime()
            if (limit > 0) {
                val left = limit * 1000L - (SystemClock.elapsedRealtime() - pausedSince)
                if (left <= 0) { Hub.model.remove("media"); return }
                handler.removeCallbacks(recheck)
                handler.postDelayed(recheck, left + 300)
            }
        } else {
            pausedSince = 0L
            handler.removeCallbacks(recheck)
        }
        publish(pick, playing != null)
    }

    private val recheck = Runnable { recompute() }

    private fun publish(c: MediaController, playing: Boolean) {
        val md = c.metadata ?: return
        val title = (md.getString(MediaMetadata.METADATA_KEY_TITLE) ?: md.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)).orEmpty()
        val artist = (md.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: md.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: md.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)).orEmpty()
        val art = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART) ?: md.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: md.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val pkg = c.packageName
        Hub.postMedia(
            IslandEvent(
                id = "media", pkg = pkg, app = AppInfo.label(appCtx, pkg), cat = Category.MEDIA,
                title = title.ifBlank { AppInfo.label(appCtx, pkg) }, text = artist,
                sig = (title + "|" + artist).hashCode().let { if (it == 0) 1 else it },
                appIcon = AppInfo.icon(appCtx, pkg), avatar = art, accent = AppInfo.accent(pkg),
                ongoing = true, media = c, value = if (playing) "playing" else "paused"
            )
        )
    }
}
