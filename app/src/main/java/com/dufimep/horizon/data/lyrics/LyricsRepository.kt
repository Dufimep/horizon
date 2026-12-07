package com.dufimep.horizon.data.lyrics

import android.content.Context
import com.dufimep.horizon.data.Track
import java.io.File
import java.io.IOException
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

sealed interface LyricsResult {
    data class Found(val lyrics: Lyrics) : LyricsResult
    object NotFound : LyricsResult
    data class Error(val message: String) : LyricsResult
}

/**
 * Fetches time-synced lyrics from LRCLIB, a free and open lyrics database.
 * Results live in the cache directory so replaying a track works offline.
 */
class LyricsRepository(
    context: Context,
    private val client: OkHttpClient,
) {
    private val cacheDirectory = File(context.applicationContext.cacheDir, "lyrics")

    suspend fun load(track: Track): LyricsResult = withContext(Dispatchers.IO) {
        readCache(track.id)?.let { return@withContext it }

        try {
            val lyrics = fetch(track)
            writeCache(track.id, lyrics)
            if (lyrics != null) LyricsResult.Found(lyrics) else LyricsResult.NotFound
        } catch (error: IOException) {
            LyricsResult.Error("Tidak ada koneksi internet.")
        } catch (error: Exception) {
            LyricsResult.Error("Lirik gagal dimuat.")
        }
    }

    private fun fetch(track: Track): Lyrics? {
        val title = LyricsParser.cleanTitle(track.title).ifBlank { track.title }
        val artist = LyricsParser.cleanArtist(track.artist)
        val durationSeconds = (track.durationMs / 1000L).toInt()

        val exact = getRecord(title, artist, durationSeconds)?.let(::parseRecord)
        if (exact != null) return exact

        val candidates = search(title, artist) ?: return null
        var best: JSONObject? = null
        var bestScore = Int.MIN_VALUE
        for (index in 0 until candidates.length()) {
            val item = candidates.optJSONObject(index) ?: continue
            val score = score(item, title, artist, track.durationMs)
            if (score > bestScore) {
                bestScore = score
                best = item
            }
        }
        if (best == null || bestScore < 3) return null
        return parseRecord(best)
    }

    private fun getRecord(title: String, artist: String, durationSeconds: Int): JSONObject? {
        val url = apiUrl("get")
            .addQueryParameter("track_name", title)
            .addQueryParameter("artist_name", artist)
            .apply {
                if (durationSeconds > 0) addQueryParameter("duration", durationSeconds.toString())
            }
            .build()
        val (code, body) = execute(url)
        return when (code) {
            200 -> runCatching { JSONObject(body) }.getOrNull()
            404 -> null
            else -> throw IOException("LRCLIB $code")
        }
    }

    private fun search(title: String, artist: String): JSONArray? {
        val url = apiUrl("search")
            .addQueryParameter("track_name", title)
            .addQueryParameter("artist_name", artist)
            .build()
        val (code, body) = execute(url)
        return when (code) {
            200 -> runCatching { JSONArray(body) }.getOrNull()
            404 -> null
            else -> throw IOException("LRCLIB $code")
        }
    }

    private fun apiUrl(path: String): HttpUrl.Builder =
        "https://lrclib.net/api/$path".toHttpUrlOrNull()!!.newBuilder()

    private fun execute(url: HttpUrl): Pair<Int, String> {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "Horizon-Android (https://github.com/Dufimep/horizon)")
            .header("Accept", "application/json")
            .build()
        client.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            return response.code to body
        }
    }

    private fun parseRecord(record: JSONObject): Lyrics? {
        val syncedRaw = record.optString("syncedLyrics")
        if (syncedRaw.isNotBlank()) {
            val lines = LyricsParser.parseLrc(syncedRaw)
            if (lines.size >= 2) return Lyrics(lines = lines, synced = true)
        }
        val plainRaw = record.optString("plainLyrics")
        if (plainRaw.isNotBlank()) {
            val lines = LyricsParser.plainLines(plainRaw)
            if (lines.isNotEmpty()) return Lyrics(lines = lines, synced = false)
        }
        return null
    }

    private fun score(
        candidate: JSONObject,
        title: String,
        artist: String,
        durationMs: Long,
    ): Int {
        val candidateTitle = LyricsParser.normalize(candidate.optString("trackName"))
        val candidateArtist = LyricsParser.normalize(candidate.optString("artistName"))
        val wantedTitle = LyricsParser.normalize(title)
        val wantedArtist = LyricsParser.normalize(artist)

        var score = 0
        if (candidateTitle == wantedTitle) {
            score += 4
        } else if (
            candidateTitle.isNotEmpty() &&
            (candidateTitle.contains(wantedTitle) || wantedTitle.contains(candidateTitle))
        ) {
            score += 2
        }
        if (
            candidateArtist.isNotEmpty() &&
            (candidateArtist.contains(wantedArtist) || wantedArtist.contains(candidateArtist))
        ) {
            score += 2
        } else {
            // Avoid showing lyrics for a same-titled song by another artist.
            score -= 4
        }

        val durationSeconds = candidate.optLong("duration")
        if (durationMs > 0L && durationSeconds > 0L) {
            val diff = abs(durationSeconds - durationMs / 1000L)
            score += when {
                diff <= 2L -> 3
                diff <= 5L -> 1
                diff > 12L -> -3
                else -> 0
            }
        }

        if (candidate.optString("syncedLyrics").isNotBlank()) score += 2
        return score
    }

    private fun readCache(trackId: String): LyricsResult? {
        val file = cacheFile(trackId)
        if (!file.exists()) return null
        val json = runCatching { JSONObject(file.readText()) }.getOrNull() ?: return null

        if (!json.optBoolean("found", false)) {
            val age = System.currentTimeMillis() - json.optLong("fetchedAt", 0L)
            return if (age in 0..NOT_FOUND_TTL_MS) LyricsResult.NotFound else null
        }

        val array = json.optJSONArray("lines") ?: return null
        val lines = ArrayList<LyricLine>(array.length())
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val text = item.optString("text")
            if (text.isBlank()) continue
            lines.add(LyricLine(startMs = item.optLong("startMs", -1L), text = text))
        }
        if (lines.isEmpty()) return null
        return LyricsResult.Found(
            Lyrics(lines = lines, synced = json.optBoolean("synced", false)),
        )
    }

    private fun writeCache(trackId: String, lyrics: Lyrics?) {
        runCatching {
            cacheDirectory.mkdirs()
            val json = if (lyrics == null) {
                JSONObject().apply {
                    put("found", false)
                    put("fetchedAt", System.currentTimeMillis())
                }
            } else {
                JSONObject().apply {
                    put("found", true)
                    put("synced", lyrics.synced)
                    put("fetchedAt", System.currentTimeMillis())
                    put(
                        "lines",
                        JSONArray().apply {
                            lyrics.lines.forEach { line ->
                                put(
                                    JSONObject().apply {
                                        put("startMs", line.startMs)
                                        put("text", line.text)
                                    },
                                )
                            }
                        },
                    )
                }
            }
            cacheFile(trackId).writeText(json.toString())
        }
    }

    private fun cacheFile(trackId: String): File {
        val safeId = trackId.filter { it.isLetterOrDigit() || it == '-' || it == '_' }
        return File(cacheDirectory, "$safeId.json")
    }

    private companion object {
        const val NOT_FOUND_TTL_MS = 3L * 24L * 60L * 60L * 1000L
    }
}
