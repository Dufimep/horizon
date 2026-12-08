package com.dufimep.horizon.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import android.os.Bundle
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.core.graphics.drawable.toBitmap
import coil.imageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.dufimep.horizon.AppContainer
import com.dufimep.horizon.HorizonApp
import com.dufimep.horizon.MainActivity
import com.dufimep.horizon.R
import com.dufimep.horizon.playback.PlayerUiState
import com.dufimep.horizon.settings.AppLanguage
import com.dufimep.horizon.settings.localizedFor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

private data class WidgetSnapshot(
    val title: String = "",
    val artist: String = "",
    val artworkUrl: String? = null,
    val isPlaying: Boolean = false,
    val hasPrevious: Boolean = false,
    val hasNext: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
)

private data class CachedWidget(
    val snapshot: WidgetSnapshot,
    val language: AppLanguage,
)

object NowPlayingWidgetUpdater {
    const val ACTION_TOGGLE = "com.dufimep.horizon.widget.TOGGLE"
    const val ACTION_NEXT = "com.dufimep.horizon.widget.NEXT"
    const val ACTION_PREVIOUS = "com.dufimep.horizon.widget.PREVIOUS"

    private const val PREFS = "horizon_widget"
    private const val KEY_TITLE = "title"
    private const val KEY_ARTIST = "artist"
    private const val KEY_ARTWORK = "artwork"
    private const val KEY_PLAYING = "playing"
    private const val KEY_HAS_PREVIOUS = "has_previous"
    private const val KEY_HAS_NEXT = "has_next"
    private const val KEY_POSITION = "position"
    private const val KEY_DURATION = "duration"
    private const val KEY_LANGUAGE = "language"
    private const val PROGRESS_INTERVAL_MS = 5_000L
    private const val COMPACT_MAX_WIDTH_DP = 249

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var started = false
    private var lastSignature: String? = null
    private var lastProgressAt = 0L
    private var lastProgressValue = -1
    private var lastBitmapUrl: String? = null
    private var lastBitmap: Bitmap? = null

    fun start(context: Context, container: AppContainer) {
        if (started) return
        started = true
        val appContext = context.applicationContext

        scope.launch {
            combine(
                container.playbackManager.state,
                container.settingsRepository.appLanguage,
            ) { state, language -> state to language }
                .collect { (state, language) ->
                    handleState(appContext, state, language)
                }
        }
    }

    private suspend fun handleState(
        context: Context,
        state: PlayerUiState,
        language: AppLanguage,
    ) {
        if (!state.connected) {
            if (lastSignature == null) {
                loadCached(context)?.let { cached ->
                    lastSignature = signature(cached.snapshot, cached.language)
                    render(context, cached.snapshot, cached.language)
                }
            }
            return
        }

        val snapshot = state.toSnapshot()
        val now = SystemClock.elapsedRealtime()

        if (snapshot.title.isBlank()) {
            clearCache(context)
            val emptySignature = signature(snapshot, language) + "|empty"
            if (emptySignature != lastSignature) {
                lastSignature = emptySignature
                render(context, snapshot, language)
            }
            return
        }

        val nextSignature = signature(snapshot, language)
        if (nextSignature != lastSignature) {
            lastSignature = nextSignature
            lastProgressAt = now
            saveCache(context, snapshot, language)
            render(context, snapshot, language)
        } else if (now - lastProgressAt >= PROGRESS_INTERVAL_MS) {
            lastProgressAt = now
            updateProgress(context, snapshot)
        }
    }

    private fun signature(snapshot: WidgetSnapshot, language: AppLanguage): String =
        listOf(
            language.name,
            snapshot.title,
            snapshot.artist,
            snapshot.artworkUrl.orEmpty(),
            snapshot.isPlaying,
            snapshot.hasPrevious,
            snapshot.hasNext,
            snapshot.durationMs,
        ).joinToString("|")

    private suspend fun render(
        context: Context,
        snapshot: WidgetSnapshot,
        language: AppLanguage,
    ) {
        val localized = context.localizedFor(language)
        val bitmap = if (snapshot.artworkUrl.isNullOrBlank()) {
            null
        } else {
            loadArtwork(context, snapshot.artworkUrl)
        }
        val normal = buildViews(localized, snapshot, bitmap, compact = false)
        val compact = buildViews(localized, snapshot, bitmap, compact = true)
        updateAllWidgets(localized, normal, compact)
    }

    private fun updateProgress(context: Context, snapshot: WidgetSnapshot) {
        if (snapshot.durationMs <= 0L) return
        val progress = progressOf(snapshot)
        if (progress == lastProgressValue) return
        lastProgressValue = progress
        val normal = RemoteViews(context.packageName, R.layout.widget_now_playing).apply {
            setProgressBar(R.id.widget_progress, 1000, progress, false)
        }
        val compact =
            RemoteViews(context.packageName, R.layout.widget_now_playing_compact).apply {
                setProgressBar(R.id.widget_progress, 1000, progress, false)
            }
        updateAllWidgets(context, normal, compact)
    }

    private fun buildViews(
        context: Context,
        snapshot: WidgetSnapshot,
        artwork: Bitmap?,
        compact: Boolean,
    ): RemoteViews {
        val hasTrack = snapshot.title.isNotBlank()
        val layout = if (compact) {
            R.layout.widget_now_playing_compact
        } else {
            R.layout.widget_now_playing
        }
        val views = RemoteViews(context.packageName, layout)

        views.setTextViewText(
            R.id.widget_title,
            if (hasTrack) snapshot.title else context.getString(R.string.a_widget_empty_title),
        )
        views.setTextViewText(
            R.id.widget_artist,
            if (hasTrack) {
                snapshot.artist.ifBlank { context.getString(R.string.a_widget_name) }
            } else {
                context.getString(R.string.a_widget_empty_artist)
            },
        )

        if (artwork != null) {
            views.setImageViewBitmap(R.id.widget_art, artwork)
        } else {
            views.setImageViewResource(R.id.widget_art, R.drawable.widget_art_placeholder)
        }

        views.setImageViewResource(
            R.id.widget_play,
            if (snapshot.isPlaying) R.drawable.widget_pause else R.drawable.widget_play,
        )
        views.setContentDescription(
            R.id.widget_play,
            context.getString(
                if (snapshot.isPlaying) R.string.b_player_pause else R.string.b_player_play,
            ),
        )

        if (hasTrack && snapshot.durationMs > 0L) {
            lastProgressValue = progressOf(snapshot)
            views.setViewVisibility(R.id.widget_progress, View.VISIBLE)
            views.setProgressBar(R.id.widget_progress, 1000, lastProgressValue, false)
        } else {
            lastProgressValue = -1
            views.setViewVisibility(R.id.widget_progress, View.GONE)
        }

        listOf(
            R.id.widget_previous,
            R.id.widget_play,
            R.id.widget_next,
        ).forEach { id ->
            views.setBoolean(id, "setEnabled", hasTrack)
            views.setFloat(id, "setAlpha", if (hasTrack) 1f else 0.45f)
        }
        views.setBoolean(
            R.id.widget_previous,
            "setEnabled",
            hasTrack && snapshot.hasPrevious,
        )
        views.setFloat(
            R.id.widget_previous,
            "setAlpha",
            if (hasTrack && snapshot.hasPrevious) 1f else 0.45f,
        )
        views.setBoolean(R.id.widget_next, "setEnabled", hasTrack && snapshot.hasNext)
        views.setFloat(
            R.id.widget_next,
            "setAlpha",
            if (hasTrack && snapshot.hasNext) 1f else 0.45f,
        )

        views.setOnClickPendingIntent(R.id.widget_root, openAppIntent(context))
        views.setOnClickPendingIntent(
            R.id.widget_play,
            actionIntent(context, ACTION_TOGGLE, 1),
        )
        views.setOnClickPendingIntent(
            R.id.widget_next,
            actionIntent(context, ACTION_NEXT, 2),
        )
        views.setOnClickPendingIntent(
            R.id.widget_previous,
            actionIntent(context, ACTION_PREVIOUS, 3),
        )
        return views
    }

    private fun progressOf(snapshot: WidgetSnapshot): Int =
        ((snapshot.positionMs * 1000L) / snapshot.durationMs)
            .coerceIn(0L, 1000L)
            .toInt()

    private fun openAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            addCategory(Intent.CATEGORY_LAUNCHER)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_OPEN_PLAYER, true)
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun actionIntent(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, NowPlayingWidgetProvider::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    private fun updateAllWidgets(
        context: Context,
        normal: RemoteViews,
        compact: RemoteViews,
    ) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(
            ComponentName(context, NowPlayingWidgetProvider::class.java),
        )
        if (ids.isEmpty()) return
        ids.forEach { id ->
            val width = manager.getAppWidgetOptions(id)
                .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 0)
            val views = if (width in 1..COMPACT_MAX_WIDTH_DP) compact else normal
            manager.updateAppWidget(id, views)
        }
    }

    private suspend fun loadArtwork(context: Context, url: String): Bitmap? {
        if (url == lastBitmapUrl) return lastBitmap
        return withContext(Dispatchers.IO) {
            withTimeoutOrNull(5_000L) {
                val request = ImageRequest.Builder(context)
                    .data(url)
                    .allowHardware(false)
                    .size(256)
                    .build()
                val result = context.imageLoader.execute(request)
                (result as? SuccessResult)?.drawable?.toBitmap()
            }
        }?.let { bitmap ->
            val rounded = roundCorners(bitmap, radiusPx = 18f * context.resources.displayMetrics.density)
            lastBitmapUrl = url
            lastBitmap = rounded
            rounded
        }
    }

    private fun roundCorners(source: Bitmap, radiusPx: Float): Bitmap {
        val bitmap = if (source.config == Bitmap.Config.HARDWARE) {
            source.copy(Bitmap.Config.ARGB_8888, false)
        } else {
            source
        }
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return bitmap

        val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = BitmapShader(bitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), radiusPx, radiusPx, paint)
        return output
    }

    /** Shows the last known track immediately, before the media controller connects. */
    fun updateFromCache(context: Context) {
        val cached = loadCached(context) ?: return
        val localized = context.localizedFor(cached.language)
        val normal = buildViews(localized, cached.snapshot, null, compact = false)
        val compact = buildViews(localized, cached.snapshot, null, compact = true)
        updateAllWidgets(localized, normal, compact)
    }

    private fun saveCache(
        context: Context,
        snapshot: WidgetSnapshot,
        language: AppLanguage,
    ) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_TITLE, snapshot.title)
            .putString(KEY_ARTIST, snapshot.artist)
            .putString(KEY_ARTWORK, snapshot.artworkUrl)
            .putBoolean(KEY_PLAYING, snapshot.isPlaying)
            .putBoolean(KEY_HAS_PREVIOUS, snapshot.hasPrevious)
            .putBoolean(KEY_HAS_NEXT, snapshot.hasNext)
            .putLong(KEY_POSITION, snapshot.positionMs)
            .putLong(KEY_DURATION, snapshot.durationMs)
            .putString(KEY_LANGUAGE, language.name)
            .apply()
    }

    private fun loadCached(context: Context): CachedWidget? {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val title = prefs.getString(KEY_TITLE, null) ?: return null
        if (title.isBlank()) return null
        val language = prefs.getString(KEY_LANGUAGE, null)
            ?.let { name -> AppLanguage.entries.firstOrNull { it.name == name } }
            ?: AppLanguage.SYSTEM
        return CachedWidget(
            snapshot = WidgetSnapshot(
                title = title,
                artist = prefs.getString(KEY_ARTIST, "").orEmpty(),
                artworkUrl = prefs.getString(KEY_ARTWORK, null),
                isPlaying = prefs.getBoolean(KEY_PLAYING, false),
                hasPrevious = prefs.getBoolean(KEY_HAS_PREVIOUS, false),
                hasNext = prefs.getBoolean(KEY_HAS_NEXT, false),
                positionMs = prefs.getLong(KEY_POSITION, 0L),
                durationMs = prefs.getLong(KEY_DURATION, 0L),
            ),
            language = language,
        )
    }

    private fun clearCache(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().clear().apply()
    }

    private fun PlayerUiState.toSnapshot(): WidgetSnapshot = WidgetSnapshot(
        title = title,
        artist = artist,
        artworkUrl = artworkUrl,
        isPlaying = isPlaying,
        hasPrevious = hasPrevious,
        hasNext = hasNext,
        positionMs = positionMs,
        durationMs = durationMs,
    )
}

class NowPlayingWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
    ) {
        NowPlayingWidgetUpdater.updateFromCache(context)
    }

    override fun onEnabled(context: Context) {
        NowPlayingWidgetUpdater.updateFromCache(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle?,
    ) {
        NowPlayingWidgetUpdater.updateFromCache(context)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)

        val action = intent.action ?: return
        if (
            action != NowPlayingWidgetUpdater.ACTION_TOGGLE &&
            action != NowPlayingWidgetUpdater.ACTION_NEXT &&
            action != NowPlayingWidgetUpdater.ACTION_PREVIOUS
        ) {
            return
        }

        val container = (context.applicationContext as? HorizonApp)?.container ?: return
        when (action) {
            NowPlayingWidgetUpdater.ACTION_TOGGLE ->
                container.playbackManager.widgetToggle()
            NowPlayingWidgetUpdater.ACTION_NEXT ->
                container.playbackManager.widgetNext()
            NowPlayingWidgetUpdater.ACTION_PREVIOUS ->
                container.playbackManager.widgetPrevious()
        }
    }
}
