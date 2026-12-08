package com.dufimep.horizon.ui.screens

import androidx.annotation.StringRes
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Headphones
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dufimep.horizon.BuildConfig
import com.dufimep.horizon.R
import com.dufimep.horizon.data.RecommendationEngine
import com.dufimep.horizon.data.Track
import com.dufimep.horizon.ui.components.Artwork
import com.dufimep.horizon.ui.components.AuroraBackground
import com.dufimep.horizon.ui.components.EqualizerBars
import com.dufimep.horizon.ui.components.SectionHeader
import com.dufimep.horizon.ui.components.TrackRow
import com.dufimep.horizon.ui.components.pressScale
import com.dufimep.horizon.ui.theme.HorizonGradients
import com.dufimep.horizon.ui.util.formatDuration
import com.dufimep.horizon.ui.viewmodel.HomeViewModel

private data class Genre(
    @StringRes val titleRes: Int,
    @StringRes val subtitleRes: Int,
    val query: String,
    val icon: ImageVector,
    val colors: List<Color>,
)

private val genres = listOf(
    Genre(R.string.a_genre_pop, R.string.a_genre_pop_sub, "Pop Indonesia hits", Icons.Rounded.Favorite, HorizonGradients.Rose),
    Genre(R.string.a_genre_chill, R.string.a_genre_chill_sub, "Chill Indonesia", Icons.Rounded.Headphones, HorizonGradients.Mint),
    Genre(R.string.a_genre_galau, R.string.a_genre_galau_sub, "Lagu galau Indonesia", Icons.Rounded.MusicNote, HorizonGradients.Violet),
    Genre(R.string.a_genre_rock, R.string.a_genre_rock_sub, "Rock Indonesia", Icons.Rounded.Bolt, HorizonGradients.Sunset),
    Genre(R.string.a_genre_lofi, R.string.a_genre_lofi_sub, "Lofi beats", Icons.Rounded.Album, HorizonGradients.Ocean),
    Genre(R.string.a_genre_new, R.string.a_genre_new_sub, "Lagu baru Indonesia", Icons.Rounded.AutoAwesome, HorizonGradients.Violet),
)

private val quickSearches = listOf("Tulus", "Bernadya", "NIKI", "Hindia", "Coldplay")

@Composable
fun HomeScreen(
    history: List<Track>,
    currentTrackId: String?,
    recommendationEngine: RecommendationEngine,
    onOpenSearch: (String?) -> Unit,
    onPlayHistory: (List<Track>, Int) -> Unit,
    onPlayRecommendations: (List<Track>, Int) -> Unit,
) {
    val homeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModel.factory(recommendationEngine),
    )
    val recommendations = homeViewModel.state

    LaunchedEffect(history.firstOrNull()?.id) {
        homeViewModel.load(history)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        AuroraBackground(
            colors = HorizonGradients.Violet,
            intensity = 1f,
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 28.dp),
        ) {
            item {
                HomeHeader(onSearch = { onOpenSearch(null) })
            }

            item {
                Spacer(Modifier.height(24.dp))
                Text(
                    text = stringResource(R.string.a_home_welcome_kicker),
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.6.sp,
                    color = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.a_home_title),
                    style = MaterialTheme.typography.displaySmall,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = stringResource(R.string.a_home_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            item {
                Spacer(Modifier.height(20.dp))
                SearchBar(onClick = { onOpenSearch(null) })
                Spacer(Modifier.height(12.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(quickSearches) { query ->
                        QuickChip(label = query, onClick = { onOpenSearch(query) })
                    }
                }
            }

            item {
                Spacer(Modifier.height(24.dp))
                if (history.isNotEmpty()) {
                    ContinueCard(
                        track = history.first(),
                        onClick = { onPlayHistory(history, 0) },
                    )
                } else {
                    StartCard(onClick = { onOpenSearch(null) })
                }
            }

            if (recommendations.isLoading || recommendations.tracks.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(28.dp))
                    SectionHeader(
                        title = stringResource(R.string.a_home_for_you),
                        subtitle = if (recommendations.isLoading) {
                            stringResource(R.string.a_home_curating)
                        } else {
                            recommendations.reason
                        },
                        actionLabel = if (recommendations.isLoading) {
                            null
                        } else {
                            stringResource(R.string.a_home_refresh)
                        },
                        onAction = if (recommendations.isLoading) {
                            null
                        } else {
                            { homeViewModel.refresh(history) }
                        },
                    )
                    Spacer(Modifier.height(12.dp))
                    if (recommendations.isLoading) {
                        RecommendationSkeleton()
                    } else {
                        RecommendationRow(
                            tracks = recommendations.tracks,
                            currentTrackId = currentTrackId,
                            onPlay = onPlayRecommendations,
                        )
                    }
                }
            }

            item {
                Spacer(Modifier.height(28.dp))
                SectionHeader(
                    title = stringResource(R.string.a_explore_genres),
                    subtitle = stringResource(R.string.a_home_genre_subtitle),
                )
                Spacer(Modifier.height(12.dp))
                GenreGrid(onGenreClick = { onOpenSearch(it) })
            }

            item {
                Spacer(Modifier.height(28.dp))
                SectionHeader(
                    title = stringResource(R.string.a_home_recently_played),
                    subtitle = if (history.isEmpty()) {
                        stringResource(R.string.a_home_history_empty)
                    } else {
                        stringResource(R.string.a_home_history_count, history.size)
                    },
                )
                Spacer(Modifier.height(8.dp))
            }

            if (history.isEmpty()) {
                item {
                    EmptyHistoryCard(onOpenSearch = { onOpenSearch(null) })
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
                Spacer(Modifier.height(26.dp))
                Text(
                    text = stringResource(R.string.a_home_version, BuildConfig.VERSION_NAME),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                )
                if (history.isNotEmpty()) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = stringResource(
                            R.string.a_home_total_session,
                            formatDuration(history.sumOf { it.durationMs }),
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeHeader(onSearch: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.tertiary,
                        ),
                    ),
                )
                .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_logo_mark),
                contentDescription = "Horizon",
                tint = Color.White,
                modifier = Modifier.size(28.dp),
            )
        }

        Spacer(Modifier.width(11.dp))

        Column {
            Text(
                text = "HORIZON",
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 3.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
                text = stringResource(R.string.a_home_tagline),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            )
        }

        Spacer(Modifier.weight(1f))

        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                    CircleShape,
                )
                .pressScale(onClick = onSearch),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = stringResource(R.string.a_action_search),
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(21.dp),
            )
        }
    }
}

@Composable
private fun SearchBar(onClick: () -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), shape)
            .pressScale(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Rounded.Search,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = stringResource(R.string.a_search_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.primary)
                .padding(horizontal = 13.dp, vertical = 6.dp),
        ) {
            Text(
                text = stringResource(R.string.a_action_search),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimary,
            )
        }
    }
}

@Composable
private fun QuickChip(label: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f), shape)
            .pressScale(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ContinueCard(track: Track, onClick: () -> Unit) {
    val shape = RoundedCornerShape(30.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .pressScale(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(HorizonGradients.Violet)),
        )
        Canvas(Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.13f),
                radius = size.width * 0.42f,
                center = Offset(size.width * 0.02f, size.height * 0.05f),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = size.width * 0.30f,
                center = Offset(size.width * 0.92f, size.height * 1.05f),
            )
        }

        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    EqualizerBars(
                        playing = true,
                        color = Color.White,
                        modifier = Modifier.size(width = 18.dp, height = 14.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.a_home_continue_kicker),
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.6.sp,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f))
                            .border(1.dp, Color.White.copy(alpha = 0.32f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.a_home_play_again),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                    )
                }
            }

            Spacer(Modifier.width(14.dp))

            Artwork(
                url = track.thumbnailUrl,
                modifier = Modifier
                    .size(104.dp)
                    .shadow(18.dp, RoundedCornerShape(24.dp)),
                cornerRadius = 24.dp,
                iconSize = 40.dp,
                seedKey = track.id,
                contentDescription = track.title,
            )
        }
    }
}

@Composable
private fun StartCard(onClick: () -> Unit) {
    val shape = RoundedCornerShape(30.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .pressScale(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(HorizonGradients.Ocean)),
        )
        Canvas(Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.14f),
                radius = size.width * 0.36f,
                center = Offset(size.width * 0.9f, size.height * 0.1f),
            )
        }
        Column(modifier = Modifier.padding(20.dp)) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.18f))
                    .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.a_home_start_title),
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.a_home_start_body),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.8f),
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(R.string.a_home_start_cta),
                style = MaterialTheme.typography.labelLarge,
                color = Color.White,
            )
        }
    }
}

@Composable
private fun GenreGrid(onGenreClick: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        genres.chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEach { genre ->
                    GenreTile(
                        genre = genre,
                        modifier = Modifier.weight(1f),
                        onClick = { onGenreClick(genre.query) },
                    )
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun GenreTile(genre: Genre, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .height(102.dp)
            .clip(RoundedCornerShape(22.dp))
            .pressScale(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Brush.linearGradient(genre.colors)),
        )
        Canvas(Modifier.matchParentSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.12f),
                radius = size.width * 0.55f,
                center = Offset(size.width * 0.92f, size.height * 0.02f),
            )
            drawCircle(
                color = Color.Black.copy(alpha = 0.06f),
                radius = size.width * 0.4f,
                center = Offset(size.width * 0.1f, size.height * 1.02f),
            )
        }
        Column(
            modifier = Modifier
                .matchParentSize()
                .padding(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.2f))
                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = genre.icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(17.dp),
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = stringResource(genre.titleRes),
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(genre.subtitleRes),
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun EmptyHistoryCard(onOpenSearch: () -> Unit) {    val shape = RoundedCornerShape(22.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f), shape)
            .pressScale(onClick = onOpenSearch)
            .padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Headphones,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = stringResource(R.string.a_home_empty_title),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.a_home_empty_body),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RecommendationRow(
    tracks: List<Track>,
    currentTrackId: String?,
    onPlay: (List<Track>, Int) -> Unit,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        itemsIndexed(
            items = tracks,
            key = { _, track -> track.id },
        ) { index, track ->
            RecommendationCard(
                track = track,
                isCurrent = track.id == currentTrackId,
                onClick = { onPlay(tracks, index) },
            )
        }
    }
}

@Composable
private fun RecommendationCard(
    track: Track,
    isCurrent: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .width(146.dp)
            .clip(shape)
            .pressScale(onClick = onClick),
    ) {
        Box {
            Artwork(
                url = track.thumbnailUrl,
                modifier = Modifier.size(146.dp),
                cornerRadius = 22.dp,
                iconSize = 36.dp,
                seedKey = track.id,
                contentDescription = track.title,
            )

            if (isCurrent) {
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.Black.copy(alpha = 0.5f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    EqualizerBars(
                        playing = true,
                        color = Color.White,
                        modifier = Modifier.size(width = 14.dp, height = 11.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.a_home_playing_badge),
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 0.6.sp,
                        color = Color.White,
                    )
                }
            } else {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(8.dp)
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.38f))
                        .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = stringResource(R.string.a_action_play_track, track.title),
                        tint = Color.White,
                        modifier = Modifier.size(19.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        Text(
            text = track.title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = track.artist,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun RecommendationSkeleton() {
    val transition = rememberInfiniteTransition(label = "recommendation-skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.48f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "recommendation-alpha",
    )
    val shape = RoundedCornerShape(22.dp)

    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        repeat(3) {
            Column(Modifier.width(146.dp)) {
                Box(
                    modifier = Modifier
                        .size(146.dp)
                        .clip(shape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = alpha)),
                )
                Spacer(Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .height(12.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = alpha * 0.8f)),
                )
                Spacer(Modifier.height(7.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(9.dp)
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = alpha * 0.6f)),
                )
            }
        }
    }
}
