package com.dufimep.horizon.ui.components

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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dufimep.horizon.R
import com.dufimep.horizon.data.Track
import com.dufimep.horizon.data.lyrics.LyricLine
import com.dufimep.horizon.data.lyrics.Lyrics
import com.dufimep.horizon.settings.LyricsLanguage
import com.dufimep.horizon.ui.theme.HorizonGradients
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
    translationLanguage: LyricsLanguage,
    showOriginal: Boolean,
    showRomanization: Boolean,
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
    val readyLyrics = (state as? LyricsUiState.Ready)?.lyrics
    val sourceLine = readyLyrics?.let { lyrics ->
        buildList {
            add(lyrics.source)
            lyrics.languageLabel?.let(::add)
            if (lyrics.machineTranslated) {
                add(
                    stringResource(
                        R.string.b_lyrics_translated_to,
                        translationLanguage.label,
                    ),
                )
            }
        }.joinToString(" · ")
    }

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
                    sourceLine?.let { line ->
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = line,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.78f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                SheetCircleButton(
                    icon = Icons.Rounded.Close,
                    description = stringResource(R.string.b_lyrics_close),
                    onClick = onClose,
                )
            }

            Spacer(Modifier.height(14.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = stringResource(R.string.b_lyrics_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = SheetInk,
                )
                Spacer(Modifier.width(10.dp))
                if (state is LyricsUiState.Ready && state.lyrics.synced) {
                    SyncBadge()
                }
                Spacer(Modifier.weight(1f))
                if (state is LyricsUiState.Ready && state.lyrics.synced) {
                    Text(
                        text = stringResource(R.string.b_lyrics_tap_to_jump),
                        style = MaterialTheme.typography.labelSmall,
                        color = SheetMuted.copy(alpha = 0.6f),
                    )
                }
            }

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
                            translationLanguage = translationLanguage,
                            showOriginal = showOriginal,
                            showRomanization = showRomanization,
                            onSeek = onSeek,
                        )
                    } else {
                        PlainLyrics(
                            lyrics = state.lyrics,
                            translationLanguage = translationLanguage,
                            showOriginal = showOriginal,
                            showRomanization = showRomanization,
                        )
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

            if (readyLyrics?.translationFailed == true) {
                Text(
                    text = stringResource(R.string.b_lyrics_translation_unavailable),
                    style = MaterialTheme.typography.labelSmall,
                    color = SheetMuted.copy(alpha = 0.75f),
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(bottom = 4.dp),
                )
            }

            Text(
                text = when {
                    readyLyrics != null ->
                        stringResource(R.string.b_lyrics_source, readyLyrics.source)
                    else -> stringResource(R.string.b_lyrics_community)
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
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(HorizonGradients.forId(track.id))),
    )
    if (!track.thumbnailUrl.isNullOrBlank()) {
        HighResImage(
            url = track.thumbnailUrl,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            preferHighRes = true,
        )
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to Color(0xCC08080D),
                    0.32f to Color(0xB30B0B12),
                    0.62f to Color(0xE60C0C12),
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
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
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
            text = stringResource(R.string.b_lyrics_synced_badge),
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
    translationLanguage: LyricsLanguage,
    showOriginal: Boolean,
    showRomanization: Boolean,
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
                val (primary, secondary) = lyricDisplayTexts(
                    line = line,
                    translationLanguage = translationLanguage,
                    showOriginal = showOriginal,
                    showRomanization = showRomanization,
                )
                LyricLineItem(
                    text = primary,
                    secondary = secondary,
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
    secondary: String?,
    active: Boolean,
    onClick: () -> Unit,
) {
    val emphasis by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(durationMillis = 280),
        label = "lyricEmphasis",
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .graphicsLayer {
                alpha = 0.42f + 0.58f * emphasis
            }
            .padding(vertical = 7.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .padding(top = 5.dp)
                .width(3.dp)
                .height(20.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.9f * emphasis),
                ),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = text,
                textAlign = TextAlign.Start,
                style = if (active) {
                    MaterialTheme.typography.headlineSmall
                } else {
                    MaterialTheme.typography.titleLarge
                },
                fontWeight = if (active) FontWeight.Bold else FontWeight.SemiBold,
                color = if (active) {
                    Color.White
                } else {
                    Color.White.copy(alpha = 0.78f)
                },
            )
            secondary?.let { line ->
                Spacer(Modifier.height(2.dp))
                Text(
                    text = line,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SheetMuted.copy(alpha = if (active) 0.92f else 0.6f),
                )
            }
        }
    }
}

private fun lyricDisplayTexts(
    line: LyricLine,
    translationLanguage: LyricsLanguage,
    showOriginal: Boolean,
    showRomanization: Boolean,
): Pair<String, String?> {
    val translated = translationLanguage != LyricsLanguage.ORIGINAL &&
        !line.translation.isNullOrBlank()
    val primary = if (translated && !showOriginal) {
        line.translation!!
    } else {
        line.text
    }
    val secondary = buildList {
        if (translated && showOriginal) line.translation?.let(::add)
        if (showRomanization) line.romanization?.let(::add)
    }.joinToString(" · ").takeIf { it.isNotBlank() }
    return primary to secondary
}

@Composable
private fun PlainLyrics(
    lyrics: Lyrics,
    translationLanguage: LyricsLanguage,
    showOriginal: Boolean,
    showRomanization: Boolean,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 16.dp, bottom = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        itemsIndexed(
            items = lyrics.lines,
            key = { index, _ -> index },
        ) { _, line ->
            val (primary, secondary) = lyricDisplayTexts(
                line = line,
                translationLanguage = translationLanguage,
                showOriginal = showOriginal,
                showRomanization = showRomanization,
            )
            Column {
                Text(
                    text = primary,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.82f),
                )
                secondary?.let { extra ->
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = extra,
                        style = MaterialTheme.typography.bodySmall,
                        color = SheetMuted.copy(alpha = 0.7f),
                    )
                }
            }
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
                text = stringResource(R.string.b_lyrics_loading),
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
                text = stringResource(R.string.b_lyrics_unavailable),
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
                Text(stringResource(R.string.b_retry))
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
                description = stringResource(R.string.b_player_previous),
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
                description = stringResource(R.string.b_player_next),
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
                contentDescription = stringResource(
                    if (isPlaying) R.string.b_player_pause else R.string.b_player_play,
                ),
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(31.dp),
            )
        }
    }
}
