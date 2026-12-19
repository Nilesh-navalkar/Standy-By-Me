package com.nightglance.standby.media

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

data class LyricLine(val atMs: Long, val text: String)

data class LyricsResult(val lines: List<LyricLine>, val synced: Boolean)

/**
 * Gets lyrics from LRCLIB (lrclib.net): free, no API key, and it returns
 * LRC time stamps, so the current line can follow the song.
 * The track name, artist and length come from the media session of YouTube Music.
 */
object LyricsRepository {

    private val cache = ConcurrentHashMap<String, LyricsResult?>()

    suspend fun fetch(title: String, artist: String, durationMs: Long): LyricsResult? {
        val track = clean(title)
        if (track.isBlank()) return null
        val name = artist.split(",").firstOrNull()?.trim().orEmpty().let { clean(it) }
        val key = track.lowercase() + "|" + name.lowercase()
        if (cache.containsKey(key)) return cache[key]

        val result = withContext(Dispatchers.IO) {
            runCatching { request(track, name, durationMs) }.getOrNull()
        }
        cache[key] = result
        return result
    }

    private fun request(title: String, artist: String, durationMs: Long): LyricsResult? {
        val seconds = (durationMs / 1000).takeIf { it in 1..3600 }

        if (artist.isNotBlank()) {
            val exact = buildString {
                append("https://lrclib.net/api/get?track_name=").append(encode(title))
                append("&artist_name=").append(encode(artist))
                if (seconds != null) append("&duration=").append(seconds)
            }
            val body = getText(exact)
            if (body != null) {
                parse(JSONObject(body))?.let { return it }
            }
        }

        val query = if (artist.isBlank()) title else "$title $artist"
        val body = getText("https://lrclib.net/api/search?q=" + encode(query)) ?: return null
        val array = JSONArray(body)

        var best: JSONObject? = null
        var bestDiff = Int.MAX_VALUE
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            if (item.optBoolean("instrumental")) continue
            if (item.optString("syncedLyrics").isBlank()) continue
            val recordMs = (item.optDouble("duration", 0.0) * 1000.0).toLong()
            val diff = if (durationMs > 0 && recordMs > 0) abs(recordMs - durationMs).toInt() else 0
            if (diff < bestDiff) {
                best = item
                bestDiff = diff
            }
        }
        return best?.let { parse(it) }
    }

    private fun parse(record: JSONObject): LyricsResult? {
        val synced = record.optString("syncedLyrics")
        if (synced.isNotBlank()) {
            val lines = parseLrc(synced)
            if (lines.isNotEmpty()) return LyricsResult(lines, true)
        }
        val plain = record.optString("plainLyrics")
        if (plain.isNotBlank()) {
            val lines = plain.lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() && it != "♪" }
                .mapIndexed { index, text -> LyricLine(index * 1_000L, text) }
            if (lines.isNotEmpty()) return LyricsResult(lines, false)
        }
        return null
    }

    /** Reads "[mm:ss.xx] line" and "[mm:ss.xx][mm:ss.yy] line" rows. */
    private fun parseLrc(lrc: String): List<LyricLine> {
        val stamp = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
        val out = mutableListOf<LyricLine>()
        for (raw in lrc.lines()) {
            val marks = stamp.findAll(raw).toList()
            if (marks.isEmpty()) continue
            val text = raw.substring(marks.last().range.last + 1).trim()
            if (text.isEmpty()) continue
            for (mark in marks) {
                val minutes = mark.groupValues[1].toLong()
                val secs = mark.groupValues[2].toLong()
                val fraction = mark.groupValues[3].padEnd(3, '0').take(3).toLong()
                out += LyricLine(minutes * 60_000L + secs * 1_000L + fraction, text)
            }
        }
        return out.sortedBy { it.atMs }
    }

    private fun getText(url: String): String? {
        val connection = URL(url).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            connection.setRequestProperty("User-Agent", "StandbyNightClock/1.0 (Android)")
            connection.setRequestProperty("Lrclib-Client", "StandbyNightClock/1.0")
            if (connection.responseCode != 200) return null
            connection.inputStream.bufferedReader().use { it.readText() }
        } catch (_: Exception) {
            null
        } finally {
            connection.disconnect()
        }
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun clean(text: String): String {
        var value = text
        val noise = listOf(
            "(Official Video)", "(Official Music Video)", "(Official Audio)",
            "(Lyric Video)", "(Lyrics)", "[Lyrics]", "(Audio)", "(Visualizer)",
            "(Explicit)", "(HD)", "(HQ)", "(Remastered)"
        )
        for (word in noise) value = value.replace(word, "", ignoreCase = true)
        return value.trim().trim('-', '\u2013', '|', ' ').trim()
    }
}
