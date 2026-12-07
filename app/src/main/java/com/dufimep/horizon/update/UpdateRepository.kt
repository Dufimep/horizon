package com.dufimep.horizon.update

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.dufimep.horizon.BuildConfig
import com.dufimep.horizon.settings.SettingsRepository
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

sealed interface UpdateState {
    object Idle : UpdateState
    object Checking : UpdateState
    data class UpToDate(val checkedAt: Long) : UpdateState
    data class Available(val info: UpdateInfo) : UpdateState
    data class Downloading(
        val info: UpdateInfo,
        val downloaded: Long,
        val total: Long,
    ) : UpdateState {
        val progress: Float?
            get() = if (total > 0L) (downloaded.toFloat() / total).coerceIn(0f, 1f) else null
    }
    data class Ready(val info: UpdateInfo, val file: File) : UpdateState
    data class Failed(val message: String) : UpdateState
}

enum class InstallResult {
    STARTED,
    NEEDS_PERMISSION,
    FAILED,
}

/**
 * Owns the whole update flow: check, download, verify and hand the APK to the
 * system installer. It is created once in [com.dufimep.horizon.AppContainer] so
 * a download keeps running even if the Settings screen is closed.
 */
class UpdateRepository(
    context: Context,
    private val settingsRepository: SettingsRepository,
    httpClient: OkHttpClient,
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val checker = UpdateChecker(httpClient)

    // Downloads can take longer than regular API calls, so they get their own
    // client without the 45 second call timeout.
    private val downloadClient = httpClient.newBuilder()
        .callTimeout(0, TimeUnit.MILLISECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val _state = MutableStateFlow<UpdateState>(UpdateState.Idle)
    val state: StateFlow<UpdateState> = _state.asStateFlow()

    private var job: Job? = null

    /** Called once when the app opens; at most one network check per day. */
    fun checkIfDue() {
        if (job?.isActive == true) return
        if (_state.value is UpdateState.Downloading || _state.value is UpdateState.Ready) return
        job = scope.launch {
            val enabled = settingsRepository.autoUpdateCheck.first()
            if (!enabled) return@launch
            val lastCheck = settingsRepository.lastUpdateCheckAt.first()
            if (System.currentTimeMillis() - lastCheck < CHECK_INTERVAL_MS) return@launch
            check(manual = false)
        }
    }

    fun checkNow() {
        if (job?.isActive == true) return
        if (_state.value is UpdateState.Downloading || _state.value is UpdateState.Ready) return
        job = scope.launch { check(manual = true) }
    }

    private suspend fun check(manual: Boolean) {
        _state.value = UpdateState.Checking
        try {
            val info = checker.latest()
            val checkedAt = System.currentTimeMillis()
            settingsRepository.markUpdateChecked(checkedAt)

            if (info == null || !UpdateChecker.isNewer(info.versionName, BuildConfig.VERSION_NAME)) {
                _state.value = UpdateState.UpToDate(checkedAt)
                return
            }

            if (!manual && settingsRepository.skippedVersion.first() == info.versionName) {
                _state.value = UpdateState.UpToDate(checkedAt)
                return
            }

            _state.value = UpdateState.Available(info)
        } catch (error: Exception) {
            _state.value = UpdateState.Failed(error.toUserMessage())
        }
    }

    fun download() {
        val available = _state.value as? UpdateState.Available ?: return
        if (job?.isActive == true) return
        job = scope.launch {
            val info = available.info
            _state.value = UpdateState.Downloading(info, 0L, info.sizeBytes)
            try {
                val file = withContext(Dispatchers.IO) {
                    downloadApk(info) { downloaded, total ->
                        _state.value = UpdateState.Downloading(info, downloaded, total)
                    }
                }
                val problem = withContext(Dispatchers.IO) { validateApk(file) }
                if (problem != null) {
                    file.delete()
                    _state.value = UpdateState.Failed(problem)
                } else {
                    _state.value = UpdateState.Ready(info, file)
                    // The user already tapped "Unduh & pasang", so continue
                    // straight to the system installer when allowed.
                    if (ApkInstaller.canInstall(appContext)) {
                        ApkInstaller.install(appContext, file)
                    }
                }
            } catch (error: Exception) {
                _state.value = UpdateState.Failed(error.toUserMessage())
            }
        }
    }

    fun install(): InstallResult {
        val ready = _state.value as? UpdateState.Ready ?: return InstallResult.FAILED
        if (!ApkInstaller.canInstall(appContext)) {
            ApkInstaller.openPermissionSettings(appContext)
            return InstallResult.NEEDS_PERMISSION
        }
        return if (ApkInstaller.install(appContext, ready.file)) {
            InstallResult.STARTED
        } else {
            InstallResult.FAILED
        }
    }

    /** "Nanti" leaves the update visible in Settings. */
    fun skipCurrentVersion() {
        val available = _state.value as? UpdateState.Available ?: return
        scope.launch {
            settingsRepository.skipVersion(available.info.versionName)
            _state.value = UpdateState.UpToDate(System.currentTimeMillis())
        }
    }

    fun clearSkippedVersion() {
        scope.launch { settingsRepository.clearSkippedVersion() }
    }

    fun reset() {
        if (job?.isActive == true) return
        _state.value = UpdateState.Idle
    }

    private fun downloadApk(
        info: UpdateInfo,
        onProgress: (downloaded: Long, total: Long) -> Unit,
    ): File {
        val directory = File(appContext.cacheDir, "updates").apply { mkdirs() }
        directory.listFiles()?.forEach { old -> if (old.isFile) old.delete() }
        val target = File(directory, "Horizon-${info.versionName}.apk")

        val request = Request.Builder()
            .url(info.apkUrl)
            .header("User-Agent", "Horizon-Android")
            .build()

        downloadClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("Unduhan gagal (${response.code})")
            }
            val body = response.body ?: throw IOException("Berkas unduhan kosong")
            val total = body.contentLength().takeIf { it > 0L } ?: info.sizeBytes
            var downloaded = 0L
            var lastReport = 0L

            body.byteStream().use { input ->
                target.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        downloaded += read
                        if (downloaded - lastReport >= 256 * 1024) {
                            lastReport = downloaded
                            onProgress(downloaded, total)
                        }
                    }
                }
            }
            onProgress(downloaded, total)

            if (total > 0L && target.length() != total) {
                target.delete()
                throw IOException("Unduhan tidak lengkap")
            }
        }
        return target
    }

    /**
     * Makes sure the downloaded file is really Horizon and was signed with the
     * same key as the installed app. This blocks tampered mirrors or a wrong
     * asset from being offered to the package installer.
     */
    private fun validateApk(file: File): String? {
        if (!file.exists() || file.length() == 0L) return "Berkas unduhan kosong."
        val packageManager = appContext.packageManager
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            PackageManager.GET_SIGNING_CERTIFICATES
        } else {
            @Suppress("DEPRECATION")
            PackageManager.GET_SIGNATURES
        }

        val archive = packageManager.getPackageArchiveInfo(file.absolutePath, flags)
            ?: return "APK tidak valid."
        if (archive.packageName != appContext.packageName) {
            return "APK bukan Horizon."
        }

        val remoteSignatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            archive.signingInfo?.apkContentsSigners
        } else {
            @Suppress("DEPRECATION")
            archive.signatures
        }.orEmpty()
        if (remoteSignatures.isEmpty()) return "APK tidak bertanda tangan."

        val installed = packageManager.getPackageInfo(appContext.packageName, flags)
        val localSignatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            installed.signingInfo?.apkContentsSigners
        } else {
            @Suppress("DEPRECATION")
            installed.signatures
        }.orEmpty()
        if (localSignatures.isEmpty()) return "Tanda tangan aplikasi tidak terbaca."

        val localDigests = localSignatures.map { digestOf(it.toByteArray()) }.toSet()
        val matches = remoteSignatures.any { digestOf(it.toByteArray()) in localDigests }
        return if (matches) null else "Tanda tangan APK tidak cocok."
    }

    private fun digestOf(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256")
            .digest(bytes)
            .joinToString(separator = "") { byte -> "%02x".format(byte) }

    private fun Throwable.toUserMessage(): String = when {
        this is IOException && message?.startsWith("GitHub") == true ->
            "GitHub tidak dapat dihubungi. Coba lagi nanti."
        this is IOException && message?.startsWith("Unduhan gagal") == true ->
            message ?: "Unduhan gagal."
        this is IOException -> "Tidak ada koneksi internet."
        else -> "Pembaruan gagal diproses."
    }

    private companion object {
        const val CHECK_INTERVAL_MS = 24L * 60L * 60L * 1000L
    }
}
