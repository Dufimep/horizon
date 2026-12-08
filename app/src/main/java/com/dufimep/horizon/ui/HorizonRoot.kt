package com.dufimep.horizon.ui

import android.net.Uri
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.dufimep.horizon.AppContainer
import com.dufimep.horizon.R
import com.dufimep.horizon.ui.components.MiniPlayer
import com.dufimep.horizon.ui.screens.ArtistScreen
import com.dufimep.horizon.ui.screens.HomeScreen
import com.dufimep.horizon.ui.screens.LibraryScreen
import com.dufimep.horizon.ui.screens.PlayerScreen
import com.dufimep.horizon.ui.screens.PlaylistDetailScreen
import com.dufimep.horizon.ui.screens.RemotePlaylistScreen
import com.dufimep.horizon.ui.screens.SearchScreen
import com.dufimep.horizon.ui.screens.SettingsScreen
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val SEARCH = "search"
    const val SEARCH_PATTERN = "search?q={q}"
    const val LIBRARY = "library"
    const val SETTINGS = "settings"
    const val PLAYER = "player"
    const val PLAYLIST_PATTERN = "playlist/{playlistId}"
    const val ARTIST_PATTERN = "artist?url={url}"
    const val REMOTE_PLAYLIST_PATTERN = "remotePlaylist?url={url}"

    fun search(query: String? = null): String =
        if (query.isNullOrBlank()) SEARCH else "search?q=${Uri.encode(query)}"

    fun playlist(playlistId: String): String = "playlist/${Uri.encode(playlistId)}"

    fun artist(channelUrl: String): String = "artist?url=${Uri.encode(channelUrl)}"

    fun remotePlaylist(playlistUrl: String): String =
        "remotePlaylist?url=${Uri.encode(playlistUrl)}"
}

private data class NavItem(
    val route: String,
    @StringRes val labelRes: Int,
    val icon: ImageVector,
)

private val navItems = listOf(
    NavItem(Routes.HOME, R.string.a_nav_home, Icons.Rounded.Home),
    NavItem(Routes.SEARCH, R.string.a_nav_search, Icons.Rounded.Search),
    NavItem(Routes.LIBRARY, R.string.a_nav_library, Icons.Rounded.LibraryMusic),
    NavItem(Routes.SETTINGS, R.string.a_nav_settings, Icons.Rounded.Settings),
)

@Composable
fun HorizonRoot(
    container: AppContainer,
    openPlayerRequest: Int = 0,
) {
    val navController = rememberNavController()
    val playerState by container.playbackManager.state.collectAsStateWithLifecycle()
    val history by container.playbackManager.history.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        container.updateRepository.checkIfDue()
    }

    LaunchedEffect(openPlayerRequest) {
        if (openPlayerRequest > 0) {
            navController.navigate(Routes.PLAYER) {
                launchSingleTop = true
            }
        }
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route?.substringBefore("?") ?: Routes.HOME
    val isPlayer = currentRoute == Routes.PLAYER

    val openPlayer = {
        navController.navigate(Routes.PLAYER) {
            launchSingleTop = true
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (!isPlayer) {
                Column {
                    AnimatedVisibility(
                        visible = playerState.currentTrack != null,
                        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
                        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
                    ) {
                        MiniPlayer(
                            state = playerState,
                            onOpen = openPlayer,
                            onToggle = container.playbackManager::toggle,
                            onNext = container.playbackManager::next,
                        )
                    }

                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            val label = stringResource(item.labelRes)
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(item.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = label,
                                    )
                                },
                                label = { Text(label) },
                            )
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(innerPadding),
            enterTransition = { fadeIn(animationSpec = tween(220)) },
            exitTransition = { fadeOut(animationSpec = tween(140)) },
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    history = history,
                    currentTrackId = playerState.currentTrack?.id,
                    recommendationEngine = container.recommendationEngine,
                    onOpenSearch = { query -> navController.navigate(Routes.search(query)) },
                    onPlayHistory = { tracks, index ->
                        container.playbackManager.play(tracks, index)
                    },
                    onPlayRecommendations = { tracks, index ->
                        container.playbackManager.play(tracks, index)
                    },
                )
            }

            composable(
                route = Routes.SEARCH_PATTERN,
                arguments = listOf(
                    navArgument("q") {
                        defaultValue = ""
                        type = NavType.StringType
                    },
                ),
            ) { entry ->
                SearchScreen(
                    container = container,
                    initialQuery = entry.arguments?.getString("q").orEmpty(),
                    currentTrackId = playerState.currentTrack?.id,
                    onOpenArtist = { artist ->
                        navController.navigate(Routes.artist(artist.id))
                    },
                    onOpenPlaylist = { playlist ->
                        navController.navigate(Routes.remotePlaylist(playlist.id))
                    },
                    onMessage = { message ->
                        scope.launch { snackbarHostState.showSnackbar(message) }
                    },
                )
            }

            composable(
                route = Routes.ARTIST_PATTERN,
                arguments = listOf(
                    navArgument("url") {
                        defaultValue = ""
                        type = NavType.StringType
                    },
                ),
            ) { entry ->
                ArtistScreen(
                    channelUrl = entry.arguments?.getString("url").orEmpty(),
                    musicSource = container.musicSource,
                    currentTrackId = playerState.currentTrack?.id,
                    onBack = { navController.popBackStack() },
                    onPlayTracks = { tracks, index ->
                        container.playbackManager.play(tracks, index)
                    },
                )
            }

            composable(
                route = Routes.REMOTE_PLAYLIST_PATTERN,
                arguments = listOf(
                    navArgument("url") {
                        defaultValue = ""
                        type = NavType.StringType
                    },
                ),
            ) { entry ->
                RemotePlaylistScreen(
                    playlistUrl = entry.arguments?.getString("url").orEmpty(),
                    musicSource = container.musicSource,
                    libraryRepository = container.libraryRepository,
                    currentTrackId = playerState.currentTrack?.id,
                    onBack = { navController.popBackStack() },
                    onPlayTracks = { tracks, index ->
                        container.playbackManager.play(tracks, index)
                    },
                    onMessage = { message ->
                        scope.launch { snackbarHostState.showSnackbar(message) }
                    },
                )
            }

            composable(Routes.LIBRARY) {
                LibraryScreen(
                    libraryRepository = container.libraryRepository,
                    downloadRepository = container.downloadRepository,
                    currentTrackId = playerState.currentTrack?.id,
                    onOpenSearch = { navController.navigate(Routes.search()) },
                    onPlayTracks = { tracks, index ->
                        container.playbackManager.play(tracks, index)
                    },
                    onOpenPlaylist = { playlistId ->
                        navController.navigate(Routes.playlist(playlistId))
                    },
                )
            }

            composable(
                route = Routes.PLAYLIST_PATTERN,
                arguments = listOf(
                    navArgument("playlistId") {
                        type = NavType.StringType
                    },
                ),
            ) { entry ->
                PlaylistDetailScreen(
                    playlistId = entry.arguments?.getString("playlistId").orEmpty(),
                    libraryRepository = container.libraryRepository,
                    currentTrackId = playerState.currentTrack?.id,
                    onBack = { navController.popBackStack() },
                    onPlayTracks = { tracks, index ->
                        container.playbackManager.play(tracks, index)
                    },
                )
            }

            composable(Routes.SETTINGS) {
                SettingsScreen(
                    settingsRepository = container.settingsRepository,
                    playbackManager = container.playbackManager,
                    updateRepository = container.updateRepository,
                    downloadRepository = container.downloadRepository,
                    syncRepository = container.syncRepository,
                    equalizerController = container.equalizerController,
                    lyricsRepository = container.lyricsRepository,
                )
            }

            composable(
                route = Routes.PLAYER,
                enterTransition = {
                    slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = tween(320, easing = FastOutSlowInEasing),
                    )
                },
                exitTransition = {
                    slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = tween(260, easing = FastOutSlowInEasing),
                    )
                },
            ) {
                PlayerScreen(
                    state = playerState,
                    libraryRepository = container.libraryRepository,
                    lyricsRepository = container.lyricsRepository,
                    downloadRepository = container.downloadRepository,
                    settingsRepository = container.settingsRepository,
                    onBack = { navController.popBackStack() },
                    onToggle = container.playbackManager::toggle,
                    onNext = container.playbackManager::next,
                    onPrevious = container.playbackManager::previous,
                    onSeek = container.playbackManager::seekTo,
                    onShuffle = container.playbackManager::setShuffle,
                    onRepeat = container.playbackManager::cycleRepeat,
                    onPlayAt = container.playbackManager::playAt,
                    onAutoplay = container.playbackManager::setAutoplay,
                    onStartSleepTimer = container.playbackManager::startSleepTimer,
                    onCancelSleepTimer = container.playbackManager::cancelSleepTimer,
                )
            }
        }
    }
}
