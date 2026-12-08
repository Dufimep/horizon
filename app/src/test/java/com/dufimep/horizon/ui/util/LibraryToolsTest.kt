package com.dufimep.horizon.ui.util

import com.dufimep.horizon.data.DownloadEntry
import com.dufimep.horizon.data.Playlist
import com.dufimep.horizon.data.Track
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LibraryToolsTest {

    private val tulus = track("1", "Hati-Hati di Jalan", "Tulus")
    private val pamungkas = track("2", "To the Bone", "Pamungkas")
    private val bernadya = track("3", "Untungnya, Hidup Harus Tetap Berjalan", "Bernadya")

    @Test
    fun filtersTracksByTitleAndArtistIgnoringCase() {
        assertEquals(listOf(tulus), filterTracks(listOf(tulus, pamungkas, bernadya), "tulus"))
        assertEquals(listOf(pamungkas), filterTracks(listOf(tulus, pamungkas, bernadya), "BONE"))
        assertTrue(filterTracks(listOf(tulus, pamungkas, bernadya), "tidak ada").isEmpty())
    }

    @Test
    fun blankQueryKeepsEveryTrack() {
        val tracks = listOf(tulus, pamungkas, bernadya)
        assertEquals(tracks, filterTracks(tracks, "   "))
    }

    @Test
    fun sortsTracksByTitleAndArtist() {
        val titleSorted = sortTracks(listOf(tulus, pamungkas, bernadya), LibrarySort.TITLE)
        assertEquals(listOf(tulus, pamungkas, bernadya), titleSorted)

        val artistSorted = sortTracks(listOf(tulus, pamungkas, bernadya), LibrarySort.ARTIST)
        assertEquals(listOf(bernadya, pamungkas, tulus), artistSorted)
    }

    @Test
    fun recentSortKeepsOriginalOrder() {
        val tracks = listOf(bernadya, tulus, pamungkas)
        assertEquals(tracks, sortTracks(tracks, LibrarySort.RECENT))
        assertEquals(tracks, filterTracks(tracks, ""))
    }

    @Test
    fun filtersAndSortsPlaylists() {
        val chill = playlist("p1", "Chill Malam")
        val kerja = playlist("p2", "Fokus Kerja")
        val all = listOf(kerja, chill)

        assertEquals(listOf(chill), filterPlaylists(all, "malam"))
        assertEquals(listOf(chill, kerja), sortPlaylists(all, LibrarySort.TITLE))
    }

    @Test
    fun sortsDownloadsByLargestAndTitle() {
        val small = DownloadEntry(tulus, 1_000L, 1L)
        val large = DownloadEntry(pamungkas, 9_000L, 2L)
        val medium = DownloadEntry(bernadya, 5_000L, 3L)
        val entries = listOf(small, large, medium)

        assertEquals(
            listOf(large, medium, small),
            sortDownloads(entries, LibrarySort.LARGEST),
        )
        assertEquals(
            listOf(small, large, medium),
            sortDownloads(entries, LibrarySort.TITLE),
        )
    }

    private fun track(id: String, title: String, artist: String) = Track(
        id = id,
        title = title,
        artist = artist,
        durationMs = 180_000L,
        thumbnailUrl = null,
    )

    private fun playlist(id: String, name: String) = Playlist(
        id = id,
        name = name,
        tracks = emptyList(),
        createdAt = 0L,
    )
}
