package com.dufimep.horizon.settings

/** Target language for lyric translation. ORIGINAL keeps the lyrics untouched. */
enum class LyricsLanguage(
    val label: String,
    val code: String?,
) {
    ORIGINAL("Asli", null),
    INDONESIAN("Indonesia", "id"),
    ENGLISH("English", "en"),
}

data class LyricsSettings(
    val language: LyricsLanguage = LyricsLanguage.ORIGINAL,
    val showOriginal: Boolean = true,
    val romanize: Boolean = false,
    val autoFetch: Boolean = true,
)
