package com.dufimep.horizon.data.lyrics

import java.util.Locale

data class LyricLine(
    val startMs: Long,
    val text: String,
    val translation: String? = null,
    val romanization: String? = null,
)

data class Lyrics(
    val lines: List<LyricLine>,
    val synced: Boolean,
    val languageCode: String? = null,
    val source: String = "LRCLIB",
    val providerTranslationLanguage: String? = null,
    val machineTranslated: Boolean = false,
    val translationFailed: Boolean = false,
) {
    val languageLabel: String?
        get() = LyricsLanguageDetector.label(languageCode)
}

/**
 * Lightweight script detection so the UI can show "Jepang", "Korea", etc. and
 * so we do not translate lyrics that are already in the target language.
 */
object LyricsLanguageDetector {
    private val INDONESIAN_WORDS = setOf(
        "yang", "dan", "aku", "kamu", "kau", "tidak", "tak", "cinta", "untuk",
        "dengan", "ini", "itu", "dari", "kita", "mereka", "sudah", "masih",
        "jangan", "bila", "karena", "saja", "bisa", "ingin", "hati", "di", "ke",
        "ku", "mu", "lah", "kah", "pun", "ada", "kau", "sayang", "rindu",
    )
    private val ENGLISH_WORDS = setOf(
        "the", "you", "and", "to", "of", "in", "is", "my", "i", "me", "we",
        "love", "dont", "can't", "cant", "never", "just", "be", "that", "it",
        "your", "with", "on", "for", "not", "all", "when", "so", "are", "was",
    )

    fun detect(raw: String): String? {
        val text = raw.lowercase(Locale.ROOT)
        if (text.isBlank()) return null
        val hangul = text.count { it in '\uAC00'..'\uD7A3' || it in '\u1100'..'\u11FF' }
        val kana = text.count { it in '\u3040'..'\u30FF' }
        val han = text.count { it in '\u4E00'..'\u9FFF' }
        val cyrillic = text.count { it in '\u0400'..'\u04FF' }
        val arabic = text.count { it in '\u0600'..'\u06FF' }
        val thai = text.count { it in '\u0E00'..'\u0E7F' }
        val devanagari = text.count { it in '\u0900'..'\u097F' }
        val hebrew = text.count { it in '\u0590'..'\u05FF' }
        val greek = text.count { it in '\u0370'..'\u03FF' }

        return when {
            hangul > 2 -> "ko"
            kana > 2 || (han > 2 && kana > 0) -> "ja"
            han > 4 -> "zh"
            cyrillic > 4 -> "ru"
            arabic > 4 -> "ar"
            thai > 4 -> "th"
            devanagari > 4 -> "hi"
            hebrew > 4 -> "he"
            greek > 4 -> "el"
            else -> detectLatin(text)
        }
    }

    private fun detectLatin(text: String): String? {
        val words = Regex("""[a-z']+""").findAll(text).map { it.value }.toList()
        if (words.isEmpty()) return null
        val indonesian = words.count { it in INDONESIAN_WORDS }
        val english = words.count { it in ENGLISH_WORDS }
        return when {
            indonesian >= 2 && indonesian > english -> "id"
            english >= 2 && english > indonesian -> "en"
            else -> null
        }
    }

    fun label(code: String?): String? = when (code) {
        "id" -> "Indonesia"
        "en" -> "Inggris"
        "ja" -> "Jepang"
        "ko" -> "Korea"
        "zh" -> "Mandarin"
        "ru" -> "Rusia"
        "ar" -> "Arab"
        "th" -> "Thailand"
        "hi" -> "Hindi"
        "he" -> "Ibrani"
        "el" -> "Yunani"
        else -> null
    }
}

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
