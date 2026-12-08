package com.dufimep.horizon.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import com.dufimep.horizon.settings.SettingsRepository
import com.dufimep.horizon.settings.SmartDownloadMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Keeps offline music ready automatically, the way streaming apps build a
 * cache: favourites or recent history are downloaded in the background while
 * on Wi-Fi, and the oldest files are trimmed when the storage budget is full.
 */
class SmartDownloadManager(
    context: Context,
    private val settingsRepository: SettingsRepository,
    private val libraryRepository: LibraryRepository,
    private val downloadRepository: DownloadRepository,
) {
    private val appContext = context.applicationContext
    private val connectivity = appContext.getSystemService(ConnectivityManager::class.java)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var started = false

    private val mutex = Mutex()
    private val evicted = mutableSetOf<String>()

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            scope.launch { evaluate() }
        }

        override fun onLost(network: Network) {
            scope.launch { evaluate() }
        }

        override fun onCapabilitiesChanged(
            network: Network,
            networkCapabilities: NetworkCapabilities,
        ) {
            scope.launch { evaluate() }
        }
    }

    fun start() {
        if (started) return
        started = true

        runCatching { connectivity.registerDefaultNetworkCallback(networkCallback) }

        scope.launch {
            settingsRepository.smartDownloadMode.collect { evaluate() }
        }
        scope.launch {
            settingsRepository.downloadWifiOnly.collect { evaluate() }
        }
        scope.launch {
            settingsRepository.downloadLimitMb.collect { evaluate() }
        }
        scope.launch {
            libraryRepository.favorites.collect { evaluate() }
        }
        scope.launch {
            libraryRepository.history.collect { evaluate() }
        }
        scope.launch {
            downloadRepository.downloads.collect { evaluate() }
        }
        scope.launch {
            evaluate()
        }
    }

    private suspend fun evaluate() {
        mutex.withLock {
            val mode = settingsRepository.smartDownloadMode.first()
            if (mode == SmartDownloadMode.OFF) return

            val wifiOnly = settingsRepository.downloadWifiOnly.first()
            if (!hasConnection(wifiOnly)) return

            trimToLimit()

            val limitBytes = settingsRepository.downloadLimitMb.first() * MB
            if (limitBytes <= 0L) return

            val candidates = when (mode) {
                SmartDownloadMode.FAVORITES -> libraryRepository.favorites.value
                SmartDownloadMode.HISTORY -> libraryRepository.history.value
                SmartDownloadMode.OFF -> emptyList()
            }

            if (candidates.isEmpty()) return

            val downloaded = downloadRepository.downloads.value.mapTo(mutableSetOf()) {
                it.track.id
            }
            val busy = downloadRepository.active.value.mapTo(mutableSetOf()) { it.trackId }
            busy.addAll(downloadRepository.queuedIds.value)

            val room = (MAX_QUEUE_SIZE - busy.size).coerceAtLeast(0)
            if (room == 0) return

            var projected = downloadRepository.totalSizeBytes()

            candidates.asSequence()
                .filter { it.id.isNotBlank() }
                .filter { it.id !in downloaded && it.id !in busy && it.id !in evicted }
                .take(room)
                .forEach { track ->
                    if (projected + ESTIMATED_TRACK_BYTES > limitBytes) {
                        return@forEach
                    }
                    downloadRepository.enqueue(track)
                    projected += ESTIMATED_TRACK_BYTES
                }
        }
    }

    private suspend fun trimToLimit() {
        val limitBytes = settingsRepository.downloadLimitMb.first() * MB
        if (limitBytes <= 0L) return
        var total = downloadRepository.totalSizeBytes()
        if (total <= limitBytes) return

        downloadRepository.downloads.value
            .sortedBy { it.downloadedAt }
            .forEach { entry ->
                if (total <= limitBytes) return
                total -= entry.sizeBytes
                evicted.add(entry.track.id)
                downloadRepository.remove(entry.track.id)
            }
    }

    private fun hasConnection(requireUnmetered: Boolean): Boolean {
        val network = connectivity.activeNetwork ?: return false
        val capabilities = connectivity.getNetworkCapabilities(network) ?: return false
        if (!capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) {
            return false
        }
        return !requireUnmetered ||
            capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
    }

    private companion object {
        const val MB = 1024L * 1024L
        const val MAX_QUEUE_SIZE = 40
        const val ESTIMATED_TRACK_BYTES = 4L * MB
    }
}
