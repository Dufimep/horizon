package com.dufimep.horizon.playback

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.dufimep.horizon.data.DownloadRepository
import com.dufimep.horizon.data.LibraryRepository
import com.dufimep.horizon.data.RecommendationEngine
import com.dufimep.horizon.data.TasteRepository
import com.dufimep.horizon.data.Track
import com.dufimep.horizon.settings.SettingsRepository
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class QueueEntry(
    val mediaId: String,
    val title: String,
    val artist: String,
    val artworkUrl: String?,
)

data class PlayerUiState(
    val connected: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentTrack: Track? = null,
    val title: String = "",
    val artist: String = "",
    val artworkUrl: String? = null,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffle: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
    val queue: List<QueueEntry> = emptyList(),
    val currentIndex: Int = -1,
    val error: String? = null,
    val autoplayEnabled: Boolean = true,
    val radioLoading: Boolean = false,
    val crossfadeSeconds: Int = 0,
    val sleepTimerRemainingMs: Long? = null,
)

class PlaybackManager(
    private val context: Context,
    private val settingsRepository: SettingsRepository,
    private val tasteRepository: TasteRepository,
    private val libraryRepository: LibraryRepository,
    private val downloadRepository: DownloadRepository,
    private val recommendationEngine: RecommendationEngine,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val knownTracks = mutableMapOf<String, Track>()

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var tickerJob: Job? = null
    private var settingsJob: Job? = null
    private var crossfadeJob: Job? = null
    private var radioJob: Job? = null
    private var lastError: String? = null
    private var crossfadeSeconds = 0
    private var sleepEndsAt: Long? = null
    private val pendingControllerActions = mutableListOf<() -> Unit>()

    private var autoplayEnabled = true
    private var radioSeed: Track? = null
    private var queueGeneration = 0
    private var extending = false
    private var pendingNext = false

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private val _sleepRemaining = MutableStateFlow<Long?>(null)
    val sleepRemaining: StateFlow<Long?> = _sleepRemaining.asStateFlow()

    val history: StateFlow<List<Track>> = libraryRepository.history

    private val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncState()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            lastError = null
            val track = mediaItem?.mediaId?.let { knownTracks[it] }
            if (track != null) {
                libraryRepository.recordHistory(track)
                tasteRepository.recordPlay(track)
            }
            syncState()
            maybeExtendRadio()
        }

        override fun onPlayerError(error: PlaybackException) {
            lastError = error.message ?: error.errorCodeName
            syncState()
        }
    }

    init {
        settingsJob = scope.launch {
            settingsRepository.autoRadio.collect { enabled ->
                autoplayEnabled = enabled
                if (enabled) maybeExtendRadio()
                syncState()
            }
        }
        crossfadeJob = scope.launch {
            settingsRepository.crossfadeSeconds.collect { seconds ->
                crossfadeSeconds = seconds.coerceIn(0, 12)
                if (crossfadeSeconds == 0) controller?.volume = 1f
                syncState()
            }
        }
    }

    fun connect() {
        if (controllerFuture != null) return

        val token = SessionToken(context, ComponentName(context, PlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener(
            {
                runCatching { future.get() }
                    .onSuccess { connectedController ->
                        controller = connectedController
                        connectedController.addListener(listener)
                        startTicker()
                        syncState()
                        maybeExtendRadio()

                        val pending = pendingControllerActions.toList()
                        pendingControllerActions.clear()
                        pending.forEach { action -> runCatching(action) }
                    }
                    .onFailure { throwable ->
                        lastError = throwable.message
                        syncState()
                    }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    fun play(tracks: List<Track>, index: Int) {
        val player = controller ?: return
        if (tracks.isEmpty()) return

        val safeIndex = index.coerceIn(0, tracks.lastIndex)
        tracks.forEach { knownTracks[it.id] = it }

        radioSeed = tracks[safeIndex]
        queueGeneration++
        radioJob?.cancel()
        radioJob = null
        pendingNext = false
        extending = false

        player.setMediaItems(tracks.map { mediaItemFor(it) }, safeIndex, 0L)
        player.prepare()
        player.play()

        val track = tracks[safeIndex]
        libraryRepository.recordHistory(track)
        syncState()
        maybeExtendRadio()
    }

    fun playAt(index: Int) {
        val player = controller ?: return
        if (index !in 0 until player.mediaItemCount) return
        knownTracks[player.getMediaItemAt(index).mediaId]?.let { radioSeed = it }
        pendingNext = false
        player.seekToDefaultPosition(index)
        player.play()
        syncState()
        maybeExtendRadio()
    }

    fun toggle() {
        val player = controller ?: return
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_ENDED) {
                if (!player.hasNextMediaItem() && autoplayEnabled) {
                    maybeExtendRadio(force = true, playAfter = true)
                    return
                }
                player.seekToDefaultPosition()
            }
            player.play()
        }
    }

    fun next() {
        val player = controller ?: return
        if (player.hasNextMediaItem()) {
            player.seekToNext()
            maybeExtendRadio()
            return
        }
        if (autoplayEnabled) {
            maybeExtendRadio(force = true, playAfter = true)
        }
    }

    fun previous() {
        controller?.seekToPrevious()
    }

    /** Widget actions can arrive before the media controller finishes connecting. */
    fun widgetToggle() = runWhenControllerReady { toggle() }

    fun widgetNext() = runWhenControllerReady { next() }

    fun widgetPrevious() = runWhenControllerReady { previous() }

    private fun runWhenControllerReady(action: () -> Unit) {
        if (controller != null) {
            action()
            return
        }
        if (pendingControllerActions.size >= MAX_PENDING_ACTIONS) {
            pendingControllerActions.removeAt(0)
        }
        pendingControllerActions.add(action)
    }

    fun seekTo(positionMs: Long) {
        controller?.seekTo(positionMs.coerceAtLeast(0L))
    }

    fun setShuffle(enabled: Boolean) {
        controller?.shuffleModeEnabled = enabled
    }

    fun cycleRepeat() {
        val player = controller ?: return
        player.repeatMode = when (player.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun setAutoplay(enabled: Boolean) {
        autoplayEnabled = enabled
        _state.update { it.copy(autoplayEnabled = enabled) }
        scope.launch { settingsRepository.setAutoRadio(enabled) }
        if (enabled) maybeExtendRadio()
        syncState()
    }

    /** Starts a countdown that gently fades out and pauses playback. */
    fun startSleepTimer(minutes: Int) {
        if (minutes <= 0) {
            cancelSleepTimer()
            return
        }
        val duration = minutes * 60_000L
        sleepEndsAt = SystemClock.elapsedRealtime() + duration
        _sleepRemaining.value = duration
        syncState()
    }

    fun cancelSleepTimer() {
        sleepEndsAt = null
        _sleepRemaining.value = null
        controller?.volume = 1f
        syncState()
    }

    fun setCrossfadeSeconds(seconds: Int) {
        crossfadeSeconds = seconds.coerceIn(0, 12)
        controller?.volume = 1f
        scope.launch { settingsRepository.setCrossfadeSeconds(crossfadeSeconds) }
        syncState()
    }

    /**
     * Keeps the queue alive: when the listener gets close to the end, a fresh
     * batch of similar songs is appended in the background.
     */
    private fun maybeExtendRadio(force: Boolean = false, playAfter: Boolean = false) {
        val player = controller ?: return
        if (!autoplayEnabled) return
        if (player.mediaItemCount == 0) return

        val index = player.currentMediaItemIndex
        val remaining = player.mediaItemCount - 1 - index
        if (!force && remaining > PREFETCH_AHEAD) return

        if (radioJob?.isActive == true) {
            if (playAfter) pendingNext = true
            return
        }

        val seed = radioSeed
            ?: player.currentMediaItem?.mediaId?.let { knownTracks[it] }
            ?: return
        val generation = queueGeneration

        radioJob = scope.launch {
            extending = true
            syncState()

            val existingIds = buildSet {
                for (itemIndex in 0 until player.mediaItemCount) {
                    add(player.getMediaItemAt(itemIndex).mediaId)
                }
            }

            var additions = recommendationEngine.autoplayTracks(
                seed = seed,
                excludeIds = existingIds,
                limit = RADIO_BATCH,
            )

            if (additions.isEmpty()) {
                val current = player.currentMediaItem?.mediaId?.let { knownTracks[it] }
                if (current != null && current.id != seed.id) {
                    additions = recommendationEngine.autoplayTracks(
                        seed = current,
                        excludeIds = existingIds,
                        limit = RADIO_BATCH,
                    )
                }
            }

            if (generation == queueGeneration) {
                if (autoplayEnabled && additions.isNotEmpty()) {
                    additions.forEach { knownTracks[it.id] = it }
                    player.addMediaItems(additions.map { mediaItemFor(it) })
                }
                if (playAfter && player.hasNextMediaItem()) {
                    player.seekToNext()
                    player.play()
                }
            }

            extending = false
            syncState()

            if (pendingNext) {
                pendingNext = false
                if (player.hasNextMediaItem()) {
                    player.seekToNext()
                    player.play()
                }
            }
        }
    }

    private fun startTicker() {
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
            while (isActive) {
                syncState()
                applyCrossfade()
                checkSleepTimer()
                delay(500)
            }
        }
    }

    private fun applyCrossfade() {
        val player = controller ?: return
        if (crossfadeSeconds <= 0 || sleepEndsAt != null) return
        val duration = player.duration
        if (duration <= 0L) return
        val fadeMs = crossfadeSeconds * 1_000L
        val position = player.currentPosition
        val target = when {
            position < fadeMs -> (position.toFloat() / fadeMs).coerceIn(0.05f, 1f)
            position > duration - fadeMs ->
                ((duration - position).toFloat() / fadeMs).coerceIn(0f, 1f)
            else -> 1f
        }
        player.volume = target
    }

    private fun checkSleepTimer() {
        val end = sleepEndsAt ?: return
        val remaining = end - SystemClock.elapsedRealtime()
        if (remaining <= 0L) {
            sleepEndsAt = null
            _sleepRemaining.value = null
            controller?.pause()
            controller?.volume = 1f
            _state.update { it.copy(sleepTimerRemainingMs = null) }
        } else {
            val rounded = (remaining / 1_000L) * 1_000L
            if (_sleepRemaining.value != rounded) {
                _sleepRemaining.value = rounded
            }
            if (remaining <= 5_000L) {
                controller?.volume = (remaining.toFloat() / 5_000f).coerceIn(0f, 1f)
            }
        }
    }

    private fun syncState() {
        val player = controller ?: return
        val index = player.currentMediaItemIndex
        val item = player.currentMediaItem
        val metadata = item?.mediaMetadata
        val known = item?.mediaId?.let { knownTracks[it] }

        val track = when {
            known != null -> known.copy(
                title = metadata?.title?.toString()?.takeIf { it.isNotBlank() } ?: known.title,
                artist = metadata?.artist?.toString()?.takeIf { it.isNotBlank() } ?: known.artist,
                thumbnailUrl = metadata?.artworkUri?.toString() ?: known.thumbnailUrl,
            )

            item != null && metadata != null -> Track(
                id = item.mediaId,
                title = metadata.title?.toString().orEmpty(),
                artist = metadata.artist?.toString().orEmpty(),
                durationMs = player.duration.takeIf { duration -> duration > 0 } ?: 0L,
                thumbnailUrl = metadata.artworkUri?.toString(),
            )

            else -> null
        }

        _state.value = PlayerUiState(
            connected = true,
            isPlaying = player.isPlaying,
            isBuffering = player.playbackState == Player.STATE_BUFFERING,
            currentTrack = track,
            title = track?.title.orEmpty(),
            artist = track?.artist.orEmpty(),
            artworkUrl = track?.thumbnailUrl,
            positionMs = player.currentPosition.coerceAtLeast(0L),
            durationMs = player.duration.takeIf { it > 0 } ?: 0L,
            shuffle = player.shuffleModeEnabled,
            repeatMode = player.repeatMode,
            hasNext = player.hasNextMediaItem() || autoplayEnabled,
            hasPrevious = player.hasPreviousMediaItem(),
            queue = buildQueue(player),
            currentIndex = index,
            error = lastError,
            autoplayEnabled = autoplayEnabled,
            radioLoading = extending,
            crossfadeSeconds = crossfadeSeconds,
            sleepTimerRemainingMs = sleepEndsAt?.let { end ->
                (end - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
            },
        )
    }

    private fun mediaItemFor(track: Track): MediaItem {
        val localFile = downloadRepository.fileFor(track.id)
        return track.toMediaItem(localFile?.let(Uri::fromFile))
    }

    private fun buildQueue(player: Player): List<QueueEntry> =
        (0 until player.mediaItemCount).map { index ->
            val item = player.getMediaItemAt(index)
            val metadata = item.mediaMetadata
            QueueEntry(
                mediaId = item.mediaId,
                title = metadata.title?.toString().orEmpty(),
                artist = metadata.artist?.toString().orEmpty(),
                artworkUrl = metadata.artworkUri?.toString(),
            )
        }

    fun release() {
        tickerJob?.cancel()
        tickerJob = null
        settingsJob?.cancel()
        settingsJob = null
        crossfadeJob?.cancel()
        crossfadeJob = null
        sleepEndsAt = null
        _sleepRemaining.value = null
        radioJob?.cancel()
        radioJob = null
        controller?.removeListener(listener)
        controller = null
        controllerFuture?.let { MediaController.releaseFuture(it) }
        controllerFuture = null
    }

    private companion object {
        const val PREFETCH_AHEAD = 4
        const val RADIO_BATCH = 12
        const val MAX_PENDING_ACTIONS = 8
    }
}
