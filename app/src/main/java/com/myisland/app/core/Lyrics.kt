package com.myisland.app.core

import androidx.compose.runtime.mutableStateMapOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class LrcLine(val t: Long, val s: String)

/**
 * Lirik bersinkron (format LRC). Hanya dipanggil bila pengguna menyalakan "Lirik online".
 * Sumber: LRCLIB (lrclib.net) berdasarkan judul, artis, dan durasi.
 */
object Lyrics {
    private val loaded = mutableStateMapOf<String, List<LrcLine>>()
    private fun key(title: String, artist: String) = "$artist|$title"

    fun has(ev: IslandEvent): Boolean = loaded[key(ev.title, ev.text)]?.isNotEmpty() == true
    fun lines(ev: IslandEvent): List<LrcLine> = loaded[key(ev.title, ev.text)] ?: emptyList()
    fun tried(ev: IslandEvent): Boolean = loaded.containsKey(key(ev.title, ev.text))

    suspend fun load(title: String, artist: String, durMs: Long) {
        val k = key(title, artist)
        if (loaded.containsKey(k)) return
        val r = withContext(Dispatchers.IO) { fetch(title, artist, durMs) }
        loaded[k] = r
    }

    private fun enc(s: String) = URLEncoder.encode(s, "UTF-8")

    private fun fetch(title: String, artist: String, durMs: Long): List<LrcLine> = try {
        val q = "https://lrclib.net/api/get?track_name=${enc(title)}&artist_name=${enc(artist)}" +
            if (durMs > 0) "&duration=${durMs / 1000}" else ""
        val con = URL(q).openConnection() as HttpURLConnection
        con.connectTimeout = 6000
        con.readTimeout = 6000
        con.setRequestProperty("User-Agent", "MyIsland/1.0")
        if (con.responseCode != 200) emptyList()
        else parse(JSONObject(con.inputStream.bufferedReader().readText()).optString("syncedLyrics"))
    } catch (e: Exception) { emptyList() }

    fun parse(src: String): List<LrcLine> {
        val re = Regex("""\[(\d+):(\d+)(?:[.:](\d+))?\](.*)""")
        return src.lines().mapNotNull { line ->
            val m = re.matchEntire(line.trim()) ?: return@mapNotNull null
            val frac = m.groupValues[3]
            val ms = when (frac.length) { 0 -> 0L; 1 -> frac.toLong() * 100; 2 -> frac.toLong() * 10; else -> frac.take(3).toLong() }
            LrcLine(m.groupValues[1].toLong() * 60000 + m.groupValues[2].toLong() * 1000 + ms, m.groupValues[4].trim())
        }.filter { it.s.isNotEmpty() }.sortedBy { it.t }
    }
}
