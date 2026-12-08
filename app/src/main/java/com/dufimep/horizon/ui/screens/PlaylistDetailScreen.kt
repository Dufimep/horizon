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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dufimep.horizon.R
import com.dufimep.horizon.data.LibraryRepository
import com.dufimep.horizon.data.Track
import com.dufimep.horizon.ui.components.AuroraBackground
import com.dufimep.horizon.ui.components.EmptyState
import com.dufimep.horizon.ui.components.PlaylistNameDialog
import com.dufimep.horizon.ui.components.SectionHeader
import com.dufimep.horizon.ui.components.TrackRow
import com.dufimep.horizon.ui.components.pressScale
import com.dufimep.horizon.ui.theme.HorizonGradients
import com.dufimep.horizon.ui.util.formatDuration

@Composable
fun PlaylistDetailScreen(
    playlistId: String,
    libraryRepository: LibraryRepository,
    currentTrackId: String?,
    onBack: () -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
) {
    val playlists by libraryRepository.playlists.collectAsStateWithLifecycle()
    val playlist = playlists.firstOrNull { it.id == playlistId }

    var menuOpen by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        AuroraBackground(
            colors = HorizonGradients.Violet,
            intensity = 0.7f,
        )

        if (playlist == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(24.dp),
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        Icons.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.a_action_back),
                    )
                }
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.a_playlist_not_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            return@Box
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp),
        ) {
            item {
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
                    Spacer(Modifier.weight(1f))
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(
                                Icons.Rounded.MoreVert,
                                contentDescription = stringResource(R.string.a_playlist_options),
                            )
                        }
                        DropdownMenu(
                            expanded = menuOpen,
                            onDismissRequest = { menuOpen = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.a_action_rename)) },
                                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    renaming = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.a_action_delete_playlist)) },
                                leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
                                onClick = {
                                    menuOpen = false
                                    deleting = true
                                },
                            )
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(104.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(Brush.linearGradient(HorizonGradients.forId(playlist.id))),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlaylistPlay,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(46.dp),
                        )
                    }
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
                            text = if (playlist.tracks.isEmpty()) {
                                stringResource(R.string.a_no_songs)
                            } else {
                                stringResource(
                                    R.string.a_playlist_songs_meta,
                                    playlist.tracks.size,
                                    formatDuration(playlist.tracks.sumOf { it.durationMs }),
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                Button(
                    onClick = { onPlayTracks(playlist.tracks, 0) },
                    enabled = playlist.tracks.isNotEmpty(),
                    shape = RoundedCornerShape(18.dp),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.a_action_play_all))
                }

                Spacer(Modifier.height(26.dp))

                SectionHeader(
                    title = stringResource(R.string.a_section_songs),
                    subtitle = if (playlist.tracks.isEmpty()) {
                        stringResource(R.string.a_playlist_add_hint)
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
                        title = stringResource(R.string.a_playlist_empty_title),
                        body = stringResource(R.string.a_playlist_empty_body),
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
                        trailingContent = {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .pressScale {
                                        libraryRepository.removeFromPlaylist(playlist.id, track.id)
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.RemoveCircleOutline,
                                    contentDescription = stringResource(R.string.a_playlist_remove_track),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        },
                    )
                }
            }

            item {
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (renaming && playlist != null) {
        PlaylistNameDialog(
            title = stringResource(R.string.a_playlist_rename_title),
            initial = playlist.name,
            confirmLabel = stringResource(R.string.a_action_save),
            onDismiss = { renaming = false },
            onConfirm = { name ->
                renaming = false
                libraryRepository.renamePlaylist(playlist.id, name)
            },
        )
    }

    if (deleting && playlist != null) {
        AlertDialog(
            onDismissRequest = { deleting = false },
            title = { Text(stringResource(R.string.a_playlist_delete_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.a_playlist_delete_body_keep,
                        playlist.name,
                    ),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleting = false
                        libraryRepository.deletePlaylist(playlist.id)
                        onBack()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.a_action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = false }) {
                    Text(stringResource(R.string.a_action_cancel))
                }
            },
        )
    }
}
