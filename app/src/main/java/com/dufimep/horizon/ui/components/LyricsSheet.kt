package com.dufimep.horizon.ui.components

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.dufimep.horizon.data.Track
import com.dufimep.horizon.data.lyrics.Lyrics
import com.dufimep.horizon.ui.util.formatDuration

sealed interface LyricsUiState {
    object Loading : LyricsUiState
    data class Ready(val lyrics: Lyrics) : LyricsUiState
    data class Unavailable(val message: String) : LyricsUiState
}

private val SheetInk = Color(0xFFF6F3FF)
private val SheetMuted = Color(0xFFBEB7D4)

@Composable
fun LyricsSheet(
    track: Track,
    state: LyricsUiState,
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    isBuffering: Boolean,
    hasPrevious: Boolean,
    hasNext: Boolean,
    onSeek: (Long) -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onRetry: () -> Unit,
    onClose: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(0.94f)
            .background(Color(0xFF0D0D14)),
    ) {
        LyricsBackdrop(track = track)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 22.dp),
        ) {
            Spacer(Modifier.height(2.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Artwork(
                    url = track.thumbnailUrl,
                    modifier = Modifier.size(46.dp),
                    cornerRadius = 14.dp,
                    iconSize = 20.dp,
                    seedKey = track.id,
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = SheetInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = SheetMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(10.dp))
                SheetCircleButton(
                    icon = Icons.Rounded.Close,
                    description = "Tutup lirik",
                    onClick = onClose,
                )
            }

            Spacer(Modifier.height(20.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "Lirik",
                    style = MaterialTheme.typography.headlineLarge,
                    color = SheetInk,
                )
                Spacer(Modifier.weight(1f))
                if (state is LyricsUiState.Ready && state.lyrics.synced) {
                    SyncBadge()
                }
            }

            Spacer(Modifier.height(2.dp))

            Text(
                text = when {
                    state is LyricsUiState.Ready && state.lyrics.synced ->
                        "Ketuk baris untuk melompat ke bagian itu"
                    state is LyricsUiState.Ready -> "Lirik tanpa penanda waktu"
                    else -> "Lirik dari LRCLIB"
                },
                style = MaterialTheme.typography.bodySmall,
                color = SheetMuted.copy(alpha = 0.7f),
            )

            Spacer(Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                when (state) {
                    is LyricsUiState.Loading -> LyricsSkeleton()
                    is LyricsUiState.Unavailable -> LyricsUnavailable(
                        message = state.message,
                        onRetry = onRetry,
                    )
                    is LyricsUiState.Ready -> if (state.lyrics.synced) {
                        SyncedLyrics(
                            lyrics = state.lyrics,
                            positionMs = positionMs,
                            onSeek = onSeek,
                        )
                    } else {
                        PlainLyrics(lyrics = state.lyrics)
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            LyricsTransport(
                positionMs = positionMs,
                durationMs = durationMs,
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                hasPrevious = hasPrevious,
                hasNext = hasNext,
                onSeek = onSeek,
                onToggle = onToggle,
                onNext = onNext,
                onPrevious = onPrevious,
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = if (state is LyricsUiState.Ready) {
                    "Sumber lirik: LRCLIB"
                } else {
                    "Horizon · lirik komunitas"
                },
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 0.sp,
                color = SheetMuted.copy(alpha = 0.5f),
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )

            Spacer(Modifier.height(6.dp))
            Spacer(Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun LyricsBackdrop(track: Track) {
    val context = LocalContext.current
    if (!track.thumbnailUrl.isNullOrBlank()) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(track.thumbnailUrl)
                .crossfade(true)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .blur(72.dp)
                .graphicsLayer {
                    scaleX = 1.4f
                    scaleY = 1.4f
                    alpha = 0.6f
                },
        )
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to Color(0xA6111119),
                    0.36f to Color(0xE80F0F16),
                    0.72f to Color(0xFA0C0C12),
                    1f to Color(0xFF0A0A10),
                ),
            ),
    )
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        Color.Transparent,
                    ),
                    radius = 900f,
                ),
            ),
    )
}

@Composable
private fun SyncBadge() {
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f))
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), shape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = "TERSINKRON",
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 1.sp,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun SheetCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = SheetInk,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun SyncedLyrics(
    lyrics: Lyrics,
    positionMs: Long,
    onSeek: (Long) -> Unit,
) {
    val listState = rememberLazyListState()
    val activeIndex = lyrics.lines
        .indexOfLast { it.startMs <= positionMs }

    LaunchedEffect(activeIndex, lyrics.lines.size) {
        if (activeIndex < 0 || listState.isScrollInProgress) return@LaunchedEffect
        runCatching {
            listState.animateScrollToItem(activeIndex)
            val info = listState.layoutInfo.visibleItemsInfo
                .firstOrNull { it.index == activeIndex }
            if (info != null) {
                val viewportCenter = listState.layoutInfo.viewportSize.height / 2f
                val itemCenter = info.offset + info.size / 2f
                listState.animateScrollBy(itemCenter - viewportCenter)
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val topPad = maxHeight * 0.34f
        val bottomPad = maxHeight * 0.46f
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = topPad, bottom = bottomPad),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            itemsIndexed(
                items = lyrics.lines,
                key = { index, _ -> index },
            ) { index, line ->
                LyricLineItem(
                    text = line.text,
                    active = index == activeIndex,
                    onClick = { onSeek(line.startMs) },
                )
            }
        }
    }
}

@Composable
private fun LyricLineItem(
    text: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val emphasis by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(durationMillis = 280),
        label = "lyricEmphasis",
    )
    val scale = 0.94f + 0.06f * emphasis

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.11f * emphasis))
            .clickable(onClick = onClick)
            .animateContentSize()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .padding(horizontal = 12.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            textAlign = TextAlign.Center,
            style = if (active) {
                MaterialTheme.typography.headlineSmall
            } else {
                MaterialTheme.typography.titleMedium
            },
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            color = if (active) {
                MaterialTheme.colorScheme.primary
            } else {
                Color.White.copy(alpha = 0.36f + 0.20f * (1f - emphasis))
            },
        )
    }
}

@Composable
private fun PlainLyrics(lyrics: Lyrics) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        itemsIndexed(
            items = lyrics.lines,
            key = { index, _ -> index },
        ) { _, line ->
            Text(
                text = line.text,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White.copy(alpha = 0.82f),
            )
        }
    }
}

@Composable
private fun LyricsSkeleton() {
    val transition = rememberInfiniteTransition(label = "lyricsSkeleton")
    val pulse by transition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "lyricsSkeletonPulse",
    )

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val topPad = maxHeight * 0.22f
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = topPad),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            listOf(0.62f, 0.84f, 0.48f, 0.72f, 0.4f, 0.66f, 0.52f).forEach { widthFraction ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth(widthFraction)
                        .height(16.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(Color.White.copy(alpha = pulse * 0.42f)),
                )
                Spacer(Modifier.height(15.dp))
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Mencari lirik…",
                style = MaterialTheme.typography.bodySmall,
                color = SheetMuted.copy(alpha = 0.75f),
            )
        }
    }
}

@Composable
private fun LyricsUnavailable(
    message: String,
    onRetry: () -> Unit,
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                            ),
                        ),
                    )
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lyrics,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(Modifier.height(18.dp))
            Text(
                text = "Lirik belum tersedia",
                style = MaterialTheme.typography.titleMedium,
                color = SheetInk,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = SheetMuted.copy(alpha = 0.8f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(18.dp))
            Button(onClick = onRetry) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(17.dp),
                )
                Spacer(Modifier.width(7.dp))
                Text("Coba lagi")
            }
        }
    }
}

@Composable
private fun LyricsTransport(
    positionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    isBuffering: Boolean,
    hasPrevious: Boolean,
    hasNext: Boolean,
    onSeek: (Long) -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
) {
    val max = durationMs.coerceAtLeast(1L).toFloat()
    var dragMs by remember { mutableStateOf<Float?>(null) }
    val current = (dragMs ?: positionMs.toFloat()).coerceIn(0f, max)
    val remaining = (durationMs - current.toLong()).coerceAtLeast(0L)

    fun timeLabel(ms: Long): String = if (ms <= 0L) "0:00" else formatDuration(ms)

    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth()) {
            Text(
                text = timeLabel(current.toLong()),
                style = MaterialTheme.typography.labelSmall,
                color = SheetMuted.copy(alpha = 0.7f),
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "-${timeLabel(remaining)}",
                style = MaterialTheme.typography.labelSmall,
                color = SheetMuted.copy(alpha = 0.7f),
            )
        }

        Slider(
            value = current,
            onValueChange = { dragMs = it },
            onValueChangeFinished = {
                dragMs?.let { onSeek(it.toLong()) }
                dragMs = null
            },
            valueRange = 0f..max,
            colors = SliderDefaults.colors(
                thumbColor = SheetInk,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = Color.White.copy(alpha = 0.16f),
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TransportIconButton(
                icon = Icons.Rounded.SkipPrevious,
                description = "Sebelumnya",
                enabled = hasPrevious,
                onClick = onPrevious,
            )
            PlayToggleButton(
                isPlaying = isPlaying,
                isBuffering = isBuffering,
                onClick = onToggle,
            )
            TransportIconButton(
                icon = Icons.Rounded.SkipNext,
                description = "Berikutnya",
                enabled = hasNext,
                onClick = onNext,
            )
        }
    }
}

@Composable
private fun TransportIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (enabled) SheetInk.copy(alpha = 0.85f) else SheetInk.copy(alpha = 0.25f),
            modifier = Modifier.size(28.dp),
        )
    }
}

@Composable
private fun PlayToggleButton(
    isPlaying: Boolean,
    isBuffering: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(58.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (isBuffering) {
            CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                strokeWidth = 2.4.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        } else {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = if (isPlaying) "Jeda" else "Putar",
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(31.dp),
            )
        }
    }
}
