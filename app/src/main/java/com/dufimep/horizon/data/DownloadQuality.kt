package com.dufimep.horizon.data

/**
 * Target bitrate for offline files. A lower target downloads faster and uses
 * less storage; "Terbaik" keeps the highest available audio stream.
 */
enum class DownloadQuality(
    val label: String,
    val description: String,
    val targetBitrate: Int,
) {
    HEMAT("Hemat data", "Sekitar 96 kbps", 96_000),
    SEIMBANG("Seimbang", "Sekitar 128 kbps", 128_000),
    TERBAIK("Terbaik", "Bitrate tertinggi yang tersedia", 256_000),
}
