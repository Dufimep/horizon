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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlaylistPlay
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dufimep.horizon.data.Track
import com.dufimep.horizon.ui.components.AuroraBackground
import com.dufimep.horizon.ui.components.EmptyState
import com.dufimep.horizon.ui.components.SectionHeader
import com.dufimep.horizon.ui.components.TrackRow
import com.dufimep.horizon.ui.components.pressScale
import com.dufimep.horizon.ui.theme.HorizonGradients
import com.dufimep.horizon.ui.util.formatDuration

private data class LibraryFeature(
    val title: String,
    val icon: ImageVector,
    val colors: List<Color>,
)

private val features = listOf(
    LibraryFeature("Favorit", Icons.Rounded.Favorite, HorizonGradients.Rose),
    LibraryFeature("Playlist", Icons.Rounded.PlaylistPlay, HorizonGradients.Violet),
    LibraryFeature("Unduhan", Icons.Rounded.Download, HorizonGradients.Mint),
)

@Composable
fun LibraryScreen(
    history: List<Track>,
    currentTrackId: String?,
    onOpenSearch: () -> Unit,
    onPlayHistory: (List<Track>, Int) -> Unit,
) {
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
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp),
        ) {
            item {
                Text(
                    text = "Koleksi",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "Semua yang kamu putar, dalam satu tempat.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item {
                Spacer(Modifier.height(20.dp))
                StatsCard(history = history, onOpenSearch = onOpenSearch)
            }

            item {
                Spacer(Modifier.height(24.dp))
                SectionHeader(
                    title = "Koleksi pribadi",
                    subtitle = "Segera hadir di pembaruan berikutnya",
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    features.forEach { feature ->
                        FeatureCard(
                            feature = feature,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(26.dp))
                SectionHeader(
                    title = "Riwayat",
                    subtitle = if (history.isEmpty()) {
                        "Belum ada lagu yang diputar"
                    } else {
                        "${history.size} lagu terakhir"
                    },
                )
                Spacer(Modifier.height(8.dp))
            }

            if (history.isEmpty()) {
                item {
                    EmptyState(
                        icon = Icons.Rounded.LibraryMusic,
                        title = "Masih kosong",
                        body = "Mulai putar satu lagu, riwayatnya akan tersimpan di sesi ini.",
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
                        onClick = { onPlayHistory(history, index) },
                        isCurrent = track.id == currentTrackId,
                        index = index + 1,
                    )
                }
            }

            item {
                Spacer(Modifier.height(24.dp))
                Text(
                    text = "Favorit, playlist, dan unduhan permanen hadir di v0.2.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
                )
            }
        }
    }
}

@Composable
private fun StatsCard(history: List<Track>, onOpenSearch: () -> Unit) {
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
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "RIWAYAT PENDENGARAN",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.4.sp,
                    color = Color.White.copy(alpha = 0.82f),
                )
            }

            Spacer(Modifier.height(16.dp))

            Text(
                text = history.size.toString(),
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
            )
            Text(
                text = if (history.isEmpty()) {
                    "Belum ada lagu diputar — ketuk untuk mulai."
                } else {
                    "lagu diputar · ${formatDuration(history.sumOf { it.durationMs })} total"
                },
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.8f),
            )

            if (history.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Tambah lagu baru",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.9f),
                    )
                }
            }
        }
    }
}

@Composable
private fun FeatureCard(feature: LibraryFeature, modifier: Modifier) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f), shape)
            .padding(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(feature.colors)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = feature.icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp),
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = feature.title,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                .padding(horizontal = 8.dp, vertical = 2.dp),
        ) {
            Text(
                text = "Segera",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
            )
        }
    }
}
