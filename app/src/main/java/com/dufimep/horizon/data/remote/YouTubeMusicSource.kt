package com.dufimep.horizon.data.remote

import com.dufimep.horizon.data.Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeStreamLinkHandlerFactory
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.io.IOException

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
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return@withContext emptyList()

        val handler = service.searchQHFactory.fromQuery(
            cleaned,
            listOf(YoutubeSearchQueryHandlerFactory.MUSIC_SONGS),
            "",
        )
        val extractor = service.getSearchExtractor(handler)
        extractor.fetchPage()
        extractor.initialPage.items.mapNotNull { item ->
            (item as? StreamInfoItem)?.toTrack()
        }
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
        val handler = service.streamLHFactory.fromId(videoId)
        val extractor = service.getStreamExtractor(handler)
        extractor.fetchPage()

        val candidates = extractor.audioStreams
            .filter { stream -> stream.isUrl && stream.content.startsWith("http") }
            .sortedWith(
                compareByDescending<AudioStream> { it.format?.mimeType == "audio/mp4" }
                    .thenByDescending { it.averageBitrate },
            )

        return candidates.firstOrNull()?.content
            ?: throw IOException("Tidak ada audio stream untuk $videoId")
    }
}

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
