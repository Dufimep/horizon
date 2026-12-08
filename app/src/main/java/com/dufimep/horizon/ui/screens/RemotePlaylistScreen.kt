package com.dufimep.horizon.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dufimep.horizon.R
import com.dufimep.horizon.data.LibraryRepository
import com.dufimep.horizon.data.Track
import com.dufimep.horizon.data.remote.RemotePlaylistDetail
import com.dufimep.horizon.data.remote.YouTubeMusicSource
import com.dufimep.horizon.ui.components.Artwork
import com.dufimep.horizon.ui.components.AuroraBackground
import com.dufimep.horizon.ui.components.EmptyState
import com.dufimep.horizon.ui.components.SectionHeader
import com.dufimep.horizon.ui.components.TrackRow
import com.dufimep.horizon.ui.theme.HorizonGradients
import com.dufimep.horizon.ui.util.formatDuration

@Composable
fun RemotePlaylistScreen(
    playlistUrl: String,
    musicSource: YouTubeMusicSource,
    libraryRepository: LibraryRepository,
    currentTrackId: String?,
    onBack: () -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onMessage: (String) -> Unit,
) {
    var detail by remember(playlistUrl) { mutableStateOf<RemotePlaylistDetail?>(null) }
    var isLoading by remember(playlistUrl) { mutableStateOf(true) }
    var error by remember(playlistUrl) { mutableStateOf<String?>(null) }
    var reloadKey by remember(playlistUrl) { mutableStateOf(0) }
    var savedPlaylistId by remember(playlistUrl) { mutableStateOf<String?>(null) }
    val context = LocalContext.current

    LaunchedEffect(playlistUrl, reloadKey) {
        isLoading = true
        error = null
        runCatching { musicSource.playlistDetail(playlistUrl) }
            .onSuccess { detail = it }
            .onFailure { error = it.message ?: context.getString(R.string.a_remote_playlist_load_error) }
        isLoading = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        AuroraBackground(colors = HorizonGradients.Ocean, intensity = 0.62f)

        when {
            detail != null -> {
                val playlist = detail ?: return@Box
                val totalDuration = playlist.tracks.sumOf { it.durationMs }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 4.dp,
                        bottom = 32.dp,
                    ),
                ) {
                    item {
                        TopBar(onBack = onBack)
                        Spacer(Modifier.height(10.dp))
                        PlaylistHeader(
                            playlist = playlist,
                            totalDurationMs = totalDuration,
                        )
                        Spacer(Modifier.height(20.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onPlayTracks(playlist.tracks, 0) },
                                enabled = playlist.tracks.isNotEmpty(),
                                shape = RoundedCornerShape(18.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(R.string.a_action_play_all))
                            }

                            if (savedPlaylistId == null) {
                                OutlinedButton(
                                    onClick = {
                                        val saved = libraryRepository.importPlaylist(
                                            name = playlist.name,
                                            tracks = playlist.tracks,
                                        )
                                        savedPlaylistId = saved.id
                                        onMessage(context.getString(R.string.a_remote_playlist_saved_message))
                                    },
                                    enabled = playlist.tracks.isNotEmpty(),
                                    shape = RoundedCornerShape(18.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlaylistAdd,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(stringResource(R.string.a_action_save))
                                }
                            } else {
                                Text(
                                    text = stringResource(R.string.a_remote_playlist_saved),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(vertical = 12.dp),
                                )
                            }
                        }
                        Spacer(Modifier.height(26.dp))
                        SectionHeader(
                            title = stringResource(R.string.a_section_songs),
                            subtitle = if (playlist.tracks.isEmpty()) {
                                stringResource(R.string.a_no_songs)
                            } else {
                                stringResource(R.string.a_playlist_song_count, playlist.tracks.size)
                            },
                        )
                        Spacer(Modifier.height(8.dp))
                    }

                    if (playlist.tracks.isEmpty()) {
                        item {
                            EmptyState(
                                icon = Icons.Rounded.PlaylistPlay,
                                title = stringResource(R.string.a_remote_playlist_empty_title),
                                body = stringResource(R.string.a_remote_playlist_empty_body),
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = playlist.tracks,
                            key = { _, track -> track.id },
                        ) { index, track ->
                            TrackRow(
                                track = track,
                                onClick = { onPlayTracks(playlist.tracks, index) },
                                isCurrent = track.id == currentTrackId,
                                index = index + 1,
                            )
                        }
                    }
                }
            }

            isLoading -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                ) {
                    TopBar(onBack = onBack)
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding(),
                ) {
                    TopBar(onBack = onBack)
                    EmptyState(
                        icon = Icons.Rounded.PlaylistPlay,
                        title = stringResource(R.string.a_remote_playlist_load_error),
                        body = error ?: stringResource(R.string.a_error_connection),
                        actionLabel = stringResource(R.string.a_action_retry),
                        onAction = { reloadKey += 1 },
                    )
                }
            }
        }
    }
}

@Composable
private fun TopBar(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack) {
            Icon(
                Icons.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.a_action_back),
            )
        }
    }
}

@Composable
private fun PlaylistHeader(
    playlist: RemotePlaylistDetail,
    totalDurationMs: Long,
) {
    val meta = buildList {
        playlist.uploader?.takeIf { it.isNotBlank() }?.let { add(it) }
        add(stringResource(R.string.a_playlist_song_count, playlist.tracks.size))
        if (totalDurationMs > 0L) add(formatDuration(totalDurationMs))
    }.joinToString(" · ")

    Row(verticalAlignment = Alignment.CenterVertically) {
        Artwork(
            url = playlist.thumbnailUrl,
            modifier = Modifier.size(108.dp),
            cornerRadius = 26.dp,
            iconSize = 38.dp,
            seedKey = playlist.id,
        )
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.a_media_playlist),
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 2.sp,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = playlist.name,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = meta,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
