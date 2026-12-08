package com.dufimep.horizon.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.dufimep.horizon.settings.AppAccent
import com.dufimep.horizon.settings.AppFont
import com.dufimep.horizon.settings.AppTextSize
import com.dufimep.horizon.settings.ThemeMode

private val HorizonShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun HorizonTheme(
    themeMode: ThemeMode,
    appFont: AppFont = AppFont.JAKARTA,
    textSize: AppTextSize = AppTextSize.NORMAL,
    accent: AppAccent = AppAccent.VIOLET,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    val baseScheme = if (darkTheme) HorizonDarkColors else HorizonLightColors
    val colorScheme = baseScheme.withAccent(accent, darkTheme)

    val density = LocalDensity.current
    val scaledDensity = remember(density, textSize) {
        Density(
            density = density.density,
            fontScale = density.fontScale * textSize.scale,
        )
    }

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = horizonTypography(appFont.toFontFamily()),
            shapes = HorizonShapes,
            content = content,
        )
    }
}

private fun ColorScheme.withAccent(accent: AppAccent, dark: Boolean): ColorScheme {
    val primary = Color(if (dark) accent.darkPrimary else accent.lightPrimary)
    return copy(
        primary = primary,
        onPrimary = Color(if (dark) accent.darkOnPrimary else accent.lightOnPrimary),
        primaryContainer = Color(
            if (dark) accent.darkContainer else accent.lightContainer,
        ),
        onPrimaryContainer = Color(
            if (dark) accent.darkOnContainer else accent.lightOnContainer,
        ),
        surfaceTint = primary,
        inversePrimary = Color(
            if (dark) accent.lightPrimary else accent.darkPrimary,
        ),
    )
}
