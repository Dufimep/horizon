package com.dufimep.horizon.data.lyrics

import android.content.Context
import com.dufimep.horizon.data.Track
import com.dufimep.horizon.settings.LyricsLanguage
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
 * Finds lyrics automatically, with LRCLIB as the open primary source and
 * NetEase as a broader fallback. Both providers are queried with cleaned
 * metadata, duration matching, and fuzzy artist/title scoring, so cover
 * versions and "(Official Video)" titles still resolve.
 *
 * When a translation language is selected the lyrics are translated once and
 * cached per track/language. Provider translations are used when they already
 * match the target; otherwise a machine translator takes over.
 */
class LyricsRepository(
    context: Context,
    private val client: OkHttpClient,
) {
    private val cacheDirectory = File(context.applicationContext.cacheDir, "lyrics")
    private val translator = LyricsTranslator(client)

    suspend fun load(
        track: Track,
        language: LyricsLanguage = LyricsLanguage.ORIGINAL,
    ): LyricsResult = withContext(Dispatchers.IO) {
        val target = language.code
        if (target != null) {
            readCache(track.id, target)?.let { return@withContext LyricsResult.Found(it) }
        }

        val base = try {
            readBaseCache(track.id) ?: run {
                if (isNotFoundFresh(track.id)) return@withContext LyricsResult.NotFound
                fetchBase(track)?.also { writeBaseCache(track.id, it) }
            }
        } catch (error: IOException) {
            return@withContext LyricsResult.Error("Tidak ada koneksi internet.")
        } catch (error: Exception) {
            return@withContext LyricsResult.Error("Lirik gagal dimuat.")
        }

        if (base == null) {
            writeNotFound(track.id)
            return@withContext LyricsResult.NotFound
        }

        if (target == null) {
            return@withContext LyricsResult.Found(base)
        }

        val translated = translate(base, target)
        writeCache(track.id, target, translated)
        LyricsResult.Found(translated)
    }

    /** Warms the cache for the upcoming queue without spending translation quota. */
    suspend fun prefetch(track: Track) = withContext(Dispatchers.IO) {
        if (readBaseCache(track.id) != null || isNotFoundFresh(track.id)) return@withContext
        try {
            fetchBase(track)?.let { writeBaseCache(track.id, it) }
        } catch (_: Exception) {
            // Prefetch is best-effort only.
        }
    }

    fun clearCache() {
        runCatching {
            cacheDirectory.listFiles()?.forEach { it.delete() }
        }
    }

    private fun translate(base: Lyrics, target: String): Lyrics {
        if (base.languageCode == target) {
            return base.copy(
                lines = base.lines.map { it.copy(translation = null) },
                providerTranslationLanguage = null,
                machineTranslated = false,
                translationFailed = false,
            )
        }

        if (
            base.providerTranslationLanguage == target &&
            base.lines.any { !it.translation.isNullOrBlank() }
        ) {
            return base.copy(machineTranslated = false, translationFailed = false)
        }

        val translated = translator.translate(
            lines = base.lines.map { it.text },
            sourceCode = base.languageCode,
            targetCode = target,
        )
        return if (translated != null && translated.size == base.lines.size) {
            base.copy(
                lines = base.lines.mapIndexed { index, line ->
                    line.copy(translation = translated[index])
                },
                providerTranslationLanguage = null,
                machineTranslated = true,
                translationFailed = false,
            )
        } else {
            base.copy(
                lines = base.lines.map { it.copy(translation = null) },
                providerTranslationLanguage = null,
                machineTranslated = false,
                translationFailed = true,
            )
        }
    }

    // ---------------------------------------------------------------- providers

    private fun fetchBase(track: Track): Lyrics? {
        val title = LyricsParser.cleanTitle(track.title).ifBlank { track.title }
        val artist = LyricsParser.cleanArtist(track.artist)
        var networkError = false

        val lrclib = try {
            fetchLrclib(title, artist, track.durationMs)
        } catch (_: IOException) {
            networkError = true
            null
        }

        val netease = if (lrclib == null || !lrclib.synced) {
            try {
                fetchNetease(title, artist, track.durationMs)
            } catch (_: IOException) {
                networkError = true
                null
            }
        } else {
            null
        }

        if (lrclib == null && netease == null && networkError) throw IOException("Lyrics offline")

        return when {
            lrclib == null -> netease
            netease == null -> lrclib
            lrclib.synced && !netease.synced -> lrclib
            !lrclib.synced && netease.synced -> netease
            else -> if (lrclib.lines.size >= netease.lines.size) lrclib else netease
        }
    }

    private fun fetchLrclib(title: String, artist: String, durationMs: Long): Lyrics? {
        val durationSeconds = (durationMs / 1000L).toInt()
        val artists = artistVariants(artist)
        val titles = titleVariants(title)

        for (candidateTitle in titles) {
            for (candidateArtist in artists) {
                getRecord(candidateTitle, candidateArtist, durationSeconds)
                    ?.let(::parseLrclibRecord)
                    ?.let { return it }
                getRecord(candidateTitle, candidateArtist, -1)
                    ?.let(::parseLrclibRecord)
                    ?.let { return it }
            }
        }

        val searchResults = mutableListOf<JSONObject>()
        for (candidateTitle in titles) {
            for (candidateArtist in artists) {
                search(candidateTitle, candidateArtist)?.let { array ->
                    for (index in 0 until array.length()) {
                        array.optJSONObject(index)?.let(searchResults::add)
                    }
                }
            }
        }

        if (searchResults.isEmpty()) {
            searchQuery("$title $artist")?.let { array ->
                for (index in 0 until array.length()) {
                    array.optJSONObject(index)?.let(searchResults::add)
                }
            }
        }
        if (searchResults.isEmpty()) {
            searchQuery(title)?.let { array ->
                for (index in 0 until array.length()) {
                    array.optJSONObject(index)?.let(searchResults::add)
                }
            }
        }

        return bestLrclib(searchResults, title, artist, durationMs)
    }

    private fun bestLrclib(
        candidates: List<JSONObject>,
        title: String,
        artist: String,
        durationMs: Long,
    ): Lyrics? {
        var best: JSONObject? = null
        var bestScore = Int.MIN_VALUE
        for (item in candidates) {
            val score = score(item, title, artist, durationMs)
            if (score > bestScore) {
                bestScore = score
                best = item
            }
        }
        if (best == null || bestScore < 3) return null
        return parseLrclibRecord(best)
    }

    private fun fetchNetease(title: String, artist: String, durationMs: Long): Lyrics? {
        val queries = listOf("$title $artist", title).distinct()
        var candidates: List<JSONObject> = emptyList()
        for (query in queries) {
            candidates = neteaseSearch(query)
            if (candidates.isNotEmpty()) break
        }
        if (candidates.isEmpty()) return null

        var best: JSONObject? = null
        var bestScore = Int.MIN_VALUE
        for (item in candidates) {
            val score = scoreNetease(item, title, artist, durationMs)
            if (score > bestScore) {
                bestScore = score
                best = item
            }
        }
        val song = best ?: return null
        if (bestScore < 3) return null
        val id = song.optLong("id")
        if (id <= 0L) return null
        return fetchNeteaseLyrics(id)
    }

    private fun fetchNeteaseLyrics(id: Long): Lyrics? {
        val url = "https://music.163.com/api/song/lyric".toHttpUrlOrNull()!!
            .newBuilder()
            .addQueryParameter("id", id.toString())
            .addQueryParameter("lv", "-1")
            .addQueryParameter("kv", "-1")
            .addQueryParameter("tv", "-1")
            .addQueryParameter("rv", "-1")
            .build()
        val body = neteaseExecute(url) ?: return null
        val root = runCatching { JSONObject(body) }.getOrNull() ?: return null
        val raw = root.optJSONObject("lrc")?.optString("lyric").orEmpty()
        val parsed = LyricsParser.parseLrc(raw)
        if (parsed.size < 2) return null

        val translations = LyricsParser.parseLrc(
            root.optJSONObject("tlyric")?.optString("lyric").orEmpty(),
        )
        val romanizations = LyricsParser.parseLrc(
            root.optJSONObject("romalrc")?.optString("lyric").orEmpty(),
        )
        val translationLanguage = detectLanguage(translations)
        val lines = parsed.map { line ->
            line.copy(
                translation = nearestText(translations, line.startMs),
                romanization = nearestText(romanizations, line.startMs),
            )
        }
        return Lyrics(
            lines = lines,
            synced = true,
            languageCode = detectLanguage(parsed),
            source = "NetEase",
            providerTranslationLanguage = if (
                lines.any { !it.translation.isNullOrBlank() }
            ) {
                translationLanguage
            } else {
                null
            },
        )
    }

    private fun neteaseSearch(query: String): List<JSONObject> {
        val url = "https://music.163.com/api/search/get".toHttpUrlOrNull()!!
            .newBuilder()
            .addQueryParameter("s", query)
            .addQueryParameter("type", "1")
            .addQueryParameter("limit", "10")
            .build()
        val body = neteaseExecute(url) ?: return emptyList()
        val songs = runCatching {
            JSONObject(body).optJSONObject("result")?.optJSONArray("songs")
        }.getOrNull() ?: return emptyList()
        val result = ArrayList<JSONObject>(songs.length())
        for (index in 0 until songs.length()) {
            songs.optJSONObject(index)?.let(result::add)
        }
        return result
    }

    private fun neteaseExecute(url: HttpUrl): String? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Referer", "https://music.163.com/")
            .header("Accept", "application/json")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            return response.body?.string()
        }
    }

    // ------------------------------------------------------------------- LRCLIB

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

    private fun searchQuery(query: String): JSONArray? {
        val url = apiUrl("search")
            .addQueryParameter("q", query)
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

    // ------------------------------------------------------------------ parsing

    private fun parseLrclibRecord(record: JSONObject): Lyrics? {
        val syncedRaw = record.optString("syncedLyrics")
        if (syncedRaw.isNotBlank()) {
            val lines = LyricsParser.parseLrc(syncedRaw)
            if (lines.size >= 2) {
                return Lyrics(
                    lines = lines,
                    synced = true,
                    languageCode = detectLanguage(lines),
                    source = "LRCLIB",
                )
            }
        }
        val plainRaw = record.optString("plainLyrics")
        if (plainRaw.isNotBlank()) {
            val lines = LyricsParser.plainLines(plainRaw)
            if (lines.isNotEmpty()) {
                return Lyrics(
                    lines = lines,
                    synced = false,
                    languageCode = detectLanguage(lines),
                    source = "LRCLIB",
                )
            }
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

    private fun scoreNetease(
        candidate: JSONObject,
        title: String,
        artist: String,
        durationMs: Long,
    ): Int {
        val candidateTitle = LyricsParser.normalize(candidate.optString("name"))
        val candidateArtist = LyricsParser.normalize(
            candidate.optJSONArray("artists")
                ?.let { artists ->
                    (0 until artists.length())
                        .mapNotNull { artists.optJSONObject(it)?.optString("name") }
                        .joinToString(" ")
                }
                .orEmpty(),
        )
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
            score -= 3
        }

        val duration = candidate.optLong("duration")
        if (durationMs > 0L && duration > 0L) {
            val diff = abs(duration - durationMs) / 1000L
            score += when {
                diff <= 2L -> 3
                diff <= 5L -> 1
                diff > 12L -> -3
                else -> 0
            }
        }
        return score
    }

    private fun detectLanguage(lines: List<LyricLine>): String? =
        LyricsLanguageDetector.detect(
            lines.asSequence()
                .map { it.text }
                .filter { it.isNotBlank() }
                .take(28)
                .joinToString(" "),
        )

    private fun nearestText(lines: List<LyricLine>, startMs: Long): String? {
        if (lines.isEmpty()) return null
        val nearest = lines.minByOrNull { abs(it.startMs - startMs) } ?: return null
        return nearest.text.takeIf { abs(nearest.startMs - startMs) <= 1_200L }
    }

    private fun titleVariants(title: String): List<String> = listOf(
        title,
        title.replace(Regex("""(?i)\s*(feat|ft)\.?\s+.*$"""), "").trim(),
    ).filter { it.isNotBlank() }.distinct()

    private fun artistVariants(artist: String): List<String> = listOf(
        artist,
        artist.substringBefore(" feat.").substringBefore(" ft.").trim(),
        artist.substringBefore(" & ").substringBefore(", ").trim(),
    ).filter { it.isNotBlank() }.distinct()

    // -------------------------------------------------------------------- cache

    private fun readBaseCache(trackId: String): Lyrics? {
        baseCacheFile(trackId).takeIf { it.exists() }?.let { file ->
            readLyrics(file)?.let { return it }
        }
        // Cache written by older versions only contains the base lyrics.
        val legacy = legacyCacheFile(trackId)
        if (legacy.exists()) {
            val json = runCatching { JSONObject(legacy.readText()) }.getOrNull()
            if (json != null && json.optBoolean("found", false)) {
                return readLyrics(legacy)
            }
        }
        return null
    }

    private fun writeBaseCache(trackId: String, lyrics: Lyrics) {
        runCatching {
            cacheDirectory.mkdirs()
            baseCacheFile(trackId).writeText(lyricsToJson(lyrics).toString())
        }
    }

    private fun readCache(trackId: String, language: String): Lyrics? {
        val file = languageCacheFile(trackId, language)
        if (!file.exists()) return null
        return readLyrics(file)
    }

    private fun writeCache(trackId: String, language: String, lyrics: Lyrics) {
        runCatching {
            cacheDirectory.mkdirs()
            languageCacheFile(trackId, language).writeText(lyricsToJson(lyrics).toString())
        }
    }

    private fun readLyrics(file: File): Lyrics? {
        val json = runCatching { JSONObject(file.readText()) }.getOrNull() ?: return null
        val array = json.optJSONArray("lines") ?: return null
        val lines = ArrayList<LyricLine>(array.length())
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val text = item.optString("text")
            if (text.isBlank()) continue
            lines.add(
                LyricLine(
                    startMs = item.optLong("startMs", -1L),
                    text = text,
                    translation = item.optString("translation").takeIf { it.isNotBlank() },
                    romanization = item.optString("romanization").takeIf { it.isNotBlank() },
                ),
            )
        }
        if (lines.isEmpty()) return null
        return Lyrics(
            lines = lines,
            synced = json.optBoolean("synced", false),
            languageCode = json.optString("languageCode").takeIf { it.isNotBlank() },
            source = json.optString("source").ifBlank { "LRCLIB" },
            providerTranslationLanguage = json.optString("providerTranslationLanguage")
                .takeIf { it.isNotBlank() },
            machineTranslated = json.optBoolean("machineTranslated", false),
            translationFailed = json.optBoolean("translationFailed", false),
        )
    }

    private fun lyricsToJson(lyrics: Lyrics): JSONObject = JSONObject().apply {
        put("found", true)
        put("synced", lyrics.synced)
        put("languageCode", lyrics.languageCode.orEmpty())
        put("source", lyrics.source)
        put("providerTranslationLanguage", lyrics.providerTranslationLanguage.orEmpty())
        put("machineTranslated", lyrics.machineTranslated)
        put("translationFailed", lyrics.translationFailed)
        put("fetchedAt", System.currentTimeMillis())
        put(
            "lines",
            JSONArray().apply {
                lyrics.lines.forEach { line ->
                    put(
                        JSONObject().apply {
                            put("startMs", line.startMs)
                            put("text", line.text)
                            line.translation?.let { put("translation", it) }
                            line.romanization?.let { put("romanization", it) }
                        },
                    )
                }
            },
        )
    }

    private fun isNotFoundFresh(trackId: String): Boolean {
        val file = legacyCacheFile(trackId)
        if (!file.exists()) return false
        val json = runCatching { JSONObject(file.readText()) }.getOrNull() ?: return false
        if (json.optBoolean("found", false)) return false
        val age = System.currentTimeMillis() - json.optLong("fetchedAt", 0L)
        return age in 0..NOT_FOUND_TTL_MS
    }

    private fun writeNotFound(trackId: String) {
        runCatching {
            cacheDirectory.mkdirs()
            legacyCacheFile(trackId).writeText(
                JSONObject().apply {
                    put("found", false)
                    put("fetchedAt", System.currentTimeMillis())
                }.toString(),
            )
        }
    }

    private fun legacyCacheFile(trackId: String): File =
        File(cacheDirectory, "${safeId(trackId)}.json")

    private fun baseCacheFile(trackId: String): File =
        File(cacheDirectory, "${safeId(trackId)}.base.json")

    private fun languageCacheFile(trackId: String, language: String): File =
        File(cacheDirectory, "${safeId(trackId)}.$language.json")

    private fun safeId(trackId: String): String =
        trackId.filter { it.isLetterOrDigit() || it == '-' || it == '_' }

    private companion object {
        const val NOT_FOUND_TTL_MS = 7L * 24L * 60L * 60L * 1000L
        const val USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/125.0 Safari/537.36"
    }
}
