package com.dufimep.horizon.data.lyrics

import org.junit.Assert.assertEquals
import org.junit.Test

class LyricsParserTest {

    @Test
    fun parsesTimestampsAndFractionDigits() {
        val lines = LyricsParser.parseLrc(
            """
            [00:12.34]Satu
            [01:02.5]Dua
            [01:03.678]Tiga
            """.trimIndent(),
        )

        assertEquals(3, lines.size)
        assertEquals(12_340L, lines[0].startMs)
        assertEquals(62_500L, lines[1].startMs)
        assertEquals(63_678L, lines[2].startMs)
    }

    @Test
    fun appliesOffsetAndMultipleTimestamps() {
        val lines = LyricsParser.parseLrc(
            """
            [offset:-500]
            [00:01.00][00:02.00]Halo
            """.trimIndent(),
        )

        assertEquals(listOf(500L, 1_500L), lines.map { it.startMs })
        assertEquals(listOf("Halo", "Halo"), lines.map { it.text })
    }

    @Test
    fun sortsOutOfOrderLines() {
        val lines = LyricsParser.parseLrc("[00:20.00]Akhir\n[00:10.00]Awal")

        assertEquals(listOf("Awal", "Akhir"), lines.map { it.text })
    }

    @Test
    fun keepsPlainLyricsAsUnsyncedLines() {
        val lines = LyricsParser.plainLines("Baris satu\n\nBaris dua\n")

        assertEquals(2, lines.size)
        assertEquals(-1L, lines[0].startMs)
        assertEquals("Baris dua", lines[1].text)
    }

    @Test
    fun cleansNoisyTitlesAndArtists() {
        assertEquals("Monokrom", LyricsParser.cleanTitle("Monokrom (Official Video)"))
        assertEquals("Sialan", LyricsParser.cleanTitle("Sialan - Official Lyric Video"))
        assertEquals("Tulus", LyricsParser.cleanArtist("Tulus - Topic"))
        assertEquals("tulus", LyricsParser.normalize("Tulus - Topic"))
    }
}
