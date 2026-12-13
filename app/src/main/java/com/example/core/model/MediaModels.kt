package com.example.core.model

import android.app.PendingIntent
import android.graphics.Bitmap

data class LyricLine(
  val timeMs: Long? = null,
  val text: String,
)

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
  val lyricsText: String? = null,
  val lyricsLines: List<LyricLine> = emptyList(),
  val contentIntent: PendingIntent? = null,
  val isSimulation: Boolean = false,
) {
  val hasLyrics: Boolean
    get() = lyricsLines.isNotEmpty() || !lyricsText.isNullOrBlank()

  fun estimatedPositionMs(nowElapsedMs: Long): Long {
    if (!isPlaying || durationMs <= 0L) return positionMs.coerceAtLeast(0L)
    val delta = ((nowElapsedMs - lastUpdatedElapsedMs).coerceAtLeast(0L) * playbackSpeed).toLong()
    return (positionMs + delta).coerceIn(0L, durationMs)
  }

  fun activeLyricIndex(posMs: Long): Int {
    if (lyricsLines.isEmpty()) return -1
    var lastMatched = -1
    for (i in lyricsLines.indices) {
      val t = lyricsLines[i].timeMs ?: continue
      if (t <= posMs) {
        lastMatched = i
      } else {
        break
      }
    }
    return lastMatched
  }
}

object LyricsParser {
  private val LRC_LINE_REGEX = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?](.*)""")

  fun parse(raw: String?): List<LyricLine> {
    val clean = raw?.trim().orEmpty()
    if (clean.isBlank()) return emptyList()

    val lines = clean.lines().map { it.trim() }.filter { it.isNotBlank() }
    val parsed = mutableListOf<LyricLine>()
    var foundTimestamp = false

    for (line in lines) {
      val match = LRC_LINE_REGEX.matchEntire(line)
      if (match != null) {
        foundTimestamp = true
        val min = match.groupValues[1].toLongOrNull() ?: 0L
        val sec = match.groupValues[2].toLongOrNull() ?: 0L
        val fracRaw = match.groupValues[3]
        val msPart =
          when (fracRaw.length) {
            0 -> 0L
            1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
            2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
            else -> fracRaw.take(3).toLongOrNull() ?: 0L
          }
        val text = match.groupValues[4].trim()
        if (text.isNotBlank()) {
          parsed.add(LyricLine(timeMs = (min * 60_000L) + (sec * 1000L) + msPart, text = text))
        }
      } else if (!line.startsWith("[")) {
        parsed.add(LyricLine(timeMs = null, text = line))
      }
    }

    return if (foundTimestamp) parsed.sortedBy { it.timeMs ?: Long.MAX_VALUE } else parsed
  }
}
