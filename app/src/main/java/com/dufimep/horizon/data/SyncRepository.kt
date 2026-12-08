package com.dufimep.horizon.data

import android.content.Context
import android.net.Uri
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.Credentials
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody

data class SyncProfile(
    val name: String = "",
    val email: String = "",
)

data class SyncState(
    val profile: SyncProfile = SyncProfile(),
    val webdavUrl: String = "",
    val webdavUser: String = "",
    val hasPassword: Boolean = false,
    val lastSyncAt: Long = 0L,
    val syncing: Boolean = false,
    val message: String? = null,
    val error: Boolean = false,
)

data class SyncResult(
    val success: Boolean,
    val message: String,
)

/**
 * Local profile plus portable library sync. Horizon deliberately does not ask
 * for a Google/YouTube password: data is backed up to a file or to any WebDAV
 * server the listener already trusts (Nextcloud, Synology, etc.).
 */
class SyncRepository(
    context: Context,
    private val libraryRepository: LibraryRepository,
    httpClient: OkHttpClient,
) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("horizon_sync", Context.MODE_PRIVATE)
    private val client = httpClient.newBuilder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .callTimeout(90, TimeUnit.SECONDS)
        .build()

    private val _state = MutableStateFlow(loadState())
    val state: StateFlow<SyncState> = _state.asStateFlow()

    private fun loadState(): SyncState = SyncState(
        profile = SyncProfile(
            name = prefs.getString(KEY_NAME, "").orEmpty(),
            email = prefs.getString(KEY_EMAIL, "").orEmpty(),
        ),
        webdavUrl = prefs.getString(KEY_URL, "").orEmpty(),
        webdavUser = prefs.getString(KEY_USER, "").orEmpty(),
        hasPassword = !prefs.getString(KEY_PASSWORD, "").isNullOrBlank(),
        lastSyncAt = prefs.getLong(KEY_LAST_SYNC, 0L),
    )

    fun saveProfile(name: String, email: String) {
        val cleanName = name.trim().take(48)
        val cleanEmail = email.trim().take(80)
        prefs.edit()
            .putString(KEY_NAME, cleanName)
            .putString(KEY_EMAIL, cleanEmail)
            .apply()
        _state.value = _state.value.copy(
            profile = SyncProfile(cleanName, cleanEmail),
            message = "Profil diperbarui.",
            error = false,
        )
    }

    fun saveWebdav(url: String, user: String, password: String) {
        val cleanUrl = url.trim()
        val cleanUser = user.trim()
        val existingPassword = prefs.getString(KEY_PASSWORD, "").orEmpty()
        val cleanPassword = password.ifBlank { existingPassword }
        prefs.edit()
            .putString(KEY_URL, cleanUrl)
            .putString(KEY_USER, cleanUser)
            .putString(KEY_PASSWORD, cleanPassword)
            .apply()
        _state.value = _state.value.copy(
            webdavUrl = cleanUrl,
            webdavUser = cleanUser,
            hasPassword = cleanPassword.isNotBlank(),
            message = "Pengaturan sinkronisasi disimpan.",
            error = false,
        )
    }

    fun clearWebdav() {
        prefs.edit()
            .remove(KEY_URL)
            .remove(KEY_USER)
            .remove(KEY_PASSWORD)
            .apply()
        _state.value = _state.value.copy(
            webdavUrl = "",
            webdavUser = "",
            hasPassword = false,
            message = "Sinkronisasi WebDAV dimatikan.",
            error = false,
        )
    }

    suspend fun backupTo(uri: Uri): SyncResult = withContext(Dispatchers.IO) {
        runCatching {
            val json = libraryRepository.exportJson()
            val output = appContext.contentResolver.openOutputStream(uri, "wt")
                ?: throw IOException("Tidak bisa membuka berkas")
            output.use { it.write(json.toByteArray(Charsets.UTF_8)) }
            SyncResult(true, "Cadangan tersimpan.")
        }.getOrElse { error ->
            SyncResult(false, error.message ?: "Gagal menyimpan cadangan.")
        }
    }

    suspend fun restoreFrom(uri: Uri): SyncResult = withContext(Dispatchers.IO) {
        runCatching {
            val raw = appContext.contentResolver.openInputStream(uri)
                ?.use { it.readBytes().toString(Charsets.UTF_8) }
                ?: throw IOException("Tidak bisa membaca berkas")
            if (!libraryRepository.importJson(raw, merge = true)) {
                throw IOException("Berkas cadangan tidak valid")
            }
            SyncResult(true, "Cadangan dipulihkan dan digabungkan.")
        }.getOrElse { error ->
            SyncResult(false, error.message ?: "Gagal memulihkan cadangan.")
        }
    }

    suspend fun syncNow(): SyncResult {
        val url = _state.value.webdavUrl
        if (url.isBlank()) {
            return SyncResult(false, "Atur alamat WebDAV terlebih dahulu.")
        }
        _state.value = _state.value.copy(syncing = true, message = null, error = false)
        return withContext(Dispatchers.IO) {
            runCatching {
                val request = authorized(Request.Builder().url(url).get()).build()
                val remote: String? = client.newCall(request).execute().use { response ->
                    when {
                        response.isSuccessful -> response.body?.string()
                        response.code == 404 -> null
                        response.code == 401 || response.code == 403 ->
                            throw IOException("Nama pengguna atau sandi WebDAV salah.")
                        else -> throw IOException("Server membalas ${response.code}.")
                    }
                }

                if (!remote.isNullOrBlank() &&
                    !libraryRepository.importJson(remote, merge = true)
                ) {
                    throw IOException("Cadangan di server tidak valid.")
                }

                val payload = libraryRepository.exportJson()
                    .toRequestBody(JSON_MEDIA)
                val put = authorized(
                    Request.Builder().url(url).put(payload),
                ).build()
                client.newCall(put).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("Gagal mengunggah: ${response.code}.")
                    }
                }

                val now = System.currentTimeMillis()
                prefs.edit().putLong(KEY_LAST_SYNC, now).apply()
                _state.value = _state.value.copy(
                    syncing = false,
                    lastSyncAt = now,
                    message = "Sinkronisasi selesai.",
                    error = false,
                )
                SyncResult(true, "Sinkronisasi selesai.")
            }.getOrElse { error ->
                _state.value = _state.value.copy(
                    syncing = false,
                    message = error.message ?: "Sinkronisasi gagal.",
                    error = true,
                )
                SyncResult(false, error.message ?: "Sinkronisasi gagal.")
            }
        }
    }

    fun clearMessage() {
        _state.value = _state.value.copy(message = null)
    }

    private fun authorized(builder: Request.Builder): Request.Builder {
        val user = _state.value.webdavUser
        val password = prefs.getString(KEY_PASSWORD, "").orEmpty()
        if (user.isNotBlank() || password.isNotBlank()) {
            builder.header("Authorization", Credentials.basic(user, password))
        }
        return builder
    }

    private companion object {
        val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
        const val KEY_NAME = "profile_name"
        const val KEY_EMAIL = "profile_email"
        const val KEY_URL = "webdav_url"
        const val KEY_USER = "webdav_user"
        const val KEY_PASSWORD = "webdav_password"
        const val KEY_LAST_SYNC = "last_sync_at"
    }
}
