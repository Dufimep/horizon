package com.dufimep.horizon.data

import android.content.Context
import com.dufimep.horizon.data.remote.YouTubeMusicSource
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

data class DownloadEntry(
    val track: Track,
    val sizeBytes: Long,
    val downloadedAt: Long,
)

data class DownloadProgress(
    val trackId: String,
    val title: String,
    val downloaded: Long,
    val total: Long,
) {
    val fraction: Float?
        get() = if (total > 0L) (downloaded.toFloat() / total).coerceIn(0f, 1f) else null
}

/**
 * Downloads audio into app-private storage and keeps a small JSON index.
 * One download runs at a time; the rest wait in a FIFO queue.
 */
class DownloadRepository(
    context: Context,
    private val musicSource: YouTubeMusicSource,
    httpClient: OkHttpClient,
) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("horizon_downloads", Context.MODE_PRIVATE)
    private val directory = File(appContext.filesDir, "downloads")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val client = httpClient.newBuilder()
        .callTimeout(0, TimeUnit.MILLISECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val _downloads = MutableStateFlow<Map<String, DownloadEntry>>(emptyMap())
    val downloads: StateFlow<List<DownloadEntry>> = _downloads
        .map { entries -> entries.values.sortedByDescending { it.downloadedAt } }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    private val _active = MutableStateFlow<DownloadProgress?>(null)
    val active: StateFlow<DownloadProgress?> = _active.asStateFlow()

    private val _queuedIds = MutableStateFlow<Set<String>>(emptySet())
    val queuedIds: StateFlow<Set<String>> = _queuedIds.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val pending = ArrayDeque<Track>()
    private var worker: Job? = null
    private var activeCall: Call? = null

    @Volatile
    private var generation = 0

    @Volatile
    private var cancelledActive = false

    init {
        loadIndex()
    }

    fun isDownloaded(trackId: String): Boolean = _downloads.value.containsKey(trackId)

    fun fileFor(trackId: String): File? {
        if (!_downloads.value.containsKey(trackId)) return null
        val file = audioFile(trackId)
        return file.takeIf { it.exists() && it.length() > 0L }
    }

    fun enqueue(track: Track) {
        if (track.id.isBlank()) return
        if (isDownloaded(track.id)) return
        if (_active.value?.trackId == track.id) return
        if (pending.any { it.id == track.id }) return

        _error.value = null
        pending.addLast(track)
        _queuedIds.value = pending.map { it.id }.toSet()
        startWorker()
    }

    fun cancel(trackId: String) {
        val removed = pending.removeAll { it.id == trackId }
        if (removed) _queuedIds.value = pending.map { it.id }.toSet()

        if (_active.value?.trackId == trackId) {
            cancelledActive = true
            activeCall?.cancel()
        }
    }

    fun remove(trackId: String) {
        cancel(trackId)
        audioFile(trackId).delete()
        partFile(trackId).delete()
        _downloads.update { it - trackId }
        persistIndex()
    }

    fun clearAll() {
        generation++
        pending.clear()
        _queuedIds.value = emptySet()
        cancelledActive = true
        activeCall?.cancel()
        activeCall = null
        worker?.cancel()
        worker = null
        _active.value = null
        directory.listFiles()?.forEach { it.delete() }
        _downloads.value = emptyMap()
        persistIndex()
    }

    fun clearError() {
        _error.value = null
    }

    private fun startWorker() {
        if (worker?.isActive == true) return
        val run = generation
        worker = scope.launch { processQueue(run) }
    }

    private suspend fun processQueue(run: Int) {
        while (run == generation && pending.isNotEmpty()) {
            val track = pending.removeFirst()
            _queuedIds.value = pending.map { it.id }.toSet()
            download(track, run)
        }
        if (run == generation) {
            _active.value = null
            worker = null
        }
    }

    private suspend fun download(track: Track, run: Int) {
        cancelledActive = false
        _active.value = DownloadProgress(
            trackId = track.id,
            title = track.title,
            downloaded = 0L,
            total = 0L,
        )
        val partial = partFile(track.id)
        try {
            val url = withContext(Dispatchers.IO) { musicSource.resolveStreamUrl(track.id) }
            if (run != generation || cancelledActive) return

            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .build()
            val call = client.newCall(request)
            activeCall = call

            withContext(Dispatchers.IO) {
                call.execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("Server membalas ${response.code}")
                    }
                    val body = response.body ?: throw IOException("Berkas kosong")
                    val total = body.contentLength().takeIf { it > 0L } ?: 0L
                    var downloaded = 0L
                    var lastReport = 0L

                    partial.outputStream().use { output ->
                        body.byteStream().use { input ->
                            val buffer = ByteArray(64 * 1024)
                            while (true) {
                                if (run != generation || cancelledActive) {
                                    throw IOException("Unduhan dibatalkan")
                                }
                                val read = input.read(buffer)
                                if (read == -1) break
                                output.write(buffer, 0, read)
                                downloaded += read
                                if (downloaded - lastReport >= 256 * 1024) {
                                    lastReport = downloaded
                                    if (run == generation && !cancelledActive) {
                                        _active.value = DownloadProgress(
                                            trackId = track.id,
                                            title = track.title,
                                            downloaded = downloaded,
                                            total = total,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (partial.length() <= 0L) throw IOException("Unduhan kosong")
                }
            }

            if (run != generation || cancelledActive) return

            val target = audioFile(track.id)
            if (target.exists()) target.delete()
            if (!partial.renameTo(target)) {
                partial.copyTo(target, overwrite = true)
                partial.delete()
            }

            _downloads.update { current ->
                current + (
                    track.id to DownloadEntry(
                        track = track,
                        sizeBytes = target.length(),
                        downloadedAt = System.currentTimeMillis(),
                    )
                    )
            }
            persistIndex()
        } catch (error: CancellationException) {
            partial.delete()
            throw error
        } catch (error: Exception) {
            partial.delete()
            if (run == generation && !cancelledActive) {
                _error.value = "Gagal mengunduh \"${track.title}\"."
            }
        } finally {
            if (run == generation) {
                activeCall = null
                _active.value = null
                cancelledActive = false
            }
        }
    }

    private fun audioFile(trackId: String): File = File(directory, "${safeId(trackId)}.audio")

    private fun partFile(trackId: String): File = File(directory, "${safeId(trackId)}.part")

    private fun safeId(trackId: String): String =
        trackId.filter { it.isLetterOrDigit() || it == '-' || it == '_' }

    private fun loadIndex() {
        runCatching {
            directory.mkdirs()
            val entries = mutableMapOf<String, DownloadEntry>()
            val raw = prefs.getString(KEY_ENTRIES, null)
            if (raw != null) {
                val array = JSONArray(raw)
                for (index in 0 until array.length()) {
                    val item = array.optJSONObject(index) ?: continue
                    val track = trackFromJson(item.optJSONObject("track") ?: continue) ?: continue
                    val size = item.optLong("sizeBytes")
                    val downloadedAt = item.optLong("downloadedAt")
                    val file = audioFile(track.id)
                    if (!file.exists() || file.length() <= 0L) continue
                    entries[track.id] = DownloadEntry(
                        track = track,
                        sizeBytes = if (size > 0L) size else file.length(),
                        downloadedAt = downloadedAt,
                    )
                }
            }

            // Drop leftovers from an interrupted download or a stale index.
            val knownNames = entries.keys.mapTo(mutableSetOf()) { audioFile(it).name }
            directory.listFiles()?.forEach { file ->
                when {
                    file.name.endsWith(".part") -> file.delete()
                    file.name.endsWith(".audio") && file.name !in knownNames -> file.delete()
                }
            }

            _downloads.value = entries
        }
    }

    private fun persistIndex() {
        val array = JSONArray()
        _downloads.value.values.forEach { entry ->
            array.put(
                JSONObject().apply {
                    put("track", trackToJson(entry.track))
                    put("sizeBytes", entry.sizeBytes)
                    put("downloadedAt", entry.downloadedAt)
                },
            )
        }
        prefs.edit().putString(KEY_ENTRIES, array.toString()).apply()
    }

    private fun trackToJson(track: Track): JSONObject = JSONObject().apply {
        put("id", track.id)
        put("title", track.title)
        put("artist", track.artist)
        put("durationMs", track.durationMs)
        put("thumbnailUrl", track.thumbnailUrl.orEmpty())
    }

    private fun trackFromJson(json: JSONObject): Track? {
        val id = json.optString("id")
        if (id.isBlank()) return null
        return Track(
            id = id,
            title = json.optString("title"),
            artist = json.optString("artist"),
            durationMs = json.optLong("durationMs"),
            thumbnailUrl = json.optString("thumbnailUrl").takeIf { it.isNotBlank() },
        )
    }

    private companion object {
        const val KEY_ENTRIES = "entries_v1"
        const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/125.0 Mobile Safari/537.36"
    }
}
