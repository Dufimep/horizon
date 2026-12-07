package com.dufimep.horizon.data

import com.dufimep.horizon.data.remote.YouTubeMusicSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

data class Recommendations(
    val seed: Track? = null,
    val reason: String = "",
    val tracks: List<Track> = emptyList(),
)

/**
 * Builds recommendations from two signals:
 *  1. YouTube's "mix" for the current song (strongest similar-song signal).
 *  2. The local taste profile (which artists the listener keeps replaying).
 */
class RecommendationEngine(
    private val source: YouTubeMusicSource,
    private val taste: TasteRepository,
) {
    private data class CachedMix(
        val tracks: List<Track>,
        val fetchedAt: Long,
    )

    private val mixCache = object : LinkedHashMap<String, CachedMix>(16, 0.75f, true) {
        override fun removeEldestEntry(
            eldest: MutableMap.MutableEntry<String, CachedMix>?,
        ): Boolean = size > MAX_CACHED_MIXES
    }

    suspend fun mixFor(track: Track, refresh: Boolean = false): List<Track> =
        withContext(Dispatchers.IO) {
            synchronized(mixCache) {
                val cached = mixCache[track.id]
                if (!refresh && cached != null &&
                    System.currentTimeMillis() - cached.fetchedAt < MIX_TTL_MS
                ) {
                    return@withContext cached.tracks
                }
            }

            val mix = runCatching { source.mixTracks(track.id) }
                .getOrDefault(emptyList())
                .ifEmpty {
                    runCatching { source.relatedTracks(track.id, track) }
                        .getOrDefault(emptyList())
                }
                .asSequence()
                .filter { it.id != track.id }
                .filter(::isPlayableSong)
                .distinctBy { it.id }
                .toList()

            synchronized(mixCache) {
                mixCache[track.id] = CachedMix(mix, System.currentTimeMillis())
            }
            mix
        }

    suspend fun forYou(
        history: List<Track>,
        limit: Int = 12,
        refresh: Boolean = false,
    ): Recommendations {
        val recentSeed = history.firstOrNull()
            ?: taste.recent(1).firstOrNull()
        val topArtist = taste.topArtist()
        val topArtistTrack = topArtist?.let { taste.tracksForArtist(it).firstOrNull() }
        val seed = recentSeed ?: topArtistTrack ?: taste.topTracks(1).firstOrNull()
            ?: return Recommendations()

        val mixes = coroutineScope {
            val primary = async { mixFor(seed, refresh) }
            val secondary = if (
                topArtistTrack != null &&
                topArtistTrack.id != seed.id &&
                !topArtistTrack.artist.equals(seed.artist, ignoreCase = true)
            ) {
                async { mixFor(topArtistTrack, refresh) }
            } else {
                null
            }
            primary.await() + (secondary?.await().orEmpty())
        }

        if (mixes.isEmpty()) {
            return Recommendations(seed = seed, reason = "")
        }

        val artistPlays = taste.artistPlays()
        val heardIds = buildSet {
            addAll(history.map { it.id })
            addAll(taste.recent(24).map { it.id })
        }
        val heardKeys = buildSet {
            addAll(history.map(::songKey))
            addAll(taste.recent(24).map(::songKey))
        }

        val ranked = mixes.asSequence()
            .mapIndexed { index, track ->
                track to score(track, index, seed, topArtist, artistPlays)
            }
            .filter { (track, _) ->
                track.id !in heardIds && songKey(track) !in heardKeys
            }
            .distinctBy { songKey(it.first) }
            .sortedByDescending { it.second }
            .map { it.first }
            .take(limit)
            .toList()

        val reason = when {
            topArtist != null -> "Karena kamu sering memutar $topArtist"
            seed.artist.isNotBlank() -> "Karena kamu memutar ${seed.artist}"
            else -> "Pilihan untukmu"
        }

        return Recommendations(seed = seed, reason = reason, tracks = ranked)
    }

    /**
     * Appends similar songs to the live queue. Known artists are pulled forward
     * a little so the radio stays close to the listener's taste.
     */
    suspend fun autoplayTracks(
        seed: Track,
        excludeIds: Set<String>,
        limit: Int = 12,
    ): List<Track> {
        val mix = mixFor(seed)
        if (mix.isEmpty()) return emptyList()

        val artistPlays = taste.artistPlays()
        val playedIds = taste.recent(30).map { it.id }.toSet()
        val playedKeys = taste.recent(30).map(::songKey).toSet()

        return mix.asSequence()
            .filter { it.id !in excludeIds && it.id !in playedIds }
            .filter { songKey(it) !in playedKeys }
            .mapIndexed { index, track ->
                track to score(track, index, seed, taste.topArtist(), artistPlays)
            }
            .sortedByDescending { it.second }
            .distinctBy { songKey(it.first) }
            .map { it.first }
            .take(limit)
            .toList()
    }

    private fun score(
        track: Track,
        index: Int,
        seed: Track,
        topArtist: String?,
        artistPlays: Map<String, Int>,
    ): Double {
        var score = 200.0 - index * 1.4
        val plays = artistPlays.entries
            .firstOrNull { it.key.equals(track.artist, ignoreCase = true) }
            ?.value
            ?: 0

        if (track.artist.equals(seed.artist, ignoreCase = true)) score += 14
        if (topArtist != null && track.artist.equals(topArtist, ignoreCase = true)) {
            score += 18 + plays.coerceAtMost(12)
        } else if (plays > 0) {
            score += 7 + plays.coerceAtMost(8)
        }
        return score
    }

    private fun isPlayableSong(track: Track): Boolean {
        if (track.id.isBlank() || track.title.isBlank()) return false
        val duration = track.durationMs
        if (duration in 1..MIN_DURATION_MS) return false
        if (duration > MAX_DURATION_MS) return false

        val title = track.title.lowercase()
        return BLOCKED_TITLE_PARTS.none { title.contains(it) }
    }

    private fun songKey(track: Track): String =
        "${track.title.trim().lowercase()}|${track.artist.trim().lowercase()}"

    private companion object {
        const val MIX_TTL_MS = 10 * 60 * 1000L
        const val MAX_CACHED_MIXES = 14
        const val MIN_DURATION_MS = 30_000L
        const val MAX_DURATION_MS = 15 * 60 * 1000L
        val BLOCKED_TITLE_PARTS = listOf(
            "full album",
            "compilation",
            "playlist",
            "1 hour",
            "2 hours",
            "karaoke",
        )
    }
}
