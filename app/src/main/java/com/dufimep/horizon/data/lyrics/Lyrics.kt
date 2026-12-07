package com.dufimep.horizon.data.lyrics

import java.util.Locale

data class LyricLine(
    val startMs: Long,
    val text: String,
)

data class Lyrics(
    val lines: List<LyricLine>,
    val synced: Boolean,
)

/**
 * Parses LRC text (the format used by LRCLIB) into timestamped lines.
 * Supports multiple timestamps per line, `[offset:...]`, and metadata tags.
 */
object LyricsParser {
    private val TIMESTAMP = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")
    private val OFFSET = Regex("""\[offset:([+-]?\d+)]""", RegexOption.IGNORE_CASE)

    fun parseLrc(raw: String): List<LyricLine> {
        if (raw.isBlank()) return emptyList()
        val offsetMs = OFFSET.find(raw)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
        val lines = mutableListOf<LyricLine>()

        raw.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            if (line.isEmpty()) return@forEach
            val stamps = TIMESTAMP.findAll(line).toList()
            if (stamps.isEmpty()) return@forEach
            val text = line.substring(stamps.last().range.last + 1).trim()
            if (text.isEmpty()) return@forEach

            stamps.forEach stamp@{ stamp ->
                val minutes = stamp.groupValues[1].toLongOrNull() ?: return@stamp
                val seconds = stamp.groupValues[2].toLongOrNull() ?: return@stamp
                val fraction = stamp.groupValues[3]
                val fractionMs = when (fraction.length) {
                    0 -> 0L
                    1 -> fraction.toLong() * 100L
                    2 -> fraction.toLong() * 10L
                    else -> fraction.take(3).toLong()
                }
                val start = (minutes * 60_000L + seconds * 1_000L + fractionMs + offsetMs)
                    .coerceAtLeast(0L)
                lines.add(LyricLine(startMs = start, text = text))
            }
        }

        return lines.sortedBy { it.startMs }
    }

    fun plainLines(raw: String): List<LyricLine> =
        raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .map { LyricLine(startMs = -1L, text = it) }
            .toList()

    /** Drops "(Official Video)", "- Topic", punctuation, and similar noise. */
    fun cleanTitle(raw: String): String {
        val cleaned = raw
            .replace(Regex("""\([^)]*\)"""), " ")
            .replace(Regex("""\[[^]]*]"""), " ")
            .replace(
                Regex(
                    """(?i)\s*[-–|]\s*(official|lyrics?|lirik|audio|video|music video|visualizer|mv)\b.*$""",
                ),
                " ",
            )
            .replace(Regex("""\s{2,}"""), " ")
            .trim()
        return cleaned.ifBlank { raw.trim() }
    }

    fun cleanArtist(raw: String): String =
        raw.replace(Regex("""(?i)\s*[-–]\s*topic$"""), "").trim()

    fun normalize(value: String): String =
        value.lowercase(Locale.ROOT)
            .replace(Regex("""\([^)]*\)"""), " ")
            .replace(Regex("""\[[^]]*]"""), " ")
            .replace(
                Regex(
                    """(?i)\b(official|video|audio|lyrics?|lirik|visualizer|remaster(?:ed)?|topic)\b""",
                ),
                " ",
            )
            .replace(Regex("""[^\p{L}\p{N}]+"""), " ")
            .trim()
}
