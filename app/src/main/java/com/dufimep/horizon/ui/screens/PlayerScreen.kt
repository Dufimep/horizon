package com.dufimep.horizon.ui.screens

import android.app.Activity
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Radio
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import com.dufimep.horizon.R
import com.dufimep.horizon.data.DownloadRepository
import com.dufimep.horizon.data.LibraryRepository
import com.dufimep.horizon.data.Track
import com.dufimep.horizon.data.lyrics.LyricsRepository
import com.dufimep.horizon.data.lyrics.LyricsResult
import com.dufimep.horizon.playback.PlayerUiState
import com.dufimep.horizon.playback.QueueEntry
import com.dufimep.horizon.settings.LyricsLanguage
import com.dufimep.horizon.settings.SettingsRepository
import com.dufimep.horizon.ui.components.Artwork
import com.dufimep.horizon.ui.components.EqualizerBars
import com.dufimep.horizon.ui.components.HighResImage
import com.dufimep.horizon.ui.components.LyricsSheet
import com.dufimep.horizon.ui.components.LyricsUiState
import com.dufimep.horizon.ui.components.PlaylistNameDialog
import com.dufimep.horizon.ui.components.pressScale
import com.dufimep.horizon.ui.theme.HorizonDarkColors
import com.dufimep.horizon.ui.theme.HorizonGradients
import com.dufimep.horizon.ui.util.formatBytes
import com.dufimep.horizon.ui.util.formatDuration
import com.dufimep.horizon.ui.util.formatSpeed

private val PlayerInk = Color(0xFFF7F4FF)
private val PlayerMuted = Color(0xFFC9C2DE)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerScreen(
    state: PlayerUiState,
    libraryRepository: LibraryRepository,
    lyricsRepository: LyricsRepository,
    downloadRepository: DownloadRepository,
    settingsRepository: SettingsRepository,
    onBack: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onShuffle: (Boolean) -> Unit,
    onRepeat: () -> Unit,
    onPlayAt: (Int) -> Unit,
    onAutoplay: (Boolean) -> Unit,
    onStartSleepTimer: (Int) -> Unit,
    onCancelSleepTimer: () -> Unit,
) {
    val track = state.currentTrack
    val context = LocalContext.current
    val view = LocalView.current
    val window = (view.context as? Activity)?.window
    val backgroundIsDark = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var showQueue by remember { mutableStateOf(false) }
    var showSleep by remember { mutableStateOf(false) }
    var showLyrics by remember { mutableStateOf(false) }
    var showPlaylistPicker by remember { mutableStateOf(false) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var showRemoveDownload by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val favorites by libraryRepository.favorites.collectAsStateWithLifecycle()
    val playlists by libraryRepository.playlists.collectAsStateWithLifecycle()
    val downloads by downloadRepository.downloads.collectAsStateWithLifecycle()
    val activeDownloads by downloadRepository.active.collectAsStateWithLifecycle()
    val queuedIds by downloadRepository.queuedIds.collectAsStateWithLifecycle()
    val downloadError by downloadRepository.error.collectAsStateWithLifecycle()
    val lyricsLanguage by settingsRepository.lyricsLanguage.collectAsStateWithLifecycle(
        initialValue = LyricsLanguage.ORIGINAL,
    )
    val lyricsShowOriginal by settingsRepository.lyricsShowOriginal.collectAsStateWithLifecycle(
        initialValue = true,
    )
    val lyricsRomanize by settingsRepository.lyricsRomanize.collectAsStateWithLifecycle(
        initialValue = false,
    )
    val lyricsAutoFetch by settingsRepository.lyricsAutoFetch.collectAsStateWithLifecycle(
        initialValue = true,
    )
    val isFavorite = track != null && favorites.any { it.id == track.id }
    val downloadEntry = track?.let { current -> downloads.firstOrNull { it.track.id == current.id } }
    val trackDownloadProgress = activeDownloads.firstOrNull { it.trackId == track?.id }
    val isQueued = track != null && track.id in queuedIds

    LaunchedEffect(downloadError) {
        val message = downloadError ?: return@LaunchedEffect
        Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        downloadRepository.clearError()
    }

    var lyricsState by remember(track?.id) {
        mutableStateOf<LyricsUiState>(LyricsUiState.Loading)
    }
    var lyricsAttempt by remember(track?.id) { mutableIntStateOf(0) }

    LaunchedEffect(track?.id, lyricsAttempt, lyricsLanguage) {
        val current = track ?: return@LaunchedEffect
        lyricsState = LyricsUiState.Loading
        lyricsState = when (val result = lyricsRepository.load(current, lyricsLanguage)) {
            is LyricsResult.Found -> LyricsUiState.Ready(result.lyrics)
            LyricsResult.NotFound -> LyricsUiState.Unavailable(
                context.getString(R.string.b_player_lyrics_missing_db),
            )
            is LyricsResult.Error -> LyricsUiState.Unavailable(result.message)
        }
    }

    LaunchedEffect(state.currentIndex, state.queue, lyricsAutoFetch, lyricsLanguage) {
        if (!lyricsAutoFetch) return@LaunchedEffect
        val upcoming = state.queue
            .drop(state.currentIndex + 1)
            .take(2)
            .map { entry ->
                Track(
                    id = entry.mediaId,
                    title = entry.title,
                    artist = entry.artist,
                    durationMs = 0L,
                    thumbnailUrl = entry.artworkUrl,
                )
            }
        upcoming.forEach { upcomingTrack ->
            lyricsRepository.prefetch(upcomingTrack)
        }
    }

    DisposableEffect(window) {
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = false
            controller.isAppearanceLightNavigationBars = false
        }
        onDispose {
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !backgroundIsDark
                controller.isAppearanceLightNavigationBars = !backgroundIsDark
            }
        }
    }

    fun shareTrack(track: Track) {
        val link = "https://music.youtube.com/watch?v=${track.id}"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, track.title)
            putExtra(
                Intent.EXTRA_TEXT,
                "${track.title} — ${track.artist}\n$link\n\n" +
                    context.getString(R.string.b_player_share_footer),
            )
        }
        runCatching {
            context.startActivity(
                Intent.createChooser(
                    intent,
                    context.getString(R.string.b_player_share_chooser),
                ),
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF07070B)),
    ) {
        if (track != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.linearGradient(HorizonGradients.forId(track.id))),
            )
            HighResImage(
                url = track.thumbnailUrl,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                preferHighRes = true,
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.58f),
                            0.22f to Color.Black.copy(alpha = 0.12f),
                            0.44f to Color.Black.copy(alpha = 0.08f),
                            0.62f to Color.Black.copy(alpha = 0.42f),
                            0.80f to Color.Black.copy(alpha = 0.82f),
                            1f to Color(0xFF08080D),
                        ),
                    ),
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.linearGradient(
                            0f to Color.Transparent,
                            0.55f to Color.Transparent,
                            1f to Color(0xFF07070B).copy(alpha = 0.35f),
                        ),
                    ),
            )
        }

        if (track == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(24.dp),
            ) {
                GlassCircleButton(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    description = stringResource(R.string.b_close),
                    onClick = onBack,
                )
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.b_player_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = PlayerMuted,
                    )
                }
            }
            return@Box
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp),
        ) {
            PlayerTopBar(
                onBack = onBack,
                onQueue = { showQueue = true },
            )

            Spacer(Modifier.weight(1f))

            LyricsPreview(
                state = lyricsState,
                positionMs = state.positionMs,
                translationLanguage = lyricsLanguage,
                onClick = { showLyrics = true },
            )

            Spacer(Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.headlineLarge,
                        color = PlayerInk,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodyLarge,
                        color = PlayerMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                PlayerIconButton(
                    icon = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                    description = stringResource(
                        if (isFavorite) {
                            R.string.b_player_remove_favorite
                        } else {
                            R.string.b_player_add_favorite
                        },
                    ),
                    active = isFavorite,
                    onClick = { libraryRepository.toggleFavorite(track) },
                )
                PlayerIconButton(
                    icon = Icons.Rounded.PlaylistAdd,
                    description = stringResource(R.string.b_player_add_to_playlist),
                    onClick = { showPlaylistPicker = true },
                )
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                EqualizerBars(
                    playing = state.isPlaying,
                    color = PlayerInk.copy(alpha = 0.8f),
                    modifier = Modifier.size(width = 16.dp, height = 13.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = buildString {
                        append(
                            when {
                                trackDownloadProgress != null -> {
                                    val fraction = trackDownloadProgress.fraction
                                    val speed = formatSpeed(trackDownloadProgress.bytesPerSecond)
                                    when {
                                        fraction != null && speed.isNotEmpty() ->
                                            stringResource(
                                                R.string.b_player_downloading_percent_speed,
                                                (fraction * 100f).toInt(),
                                                speed,
                                            )
                                        fraction != null ->
                                            stringResource(
                                                R.string.b_player_downloading_percent,
                                                (fraction * 100f).toInt(),
                                            )
                                        speed.isNotEmpty() ->
                                            stringResource(R.string.b_player_downloading_speed, speed)
                                        else ->
                                            stringResource(R.string.b_player_downloading)
                                    }
                                }
                                downloadEntry != null ->
                                    stringResource(
                                        R.string.b_player_saved_offline,
                                        formatBytes(downloadEntry.sizeBytes),
                                    )
                                isQueued -> stringResource(R.string.b_player_waiting_download)
                                else -> stringResource(R.string.b_player_streaming)
                            },
                        )
                        state.sleepTimerRemainingMs?.let {
                            append(" · ")
                            append(
                                stringResource(
                                    R.string.b_player_sleep_remaining,
                                    formatDuration(it),
                                ),
                            )
                        }
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = PlayerMuted.copy(alpha = 0.72f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(10.dp))
                RadioChip(
                    enabled = state.autoplayEnabled,
                    loading = state.radioLoading,
                    onToggle = { onAutoplay(!state.autoplayEnabled) },
                )
            }

            Spacer(Modifier.height(8.dp))

            if (state.error != null) {
                Text(
                    text = stringResource(R.string.b_player_audio_error),
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFFFB4AB),
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            }

            ImmersiveSeekBar(
                positionMs = state.positionMs,
                durationMs = state.durationMs,
                onSeek = onSeek,
            )

            Spacer(Modifier.height(14.dp))

            MinimalControls(
                state = state,
                onToggle = onToggle,
                onNext = onNext,
                onPrevious = onPrevious,
                onShuffle = onShuffle,
                onRepeat = onRepeat,
            )

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                PlayerIconButton(
                    icon = Icons.Rounded.Lyrics,
                    description = stringResource(R.string.b_player_lyrics_description),
                    active = lyricsState is LyricsUiState.Ready,
                    onClick = { showLyrics = true },
                )
                PlayerIconButton(
                    icon = Icons.Rounded.Schedule,
                    description = stringResource(R.string.b_player_sleep_timer_description),
                    active = state.sleepTimerRemainingMs != null,
                    onClick = { showSleep = true },
                )
                PlayerIconButton(
                    icon = Icons.Rounded.Share,
                    description = stringResource(R.string.b_player_share),
                    onClick = { shareTrack(track) },
                )
                PlayerIconButton(
                    icon = when {
                        downloadEntry != null -> Icons.Rounded.DownloadDone
                        isQueued -> Icons.Rounded.Schedule
                        else -> Icons.Rounded.Download
                    },
                    description = stringResource(
                        when {
                            trackDownloadProgress != null -> R.string.b_player_cancel_download
                            downloadEntry != null -> R.string.b_player_remove_download
                            else -> R.string.b_player_download_offline
                        },
                    ),
                    active = downloadEntry != null,
                    activeColor = Color(0xFF7BE0B0),
                    progress = trackDownloadProgress?.fraction,
                    indeterminate = trackDownloadProgress != null &&
                        trackDownloadProgress.fraction == null,
                    onClick = {
                        when {
                            trackDownloadProgress != null -> downloadRepository.cancel(track.id)
                            downloadEntry != null -> showRemoveDownload = true
                            else -> downloadRepository.enqueue(track)
                        }
                    },
                )
            }

            Spacer(Modifier.height(10.dp))
        }
    }

    if (showQueue) {
        ModalBottomSheet(
            onDismissRequest = { showQueue = false },
            sheetState = sheetState,
            containerColor = Color(0xFF17171F),
        ) {
            MaterialTheme(colorScheme = HorizonDarkColors) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        EqualizerBars(
                            playing = state.isPlaying,
                            color = HorizonDarkColors.primary,
                            modifier = Modifier.size(width = 20.dp, height = 18.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.b_player_queue_title),
                                style = MaterialTheme.typography.headlineSmall,
                            )
                            Text(
                                text = stringResource(
                                    R.string.b_player_queue_count,
                                    state.queue.size,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .pressScale { onAutoplay(!state.autoplayEnabled) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Radio,
                            contentDescription = null,
                            tint = if (state.autoplayEnabled) {
                                Color(0xFF34D399)
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(9.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.b_settings_auto_radio),
                                style = MaterialTheme.typography.titleSmall,
                            )
                            Text(
                                text = if (state.radioLoading) {
                                    stringResource(R.string.b_player_radio_searching)
                                } else {
                                    stringResource(R.string.b_player_radio_continue)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = state.autoplayEnabled,
                            onCheckedChange = onAutoplay,
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    if (state.queue.isEmpty()) {
                        Text(
                            text = stringResource(R.string.b_player_queue_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 440.dp),
                            contentPadding = PaddingValues(bottom = 24.dp),
                        ) {
                            itemsIndexed(
                                items = state.queue,
                                key = { index, entry -> "${entry.mediaId}-$index" },
                            ) { index, entry ->
                                QueueRow(
                                    entry = entry,
                                    isCurrent = index == state.currentIndex,
                                    onClick = {
                                        onPlayAt(index)
                                        showQueue = false
                                    },
                                )
                            }
                        }
                    }

                    Spacer(Modifier.navigationBarsPadding())
                }
            }
        }
    }

    if (showSleep) {
        SleepTimerSheet(
            remainingMs = state.sleepTimerRemainingMs,
            onStart = { minutes ->
                onStartSleepTimer(minutes)
                showSleep = false
            },
            onCancel = {
                onCancelSleepTimer()
                showSleep = false
            },
            onDismiss = { showSleep = false },
        )
    }

    if (showPlaylistPicker && track != null) {
        ModalBottomSheet(
            onDismissRequest = { showPlaylistPicker = false },
            sheetState = sheetState,
            containerColor = Color(0xFF17171F),
        ) {
            MaterialTheme(colorScheme = HorizonDarkColors) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp),
                ) {
                    Text(
                        text = stringResource(R.string.b_player_add_to_playlist),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(Modifier.height(16.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f))
                            .pressScale {
                                showPlaylistPicker = false
                                showCreatePlaylist = true
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.b_player_new_playlist),
                            style = MaterialTheme.typography.titleSmall,
                        )
                    }

                    if (playlists.isEmpty()) {
                        Text(
                            text = stringResource(R.string.b_player_no_playlists),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 18.dp),
                        )
                    } else {
                        Spacer(Modifier.height(6.dp))
                        LazyColumn(
                            modifier = Modifier.heightIn(max = 340.dp),
                            contentPadding = PaddingValues(vertical = 4.dp),
                        ) {
                            items(
                                items = playlists,
                                key = { it.id },
                            ) { playlist ->
                                val contains = playlist.tracks.any { it.id == track.id }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .pressScale {
                                            if (!contains) {
                                                libraryRepository.addToPlaylist(playlist.id, track)
                                                Toast.makeText(
                                                    context,
                                                    context.getString(
                                                        R.string.b_player_added_to_playlist,
                                                        playlist.name,
                                                    ),
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                                showPlaylistPicker = false
                                            }
                                        }
                                        .padding(horizontal = 6.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    HorizonGradients.forId(playlist.id),
                                                ),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlaylistPlay,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            text = playlist.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.b_player_playlist_song_count,
                                                playlist.tracks.size,
                                            ),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Icon(
                                        imageVector = if (contains) {
                                            Icons.Rounded.Check
                                        } else {
                                            Icons.Rounded.Add
                                        },
                                        contentDescription = null,
                                        tint = if (contains) {
                                            Color(0xFF9CF1C8)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))
                    Spacer(Modifier.navigationBarsPadding())
                }
            }
        }
    }

    if (showCreatePlaylist && track != null) {
        MaterialTheme(colorScheme = HorizonDarkColors) {
            PlaylistNameDialog(
                title = stringResource(R.string.b_player_new_playlist),
                initial = "",
                confirmLabel = stringResource(R.string.b_player_create_playlist),
                onDismiss = { showCreatePlaylist = false },
                onConfirm = { name ->
                    showCreatePlaylist = false
                    val playlist = libraryRepository.createPlaylist(name)
                    libraryRepository.addToPlaylist(playlist.id, track)
                    Toast.makeText(
                        context,
                        context.getString(
                            R.string.b_player_added_to_playlist,
                            playlist.name,
                        ),
                        Toast.LENGTH_SHORT,
                    ).show()
                },
            )
        }
    }

    if (showRemoveDownload && track != null) {
        MaterialTheme(colorScheme = HorizonDarkColors) {
            AlertDialog(
                onDismissRequest = { showRemoveDownload = false },
                title = { Text(stringResource(R.string.b_player_remove_download_title)) },
                text = {
                    Text(
                        stringResource(
                            R.string.b_player_remove_download_body,
                            track.title,
                        ),
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showRemoveDownload = false
                            downloadRepository.remove(track.id)
                        },
                    ) {
                        Text(
                            text = stringResource(R.string.b_delete),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showRemoveDownload = false }) {
                        Text(stringResource(R.string.b_cancel))
                    }
                },
            )
        }
    }

    if (showLyrics && track != null) {
        ModalBottomSheet(
            onDismissRequest = { showLyrics = false },
            sheetState = sheetState,
            containerColor = Color(0xFF17171F),
        ) {
            MaterialTheme(colorScheme = HorizonDarkColors) {
                LyricsSheet(
                    track = track,
                    state = lyricsState,
                    translationLanguage = lyricsLanguage,
                    showOriginal = lyricsShowOriginal,
                    showRomanization = lyricsRomanize,
                    positionMs = state.positionMs,
                    durationMs = state.durationMs,
                    isPlaying = state.isPlaying,
                    isBuffering = state.isBuffering,
                    hasPrevious = state.hasPrevious,
                    hasNext = state.hasNext,
                    onSeek = onSeek,
                    onToggle = onToggle,
                    onNext = onNext,
                    onPrevious = onPrevious,
                    onRetry = { lyricsAttempt++ },
                    onClose = { showLyrics = false },
                )
            }
        }
    }
}

@Composable
private fun PlayerTopBar(
    onBack: () -> Unit,
    onQueue: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GlassCircleButton(
            icon = Icons.Rounded.KeyboardArrowDown,
            description = stringResource(R.string.b_close),
            onClick = onBack,
        )

        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.b_player_now_playing),
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 1.8.sp,
                color = PlayerMuted.copy(alpha = 0.85f),
            )
            Text(
                text = "Horizon",
                style = MaterialTheme.typography.labelSmall,
                color = PlayerInk.copy(alpha = 0.55f),
            )
        }

        GlassCircleButton(
            icon = Icons.Rounded.QueueMusic,
            description = stringResource(R.string.b_player_queue_title),
            onClick = onQueue,
        )
    }
}

@Composable
private fun LyricsPreview(
    state: LyricsUiState,
    positionMs: Long,
    translationLanguage: LyricsLanguage,
    onClick: () -> Unit,
) {
    val label: String
    val line: String
    when (state) {
        is LyricsUiState.Loading -> {
            label = stringResource(R.string.b_player_lyrics_label)
            line = stringResource(R.string.b_player_lyrics_loading)
        }
        is LyricsUiState.Unavailable -> {
            label = stringResource(R.string.b_player_lyrics_label)
            line = stringResource(R.string.b_player_lyrics_unavailable_short)
        }
        is LyricsUiState.Ready -> {
            label = if (state.lyrics.synced) {
                stringResource(R.string.b_player_lyrics_synced_label)
            } else {
                stringResource(R.string.b_player_lyrics_label)
            }
            val activeLine = if (state.lyrics.synced) {
                val active = state.lyrics.lines
                    .indexOfLast { it.startMs <= positionMs }
                state.lyrics.lines.getOrNull(if (active >= 0) active else 0)
            } else {
                state.lyrics.lines.firstOrNull()
            }
            val translated = translationLanguage != LyricsLanguage.ORIGINAL &&
                !activeLine?.translation.isNullOrBlank()
            line = if (translated) {
                activeLine?.translation.orEmpty()
            } else {
                activeLine?.text.orEmpty()
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .pressScale(onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Lyrics,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f),
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 1.2.sp,
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.82f),
        )
        Spacer(Modifier.width(10.dp))
        Box(Modifier.weight(1f)) {
            Crossfade(
                targetState = line.ifBlank {
                    stringResource(R.string.b_player_lyrics_unavailable)
                },
                animationSpec = tween(durationMillis = 420),
                label = "lyricPreview",
            ) { preview ->
                Text(
                    text = preview,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PlayerInk.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(6.dp))
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = PlayerInk.copy(alpha = 0.45f),
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun ImmersiveSeekBar(
    positionMs: Long,
    durationMs: Long,
    onSeek: (Long) -> Unit,
) {
    val max = durationMs.coerceAtLeast(1L).toFloat()
    var dragMs by remember { mutableStateOf<Float?>(null) }
    val current = (dragMs ?: positionMs.toFloat()).coerceIn(0f, max)
    val fraction = current / max
    val remaining = (durationMs - current.toLong()).coerceAtLeast(0L)

    fun timeLabel(ms: Long): String = if (ms <= 0L) "0:00" else formatDuration(ms)

    Column {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .pointerInput(durationMs) {
                    fun fractionAt(x: Float): Float =
                        (x / size.width.toFloat()).coerceIn(0f, 1f)

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        dragMs = fractionAt(down.position.x) * max

                        var pressed = true
                        while (pressed) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            dragMs = fractionAt(change.position.x) * max
                            pressed = change.pressed
                            if (pressed) change.consume()
                        }

                        dragMs?.let { onSeek(it.toLong()) }
                        dragMs = null
                    }
                },
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp),
            ) {
                val cy = size.height / 2f
                val stroke = 3.dp.toPx()
                val thumbX = size.width * fraction

                drawLine(
                    color = Color.White.copy(alpha = 0.22f),
                    start = Offset(0f, cy),
                    end = Offset(size.width, cy),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round,
                )

                if (thumbX > 1f) {
                    drawLine(
                        color = Color.White.copy(alpha = 0.95f),
                        start = Offset(0f, cy),
                        end = Offset(thumbX, cy),
                        strokeWidth = stroke,
                        cap = StrokeCap.Round,
                    )
                }

                drawCircle(
                    color = Color.White,
                    radius = if (dragMs != null) 6.dp.toPx() else 5.dp.toPx(),
                    center = Offset(thumbX.coerceIn(0f, size.width), cy),
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = timeLabel(current.toLong()),
                style = MaterialTheme.typography.labelSmall,
                color = PlayerMuted.copy(alpha = 0.72f),
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "AAC · 128 kbps",
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 0.8.sp,
                color = PlayerInk.copy(alpha = 0.5f),
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "-${timeLabel(remaining)}",
                style = MaterialTheme.typography.labelSmall,
                color = PlayerMuted.copy(alpha = 0.72f),
            )
        }
    }
}

@Composable
private fun MinimalControls(
    state: PlayerUiState,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onShuffle: (Boolean) -> Unit,
    onRepeat: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BareIconButton(
            icon = Icons.Rounded.Shuffle,
            description = stringResource(R.string.b_player_shuffle),
            onClick = { onShuffle(!state.shuffle) },
            tint = if (state.shuffle) Color(0xFFC5C0FF) else PlayerMuted,
            size = 44.dp,
            iconSize = 21.dp,
        )

        BareIconButton(
            icon = Icons.Rounded.SkipPrevious,
            description = stringResource(R.string.b_player_previous),
            onClick = onPrevious,
            enabled = state.hasPrevious,
            tint = PlayerInk,
            size = 56.dp,
            iconSize = 34.dp,
        )

        PlayPauseButton(
            isPlaying = state.isPlaying,
            isBuffering = state.isBuffering,
            onClick = onToggle,
        )

        BareIconButton(
            icon = Icons.Rounded.SkipNext,
            description = stringResource(R.string.b_player_next),
            onClick = onNext,
            enabled = state.hasNext,
            tint = PlayerInk,
            size = 56.dp,
            iconSize = 34.dp,
        )

        BareIconButton(
            icon = if (state.repeatMode == Player.REPEAT_MODE_ONE) {
                Icons.Rounded.RepeatOne
            } else {
                Icons.Rounded.Repeat
            },
            description = stringResource(R.string.b_player_repeat),
            onClick = onRepeat,
            tint = if (state.repeatMode == Player.REPEAT_MODE_OFF) {
                PlayerMuted
            } else {
                Color(0xFFC5C0FF)
            },
            size = 44.dp,
            iconSize = 21.dp,
        )
    }
}

@Composable
private fun RadioChip(
    enabled: Boolean,
    loading: Boolean,
    onToggle: () -> Unit,
) {
    val activeColor = Color(0xFF34D399)
    val shape = RoundedCornerShape(50)
    Row(
        modifier = Modifier
            .clip(shape)
            .background(
                if (enabled) {
                    activeColor.copy(alpha = 0.12f)
                } else {
                    Color.White.copy(alpha = 0.06f)
                },
            )
            .border(
                width = 1.dp,
                color = if (enabled) {
                    activeColor.copy(alpha = 0.32f)
                } else {
                    Color.White.copy(alpha = 0.09f)
                },
                shape = shape,
            )
            .pressScale(onClick = onToggle)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(12.dp),
                strokeWidth = 1.6.dp,
                color = activeColor,
            )
        } else {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(
                        if (enabled) activeColor else PlayerMuted.copy(alpha = 0.45f),
                    ),
            )
        }
        Spacer(Modifier.width(7.dp))
        Icon(
            imageVector = Icons.Rounded.Radio,
            contentDescription = null,
            tint = if (enabled) activeColor else PlayerMuted.copy(alpha = 0.75f),
            modifier = Modifier.size(15.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = if (loading) {
                stringResource(R.string.b_player_radio_loading)
            } else {
                stringResource(R.string.b_player_radio)
            },
            style = MaterialTheme.typography.labelMedium,
            color = if (enabled) Color(0xFF9CF1C8) else PlayerInk.copy(alpha = 0.75f),
        )
        if (enabled && !loading) {
            Spacer(Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.b_player_active),
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 0.8.sp,
                color = activeColor,
            )
        }
    }
}

@Composable
private fun PlayPauseButton(
    isPlaying: Boolean,
    isBuffering: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(76.dp)
            .clip(CircleShape)
            .pressScale(pressedScale = 0.94f, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (isBuffering) {
            CircularProgressIndicator(
                modifier = Modifier.size(32.dp),
                strokeWidth = 2.6.dp,
                color = PlayerInk,
            )
        } else {
            Icon(
                imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDescription = stringResource(
                    if (isPlaying) R.string.b_player_pause else R.string.b_player_play,
                ),
                tint = PlayerInk,
                modifier = Modifier.size(58.dp),
            )
        }
    }
}

@Composable
private fun BareIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    tint: Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    size: Dp = 48.dp,
    iconSize: Dp = 24.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .pressScale(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (enabled) tint else tint.copy(alpha = 0.3f),
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun GlassCircleButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.30f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
            .pressScale(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = PlayerInk,
            modifier = Modifier.size(21.dp),
        )
    }
}

@Composable
private fun PlayerIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    progress: Float? = null,
    indeterminate: Boolean = false,
) {
    val tint = when {
        progress != null || indeterminate -> activeColor
        active -> activeColor
        else -> PlayerInk.copy(alpha = 0.82f)
    }
    Box(
        modifier = modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(
                if (active || progress != null || indeterminate) {
                    activeColor.copy(alpha = 0.14f)
                } else {
                    Color.Transparent
                },
            )
            .pressScale(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        when {
            progress != null -> CircularProgressIndicator(
                progress = { progress.coerceIn(0f, 1f) },
                modifier = Modifier.size(24.dp),
                color = activeColor,
                trackColor = Color.White.copy(alpha = 0.18f),
                strokeWidth = 2.4.dp,
            )
            indeterminate -> CircularProgressIndicator(
                modifier = Modifier.size(24.dp),
                color = activeColor,
                trackColor = Color.White.copy(alpha = 0.18f),
                strokeWidth = 2.4.dp,
            )
            else -> Icon(
                imageVector = icon,
                contentDescription = description,
                tint = tint,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun QueueRow(
    entry: QueueEntry,
    isCurrent: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .pressScale(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Artwork(
            url = entry.artworkUrl,
            modifier = Modifier.size(46.dp),
            cornerRadius = 13.dp,
            iconSize = 20.dp,
            seedKey = entry.mediaId,
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = entry.title.ifBlank {
                    stringResource(R.string.b_player_untitled)
                },
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (isCurrent) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
            )
            Text(
                text = entry.artist.ifBlank {
                    stringResource(R.string.b_player_unknown_artist)
                },
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (isCurrent) {
            EqualizerBars(
                playing = true,
                modifier = Modifier.size(width = 18.dp, height = 16.dp),
            )
        }
    }
}
