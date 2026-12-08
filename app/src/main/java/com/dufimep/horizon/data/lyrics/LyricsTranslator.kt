package com.dufimep.horizon.data.lyrics

import android.text.Html
import java.io.IOException
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray

/**
 * Last-resort lyric translator. It tries the lightweight Google Translate
 * endpoint first and falls back to MyMemory, so a blocked/limited request does
 * not break the whole feature. Results are cached by [LyricsRepository], so a
 * song is only translated once per language.
 */
class LyricsTranslator(
    private val client: OkHttpClient,
) {
    private enum class Provider { GOOGLE, MY_MEMORY }

    fun translate(lines: List<String>, sourceCode: String?, targetCode: String): List<String>? {
        val chunks = buildChunks(lines) ?: return null
        if (chunks.isEmpty()) return emptyList()

        var provider = Provider.GOOGLE
        val output = ArrayList<String>(lines.size)
        for (chunk in chunks) {
            var translated = when (provider) {
                Provider.GOOGLE -> google(chunk.text, targetCode) ?: run {
                    provider = Provider.MY_MEMORY
                    myMemory(chunk.text, sourceCode, targetCode)
                }
                Provider.MY_MEMORY -> myMemory(chunk.text, sourceCode, targetCode)
            }
            var parts = translated?.splitLines().orEmpty()
            if (parts.size != chunk.lines.size && provider == Provider.GOOGLE) {
                provider = Provider.MY_MEMORY
                translated = myMemory(chunk.text, sourceCode, targetCode)
                parts = translated?.splitLines().orEmpty()
            }
            if (parts.size != chunk.lines.size) return null
            output.addAll(parts)
        }
        return output
    }

    private fun String.splitLines(): List<String> =
        replace("\r", "")
            .split('\n')
            .map { it.trim() }
            .filter { it.isNotEmpty() }

    private fun buildChunks(lines: List<String>): List<Chunk>? {
        val chunks = mutableListOf<Chunk>()
        var current = mutableListOf<String>()
        var currentBytes = 0

        fun flush() {
            if (current.isNotEmpty()) {
                chunks.add(Chunk(current.toList()))
                current = mutableListOf()
                currentBytes = 0
            }
        }

        for (line in lines) {
            val trimmed = line.trim()
            if (trimmed.isEmpty()) continue
            val bytes = trimmed.toByteArray(Charsets.UTF_8).size
            if (bytes > MAX_CHUNK_BYTES) return null
            if (current.isNotEmpty() && currentBytes + bytes + 1 > MAX_CHUNK_BYTES) flush()
            current.add(trimmed)
            currentBytes += bytes + 1
        }
        flush()
        return chunks
    }

    private fun google(text: String, targetCode: String): String? {
        val url = "https://translate.googleapis.com/translate_a/single".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("client", "gtx")
            ?.addQueryParameter("sl", "auto")
            ?.addQueryParameter("tl", targetCode)
            ?.addQueryParameter("dt", "t")
            ?.addQueryParameter("q", text)
            ?.build() ?: return null
        val body = execute(url) ?: return null
        return runCatching {
            val root = JSONArray(body)
            val sentences = root.optJSONArray(0) ?: return null
            buildString {
                for (index in 0 until sentences.length()) {
                    val part = sentences.optJSONArray(index) ?: continue
                    append(part.optString(0))
                }
            }.takeIf { it.isNotBlank() }
        }.getOrNull()
    }

    private fun myMemory(text: String, sourceCode: String?, targetCode: String): String? {
        val source = sourceCode?.takeIf { it in SUPPORTED_CODES } ?: "en"
        if (source == targetCode) return text
        val url = "https://api.mymemory.translated.net/get".toHttpUrlOrNull()
            ?.newBuilder()
            ?.addQueryParameter("q", text)
            ?.addQueryParameter("langpair", "$source|$targetCode")
            ?.build() ?: return null
        val body = execute(url) ?: return null
        return runCatching {
            val response = org.json.JSONObject(body).optJSONObject("responseData")
                ?: return null
            val translated = response.optString("translatedText")
            if (translated.isBlank() || translated.contains("MYMEMORY WARNING")) return null
            Html.fromHtml(translated, Html.FROM_HTML_MODE_LEGACY).toString()
        }.getOrNull()
    }

    private fun execute(url: okhttp3.HttpUrl): String? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .header("Accept", "application/json")
            .build()
        return try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return null
                response.body?.string()
            }
        } catch (_: IOException) {
            null
        }
    }

    private data class Chunk(val lines: List<String>) {
        val text: String = lines.joinToString("\n")
    }

    private companion object {
        const val MAX_CHUNK_BYTES = 420
        const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/125.0 Mobile Safari/537.36"
        val SUPPORTED_CODES = setOf(
            "id", "en", "ja", "ko", "zh", "ru", "ar", "th", "hi", "he", "el",
            "es", "fr", "de", "pt", "it", "nl", "tr", "vi", "fil",
        )
    }
}
