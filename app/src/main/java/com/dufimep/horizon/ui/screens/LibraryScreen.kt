package com.dufimep.horizon.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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

private enum class LibraryTab(val label: String) {
    FAVORITES("Favorit"),
    PLAYLISTS("Playlist"),
    HISTORY("Riwayat"),
}

@Composable
fun LibraryScreen(
    libraryRepository: LibraryRepository,
    currentTrackId: String?,
    onOpenSearch: () -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onOpenPlaylist: (String) -> Unit,
) {
    val favorites by libraryRepository.favorites.collectAsStateWithLifecycle()
    val playlists by libraryRepository.playlists.collectAsStateWithLifecycle()
    val history by libraryRepository.history.collectAsStateWithLifecycle()

    var selectedTabName by rememberSaveable { mutableStateOf(LibraryTab.FAVORITES.name) }
    val selectedTab = LibraryTab.entries.firstOrNull { it.name == selectedTabName }
        ?: LibraryTab.FAVORITES

    var showCreateDialog by remember { mutableStateOf(false) }
    var createName by remember { mutableStateOf("") }
    var renaming by remember { mutableStateOf<Playlist?>(null) }
    var renameText by remember { mutableStateOf("") }
    var deleting by remember { mutableStateOf<Playlist?>(null) }
    var showClearHistoryDialog by remember { mutableStateOf(false) }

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
                    text = "Koleksi",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Favorit, playlist, dan riwayatmu tersimpan di sini.",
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
                    onOpenSearch = onOpenSearch,
                )
            }

            item {
                Spacer(Modifier.height(20.dp))
                LibraryTabRow(
                    selected = selectedTab,
                    onSelect = { selectedTabName = it.name },
                )
            }

            when (selectedTab) {
                LibraryTab.FAVORITES -> favoriteItems(
                    favorites = favorites,
                    currentTrackId = currentTrackId,
                    libraryRepository = libraryRepository,
                    onPlayTracks = onPlayTracks,
                    onOpenSearch = onOpenSearch,
                )

                LibraryTab.PLAYLISTS -> playlistItems(
                    playlists = playlists,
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
                    history = history,
                    favoriteIds = favorites.map { it.id }.toSet(),
                    currentTrackId = currentTrackId,
                    libraryRepository = libraryRepository,
                    onPlayTracks = onPlayTracks,
                    onOpenSearch = onOpenSearch,
                    onClear = { showClearHistoryDialog = true },
                )
            }
        }
    }

    if (showCreateDialog) {
        PlaylistNameDialog(
            title = "Buat playlist",
            initial = createName,
            confirmLabel = "Buat",
            onDismiss = { showCreateDialog = false },
            onConfirm = { name ->
                showCreateDialog = false
                libraryRepository.createPlaylist(name)
            },
        )
    }

    renaming?.let { playlist ->
        PlaylistNameDialog(
            title = "Ubah nama playlist",
            initial = renameText,
            confirmLabel = "Simpan",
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
            title = { Text("Hapus playlist?") },
            text = { Text("\"${playlist.name}\" akan dihapus. Lagu di dalamnya tidak dihapus dari favorit.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleting = null
                        libraryRepository.deletePlaylist(playlist.id)
                    },
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }) {
                    Text("Batal")
                }
            },
        )
    }

    if (showClearHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showClearHistoryDialog = false },
            title = { Text("Hapus riwayat?") },
            text = { Text("Riwayat pendengaran akan dikosongkan. Favorit dan playlist tetap aman.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearHistoryDialog = false
                        libraryRepository.clearHistory()
                    },
                ) {
                    Text("Hapus", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearHistoryDialog = false }) {
                    Text("Batal")
                }
            },
        )
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.favoriteItems(
    favorites: List<Track>,
    currentTrackId: String?,
    libraryRepository: LibraryRepository,
    onPlayTracks: (List<Track>, Int) -> Unit,
    onOpenSearch: () -> Unit,
) {
    item {
        Spacer(Modifier.height(26.dp))
        SectionHeader(
            title = "Favorit",
            subtitle = if (favorites.isEmpty()) {
                "Belum ada lagu favorit"
            } else {
                "${favorites.size} lagu tersimpan"
            },
            actionLabel = if (favorites.isEmpty()) null else "Putar",
            onAction = if (favorites.isEmpty()) null else {
                { onPlayTracks(favorites, 0) }
            },
        )
        Spacer(Modifier.height(8.dp))
    }

    if (favorites.isEmpty()) {
        item {
            EmptyState(
                icon = Icons.Rounded.Favorite,
                title = "Belum ada favorit",
                body = "Ketuk ikon hati di pemutar atau di daftar lagu untuk menyimpannya di sini.",
                actionLabel = "Cari musik",
                onAction = onOpenSearch,
            )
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
    onOpenPlaylist: (String) -> Unit,
    onCreate: () -> Unit,
    onRename: (Playlist) -> Unit,
    onDelete: (Playlist) -> Unit,
) {
    item {
        Spacer(Modifier.height(26.dp))
        SectionHeader(
            title = "Playlist",
            subtitle = if (playlists.isEmpty()) {
                "Susun lagu sesuai suasana"
            } else {
                "${playlists.size} playlist"
            },
            actionLabel = "Buat",
            onAction = onCreate,
        )
        Spacer(Modifier.height(8.dp))
    }

    if (playlists.isEmpty()) {
        item {
            EmptyState(
                icon = Icons.Rounded.PlaylistPlay,
                title = "Belum ada playlist",
                body = "Buat playlist untuk mengelompokkan lagu favoritmu, lalu tambahkan dari pemutar.",
                actionLabel = "Buat playlist",
                onAction = onCreate,
            )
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
            title = "Riwayat",
            subtitle = if (history.isEmpty()) {
                "Belum ada lagu yang diputar"
            } else {
                "${history.size} lagu terakhir"
            },
            actionLabel = if (history.isEmpty()) null else "Hapus",
            onAction = if (history.isEmpty()) null else onClear,
        )
        Spacer(Modifier.height(8.dp))
    }

    if (history.isEmpty()) {
        item {
            EmptyState(
                icon = Icons.Rounded.History,
                title = "Riwayat masih kosong",
                body = "Lagu yang kamu putar akan tersimpan di sini, bahkan setelah aplikasi ditutup.",
                actionLabel = "Cari musik",
                onAction = onOpenSearch,
            )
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
                    text = tab.label,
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
                    text = "KOLEKSI PRIBADI",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.4.sp,
                    color = Color.White.copy(alpha = 0.82f),
                )
            }

            Spacer(Modifier.height(18.dp))

            Row(Modifier.fillMaxWidth()) {
                SummaryStat("Favorit", favoriteCount, Modifier.weight(1f))
                SummaryStat("Playlist", playlistCount, Modifier.weight(1f))
                SummaryStat("Riwayat", historyCount, Modifier.weight(1f))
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
                    text = "Cari lagu untuk menambah koleksi",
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
                text = "${playlist.tracks.size} lagu",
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
                    contentDescription = "Opsi playlist",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }
            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
            ) {
                DropdownMenuItem(
                    text = { Text("Ubah nama") },
                    leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                    onClick = {
                        menuOpen = false
                        onRename()
                    },
                )
                DropdownMenuItem(
                    text = { Text("Hapus playlist") },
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
            contentDescription = if (favorite) "Hapus dari favorit" else "Tambah ke favorit",
            tint = if (favorite) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
            },
            modifier = Modifier.size(20.dp),
        )
    }
}
