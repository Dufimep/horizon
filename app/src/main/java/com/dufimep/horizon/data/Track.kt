package com.dufimep.horizon.data

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val durationMs: Long,
    val thumbnailUrl: String?,
) {
    val mediaUri: Uri
        get() = Uri.parse("horizon://track/$id")

    /** Uses a downloaded local file when present, otherwise the streaming resolver. */
    fun toMediaItem(localUri: Uri? = null): MediaItem = MediaItem.Builder()
        .setMediaId(id)
        .setUri(localUri ?: mediaUri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setArtworkUri(thumbnailUrl?.let(Uri::parse))
                .build(),
        )
        .build()
}
