package com.dufimep.horizon.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dufimep.horizon.data.Track
import com.dufimep.horizon.data.remote.ArtistDetail
import com.dufimep.horizon.data.remote.YouTubeMusicSource
import com.dufimep.horizon.ui.components.Artwork
import com.dufimep.horizon.ui.components.AuroraBackground
import com.dufimep.horizon.ui.components.EmptyState
import com.dufimep.horizon.ui.components.SectionHeader
import com.dufimep.horizon.ui.components.TrackRow
import com.dufimep.horizon.ui.theme.HorizonGradients
import com.dufimep.horizon.ui.util.formatCompactCount

@Composable
fun ArtistScreen(
    channelUrl: String,
    musicSource: YouTubeMusicSource,
    currentTrackId: String?,
    onBack: () -> Unit,
    onPlayTracks: (List<Track>, Int) -> Unit,
) {
    var detail by remember(channelUrl) { mutableStateOf<ArtistDetail?>(null) }
    var isLoading by remember(channelUrl) { mutableStateOf(true) }
    var error by remember(channelUrl) { mutableStateOf<String?>(null) }
    var reloadKey by remember(channelUrl) { mutableStateOf(0) }

    LaunchedEffect(channelUrl, reloadKey) {
        isLoading = true
        error = null
        runCatching { musicSource.artistDetail(channelUrl) }
            .onSuccess { detail = it }
            .onFailure { error = it.message ?: "Gagal memuat artis" }
        isLoading = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        AuroraBackground(colors = HorizonGradients.Violet, intensity = 0.62f)

        when {
            detail != null -> {
                val artist = detail ?: return@Box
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
                        ArtistHeader(artist = artist)
                        Spacer(Modifier.height(20.dp))
                        Button(
                            onClick = { onPlayTracks(artist.tracks, 0) },
                            enabled = artist.tracks.isNotEmpty(),
                            shape = RoundedCornerShape(18.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Putar semua")
                        }
                        Spacer(Modifier.height(26.dp))
                        SectionHeader(
                            title = "Lagu populer",
                            subtitle = if (artist.tracks.isEmpty()) {
                                "Belum ada lagu"
                            } else {
                                "${artist.tracks.size} lagu"
                            },
                        )
                        Spacer(Modifier.height(8.dp))
                    }

                    if (artist.tracks.isEmpty()) {
                        item {
                            EmptyState(
                                icon = Icons.Rounded.Person,
                                title = "Belum ada lagu",
                                body = "Artis ini belum memiliki lagu yang bisa diputar.",
                            )
                        }
                    } else {
                        itemsIndexed(
                            items = artist.tracks,
                            key = { _, track -> track.id },
                        ) { index, track ->
                            TrackRow(
                                track = track,
                                onClick = { onPlayTracks(artist.tracks, index) },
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
                        icon = Icons.Rounded.Person,
                        title = "Gagal memuat artis",
                        body = error ?: "Periksa koneksi internet lalu coba lagi.",
                        actionLabel = "Coba lagi",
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
            Icon(Icons.Rounded.ArrowBack, contentDescription = "Kembali")
        }
    }
}

@Composable
private fun ArtistHeader(artist: ArtistDetail) {
    val meta = buildList {
        formatCompactCount(artist.subscriberCount)?.let { add("$it subscriber") }
        if (artist.tracks.isNotEmpty()) add("${artist.tracks.size} lagu")
    }.joinToString(" · ")

    Row(verticalAlignment = Alignment.CenterVertically) {
        Artwork(
            url = artist.thumbnailUrl,
            modifier = Modifier.size(108.dp),
            cornerRadius = 54.dp,
            iconSize = 38.dp,
            seedKey = artist.id,
        )
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = "ARTIS",
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 2.sp,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = artist.name,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (meta.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
