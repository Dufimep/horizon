package com.dufimep.horizon.data.remote

import com.dufimep.horizon.data.Track

/** A channel/artist result from remote search. [id] is the channel URL. */
data class ArtistSummary(
    val id: String,
    val name: String,
    val thumbnailUrl: String?,
    val subscriberCount: Long = -1,
    val description: String? = null,
)

/** A public playlist result from remote search. [id] is the playlist URL. */
data class PlaylistSummary(
    val id: String,
    val name: String,
    val uploader: String?,
    val thumbnailUrl: String?,
    val trackCount: Long = -1,
)

data class ArtistDetail(
    val id: String,
    val name: String,
    val thumbnailUrl: String?,
    val bannerUrl: String?,
    val subscriberCount: Long,
    val description: String?,
    val tracks: List<Track>,
)

data class RemotePlaylistDetail(
    val id: String,
    val name: String,
    val uploader: String?,
    val thumbnailUrl: String?,
    val trackCount: Long,
    val tracks: List<Track>,
)

data class RemoteSearchResults(
    val songs: List<Track> = emptyList(),
    val artists: List<ArtistSummary> = emptyList(),
    val playlists: List<PlaylistSummary> = emptyList(),
) {
    val isEmpty: Boolean
        get() = songs.isEmpty() && artists.isEmpty() && playlists.isEmpty()
}
