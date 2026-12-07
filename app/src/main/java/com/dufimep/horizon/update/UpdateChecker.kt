package com.dufimep.horizon.update

import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

data class UpdateInfo(
    val versionName: String,
    val notes: String,
    val apkUrl: String,
    val sizeBytes: Long,
)

/**
 * Reads the latest stable release from the public GitHub repository.
 * No token is required: Horizon only checks once a day, well below GitHub's
 * anonymous rate limit.
 */
class UpdateChecker(
    private val client: OkHttpClient,
) {
    suspend fun latest(): UpdateInfo? = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url(RELEASES_URL)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", USER_AGENT)
            .build()

        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("GitHub membalas ${response.code}")
            }
            val body = response.body?.string().orEmpty()
            parseRelease(body)
        }
    }

    private fun parseRelease(body: String): UpdateInfo? {
        if (body.isBlank()) return null
        val json = JSONObject(body)
        if (json.optBoolean("draft") || json.optBoolean("prerelease")) return null

        val version = json.optString("tag_name")
            .trim()
            .removePrefix("v")
            .removePrefix("V")
        if (version.isBlank()) return null

        val assets = json.optJSONArray("assets") ?: return null
        var apkUrl: String? = null
        var apkSize = 0L
        for (index in 0 until assets.length()) {
            val asset = assets.optJSONObject(index) ?: continue
            val name = asset.optString("name")
            if (!name.endsWith(".apk", ignoreCase = true)) continue
            val url = asset.optString("browser_download_url")
            if (url.isBlank()) continue
            if (name == "Horizon.apk") {
                apkUrl = url
                apkSize = asset.optLong("size")
                break
            }
            if (apkUrl == null) {
                apkUrl = url
                apkSize = asset.optLong("size")
            }
        }
        val downloadUrl = apkUrl ?: return null

        return UpdateInfo(
            versionName = version,
            notes = json.optString("body").orEmpty(),
            apkUrl = downloadUrl,
            sizeBytes = apkSize,
        )
    }

    companion object {
        private const val RELEASES_URL =
            "https://api.github.com/repos/Dufimep/horizon/releases/latest"
        private const val USER_AGENT = "Horizon-Android"

        /** Compares dotted versions segment by segment, so 0.10.0 > 0.9.0. */
        fun isNewer(remote: String, current: String): Boolean {
            val remoteParts = parseVersion(remote)
            val currentParts = parseVersion(current)
            val size = maxOf(remoteParts.size, currentParts.size)
            for (index in 0 until size) {
                val left = remoteParts.getOrElse(index) { 0 }
                val right = currentParts.getOrElse(index) { 0 }
                if (left != right) return left > right
            }
            return false
        }

        private fun parseVersion(version: String): List<Int> =
            version
                .substringBefore('-')
                .substringBefore('+')
                .split('.')
                .mapNotNull { part -> part.takeWhile { it.isDigit() }.toIntOrNull() }
    }
}
