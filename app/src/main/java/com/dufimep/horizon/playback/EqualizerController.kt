package com.dufimep.horizon.playback

import android.content.Context
import android.media.audiofx.Equalizer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class EqualizerBand(
    val index: Int,
    val freqHz: Int,
    val levelDb: Float,
)

data class EqualizerState(
    val available: Boolean = false,
    val enabled: Boolean = false,
    val preset: String = EqualizerController.PRESET_NORMAL,
    val minLevelDb: Float = -15f,
    val maxLevelDb: Float = 15f,
    val bands: List<EqualizerBand> = emptyList(),
)

/**
 * Device equalizer bound to the playback audio session. Settings persist across
 * restarts and are re-applied whenever the media service recreates its player.
 */
class EqualizerController(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences("horizon_equalizer", Context.MODE_PRIVATE)
    private val lock = Any()

    private var equalizer: Equalizer? = null
    private var sessionId: Int = 0

    private val _state = MutableStateFlow(EqualizerState())
    val state: StateFlow<EqualizerState> = _state.asStateFlow()

    fun attach(audioSessionId: Int) {
        if (audioSessionId <= 0) return
        synchronized(lock) {
            if (sessionId == audioSessionId && equalizer != null) return
            releaseLocked()
            sessionId = audioSessionId
            runCatching {
                val effect = Equalizer(0, audioSessionId)
                equalizer = effect
                val range = effect.bandLevelRange
                val savedPreset = prefs.getString(KEY_PRESET, PRESET_NORMAL) ?: PRESET_NORMAL
                val custom = readGains()
                val bands = (0 until effect.numberOfBands.toInt()).map { index ->
                    EqualizerBand(
                        index = index,
                        freqHz = effect.getCenterFreq(index.toShort()) / 1000,
                        levelDb = effect.getBandLevel(index.toShort()) / 100f,
                    )
                }
                val useCustom = savedPreset == PRESET_CUSTOM && custom.size == bands.size
                val target = if (useCustom) {
                    custom
                } else {
                    presetGains(savedPreset, bands.size)
                }
                val effectivePreset = when {
                    useCustom -> PRESET_CUSTOM
                    savedPreset in PRESETS -> savedPreset
                    else -> PRESET_NORMAL
                }
                target.forEachIndexed { index, gain ->
                    effect.setBandLevel(index.toShort(), (gain * 100).toInt().toShort())
                }
                effect.enabled = prefs.getBoolean(KEY_ENABLED, false)
                _state.value = EqualizerState(
                    available = true,
                    enabled = effect.enabled,
                    preset = effectivePreset,
                    minLevelDb = range[0] / 100f,
                    maxLevelDb = range[1] / 100f,
                    bands = bands.mapIndexed { index, band ->
                        band.copy(levelDb = target.getOrElse(index) { band.levelDb })
                    },
                )
            }.onFailure { error ->
                equalizer = null
                _state.value = EqualizerState(
                    available = false,
                    enabled = false,
                    preset = PRESET_NORMAL,
                )
            }
        }
    }

    fun setEnabled(enabled: Boolean) {
        synchronized(lock) {
            val effect = equalizer ?: return
            runCatching { effect.enabled = enabled }
            prefs.edit().putBoolean(KEY_ENABLED, enabled).apply()
            _state.value = _state.value.copy(enabled = enabled)
        }
    }

    fun setPreset(preset: String) {
        synchronized(lock) {
            val effect = equalizer ?: return
            val bands = _state.value.bands
            if (bands.isEmpty()) return
            val gains = presetGains(preset, bands.size)
            gains.forEachIndexed { index, gain ->
                runCatching {
                    effect.setBandLevel(index.toShort(), (gain * 100).toInt().toShort())
                }
            }
            prefs.edit()
                .putString(KEY_PRESET, preset)
                .putString(KEY_GAINS, gains.toJson())
                .apply()
            _state.value = _state.value.copy(
                preset = preset,
                bands = bands.mapIndexed { index, band ->
                    band.copy(levelDb = gains.getOrElse(index) { band.levelDb })
                },
            )
        }
    }

    fun setBandLevel(index: Int, levelDb: Float) {
        synchronized(lock) {
            val effect = equalizer ?: return
            val current = _state.value
            if (index !in current.bands.indices) return
            val clamped = levelDb.coerceIn(current.minLevelDb, current.maxLevelDb)
            runCatching {
                effect.setBandLevel(index.toShort(), (clamped * 100).toInt().toShort())
            }
            val bands = current.bands.map { band ->
                if (band.index == index) band.copy(levelDb = clamped) else band
            }
            prefs.edit()
                .putString(KEY_PRESET, PRESET_CUSTOM)
                .putString(KEY_GAINS, bands.map { it.levelDb }.toJson())
                .apply()
            _state.value = current.copy(preset = PRESET_CUSTOM, bands = bands)
        }
    }

    fun detach() {
        synchronized(lock) {
            releaseLocked()
            _state.value = EqualizerState()
        }
    }

    private fun releaseLocked() {
        runCatching { equalizer?.release() }
        equalizer = null
        sessionId = 0
    }

    private fun readGains(): List<Float> = runCatching {
        val raw = prefs.getString(KEY_GAINS, null) ?: return emptyList()
        val array = JSONArray(raw)
        buildList {
            for (index in 0 until array.length()) {
                add(array.optDouble(index).toFloat())
            }
        }
    }.getOrDefault(emptyList())

    private fun FloatArray.toJson(): String = JSONArray().apply {
        this@toJson.forEach { put(it.toDouble()) }
    }.toString()

    private fun List<Float>.toJson(): String =
        toFloatArray().toJson()

    private fun presetGains(preset: String, count: Int): List<Float> {
        if (count <= 0) return emptyList()
        val fractions = if (count == 1) {
            listOf(0.5f)
        } else {
            (0 until count).map { it.toFloat() / (count - 1) }
        }
        return fractions.map { fraction ->
            when (preset) {
                PRESET_BASS -> when {
                    fraction <= 0.28f -> 7f
                    fraction <= 0.62f -> 1.5f
                    else -> -2.5f
                }
                PRESET_VOCAL -> when {
                    fraction <= 0.28f -> -3f
                    fraction <= 0.68f -> 5.5f
                    else -> 1.5f
                }
                PRESET_TREBLE -> when {
                    fraction <= 0.32f -> -2.5f
                    fraction <= 0.65f -> 1f
                    else -> 6.5f
                }
                PRESET_LOUD -> when {
                    fraction <= 0.28f -> 5.5f
                    fraction <= 0.68f -> 6f
                    else -> 3f
                }
                else -> 0f
            }
        }
    }

    companion object {
        const val PRESET_NORMAL = "Normal"
        const val PRESET_BASS = "Bass"
        const val PRESET_VOCAL = "Vokal"
        const val PRESET_TREBLE = "Treble"
        const val PRESET_LOUD = "Ramaikan"
        const val PRESET_CUSTOM = "Kustom"

        val PRESETS = listOf(
            PRESET_NORMAL,
            PRESET_BASS,
            PRESET_VOCAL,
            PRESET_TREBLE,
            PRESET_LOUD,
        )

        private const val KEY_ENABLED = "enabled"
        private const val KEY_PRESET = "preset"
        private const val KEY_GAINS = "gains"
    }
}
