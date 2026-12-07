package com.dufimep.horizon.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Remembers what the listener actually plays, so recommendations can lean
 * towards their favourite artists instead of a generic chart.
 */
class TasteRepository(context: Context) {
    private data class Entry(
        val track: Track,
        val plays: Int,
        val lastPlayed: Long,
    )

    private val prefs = context.applicationContext
        .getSharedPreferences("horizon_taste", Context.MODE_PRIVATE)
    private val entries = LinkedHashMap<String, Entry>()
    private val lock = Any()

    init {
        load()
    }

    fun recordPlay(track: Track) {
        if (track.id.isBlank() || track.artist.isBlank()) return
        synchronized(lock) {
            val previous = entries[track.id]
            entries[track.id] = Entry(
                track = track,
                plays = (previous?.plays ?: 0) + 1,
                lastPlayed = System.currentTimeMillis(),
            )
            while (entries.size > MAX_ENTRIES) {
                val oldest = entries.minByOrNull { it.value.lastPlayed } ?: break
                entries.remove(oldest.key)
            }
            persist()
        }
    }

    fun artistPlays(): Map<String, Int> = synchronized(lock) {
        entries.values
            .filter { it.track.artist.isNotBlank() }
            .groupingBy { artistKey(it.track.artist) }
            .fold(0) { total, entry -> total + entry.plays }
    }

    fun topArtist(): String? = artistPlays()
        .filterKeys { it.isNotBlank() && it != UNKNOWN_ARTIST }
        .maxByOrNull { it.value }
        ?.key

    fun tracksForArtist(artist: String): List<Track> = synchronized(lock) {
        val key = artistKey(artist)
        entries.values
            .filter { artistKey(it.track.artist) == key }
            .sortedWith(
                compareByDescending<Entry> { it.plays }
                    .thenByDescending { it.lastPlayed },
            )
            .map { it.track }
    }

    fun recent(limit: Int = 12): List<Track> = synchronized(lock) {
        entries.values
            .sortedByDescending { it.lastPlayed }
            .take(limit)
            .map { it.track }
    }

    fun topTracks(limit: Int = 12): List<Track> = synchronized(lock) {
        entries.values
            .sortedWith(
                compareByDescending<Entry> { it.plays }
                    .thenByDescending { it.lastPlayed },
            )
            .take(limit)
            .map { it.track }
    }

    fun knownTracks(): List<Track> = synchronized(lock) {
        entries.values.map { it.track }
    }

    private fun load() {
        val raw = prefs.getString(KEY, null) ?: return
        runCatching {
            val array = JSONArray(raw)
            for (index in 0 until array.length()) {
                val item = array.optJSONObject(index) ?: continue
                val track = Track(
                    id = item.optString("id"),
                    title = item.optString("title"),
                    artist = item.optString("artist"),
                    durationMs = item.optLong("durationMs"),
                    thumbnailUrl = item.optString("thumbnailUrl").takeIf { it.isNotBlank() },
                )
                if (track.id.isBlank()) continue
                entries[track.id] = Entry(
                    track = track,
                    plays = item.optInt("plays", 1).coerceAtLeast(1),
                    lastPlayed = item.optLong("lastPlayed"),
                )
            }
        }
    }

    private fun persist() {
        val array = JSONArray()
        entries.values.forEach { entry ->
            array.put(
                JSONObject().apply {
                    put("id", entry.track.id)
                    put("title", entry.track.title)
                    put("artist", entry.track.artist)
                    put("durationMs", entry.track.durationMs)
                    put("thumbnailUrl", entry.track.thumbnailUrl.orEmpty())
                    put("plays", entry.plays)
                    put("lastPlayed", entry.lastPlayed)
                },
            )
        }
        prefs.edit().putString(KEY, array.toString()).apply()
    }

    private fun artistKey(artist: String): String =
        artist.substringBefore(" - Topic").trim()

    private companion object {
        const val KEY = "taste_v1"
        const val MAX_ENTRIES = 120
        const val UNKNOWN_ARTIST = "Artis tidak diketahui"
    }
}
