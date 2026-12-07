package com.dufimep.horizon.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.dufimep.horizon.data.Track
import com.dufimep.horizon.data.remote.YouTubeMusicSource
import com.dufimep.horizon.playback.PlaybackManager
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val results: List<Track> = emptyList(),
    val isLoading: Boolean = false,
    val hasSearched: Boolean = false,
    val error: String? = null,
)

class SearchViewModel(
    private val musicSource: YouTubeMusicSource,
    private val playbackManager: PlaybackManager,
) : ViewModel() {

    var state by mutableStateOf(SearchUiState())
        private set

    fun updateQuery(query: String) {
        state = state.copy(query = query)
    }

    fun search(query: String = state.query) {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return

        state = state.copy(
            query = cleaned,
            isLoading = true,
            hasSearched = true,
            error = null,
        )

        viewModelScope.launch {
            runCatching { musicSource.searchSongs(cleaned) }
                .onSuccess { tracks ->
                    state = state.copy(
                        results = tracks,
                        isLoading = false,
                        error = null,
                    )
                }
                .onFailure { throwable ->
                    state = state.copy(
                        results = emptyList(),
                        isLoading = false,
                        error = throwable.message ?: "Gagal mencari",
                    )
                }
        }
    }

    fun play(track: Track) {
        val index = state.results.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        playbackManager.play(state.results, index)
    }

    companion object {
        fun factory(
            musicSource: YouTubeMusicSource,
            playbackManager: PlaybackManager,
        ) = viewModelFactory {
            initializer {
                SearchViewModel(musicSource, playbackManager)
            }
        }
    }
}
