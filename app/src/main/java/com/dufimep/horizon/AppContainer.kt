package com.dufimep.horizon

import android.content.Context
import android.net.Uri
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import com.dufimep.horizon.data.LibraryRepository
import com.dufimep.horizon.data.RecommendationEngine
import com.dufimep.horizon.data.TasteRepository
import com.dufimep.horizon.data.lyrics.LyricsRepository
import com.dufimep.horizon.data.remote.YouTubeMusicSource
import com.dufimep.horizon.playback.PlaybackManager
import com.dufimep.horizon.settings.SettingsRepository
import com.dufimep.horizon.update.UpdateRepository
import okhttp3.OkHttpClient
import java.io.IOException
import java.util.concurrent.TimeUnit

@OptIn(UnstableApi::class)
class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .callTimeout(45, TimeUnit.SECONDS)
        .build()

    val musicSource = YouTubeMusicSource(httpClient)
    val settingsRepository = SettingsRepository(appContext)
    val updateRepository = UpdateRepository(appContext, settingsRepository, httpClient)
    val tasteRepository = TasteRepository(appContext)
    val libraryRepository = LibraryRepository(appContext)
    val lyricsRepository = LyricsRepository(appContext, httpClient)
    val recommendationEngine = RecommendationEngine(musicSource, tasteRepository)

    private val resolvingDataSourceFactory = ResolvingDataSource.Factory(
        DefaultHttpDataSource.Factory()
            .setUserAgent(USER_AGENT)
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(20_000)
            .setReadTimeoutMs(30_000),
    ) { dataSpec ->
        val uri = dataSpec.uri
        if (uri.scheme == "horizon" && uri.host == "track") {
            val videoId = uri.lastPathSegment ?: throw IOException("Video ID kosong")
            val streamUrl = musicSource.resolveStreamUrl(videoId)
            dataSpec.withUri(Uri.parse(streamUrl))
        } else {
            dataSpec
        }
    }

    val mediaSourceFactory: MediaSource.Factory =
        DefaultMediaSourceFactory(resolvingDataSourceFactory)

    val playbackManager = PlaybackManager(
        context = appContext,
        settingsRepository = settingsRepository,
        tasteRepository = tasteRepository,
        libraryRepository = libraryRepository,
        recommendationEngine = recommendationEngine,
    )

    private companion object {
        const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 " +
                "(KHTML, like Gecko) Chrome/125.0 Mobile Safari/537.36"
    }
}
