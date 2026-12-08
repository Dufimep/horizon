package com.dufimep.horizon.settings

/** Font choices for the whole app. Generic families need no extra download. */
enum class AppFont(val label: String) {
    JAKARTA("Jakarta"),
    SANS("Sans"),
    SERIF("Serif"),
    MONO("Mono"),
}

enum class AppTextSize(val label: String, val scale: Float) {
    SMALL("Kecil", 0.90f),
    NORMAL("Normal", 1.00f),
    LARGE("Besar", 1.10f),
    EXTRA("Ekstra", 1.20f),
}

/**
 * Accent palettes. Primary and container colours are defined for both light
 * and dark themes so text contrast stays readable.
 */
enum class AppAccent(
    val label: String,
    val lightPrimary: Long,
    val lightOnPrimary: Long,
    val lightContainer: Long,
    val lightOnContainer: Long,
    val darkPrimary: Long,
    val darkOnPrimary: Long,
    val darkContainer: Long,
    val darkOnContainer: Long,
) {
    VIOLET(
        label = "Violet",
        lightPrimary = 0xFF5B4FE8,
        lightOnPrimary = 0xFFFFFFFF,
        lightContainer = 0xFFE4DFFF,
        lightOnContainer = 0xFF17105E,
        darkPrimary = 0xFFC5C0FF,
        darkOnPrimary = 0xFF2A2278,
        darkContainer = 0xFF4136C9,
        darkOnContainer = 0xFFE4DFFF,
    ),
    OCEAN(
        label = "Laut",
        lightPrimary = 0xFF00658C,
        lightOnPrimary = 0xFFFFFFFF,
        lightContainer = 0xFFC9E9FF,
        lightOnContainer = 0xFF001E2D,
        darkPrimary = 0xFF8FD3FF,
        darkOnPrimary = 0xFF00344D,
        darkContainer = 0xFF005A80,
        darkOnContainer = 0xFFC9E9FF,
    ),
    SUNSET(
        label = "Senja",
        lightPrimary = 0xFFA63A12,
        lightOnPrimary = 0xFFFFFFFF,
        lightContainer = 0xFFFFDBD0,
        lightOnContainer = 0xFF380D00,
        darkPrimary = 0xFFFFB59A,
        darkOnPrimary = 0xFF571F0B,
        darkContainer = 0xFF7A2E13,
        darkOnContainer = 0xFFFFDBD0,
    ),
    MINT(
        label = "Mint",
        lightPrimary = 0xFF006B5B,
        lightOnPrimary = 0xFFFFFFFF,
        lightContainer = 0xFF9CF2E3,
        lightOnContainer = 0xFF00201B,
        darkPrimary = 0xFF7FE8D2,
        darkOnPrimary = 0xFF00382F,
        darkContainer = 0xFF005144,
        darkOnContainer = 0xFF9CF2E3,
    ),
    ROSE(
        label = "Mawar",
        lightPrimary = 0xFFA82B5A,
        lightOnPrimary = 0xFFFFFFFF,
        lightContainer = 0xFFFFDBE6,
        lightOnContainer = 0xFF3F0018,
        darkPrimary = 0xFFFFB1CB,
        darkOnPrimary = 0xFF4E0E2A,
        darkContainer = 0xFF6E2442,
        darkOnContainer = 0xFFFFDBE6,
    ),
}
