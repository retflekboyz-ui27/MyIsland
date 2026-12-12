package com.example.core.model

import android.graphics.Bitmap

data class MediaPlaybackState(
  val id: String = "media_session",
  val packageName: String = "",
  val appName: String = "Music",
  val title: String = "",
  val artist: String = "",
  val albumArt: Bitmap? = null,
  val appIcon: Bitmap? = null,
  val dominantColorArgb: Long = 0xFFFF6A8AL,
  val secondaryColorArgb: Long = 0xFF9B5CFFL,
  val isPlaying: Boolean = false,
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
  val playbackSpeed: Float = 1f,
  val lastUpdatedElapsedMs: Long = 0L,
  val pausedAtElapsedMs: Long? = null,
  val outputDeviceName: String = "Speaker",
  val hasSkipPrevious: Boolean = true,
  val hasSkipNext: Boolean = true,
  val isSimulation: Boolean = false,
) {
  fun estimatedPositionMs(nowElapsedMs: Long): Long {
    if (!isPlaying || durationMs <= 0L) return positionMs.coerceAtLeast(0L)
    val delta = ((nowElapsedMs - lastUpdatedElapsedMs).coerceAtLeast(0L) * playbackSpeed).toLong()
    return (positionMs + delta).coerceIn(0L, durationMs)
  }
}
