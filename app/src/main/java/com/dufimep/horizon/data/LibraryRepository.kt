package com.dufimep.horizon.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class Playlist(
    val id: String,
    val name: String,
    val tracks: List<Track>,
    val createdAt: Long,
)

data class LibrarySnapshot(
    val favorites: List<Track> = emptyList(),
    val history: List<Track> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
)

/**
 * Local library: favourites, playlists and listening history.
 * Everything is stored as JSON in SharedPreferences, so it survives restarts
 * without a login step.
 */
class LibraryRepository(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("horizon_library", Context.MODE_PRIVATE)
    private val lock = Any()

    private val _favorites = MutableStateFlow<List<Track>>(emptyList())
    val favorites: StateFlow<List<Track>> = _favorites.asStateFlow()

    private val _history = MutableStateFlow<List<Track>>(emptyList())
    val history: StateFlow<List<Track>> = _history.asStateFlow()

    private val _playlists = MutableStateFlow<List<Playlist>>(emptyList())
    val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()

    init {
        load()
    }

    fun isFavorite(trackId: String): Boolean =
        _favorites.value.any { it.id == trackId }

    /** Returns true when the track was added, false when it was removed. */
    fun toggleFavorite(track: Track): Boolean {
        if (track.id.isBlank()) return false
        synchronized(lock) {
            val current = _favorites.value
            val exists = current.any { it.id == track.id }
            _favorites.value = if (exists) {
                current.filterNot { it.id == track.id }
            } else {
                (listOf(track) + current).take(MAX_FAVORITES)
            }
            persistFavorites()
            return !exists
        }
    }

    /** Full library snapshot used by backup and account sync. */
    fun snapshot(): LibrarySnapshot = LibrarySnapshot(
        favorites = _favorites.value,
        history = _history.value,
        playlists = _playlists.value,
    )

    /**
     * Replaces or merges the library from a snapshot. Merging keeps the newest
     * local ordering and unions favourites, history and playlist tracks.
     */
    fun restore(snapshot: LibrarySnapshot, merge: Boolean) {
        synchronized(lock) {
            if (!merge) {
                _favorites.value = snapshot.favorites.take(MAX_FAVORITES)
                _history.value = snapshot.history.take(MAX_HISTORY)
                _playlists.value = snapshot.playlists
            } else {
                _favorites.value = (_favorites.value + snapshot.favorites)
                    .distinctBy { it.id }
                    .take(MAX_FAVORITES)
                _history.value = (_history.value + snapshot.history)
                    .distinctBy { it.id }
                    .take(MAX_HISTORY)

                val local = _playlists.value
                val merged = LinkedHashMap<String, Playlist>()
                local.forEach { merged[it.id] = it }
                snapshot.playlists.forEach { remote ->
                    val existing = merged[remote.id]
                    merged[remote.id] = if (existing == null) {
                        remote
                    } else {
                        existing.copy(
                            name = existing.name.ifBlank { remote.name },
                            tracks = (existing.tracks + remote.tracks)
                                .distinctBy { it.id }
                                .take(MAX_PLAYLIST_TRACKS),
                        )
                    }
                }
                _playlists.value = merged.values.toList()
            }
            persistFavorites()
            persistHistory()
            persistPlaylists()
        }
    }

    fun exportJson(): String {
        val snapshot = snapshot()
        return JSONObject().apply {
            put("version", 1)
            put("exportedAt", System.currentTimeMillis())
            put("favorites", JSONArray().apply {
                snapshot.favorites.forEach { put(trackToJson(it)) }
            })
            put("history", JSONArray().apply {
                snapshot.history.forEach { put(trackToJson(it)) }
            })
            put("playlists", JSONArray().apply {
                snapshot.playlists.forEach { playlist ->
                    put(
                        JSONObject().apply {
                            put("id", playlist.id)
                            put("name", playlist.name)
                            put("createdAt", playlist.createdAt)
                            put("tracks", JSONArray().apply {
                                playlist.tracks.forEach { put(trackToJson(it)) }
                            })
                        },
                    )
                }
            })
        }.toString()
    }

    /** Returns true when the JSON was valid and applied. */
    fun importJson(raw: String, merge: Boolean): Boolean = runCatching {
        val root = JSONObject(raw)
        val snapshot = LibrarySnapshot(
            favorites = parseTracks(root.optJSONArray("favorites")?.toString()),
            history = parseTracks(root.optJSONArray("history")?.toString()),
            playlists = parsePlaylists(root.optJSONArray("playlists")?.toString()),
        )
        restore(snapshot, merge)
        true
    }.getOrDefault(false)

    fun removeFavorite(trackId: String) {
        synchronized(lock) {
            if (_favorites.value.none { it.id == trackId }) return
            _favorites.value = _favorites.value.filterNot { it.id == trackId }
            persistFavorites()
        }
    }

    fun recordHistory(track: Track) {
        if (track.id.isBlank()) return
        synchronized(lock) {
            val updated = listOf(track) + _history.value.filterNot { it.id == track.id }
            _history.value = updated.take(MAX_HISTORY)
            persistHistory()
        }
    }

    fun clearHistory() {
        synchronized(lock) {
            _history.value = emptyList()
            persistHistory()
        }
    }

    fun playlist(playlistId: String): Playlist? =
        _playlists.value.firstOrNull { it.id == playlistId }

    fun createPlaylist(name: String): Playlist {
        val cleaned = name.trim().ifBlank { "Playlist baru" }.take(60)
        val playlist = Playlist(
            id = UUID.randomUUID().toString(),
            name = cleaned,
            tracks = emptyList(),
            createdAt = System.currentTimeMillis(),
        )
        synchronized(lock) {
            _playlists.value = listOf(playlist) + _playlists.value
            persistPlaylists()
        }
        return playlist
    }

    /** Saves a public/remote playlist into the local library in one step. */
    fun importPlaylist(name: String, tracks: List<Track>): Playlist {
        val cleaned = name.trim().ifBlank { "Playlist impor" }.take(60)
        val playlist = Playlist(
            id = UUID.randomUUID().toString(),
            name = cleaned,
            tracks = tracks.distinctBy { it.id }.take(MAX_PLAYLIST_TRACKS),
            createdAt = System.currentTimeMillis(),
        )
        synchronized(lock) {
            _playlists.value = listOf(playlist) + _playlists.value
            persistPlaylists()
        }
        return playlist
    }

    fun renamePlaylist(playlistId: String, name: String) {
        val cleaned = name.trim().take(60)
        if (cleaned.isEmpty()) return
        synchronized(lock) {
            _playlists.value = _playlists.value.map { playlist ->
                if (playlist.id == playlistId) playlist.copy(name = cleaned) else playlist
            }
            persistPlaylists()
        }
    }

    fun deletePlaylist(playlistId: String) {
        synchronized(lock) {
            _playlists.value = _playlists.value.filterNot { it.id == playlistId }
            persistPlaylists()
        }
    }

    /** Returns false when the playlist no longer exists. */
    fun addToPlaylist(playlistId: String, track: Track): Boolean {
        if (track.id.isBlank()) return false
        synchronized(lock) {
            val playlist = _playlists.value.firstOrNull { it.id == playlistId }
                ?: return false
            if (playlist.tracks.any { it.id == track.id }) return true
            _playlists.value = _playlists.value.map { item ->
                if (item.id == playlistId) {
                    item.copy(tracks = (item.tracks + track).take(MAX_PLAYLIST_TRACKS))
                } else {
                    item
                }
            }
            persistPlaylists()
            return true
        }
    }

    fun removeFromPlaylist(playlistId: String, trackId: String) {
        synchronized(lock) {
            _playlists.value = _playlists.value.map { playlist ->
                if (playlist.id == playlistId) {
                    playlist.copy(tracks = playlist.tracks.filterNot { it.id == trackId })
                } else {
                    playlist
                }
            }
            persistPlaylists()
        }
    }

    private fun load() {
        runCatching {
            _favorites.value = parseTracks(prefs.getString(KEY_FAVORITES, null))
        }
        runCatching {
            _history.value = parseTracks(prefs.getString(KEY_HISTORY, null))
        }
        runCatching {
            _playlists.value = parsePlaylists(prefs.getString(KEY_PLAYLISTS, null))
        }
    }

    private fun persistFavorites() {
        prefs.edit().putString(KEY_FAVORITES, tracksToJson(_favorites.value)).apply()
    }

    private fun persistHistory() {
        prefs.edit().putString(KEY_HISTORY, tracksToJson(_history.value)).apply()
    }

    private fun persistPlaylists() {
        val array = JSONArray()
        _playlists.value.forEach { playlist ->
            array.put(
                JSONObject().apply {
                    put("id", playlist.id)
                    put("name", playlist.name)
                    put("createdAt", playlist.createdAt)
                    put("tracks", JSONArray().apply {
                        playlist.tracks.forEach { put(trackToJson(it)) }
                    })
                },
            )
        }
        prefs.edit().putString(KEY_PLAYLISTS, array.toString()).apply()
    }

    private fun parseTracks(raw: String?): List<Track> {
        if (raw.isNullOrBlank()) return emptyList()
        val array = JSONArray(raw)
        val tracks = ArrayList<Track>(array.length())
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            trackFromJson(item)?.let(tracks::add)
        }
        return tracks
    }

    private fun parsePlaylists(raw: String?): List<Playlist> {
        if (raw.isNullOrBlank()) return emptyList()
        val array = JSONArray(raw)
        val playlists = ArrayList<Playlist>(array.length())
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val id = item.optString("id")
            if (id.isBlank()) continue
            val tracks = parseTracks(item.optJSONArray("tracks")?.toString())
            playlists.add(
                Playlist(
                    id = id,
                    name = item.optString("name").ifBlank { "Playlist" },
                    tracks = tracks,
                    createdAt = item.optLong("createdAt"),
                ),
            )
        }
        return playlists
    }

    private fun tracksToJson(tracks: List<Track>): String {
        val array = JSONArray()
        tracks.forEach { array.put(trackToJson(it)) }
        return array.toString()
    }

    private fun trackToJson(track: Track): JSONObject = JSONObject().apply {
        put("id", track.id)
        put("title", track.title)
        put("artist", track.artist)
        put("durationMs", track.durationMs)
        put("thumbnailUrl", track.thumbnailUrl.orEmpty())
    }

    private fun trackFromJson(item: JSONObject): Track? {
        val id = item.optString("id")
        if (id.isBlank()) return null
        return Track(
            id = id,
            title = item.optString("title"),
            artist = item.optString("artist"),
            durationMs = item.optLong("durationMs"),
            thumbnailUrl = item.optString("thumbnailUrl").takeIf { it.isNotBlank() },
        )
    }

    private companion object {
        const val KEY_FAVORITES = "favorites_v1"
        const val KEY_HISTORY = "history_v1"
        const val KEY_PLAYLISTS = "playlists_v1"
        const val MAX_FAVORITES = 500
        const val MAX_HISTORY = 100
        const val MAX_PLAYLIST_TRACKS = 300
    }
}
