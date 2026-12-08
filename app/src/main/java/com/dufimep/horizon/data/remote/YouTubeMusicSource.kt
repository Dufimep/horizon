package com.dufimep.horizon.data.remote

import com.dufimep.horizon.data.DownloadQuality
import com.dufimep.horizon.data.Track
import java.io.IOException
import java.util.Locale
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.schabi.newpipe.extractor.Image
import org.schabi.newpipe.extractor.InfoItem
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.channel.ChannelInfoItem
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabs
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.playlist.PlaylistInfoItem
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeStreamLinkHandlerFactory
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.StreamInfoItem

class YouTubeMusicSource(
    client: OkHttpClient,
) {
    private val service = ServiceList.YouTube

    init {
        NewPipe.init(
            NewPipeDownloader(client),
            Localization("id", "ID"),
        )
    }

    suspend fun searchSongs(query: String): List<Track> = withContext(Dispatchers.IO) {
        searchItems(query, YoutubeSearchQueryHandlerFactory.MUSIC_SONGS)
            .mapNotNull { item -> (item as? StreamInfoItem)?.toTrack() }
    }

    /** Live keyword completions shown while the user types. */
    suspend fun suggestions(query: String): List<String> = withContext(Dispatchers.IO) {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return@withContext emptyList()

        runCatching {
            service.suggestionExtractor
                .suggestionList(cleaned)
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.equals(cleaned, ignoreCase = true) }
                .distinct()
                .take(MAX_SUGGESTIONS)
        }.getOrDefault(emptyList())
    }

    suspend fun searchArtists(query: String): List<ArtistSummary> = withContext(Dispatchers.IO) {
        val cleaned = query.trim()
        val needle = cleaned.lowercase(Locale.ROOT)
        searchItems(cleaned, YoutubeSearchQueryHandlerFactory.CHANNELS)
            .mapNotNull { item -> (item as? ChannelInfoItem)?.toSummary() }
            .distinctBy { it.id }
            .sortedWith(
                compareByDescending<ArtistSummary> { artist ->
                    val name = artist.name.lowercase(Locale.ROOT)
                    when {
                        needle.isNotEmpty() && name.startsWith(needle) -> 3
                        needle.isNotEmpty() && name.contains(needle) -> 2
                        else -> 1
                    }
                }.thenByDescending { it.subscriberCount },
            )
            .take(MAX_ARTIST_RESULTS)
    }

    suspend fun searchPlaylists(query: String): List<PlaylistSummary> = withContext(Dispatchers.IO) {
        searchItems(query, YoutubeSearchQueryHandlerFactory.PLAYLISTS)
            .mapNotNull { item -> (item as? PlaylistInfoItem)?.toSummary() }
            .distinctBy { it.id }
            .take(MAX_PLAYLIST_RESULTS)
    }

    private fun searchItems(query: String, contentFilter: String): List<InfoItem> {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return emptyList()

        val handler = service.searchQHFactory.fromQuery(
            cleaned,
            listOf(contentFilter),
            "",
        )
        val extractor = service.getSearchExtractor(handler)
        extractor.fetchPage()
        return extractor.initialPage.items
    }

    suspend fun artistDetail(channelUrl: String): ArtistDetail = withContext(Dispatchers.IO) {
        if (channelUrl.isBlank()) throw IOException("Artis tidak valid")

        val extractor = service.getChannelExtractor(channelUrl)
        extractor.fetchPage()

        val videosTab = runCatching { extractor.tabs }.getOrDefault(emptyList())
            .firstOrNull { handler ->
                handler.contentFilters.any { filter ->
                    filter.equals(ChannelTabs.VIDEOS, ignoreCase = true) ||
                        filter.equals(ChannelTabs.TRACKS, ignoreCase = true)
                }
            }

        // A YouTube Music song search gives cleaner studio tracks than the
        // channel's video tab, which also contains interviews and live clips.
        val searchTracks = runCatching { searchSongs(extractor.name) }
            .getOrDefault(emptyList())

        val tabTracks = runCatching {
            if (videosTab == null || searchTracks.size >= 10) {
                emptyList()
            } else {
                val tabExtractor = service.getChannelTabExtractor(videosTab)
                tabExtractor.fetchPage()
                tabExtractor.initialPage.items.mapNotNull { item ->
                    (item as? StreamInfoItem)?.toTrack()
                }
            }
        }.getOrDefault(emptyList())

        val resolvedTracks = (searchTracks + tabTracks).distinctBy { it.id }

        ArtistDetail(
            id = channelUrl,
            name = extractor.name,
            thumbnailUrl = runCatching { extractor.avatars.bestImageUrl() }.getOrNull(),
            bannerUrl = runCatching { extractor.banners.bestImageUrl() }.getOrNull(),
            subscriberCount = runCatching { extractor.subscriberCount }.getOrDefault(-1L),
            description = runCatching { extractor.description }.getOrNull(),
            tracks = resolvedTracks,
        )
    }

    suspend fun playlistDetail(playlistUrl: String): RemotePlaylistDetail =
        withContext(Dispatchers.IO) {
            if (playlistUrl.isBlank()) throw IOException("Playlist tidak valid")

            val extractor = service.getPlaylistExtractor(playlistUrl)
            extractor.fetchPage()

            val tracks = mutableListOf<Track>()
            var page = extractor.initialPage
            var pagesLoaded = 0
            while (true) {
                page.items.forEach { item ->
                    (item as? StreamInfoItem)?.toTrack()?.let { track ->
                        if (tracks.none { it.id == track.id }) tracks += track
                    }
                }
                val next = page.nextPage
                if (next == null ||
                    pagesLoaded >= MAX_PLAYLIST_PAGES ||
                    tracks.size >= MAX_PLAYLIST_TRACKS
                ) {
                    break
                }
                page = runCatching { extractor.getPage(next) }.getOrNull() ?: break
                pagesLoaded += 1
            }

            RemotePlaylistDetail(
                id = playlistUrl,
                name = extractor.name,
                uploader = runCatching { extractor.uploaderName }.getOrNull()
                    ?.takeIf { it.isNotBlank() },
                thumbnailUrl = runCatching { extractor.thumbnails.bestImageUrl() }.getOrNull(),
                trackCount = runCatching { extractor.streamCount }.getOrDefault(-1L),
                tracks = tracks,
            )
        }

    /**
     * YouTube's per-video "radio" mix. The mix id is derived from the video id,
     * so every track gets a ready-made queue of similar songs.
     */
    suspend fun mixTracks(videoId: String): List<Track> = withContext(Dispatchers.IO) {
        if (videoId.isBlank()) return@withContext emptyList()

        runCatching {
            val handler = service.playlistLHFactory.fromUrl(
                "https://www.youtube.com/playlist?list=RDAMVM$videoId",
            )
            val extractor = service.getPlaylistExtractor(handler)
            extractor.fetchPage()
            extractor.initialPage.items.mapNotNull { item ->
                (item as? StreamInfoItem)?.toTrack()
            }
        }.getOrDefault(emptyList())
    }

    /** Fallback: YouTube's related videos, then a plain "artist mix" search. */
    suspend fun relatedTracks(videoId: String, seed: Track): List<Track> =
        withContext(Dispatchers.IO) {
            val related = runCatching {
                val handler = service.streamLHFactory.fromId(videoId)
                val extractor = service.getStreamExtractor(handler)
                extractor.fetchPage()
                extractor.relatedStreams?.items?.mapNotNull { item ->
                    (item as? StreamInfoItem)?.toTrack()
                }.orEmpty()
            }.getOrDefault(emptyList())

            related.ifEmpty {
                runCatching { searchSongs("${seed.artist} mix") }
                    .getOrDefault(emptyList())
            }
        }

    fun resolveStreamUrl(videoId: String): String {
        val candidates = audioCandidates(videoId)
        return candidates
            .sortedWith(
                compareByDescending<AudioStream> { it.format?.mimeType == "audio/mp4" }
                    .thenByDescending { it.averageBitrate },
            )
            .firstOrNull()
            ?.content
            ?: throw IOException("Tidak ada audio stream untuk $videoId")
    }

    /**
     * Picks an audio stream close to the requested quality. Downloading a
     * 128 kbps file is much faster and smaller than grabbing the highest
     * bitrate stream for every song.
     */
    fun resolveDownloadUrl(videoId: String, quality: DownloadQuality): String {
        val candidates = audioCandidates(videoId)
        if (candidates.isEmpty()) throw IOException("Tidak ada audio stream untuk $videoId")

        if (quality == DownloadQuality.TERBAIK) {
            return candidates
                .sortedWith(
                    compareByDescending<AudioStream> {
                        it.format?.mimeType == "audio/mp4"
                    }.thenByDescending { it.averageBitrate },
                )
                .first()
                .content
        }

        val target = quality.targetBitrate
        return candidates
            .sortedWith(
                compareBy<AudioStream> {
                    val bitrate = it.averageBitrate.takeIf { value -> value > 0 } ?: target
                    abs(bitrate - target)
                }.thenBy { it.format?.mimeType != "audio/mp4" },
            )
            .first()
            .content
    }

    private fun audioCandidates(videoId: String): List<AudioStream> {
        val handler = service.streamLHFactory.fromId(videoId)
        val extractor = service.getStreamExtractor(handler)
        extractor.fetchPage()
        return extractor.audioStreams
            .filter { stream -> stream.isUrl && stream.content.startsWith("http") }
    }
}

private fun List<Image>.bestImageUrl(): String? =
    maxByOrNull { it.height }?.url

private fun ChannelInfoItem.toSummary(): ArtistSummary? {
    if (url.isBlank()) return null
    return ArtistSummary(
        id = url,
        name = name,
        thumbnailUrl = thumbnails.bestImageUrl(),
        subscriberCount = subscriberCount,
        description = description,
    )
}

private fun PlaylistInfoItem.toSummary(): PlaylistSummary? {
    if (url.isBlank()) return null
    return PlaylistSummary(
        id = url,
        name = name,
        uploader = uploaderName?.takeIf { it.isNotBlank() },
        thumbnailUrl = thumbnails.bestImageUrl(),
        trackCount = streamCount,
    )
}

private const val MAX_SUGGESTIONS = 8
private const val MAX_ARTIST_RESULTS = 12
private const val MAX_PLAYLIST_RESULTS = 12
private const val MAX_PLAYLIST_PAGES = 6
private const val MAX_PLAYLIST_TRACKS = 300

private fun StreamInfoItem.toTrack(): Track? {
    val videoId = runCatching {
        YoutubeStreamLinkHandlerFactory.getInstance().getId(url)
    }.getOrNull() ?: return null

    val thumbnail = thumbnails.maxByOrNull { it.height }?.url
    return Track(
        id = videoId,
        title = name,
        artist = uploaderName?.takeIf { it.isNotBlank() } ?: "Artis tidak diketahui",
        durationMs = if (duration > 0) duration * 1000 else 0L,
        thumbnailUrl = thumbnail,
    )
}
