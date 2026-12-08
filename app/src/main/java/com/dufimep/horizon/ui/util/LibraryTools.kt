package com.dufimep.horizon.ui.util

import androidx.annotation.StringRes
import com.dufimep.horizon.R
import com.dufimep.horizon.data.DownloadEntry
import com.dufimep.horizon.data.Playlist
import com.dufimep.horizon.data.Track
import java.util.Locale

enum class LibrarySort(@StringRes val labelRes: Int) {
    RECENT(R.string.a_sort_recent),
    TITLE(R.string.a_sort_title),
    ARTIST(R.string.a_sort_artist),
    LARGEST(R.string.a_sort_largest),
}

fun filterTracks(tracks: List<Track>, query: String): List<Track> {
    val needle = query.trim().lowercase(Locale.ROOT)
    if (needle.isEmpty()) return tracks
    return tracks.filter { track ->
        track.title.lowercase(Locale.ROOT).contains(needle) ||
            track.artist.lowercase(Locale.ROOT).contains(needle)
    }
}

fun sortTracks(tracks: List<Track>, sort: LibrarySort): List<Track> = when (sort) {
    LibrarySort.RECENT -> tracks
    LibrarySort.TITLE -> tracks.sortedWith(
        compareBy(String.CASE_INSENSITIVE_ORDER) { it.title },
    )
    LibrarySort.ARTIST -> tracks.sortedWith(
        compareBy(
            { it.artist.lowercase(Locale.ROOT) },
            { it.title.lowercase(Locale.ROOT) },
        ),
    )
    LibrarySort.LARGEST -> tracks.sortedWith(
        compareBy(String.CASE_INSENSITIVE_ORDER) { it.title },
    )
}

fun filterPlaylists(playlists: List<Playlist>, query: String): List<Playlist> {
    val needle = query.trim().lowercase(Locale.ROOT)
    if (needle.isEmpty()) return playlists
    return playlists.filter { it.name.lowercase(Locale.ROOT).contains(needle) }
}

fun sortPlaylists(playlists: List<Playlist>, sort: LibrarySort): List<Playlist> = when (sort) {
    LibrarySort.TITLE, LibrarySort.LARGEST -> playlists.sortedWith(
        compareBy(String.CASE_INSENSITIVE_ORDER) { it.name },
    )
    LibrarySort.ARTIST, LibrarySort.RECENT -> playlists
}

fun filterDownloads(entries: List<DownloadEntry>, query: String): List<DownloadEntry> {
    val needle = query.trim().lowercase(Locale.ROOT)
    if (needle.isEmpty()) return entries
    return entries.filter { entry ->
        entry.track.title.lowercase(Locale.ROOT).contains(needle) ||
            entry.track.artist.lowercase(Locale.ROOT).contains(needle)
    }
}

fun sortDownloads(entries: List<DownloadEntry>, sort: LibrarySort): List<DownloadEntry> =
    when (sort) {
        LibrarySort.RECENT -> entries
        LibrarySort.TITLE -> entries.sortedWith(
            compareBy(String.CASE_INSENSITIVE_ORDER) { it.track.title },
        )
        LibrarySort.ARTIST -> entries.sortedWith(
            compareBy(
                { it.track.artist.lowercase(Locale.ROOT) },
                { it.track.title.lowercase(Locale.ROOT) },
            ),
        )
        LibrarySort.LARGEST -> entries.sortedByDescending { it.sizeBytes }
    }

fun sortsForPlaylists(): List<LibrarySort> =
    listOf(LibrarySort.RECENT, LibrarySort.TITLE)

fun sortsForTracks(): List<LibrarySort> =
    listOf(LibrarySort.RECENT, LibrarySort.TITLE, LibrarySort.ARTIST)

fun sortsForDownloads(): List<LibrarySort> =
    listOf(LibrarySort.RECENT, LibrarySort.TITLE, LibrarySort.LARGEST)
