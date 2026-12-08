package com.dufimep.horizon.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.dufimep.horizon.ui.theme.HorizonGradients

/**
 * YouTube only serves a handful of fixed thumbnail sizes. NewPipe sometimes hands back
 * the small 480px version, which looks soft when it fills the player. These candidates
 * start at 1280px and gracefully fall back until one loads.
 */
fun highResArtworkCandidates(url: String?, preferHighRes: Boolean = true): List<String> {
    if (url.isNullOrBlank()) return emptyList()
    val clean = url.substringBefore('?')
    val isYouTubeThumb = clean.contains("ytimg.com") || clean.contains("img.youtube.com")
    if (!isYouTubeThumb) return listOf(url)

    val base = clean.substringBeforeLast('/')
    val fileName = clean.substringAfterLast('/')
    val ext = fileName.substringAfterLast('.', "jpg").ifBlank { "jpg" }
    val originalStem = fileName.substringBeforeLast('.')
    val sizes = if (preferHighRes) {
        listOf("maxresdefault", "sddefault", "hq720", "hqdefault", "mqdefault")
    } else {
        listOf(originalStem, "hqdefault")
    }
    return sizes
        .distinct()
        .map { "$base/$it.$ext" }
}

@Composable
fun HighResImage(
    url: String?,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    contentScale: ContentScale = ContentScale.Crop,
    preferHighRes: Boolean = true,
    crossfadeMs: Int = 260,
    onAllFailed: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val candidates = remember(url, preferHighRes) {
        highResArtworkCandidates(url, preferHighRes)
    }
    var index by remember(url, preferHighRes) { mutableIntStateOf(0) }
    val current = candidates.getOrNull(index) ?: return

    AsyncImage(
        model = ImageRequest.Builder(context)
            .data(current)
            .crossfade(crossfadeMs)
            .build(),
        contentDescription = contentDescription,
        contentScale = contentScale,
        modifier = modifier,
        onError = {
            if (index < candidates.lastIndex) {
                index += 1
            } else {
                onAllFailed?.invoke()
            }
        },
    )
}

@Composable
fun Artwork(
    url: String?,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    iconSize: Dp = 24.dp,
    contentDescription: String? = null,
    seedKey: String? = null,
    preferHighRes: Boolean = false,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val palette = if (seedKey.isNullOrBlank()) {
        listOf(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.secondaryContainer,
        )
    } else {
        HorizonGradients.forId(seedKey)
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(Brush.linearGradient(palette))
            .border(1.dp, Color.White.copy(alpha = 0.12f), shape),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.10f),
                radius = size.minDimension * 0.46f,
                center = Offset(size.width * 0.12f, size.height * 0.16f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.07f),
                radius = size.minDimension * 0.34f,
                center = Offset(size.width * 0.9f, size.height * 0.86f),
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.06f),
                radius = size.minDimension * 0.5f,
                center = Offset(size.width * 0.78f, size.height * 0.08f),
            )
        }

        Icon(
            imageVector = Icons.Rounded.MusicNote,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.62f),
            modifier = Modifier.size(iconSize),
        )

        if (!url.isNullOrBlank()) {
            HighResImage(
                url = url,
                modifier = Modifier.fillMaxSize(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                preferHighRes = preferHighRes,
            )
        }
    }
}
