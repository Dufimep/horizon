package com.dufimep.horizon.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.dufimep.horizon.ui.theme.HorizonGradients

/**
 * Soft animated aurora blobs. Drawn behind screen content; cheap enough to keep running
 * while scrolling because it is just a few radial gradients on a single canvas.
 */
@Composable
fun AuroraBackground(
    modifier: Modifier = Modifier,
    colors: List<Color> = HorizonGradients.Violet,
    intensity: Float = 1f,
) {
    val transition = rememberInfiniteTransition(label = "aurora")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "auroraDrift",
    )
    val drift2 by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 21000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "auroraDrift2",
    )

    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val top = colors.first()
        val bottom = colors.last()

        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    top.copy(alpha = 0.20f * intensity),
                    Color.Transparent,
                ),
                startY = 0f,
                endY = h * 0.62f,
            ),
        )

        val firstCenter = Offset(w * (0.16f + 0.12f * drift), h * (0.08f + 0.04f * drift))
        val firstRadius = w * 0.72f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(top.copy(alpha = 0.34f * intensity), Color.Transparent),
                center = firstCenter,
                radius = firstRadius,
            ),
            radius = firstRadius,
            center = firstCenter,
        )

        val secondCenter = Offset(w * (0.92f - 0.18f * drift2), h * (0.18f + 0.08f * drift2))
        val secondRadius = w * 0.62f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(bottom.copy(alpha = 0.30f * intensity), Color.Transparent),
                center = secondCenter,
                radius = secondRadius,
            ),
            radius = secondRadius,
            center = secondCenter,
        )

        val thirdCenter = Offset(w * (0.32f + 0.10f * drift), h * 0.02f)
        val thirdRadius = w * 0.45f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(bottom.copy(alpha = 0.18f * intensity), Color.Transparent),
                center = thirdCenter,
                radius = thirdRadius,
            ),
            radius = thirdRadius,
            center = thirdCenter,
        )
    }
}
