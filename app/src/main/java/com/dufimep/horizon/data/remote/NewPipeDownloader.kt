package com.dufimep.horizon.data.remote

import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response

class NewPipeDownloader(
    private val client: OkHttpClient,
) : Downloader() {

    override fun execute(request: Request): Response {
        val contentType = request.headers()["Content-Type"]?.firstOrNull()?.toMediaTypeOrNull()
        val body = request.dataToSend()?.toRequestBody(contentType)

        val builder = okhttp3.Request.Builder().url(request.url())
        when (request.httpMethod().uppercase()) {
            "GET" -> builder.get()
            "HEAD" -> builder.head()
            "POST" -> builder.post(body ?: ByteArray(0).toRequestBody(contentType))
            else -> builder.method(request.httpMethod(), body)
        }

        request.headers().forEach { (name, values) ->
            if (name.lowercase() !in HOP_BY_HOP_HEADERS) {
                values.forEach { value -> builder.addHeader(name, value) }
            }
        }

        client.newCall(builder.build()).execute().use { response ->
            val responseBody = if (request.httpMethod().equals("HEAD", ignoreCase = true)) {
                ""
            } else {
                response.body?.string().orEmpty()
            }
            return Response(
                response.code,
                response.message,
                response.headers.toMultimap(),
                responseBody,
                response.request.url.toString(),
            )
        }
    }

    private companion object {
        val HOP_BY_HOP_HEADERS = setOf(
            "content-length",
            "content-type",
            "host",
            "connection",
            "transfer-encoding",
            "accept-encoding",
        )
    }
}
