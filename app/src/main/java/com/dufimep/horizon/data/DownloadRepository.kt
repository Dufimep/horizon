package com.dufimep.horizon.data

import android.content.Context
import android.os.Looper
import android.os.SystemClock
import com.dufimep.horizon.data.remote.YouTubeMusicSource
import com.dufimep.horizon.settings.SettingsRepository
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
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
    val bytesPerSecond: Long = 0L,
) {
    val fraction: Float?
        get() = if (total > 0L) (downloaded.toFloat() / total).coerceIn(0f, 1f) else null

    val etaSeconds: Long?
        get() = if (bytesPerSecond > 0L && total > downloaded) {
            (total - downloaded) / bytesPerSecond
        } else {
            null
        }
}

/**
 * Downloads audio into app-private storage and keeps a small JSON index.
 * Up to [MAX_CONCURRENT] files download in parallel, partial files resume with
 * HTTP Range requests, and transient failures retry with a short backoff.
 */
class DownloadRepository(
    context: Context,
    private val musicSource: YouTubeMusicSource,
    httpClient: OkHttpClient,
    private val settingsRepository: SettingsRepository,
) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("horizon_downloads", Context.MODE_PRIVATE)
    private val directory = File(appContext.filesDir, "downloads")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val client = httpClient.newBuilder()
        .callTimeout(0, TimeUnit.MILLISECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .build()

    private val _downloads = MutableStateFlow<Map<String, DownloadEntry>>(emptyMap())
    val downloads: StateFlow<List<DownloadEntry>> = _downloads
        .map { entries -> entries.values.sortedByDescending { it.downloadedAt } }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    private val _active = MutableStateFlow<Map<String, DownloadProgress>>(emptyMap())
    val active: StateFlow<List<DownloadProgress>> = _active
        .map { entries -> entries.values.sortedBy { it.title } }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    private val _queuedIds = MutableStateFlow<Set<String>>(emptySet())
    val queuedIds: StateFlow<Set<String>> = _queuedIds.asStateFlow()

    private val _failed = MutableStateFlow<Map<String, Track>>(emptyMap())
    val failedTracks: StateFlow<List<Track>> = _failed
        .map { tracks -> tracks.values.toList() }
        .stateIn(scope, SharingStarted.Eagerly, emptyList())

    private val _paused = MutableStateFlow(false)
    val paused: StateFlow<Boolean> = _paused.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val pending = ArrayDeque<Track>()
    private val workers = mutableSetOf<Job>()
    private val activeCalls = mutableMapOf<String, Call>()
    private val cancelled: MutableSet<String> = ConcurrentHashMap.newKeySet()

    @Volatile
    private var generation = 0

    init {
        loadIndex()
    }

    fun isDownloaded(trackId: String): Boolean = _downloads.value.containsKey(trackId)

    fun fileFor(trackId: String): File? {
        if (!_downloads.value.containsKey(trackId)) return null
        val file = audioFile(trackId)
        return file.takeIf { it.exists() && it.length() > 0L }
    }

    fun progressFor(trackId: String): DownloadProgress? = _active.value[trackId]

    fun totalSizeBytes(): Long = _downloads.value.values.sumOf { it.sizeBytes }

    fun enqueue(track: Track) = onMain {
        if (track.id.isBlank()) return@onMain
        if (isDownloaded(track.id)) return@onMain
        if (_active.value.containsKey(track.id)) return@onMain
        if (pending.any { it.id == track.id }) return@onMain

        cancelled.remove(track.id)
        _failed.update { it - track.id }
        _error.value = null
        pending.addLast(track)
        _queuedIds.value = pending.map { it.id }.toSet()
        pump()
    }

    fun retry(trackId: String) = onMain {
        val track = _failed.value[trackId] ?: return@onMain
        _failed.update { it - trackId }
        enqueue(track)
    }

    fun cancel(trackId: String) = onMain {
        val removed = pending.removeAll { it.id == trackId }
        if (removed) _queuedIds.value = pending.map { it.id }.toSet()

        cancelled.add(trackId)
        activeCalls[trackId]?.cancel()
        _failed.update { it - trackId }
    }

    fun remove(trackId: String) = onMain {
        cancel(trackId)
        audioFile(trackId).delete()
        partFile(trackId).delete()
        metaFile(trackId).delete()
        _downloads.update { it - trackId }
        persistIndex()
    }

    fun pauseAll() = onMain {
        if (_paused.value) return@onMain
        _paused.value = true
        activeCalls.values.forEach { it.cancel() }
    }

    fun resumeAll() = onMain {
        if (!_paused.value) return@onMain
        _paused.value = false
        pump()
    }

    fun clearFailed() = onMain {
        _failed.value = emptyMap()
        _error.value = null
    }

    fun clearAll() = onMain {
        generation++
        pending.clear()
        _queuedIds.value = emptySet()
        activeCalls.values.forEach { it.cancel() }
        activeCalls.clear()
        workers.forEach { it.cancel() }
        workers.clear()
        cancelled.clear()
        _paused.value = false
        _active.value = emptyMap()
        _failed.value = emptyMap()
        _error.value = null
        directory.listFiles()?.forEach { it.delete() }
        _downloads.value = emptyMap()
        persistIndex()
    }

    fun clearError() = onMain {
        _error.value = null
    }

    /** Serializes queue mutations on the main looper, whatever the caller. */
    private fun onMain(block: () -> Unit) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            block()
        } else {
            scope.launch { block() }
        }
    }

    private fun pump() {
        if (_paused.value) return
        while (workers.size < MAX_CONCURRENT && pending.isNotEmpty()) {
            val track = pending.removeFirst()
            _queuedIds.value = pending.map { it.id }.toSet()
            val run = generation
            val job = scope.launch(start = CoroutineStart.LAZY) {
                try {
                    download(track, run)
                } finally {
                    workers.remove(coroutineContext[Job])
                    pump()
                }
            }
            workers.add(job)
            job.start()
        }
    }

    private suspend fun download(track: Track, run: Int) {
        _active.update {
            it + (track.id to DownloadProgress(track.id, track.title, 0L, 0L))
        }
        val partial = partFile(track.id)
        var attempt = 0

        try {
            while (true) {
                if (run != generation || track.id in cancelled || _paused.value) return

                val meta = readMeta(track.id)
                val offset = if (partial.exists()) partial.length() else 0L
                if (meta != null && meta.total > 0L && offset >= meta.total) {
                    finalize(track, partial)
                    return
                }

                val quality = settingsRepository.downloadQuality.first()
                val url = withContext(Dispatchers.IO) {
                    musicSource.resolveDownloadUrl(track.id, quality)
                }
                if (run != generation || track.id in cancelled || _paused.value) return

                var restart = false
                try {
                    val builder = Request.Builder()
                        .url(url)
                        .header("User-Agent", USER_AGENT)
                    if (offset > 0L) {
                        builder.header("Range", "bytes=$offset-")
                        meta?.etag?.let { builder.header("If-Range", it) }
                    }

                    val call = client.newCall(builder.build())
                    activeCalls[track.id] = call

                    withContext(Dispatchers.IO) {
                        call.execute().use { response ->
                            if (response.code == 416) {
                                partial.delete()
                                metaFile(track.id).delete()
                                restart = true
                                return@use
                            }
                            if (!response.isSuccessful) {
                                throw IOException("Server membalas ${response.code}")
                            }

                            val resumed = response.code == 206
                            val startOffset = if (resumed) offset else 0L
                            if (!resumed && offset > 0L) partial.delete()

                            val body = response.body ?: throw IOException("Berkas kosong")
                            val remaining = body.contentLength()
                            val total = if (remaining > 0L) startOffset + remaining else 0L
                            val etag = response.header("ETag")
                            val lastModified = response.header("Last-Modified")

                            writeMeta(track.id, track, total, etag, lastModified)

                            var downloaded = startOffset
                            var sampleBytes = downloaded
                            var sampleAt = SystemClock.elapsedRealtime()

                            FileOutputStream(partial, resumed).use { output ->
                                body.byteStream().use { input ->
                                    val buffer = ByteArray(128 * 1024)
                                    while (true) {
                                        if (run != generation ||
                                            track.id in cancelled ||
                                            _paused.value
                                        ) {
                                            throw PauseDownload()
                                        }
                                        val read = input.read(buffer)
                                        if (read == -1) break
                                        output.write(buffer, 0, read)
                                        downloaded += read

                                        val now = SystemClock.elapsedRealtime()
                                        if (now - sampleAt >= 400L ||
                                            downloaded - sampleBytes >= 1024 * 1024
                                        ) {
                                            val elapsed = (now - sampleAt).coerceAtLeast(1L)
                                            val speed =
                                                ((downloaded - sampleBytes) * 1000L / elapsed)
                                                    .coerceAtLeast(0L)
                                            sampleBytes = downloaded
                                            sampleAt = now
                                            report(track, downloaded, total, speed, run)
                                            writeMeta(
                                                track.id,
                                                track,
                                                total,
                                                etag,
                                                lastModified,
                                            )
                                        }
                                    }
                                }
                            }

                            if (partial.length() <= 0L) throw IOException("Unduhan kosong")
                            report(track, downloaded, total, 0L, run)
                            writeMeta(track.id, track, total, etag, lastModified)
                        }
                    }

                    if (restart) {
                        attempt = 0
                        continue
                    }
                    if (run != generation || track.id in cancelled || _paused.value) return
                    finalize(track, partial)
                    return
                } catch (error: PauseDownload) {
                    return
                } catch (error: IOException) {
                    if (run != generation || track.id in cancelled || _paused.value) return
                    attempt++
                    if (attempt > MAX_RETRIES) throw error
                    delay(1_000L * attempt)
                } finally {
                    activeCalls.remove(track.id)
                }
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            if (run == generation && track.id !in cancelled && !_paused.value) {
                _failed.update { it + (track.id to track) }
                _error.value = "Gagal mengunduh \"${track.title}\"."
            }
        } finally {
            _active.update { it - track.id }
            if (
                _paused.value &&
                run == generation &&
                !_downloads.value.containsKey(track.id) &&
                track.id !in cancelled
            ) {
                if (pending.none { it.id == track.id }) {
                    pending.addFirst(track)
                    _queuedIds.value = pending.map { it.id }.toSet()
                }
            }
            cancelled.remove(track.id)
        }
    }

    private fun report(track: Track, downloaded: Long, total: Long, speed: Long, run: Int) {
        if (run != generation || track.id in cancelled) return
        _active.update {
            it + (
                track.id to DownloadProgress(
                    trackId = track.id,
                    title = track.title,
                    downloaded = downloaded,
                    total = total,
                    bytesPerSecond = speed,
                )
                )
        }
    }

    private fun finalize(track: Track, partial: File) {
        if (_downloads.value.containsKey(track.id)) {
            partial.delete()
            metaFile(track.id).delete()
            return
        }

        val target = audioFile(track.id)
        if (target.exists()) target.delete()
        if (!partial.renameTo(target)) {
            partial.copyTo(target, overwrite = true)
            partial.delete()
        }
        metaFile(track.id).delete()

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
        _failed.update { it - track.id }
    }

    private fun audioFile(trackId: String): File = File(directory, "${safeId(trackId)}.audio")

    private fun partFile(trackId: String): File = File(directory, "${safeId(trackId)}.part")

    private fun metaFile(trackId: String): File = File(directory, "${safeId(trackId)}.meta")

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

            val knownNames = entries.keys.mapTo(mutableSetOf()) { audioFile(it).name }
            val resumable = mutableListOf<Track>()
            directory.listFiles()?.forEach { file ->
                when {
                    file.name.endsWith(".part") -> {
                        val id = file.name.removeSuffix(".part")
                        if (id !in entries && file.length() > 0L) {
                            trackFromMeta(id)?.let { resumable.add(it) }
                                ?: file.delete()
                        } else {
                            file.delete()
                        }
                    }
                    file.name.endsWith(".meta") -> {
                        val id = file.name.removeSuffix(".meta")
                        if (!partFile(id).exists()) file.delete()
                    }
                    file.name.endsWith(".audio") && file.name !in knownNames -> file.delete()
                }
            }

            _downloads.value = entries
            resumable.sortedBy { it.title }.forEach { pending.addLast(it) }
            if (pending.isNotEmpty()) {
                _queuedIds.value = pending.map { it.id }.toSet()
                pump()
            }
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

    private fun writeMeta(
        trackId: String,
        track: Track,
        total: Long,
        etag: String?,
        lastModified: String?,
    ) {
        runCatching {
            directory.mkdirs()
            metaFile(trackId).writeText(
                JSONObject().apply {
                    put("track", trackToJson(track))
                    put("total", total)
                    put("etag", etag.orEmpty())
                    put("lastModified", lastModified.orEmpty())
                }.toString(),
            )
        }
    }

    private fun readMeta(trackId: String): PartialMeta? {
        val file = metaFile(trackId)
        if (!file.exists()) return null
        return runCatching {
            val json = JSONObject(file.readText())
            PartialMeta(
                total = json.optLong("total"),
                etag = json.optString("etag").takeIf { it.isNotBlank() },
            )
        }.getOrNull()
    }

    private fun trackFromMeta(trackId: String): Track? {
        val file = metaFile(trackId)
        if (!file.exists()) return null
        return runCatching {
            val json = JSONObject(file.readText())
            trackFromJson(json.optJSONObject("track") ?: return@runCatching null)
        }.getOrNull()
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

    private data class PartialMeta(
        val total: Long,
        val etag: String?,
    )

    private class PauseDownload : Exception()

    private companion object {
        const val KEY_ENTRIES = "entries_v1"
        const val MAX_CONCURRENT = 3
        const val MAX_RETRIES = 3
        const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/125.0 Mobile Safari/537.36"
    }
}
