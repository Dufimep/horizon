package com.dufimep.horizon.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

val HorizonLightColors = lightColorScheme(
    primary = Color(0xFF5B4FE8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE4DFFF),
    onPrimaryContainer = Color(0xFF17105E),
    secondary = Color(0xFF5F5C71),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE5E0F9),
    onSecondaryContainer = Color(0xFF1B192B),
    tertiary = Color(0xFF00696D),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFF9CF1F5),
    onTertiaryContainer = Color(0xFF002021),
    background = Color(0xFFFBF8FF),
    onBackground = Color(0xFF1B1B21),
    surface = Color(0xFFFBF8FF),
    onSurface = Color(0xFF1B1B21),
    surfaceVariant = Color(0xFFE5E1EC),
    onSurfaceVariant = Color(0xFF47464F),
    outline = Color(0xFF787680),
    outlineVariant = Color(0xFFC9C5D0),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

val HorizonDarkColors = darkColorScheme(
    primary = Color(0xFFC5C0FF),
    onPrimary = Color(0xFF2A2278),
    primaryContainer = Color(0xFF4136C9),
    onPrimaryContainer = Color(0xFFE4DFFF),
    secondary = Color(0xFFC9C4DD),
    onSecondary = Color(0xFF302E42),
    secondaryContainer = Color(0xFF474559),
    onSecondaryContainer = Color(0xFFE5E0F9),
    tertiary = Color(0xFF80D4D8),
    onTertiary = Color(0xFF003739),
    tertiaryContainer = Color(0xFF004F52),
    onTertiaryContainer = Color(0xFF9CF1F5),
    background = Color(0xFF101015),
    onBackground = Color(0xFFE6E1E9),
    surface = Color(0xFF101015),
    onSurface = Color(0xFFE6E1E9),
    surfaceVariant = Color(0xFF47464F),
    onSurfaceVariant = Color(0xFFC9C5D0),
    outline = Color(0xFF928F99),
    outlineVariant = Color(0xFF47464F),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

/** Gradient sets used across cards, artwork placeholders and the player backdrop. */
object HorizonGradients {
    val Violet = listOf(Color(0xFF7C6CFF), Color(0xFFB388FF))
    val Sunset = listOf(Color(0xFFFF9A62), Color(0xFFFF5C8A))
    val Mint = listOf(Color(0xFF34E4D0), Color(0xFF12A594))
    val Ocean = listOf(Color(0xFF5AC8FA), Color(0xFF4C6FFF))
    val Rose = listOf(Color(0xFFFF8FB1), Color(0xFFC26BFF))
    val Night = listOf(Color(0xFF23233A), Color(0xFF111118))

    val All = listOf(Violet, Sunset, Mint, Ocean, Rose)

    fun forId(id: String): List<Color> =
        All[(id.hashCode() and Int.MAX_VALUE) % All.size]
}
