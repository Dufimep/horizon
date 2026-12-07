package com.dufimep.horizon.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.dufimep.horizon.data.RecommendationEngine
import com.dufimep.horizon.data.Track
import kotlinx.coroutines.launch

data class HomeUiState(
    val tracks: List<Track> = emptyList(),
    val reason: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
)

class HomeViewModel(
    private val recommendationEngine: RecommendationEngine,
) : ViewModel() {

    var state by mutableStateOf(HomeUiState())
        private set

    private var loadedFor: String? = null
    private var requestId = 0

    fun load(history: List<Track>, force: Boolean = false) {
        val seedKey = history.firstOrNull()?.id ?: "taste"
        if (!force && loadedFor == seedKey && state.tracks.isNotEmpty()) return
        if (!force && loadedFor == seedKey && state.isLoading) return

        loadedFor = seedKey
        val request = ++requestId
        state = state.copy(isLoading = true, error = null)

        viewModelScope.launch {
            runCatching { recommendationEngine.forYou(history) }
                .onSuccess { result ->
                    if (request != requestId) return@onSuccess
                    state = HomeUiState(
                        tracks = result.tracks,
                        reason = result.reason,
                        isLoading = false,
                    )
                }
                .onFailure { throwable ->
                    if (request != requestId) return@onFailure
                    state = state.copy(
                        isLoading = false,
                        error = throwable.message ?: "Rekomendasi belum bisa dimuat",
                    )
                }
        }
    }

    fun refresh(history: List<Track>) {
        loadedFor = null
        load(history, force = true)
    }

    companion object {
        fun factory(recommendationEngine: RecommendationEngine) = viewModelFactory {
            initializer { HomeViewModel(recommendationEngine) }
        }
    }
}
