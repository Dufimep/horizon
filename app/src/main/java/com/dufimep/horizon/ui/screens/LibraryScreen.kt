package com.dufimep.horizon.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.dufimep.horizon.R
import com.dufimep.horizon.data.DownloadEntry
import com.dufimep.horizon.data.DownloadProgress
import com.dufimep.horizon.data.DownloadRepository
import com.dufimep.horizon.data.LibraryRepository
import com.dufimep.horizon.data.Playlist
import com.dufimep.horizon.data.Track
import com.dufimep.horizon.ui.components.AuroraBackground
import com.dufimep.horizon.ui.components.EmptyState
import com.dufimep.horizon.ui.components.PlaylistNameDialog
import com.dufimep.horizon.ui.components.SectionHeader
import com.dufimep.horizon.ui.components.TrackRow
import com.dufimep.horizon.ui.components.pressScale
import com.dufimep.horizon.ui.theme.HorizonGradients
import com.dufimep.horizon.ui.util.LibrarySort
import com.dufimep.horizon.ui.util.filterDownloads
import com.dufimep.horizon.ui.util.filterPlaylists
import com.dufimep.horizon.ui.util.filterTracks
import com.dufimep.horizon.ui.util.formatBytes
import com.dufimep.horizon.ui.util.formatEta
import com.dufimep.horizon.ui.util.formatSpeed
import com.dufimep.horizon.ui.util.sortDownloads
import com.dufimep.horizon.ui.util.sortPlaylists
import com.dufimep.horizon.ui.util.sortTracks
import com.dufimep.horizon.ui.util.sortsForDownloads
import com.dufimep.horizon.ui.util.sortsForPlaylists
import com.dufimep.horizon.ui.util.sortsForTracks

private enum class LibraryTab(@StringRes val labelRes: Int) {
    FAVORITES(R.string.a_tab_favorites),
    PLAYLISTS(R.string.a_tab_playlists),
    HISTORY(R.string.a_tab_history),
    DOWNLOADS(R.string.a_tab_downloads),
}

@Composable
fun LibraryScreen(
    libraryRepository: LibraryRepository,
    downloadRepository: DownloadRepository,
    currentTrackId: String?,
    onOpenSearch: () -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onOpenPlaylist: (String) -> Unit,
) {
    val favorites by libraryRepository.favorites.collectAsStateWithLifecycle()
    val playlists by libraryRepository.playlists.collectAsStateWithLifecycle()
    val history by libraryRepository.history.collectAsStateWithLifecycle()
    val downloads by downloadRepository.downloads.collectAsStateWithLifecycle()
    val activeDownloads by downloadRepository.active.collectAsStateWithLifecycle()
    val queuedIds by downloadRepository.queuedIds.collectAsStateWithLifecycle()
    val failedTracks by downloadRepository.failedTracks.collectAsStateWithLifecycle()
    val downloadsPaused by downloadRepository.paused.collectAsStateWithLifecycle()
    val downloadError by downloadRepository.error.collectAsStateWithLifecycle()

    var selectedTabName by rememberSaveable { mutableStateOf(LibraryTab.FAVORITES.name) }
    val selectedTab = LibraryTab.entries.firstOrNull { it.name == selectedTabName }
        ?: LibraryTab.FAVORITES

    var showCreateDialog by remember { mutableStateOf(false) }
    var createName by remember { mutableStateOf("") }
    var renaming by remember { mutableStateOf<Playlist?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<Playlist?>(null) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }
    var showClearDownloadsDialog by remember { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var sortName by rememberSaveable { mutableStateOf(LibrarySort.RECENT.name) }

    val availableSorts = when (selectedTab) {
        LibraryTab.PLAYLISTS -> sortsForPlaylists()
        LibraryTab.DOWNLOADS -> sortsForDownloads()
        else -> sortsForTracks()
    }
    val activeSort = LibrarySort.entries
        .firstOrNull { it.name == sortName && it in availableSorts }
        ?: LibrarySort.RECENT

    val visibleFavorites = remember(favorites, searchQuery, activeSort) {
        sortTracks(filterTracks(favorites, searchQuery), activeSort)
    }
    val visiblePlaylists = remember(playlists, searchQuery, activeSort) {
        sortPlaylists(filterPlaylists(playlists, searchQuery), activeSort)
    }
    val visibleHistory = remember(history, searchQuery, activeSort) {
        sortTracks(filterTracks(history, searchQuery), activeSort)
    }
    val visibleDownloads = remember(downloads, searchQuery, activeSort) {
        sortDownloads(filterDownloads(downloads, searchQuery), activeSort)
    }
    val favoriteIds = remember(favorites) { favorites.map { it.id }.toSet() }

    fun clearSearch() {
        searchQuery = ""
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        AuroraBackground(
            colors = HorizonGradients.Mint,
            intensity = 0.7f,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 32.dp),
        ) {
            item {
                Text(
                    text = stringResource(R.string.a_library_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.a_library_subtitle),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item {
                Spacer(Modifier.height(20.dp))
                SummaryCard(
                    favoriteCount = favorites.size,
                    playlistCount = playlists.size,
                    historyCount = history.size,
                    downloadCount = downloads.size,
                    onOpenSearch = onOpenSearch,
                )
            }

            item {
                Spacer(Modifier.height(20.dp))
                LibraryTabRow(
                    selected = selectedTab,
                    onSelect = { selectedTabName = it.name },
                )
                Spacer(Modifier.height(14.dp))
                LibrarySearchBar(
                    query = searchQuery,
                    onQueryChange = { searchQuery = it },
                    placeholder = when (selectedTab) {
                        LibraryTab.FAVORITES -> stringResource(R.string.a_library_search_favorites)
                        LibraryTab.PLAYLISTS -> stringResource(R.string.a_library_search_playlists)
                        LibraryTab.HISTORY -> stringResource(R.string.a_library_search_history)
                        LibraryTab.DOWNLOADS -> stringResource(R.string.a_library_search_downloads)
                    },
                    sort = activeSort,
                    sorts = availableSorts,
                    onSortChange = { sortName = it.name },
                )
            }

            when (selectedTab) {
                LibraryTab.FAVORITES -> favoriteItems(
                    favorites = visibleFavorites,
                    searchQuery = searchQuery,
                    onClearQuery = ::clearSearch,
                    currentTrackId = currentTrackId,
                    libraryRepository = libraryRepository,
                    onPlayTracks = onPlayTracks,
                    onOpenSearch = onOpenSearch,
                )

                LibraryTab.PLAYLISTS -> playlistItems(
                    playlists = visiblePlaylists,
                    searchQuery = searchQuery,
                    onClearQuery = ::clearSearch,
                    onOpenPlaylist = onOpenPlaylist,
                    onCreate = {
                        createName = ""
                        showCreateDialog = true
                    },
                    onRename = { playlist ->
                        renaming = playlist
                        renameText = playlist.name
                    },
                    onDelete = { deleting = it },
                )

                LibraryTab.HISTORY -> historyItems(
                    history = visibleHistory,
                    searchQuery = searchQuery,
                    onClearQuery = ::clearSearch,
                    favoriteIds = favoriteIds,
                    currentTrackId = currentTrackId,
                    libraryRepository = libraryRepository,
                    onPlayTracks = onPlayTracks,
                    onOpenSearch = onOpenSearch,
                    onClear = { showClearHistoryDialog = true },
                )

                LibraryTab.DOWNLOADS -> downloadItems(
                    downloads = visibleDownloads,
                    searchQuery = searchQuery,
                    onClearQuery = ::clearSearch,
                    active = activeDownloads,
                    queuedCount = queuedIds.size,
                    failed = failedTracks,
                    paused = downloadsPaused,
                    error = downloadError,
                    currentTrackId = currentTrackId,
                    onPlayTracks = onPlayTracks,
                    onOpenSearch = onOpenSearch,
                    onCancel = downloadRepository::cancel,
                    onRemove = downloadRepository::remove,
                    onClearAll = { showClearDownloadsDialog = true },
                    onPauseAll = downloadRepository::pauseAll,
                    onResumeAll = downloadRepository::resumeAll,
                    onRetry = downloadRepository::retry,
                    onDismissError = downloadRepository::clearError,
                )
            }
        }
    }

    if (showCreateDialog) {
        PlaylistNameDialog(
            title = stringResource(R.string.a_playlist_create_title),
            initial = createName,
            confirmLabel = stringResource(R.string.a_action_create),
            onDismiss = { showCreateDialog = false },
            onConfirm = { name ->
                showCreateDialog = false
                libraryRepository.createPlaylist(name)
            },
        )
    }

    renaming?.let { playlist ->
        PlaylistNameDialog(
            title = stringResource(R.string.a_playlist_rename_title),
            initial = renameText,
            confirmLabel = stringResource(R.string.a_action_save),
            onDismiss = { renaming = null },
            onConfirm = { name ->
                renaming = null
                libraryRepository.renamePlaylist(playlist.id, name)
            },
        )
    }

    deleting?.let { playlist ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text(stringResource(R.string.a_playlist_delete_title)) },
            text = {
                Text(
                    stringResource(R.string.a_playlist_delete_body, playlist.name),
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleting = null
                        libraryRepository.deletePlaylist(playlist.id)
                    },
                ) {
                    Text(stringResource(R.string.a_action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) {
                    Text(stringResource(R.string.a_action_cancel))
                }
            },
        )
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text(stringResource(R.string.a_history_clear_title)) },
            text = { Text(stringResource(R.string.a_history_clear_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearHistoryDialog = false
                        libraryRepository.clearHistory()
                    },
                ) {
                    Text(stringResource(R.string.a_action_delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) {
                    Text(stringResource(R.string.a_action_cancel))
                }
            },
        )
    }

    if (showClearDownloadsDialog) {
        AlertDialog(
            onDismissRequest = { showClearDownloadsDialog = false },
            title = { Text(stringResource(R.string.a_downloads_clear_title)) },
            text = { Text(stringResource(R.string.a_downloads_clear_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearDownloadsDialog = false
                        downloadRepository.clearAll()
                    },
                ) {
                    Text(stringResource(R.string.a_action_delete_all), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDownloadsDialog = false }) {
                    Text(stringResource(R.string.a_action_cancel))
                }
            },
        )
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.favoriteItems(
    favorites: List<Track>,
    searchQuery: String,
    onClearQuery: () -> Unit,
    currentTrackId: String?,
    libraryRepository: LibraryRepository,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onOpenSearch: () -> Unit,
) {
    item {
        Spacer(Modifier.height(26.dp))
        SectionHeader(
            title = stringResource(R.string.a_tab_favorites),
            subtitle = if (favorites.isEmpty()) {
                stringResource(R.string.a_library_favorites_empty_subtitle)
            } else {
                stringResource(R.string.a_library_favorites_count, favorites.size)
            },
            actionLabel = if (favorites.isEmpty()) {
                null
            } else {
                stringResource(R.string.a_action_play)
            },
            onAction = if (favorites.isEmpty()) null else {
                { onPlayTracks(favorites, 0) }
            },
        )
        Spacer(Modifier.height(8.dp))
    }

    if (favorites.isEmpty()) {
        item {
            if (searchQuery.isBlank()) {
                EmptyState(
                    icon = Icons.Rounded.Favorite,
                    title = stringResource(R.string.a_library_favorites_empty_title),
                    body = stringResource(R.string.a_library_favorites_empty_body),
                    actionLabel = stringResource(R.string.a_action_find_music),
                    onAction = onOpenSearch,
                )
            } else {
                NoResultsState(query = searchQuery, onClear = onClearQuery)
            }
        }
    } else {
        itemsIndexed(
            items = favorites,
            key = { _, track -> track.id },
        ) { index, track ->
            TrackRow(
                track = track,
                onClick = { onPlayTracks(favorites, index) },
                isCurrent = track.id == currentTrackId,
                index = index + 1,
                trailingContent = {
                    HeartButton(
                        favorite = true,
                        onClick = { libraryRepository.removeFavorite(track.id) },
                    )
                },
            )
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.playlistItems(
    playlists: List<Playlist>,
    searchQuery: String,
    onClearQuery: () -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onCreate: () -> Unit,
    onRename: (Playlist) -> Unit,
    onDelete: (Playlist) -> Unit,
) {
    item {
        Spacer(Modifier.height(26.dp))
        SectionHeader(
            title = stringResource(R.string.a_tab_playlists),
            subtitle = if (playlists.isEmpty()) {
                stringResource(R.string.a_library_playlists_empty_subtitle)
            } else {
                stringResource(R.string.a_library_playlists_count, playlists.size)
            },
            actionLabel = stringResource(R.string.a_action_create),
            onAction = onCreate,
        )
        Spacer(Modifier.height(8.dp))
    }

    if (playlists.isEmpty()) {
        item {
            if (searchQuery.isBlank()) {
                EmptyState(
                    icon = Icons.Rounded.PlaylistPlay,
                    title = stringResource(R.string.a_library_playlists_empty_title),
                    body = stringResource(R.string.a_library_playlists_empty_body),
                    actionLabel = stringResource(R.string.a_playlist_create_title),
                    onAction = onCreate,
                )
            } else {
                NoResultsState(query = searchQuery, onClear = onClearQuery)
            }
        }
    } else {
        items(
            items = playlists,
            key = { it.id },
        ) { playlist ->
            PlaylistRow(
                playlist = playlist,
                onClick = { onOpenPlaylist(playlist.id) },
                onRename = { onRename(playlist) },
                onDelete = { onDelete(playlist) },
            )
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.historyItems(
    history: List<Track>,
    searchQuery: String,
    onClearQuery: () -> Unit,
    favoriteIds: Set<String>,
    currentTrackId: String?,
    libraryRepository: LibraryRepository,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onOpenSearch: () -> Unit,
    onClear: () -> Unit,
) {
    item {
        Spacer(Modifier.height(26.dp))
        SectionHeader(
            title = stringResource(R.string.a_tab_history),
            subtitle = if (history.isEmpty()) {
                stringResource(R.string.a_library_history_empty_subtitle)
            } else {
                stringResource(R.string.a_library_history_count, history.size)
            },
            actionLabel = if (history.isEmpty()) {
                null
            } else {
                stringResource(R.string.a_action_delete)
            },
            onAction = if (history.isEmpty()) null else onClear,
        )
        Spacer(Modifier.height(8.dp))
    }

    if (history.isEmpty()) {
        item {
            if (searchQuery.isBlank()) {
                EmptyState(
                    icon = Icons.Rounded.History,
                    title = stringResource(R.string.a_library_history_empty_title),
                    body = stringResource(R.string.a_library_history_empty_body),
                    actionLabel = stringResource(R.string.a_action_find_music),
                    onAction = onOpenSearch,
                )
            } else {
                NoResultsState(query = searchQuery, onClear = onClearQuery)
            }
        }
    } else {
        itemsIndexed(
            items = history,
            key = { _, track -> track.id },
        ) { index, track ->
            TrackRow(
                track = track,
                onClick = { onPlayTracks(history, index) },
                isCurrent = track.id == currentTrackId,
                index = index + 1,
                trailingContent = {
                    HeartButton(
                        favorite = track.id in favoriteIds,
                        onClick = { libraryRepository.toggleFavorite(track) },
                    )
                },
            )
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.downloadItems(
    downloads: List<DownloadEntry>,
    searchQuery: String,
    onClearQuery: () -> Unit,
    active: List<DownloadProgress>,
    queuedCount: Int,
    failed: List<Track>,
    paused: Boolean,
    error: String?,
    currentTrackId: String?,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onOpenSearch: () -> Unit,
    onCancel: (String) -> Unit,
    onRemove: (String) -> Unit,
    onClearAll: () -> Unit,
    onPauseAll: () -> Unit,
    onResumeAll: () -> Unit,
    onRetry: (String) -> Unit,
    onDismissError: () -> Unit,
) {
    val tracks = downloads.map { it.track }
    val totalSize = downloads.sumOf { it.sizeBytes }
    val hasQueue = active.isNotEmpty() || queuedCount > 0

    item {
        Spacer(Modifier.height(26.dp))
        SectionHeader(
            title = stringResource(R.string.a_tab_downloads),
            subtitle = when {
                searchQuery.isNotBlank() ->
                    stringResource(
                        R.string.a_library_downloads_search_count,
                        downloads.size,
                        formatBytes(totalSize),
                    )
                downloads.isEmpty() && active.isEmpty() ->
                    stringResource(R.string.a_library_downloads_empty_subtitle)
                else -> stringResource(
                    R.string.a_library_downloads_count,
                    downloads.size,
                    formatBytes(totalSize),
                )
            },
            actionLabel = if (downloads.isEmpty()) {
                null
            } else {
                stringResource(R.string.a_action_play)
            },
            onAction = if (downloads.isEmpty()) null else {
                { onPlayTracks(tracks, 0) }
            },
        )
        if (downloads.isNotEmpty() || hasQueue) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (hasQueue) {
                    TextButton(onClick = if (paused) onResumeAll else onPauseAll) {
                        Icon(
                            imageVector = if (paused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (paused) {
                                stringResource(R.string.a_action_resume)
                            } else {
                                stringResource(R.string.a_action_pause)
                            },
                        )
                    }
                }
                if (downloads.isNotEmpty()) {
                    TextButton(onClick = onClearAll) {
                        Icon(
                            imageVector = Icons.Rounded.Delete,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.error,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.a_action_delete_all),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
    }

    active.forEach { progress ->
        item(key = "active-${progress.trackId}") {
            DownloadBanner(
                progress = progress,
                onCancel = { onCancel(progress.trackId) },
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    if (queuedCount > 0) {
        item {
            Text(
                text = if (paused) {
                    stringResource(R.string.a_library_downloads_queue_paused, queuedCount)
                } else {
                    stringResource(R.string.a_library_downloads_queue, queuedCount)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            )
            Spacer(Modifier.height(6.dp))
        }
    }

    if (failed.isNotEmpty()) {
        item {
            Text(
                text = stringResource(R.string.a_library_downloads_failed),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
            )
        }
        failed.forEach { track ->
            item(key = "failed-${track.id}") {
                FailedDownloadRow(
                    track = track,
                    onRetry = { onRetry(track.id) },
                )
            }
        }
        item { Spacer(Modifier.height(6.dp)) }
    }

    if (error != null) {
        item {
            DownloadErrorBanner(
                message = error,
                onDismiss = onDismissError,
            )
            Spacer(Modifier.height(10.dp))
        }
    }

    if (downloads.isEmpty()) {
        if (searchQuery.isNotBlank()) {
            item {
                NoResultsState(query = searchQuery, onClear = onClearQuery)
            }
        } else if (active.isEmpty() && queuedCount == 0 && failed.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Rounded.Download,
                    title = stringResource(R.string.a_library_downloads_empty_title),
                    body = stringResource(R.string.a_library_downloads_empty_body),
                    actionLabel = stringResource(R.string.a_action_find_music),
                    onAction = onOpenSearch,
                )
            }
        }
    } else {
        itemsIndexed(
            items = downloads,
            key = { _, entry -> entry.track.id },
        ) { index, entry ->
            TrackRow(
                track = entry.track,
                onClick = { onPlayTracks(tracks, index) },
                isCurrent = entry.track.id == currentTrackId,
                index = index + 1,
                trailingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = formatBytes(entry.sizeBytes),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        )
                        Spacer(Modifier.width(4.dp))
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .pressScale { onRemove(entry.track.id) },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.a_download_remove),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                },
            )
        }
    }
}

@Composable
private fun FailedDownloadRow(
    track: Track,
    onRetry: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.22f))
            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = track.artist,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        TextButton(onClick = onRetry) {
            Text(stringResource(R.string.a_action_retry))
        }
    }
}

@Composable
private fun DownloadBanner(
    progress: DownloadProgress,
    onCancel: () -> Unit,
) {
    val fraction = progress.fraction
    val speed = formatSpeed(progress.bytesPerSecond)
    val eta = progress.etaSeconds?.let(::formatEta).orEmpty()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f))
            .border(
                1.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.22f),
                RoundedCornerShape(20.dp),
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.a_library_downloading),
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    text = progress.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = if (fraction != null) {
                    "${(fraction * 100f).toInt()}%"
                } else {
                    "…"
                },
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .pressScale(onClick = onCancel),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.a_download_cancel),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        if (fraction != null) {
            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
            )
        } else {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(50)),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f),
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            val downloadedLabel = if (progress.total > 0L) {
                "${formatBytes(progress.downloaded)} / ${formatBytes(progress.total)}"
            } else {
                formatBytes(progress.downloaded)
            }
            Text(
                text = downloadedLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.weight(1f))
            val detail = listOfNotNull(
                speed.takeIf { it.isNotEmpty() },
                eta.takeIf { it.isNotEmpty() }?.let {
                    stringResource(R.string.a_library_downloads_remaining, it)
                },
            ).joinToString(" · ")
            if (detail.isNotEmpty()) {
                Text(
                    text = detail,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun DownloadErrorBanner(
    message: String,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(CircleShape)
                .pressScale(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = stringResource(R.string.a_action_close),
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(17.dp),
            )
        }
    }
}

@Composable
private fun LibrarySearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    sort: LibrarySort,
    sorts: List<LibrarySort>,
    onSortChange: (LibrarySort) -> Unit,
) {
    var sortOpen by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                RoundedCornerShape(18.dp),
            ),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 14.dp, end = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                modifier = Modifier.size(19.dp),
            )
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 10.dp, vertical = 14.dp)
                    .semantics { contentDescription = placeholder },
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(
                                    alpha = 0.7f,
                                ),
                            )
                        }
                        inner()
                    }
                },
            )
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.a_library_clear_search),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            Box {
                IconButton(onClick = { sortOpen = true }) {
                    Icon(
                        imageVector = Icons.Rounded.Sort,
                        contentDescription = "Urutkan",
                        tint = if (sort == LibrarySort.RECENT) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(20.dp),
                    )
                }
                DropdownMenu(
                    expanded = sortOpen,
                    onDismissRequest = { sortOpen = false },
                ) {
                    sorts.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(stringResource(option.labelRes)) },
                            onClick = {
                                onSortChange(option)
                                sortOpen = false
                            },
                            trailingIcon = {
                                if (option == sort) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(17.dp),
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NoResultsState(
    query: String,
    onClear: () -> Unit,
) {
    EmptyState(
        icon = Icons.Rounded.SearchOff,
        title = stringResource(R.string.a_library_no_results_title),
        body = stringResource(R.string.a_library_no_results_body, query),
        actionLabel = stringResource(R.string.a_library_clear_search),
        onAction = onClear,
    )
}

@Composable
private fun LibraryTabRow(
    selected: LibraryTab,
    onSelect: (LibraryTab) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(4.dp),
    ) {
        LibraryTab.entries.forEach { tab ->
            val isSelected = tab == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            Color.Transparent
                        },
                    )
                    .pressScale { onSelect(tab) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(tab.labelRes),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.onPrimary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
        }
    }
}

@Composable
private fun SummaryCard(
    favoriteCount: Int,
    playlistCount: Int,
    historyCount: Int,
    downloadCount: Int,
    onOpenSearch: () -> Unit,
) {
    val shape = RoundedCornerShape(28.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .pressScale(onClick = onOpenSearch),
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Brush.linearGradient(HorizonGradients.Violet)),
        )
        Canvas(Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.13f),
                radius = size.width * 0.4f,
                center = Offset(size.width * 0.98f, size.height * 0.0f),
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.07f),
                radius = size.width * 0.3f,
                center = Offset(size.width * 0.1f, size.height * 1.05f),
            )
        }

        Column(Modifier.padding(20.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f))
                        .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LibraryMusic,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = stringResource(R.string.a_library_summary_kicker),
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.4.sp,
                    color = Color.White.copy(alpha = 0.82f),
                )
            }

            Spacer(Modifier.height(18.dp))

            Row(Modifier.fillMaxWidth()) {
                SummaryStat(
                    stringResource(R.string.a_tab_favorites),
                    favoriteCount,
                    Modifier.weight(1f),
                )
                SummaryStat(
                    stringResource(R.string.a_tab_playlists),
                    playlistCount,
                    Modifier.weight(1f),
                )
                SummaryStat(
                    stringResource(R.string.a_tab_history),
                    historyCount,
                    Modifier.weight(1f),
                )
                SummaryStat(
                    stringResource(R.string.a_tab_downloads),
                    downloadCount,
                    Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(14.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.a_library_summary_cta),
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.9f),
                )
            }
        }
    }
}

@Composable
private fun SummaryStat(label: String, value: Int, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            text = value.toString(),
            style = MaterialTheme.typography.headlineSmall,
            color = Color.White,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.75f),
        )
    }
}

@Composable
private fun PlaylistRow(
    playlist: Playlist,
    onClick: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(20.dp)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .pressScale(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(Brush.linearGradient(HorizonGradients.forId(playlist.id))),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.PlaylistPlay,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp),
            )
        }

        Spacer(Modifier.width(13.dp))

        Column(Modifier.weight(1f)) {
            Text(
                text = playlist.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(
                    R.string.a_playlist_song_count,
                    playlist.tracks.size,
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Box {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .pressScale { menuOpen = true },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = stringResource(R.string.a_playlist_options),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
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
                        onRename()
                    },
                )
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.a_action_delete_playlist)) },
                    leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    },
                )
            }
        }
    }
}

@Composable
private fun HeartButton(
    favorite: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .pressScale(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = if (favorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
            contentDescription = stringResource(
                if (favorite) R.string.a_favorite_remove else R.string.a_favorite_add,
            ),
            tint = if (favorite) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            },
            modifier = Modifier.size(20.dp),
        )
    }
}
