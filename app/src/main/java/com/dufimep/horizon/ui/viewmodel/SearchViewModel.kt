package com.dufimep.horizon.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.dufimep.horizon.data.Track
import com.dufimep.horizon.data.remote.ArtistSummary
import com.dufimep.horizon.data.remote.PlaylistSummary
import com.dufimep.horizon.data.remote.YouTubeMusicSource
import com.dufimep.horizon.playback.PlaybackManager
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val submittedQuery: String = "",
    val suggestions: List<String> = emptyList(),
    val showSuggestions: Boolean = false,
    val songs: List<Track> = emptyList(),
    val artists: List<ArtistSummary> = emptyList(),
    val playlists: List<PlaylistSummary> = emptyList(),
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

    private var suggestionJob: Job? = null
    private var searchJob: Job? = null

    fun updateQuery(query: String) {
        suggestionJob?.cancel()
        val cleaned = query.trim()

        if (cleaned.isEmpty()) {
            searchJob?.cancel()
            state = SearchUiState()
            return
        }

        state = state.copy(
            query = query,
            showSuggestions = cleaned != state.submittedQuery,
        )

        suggestionJob = viewModelScope.launch {
            // Debounce so we do not hammer the suggestion endpoint on every key press.
            delay(220)
            val suggestions = runCatching { musicSource.suggestions(cleaned) }
                .getOrDefault(emptyList())
            if (state.query.trim() == cleaned) {
                state = state.copy(
                    suggestions = suggestions,
                    showSuggestions = cleaned != state.submittedQuery,
                )
            }
        }
    }

    fun search(query: String = state.query) {
        val cleaned = query.trim()
        if (cleaned.isEmpty()) return

        suggestionJob?.cancel()
        searchJob?.cancel()

        state = state.copy(
            query = cleaned,
            submittedQuery = cleaned,
            suggestions = emptyList(),
            showSuggestions = false,
            isLoading = true,
            hasSearched = true,
            error = null,
        )

        searchJob = viewModelScope.launch {
            val songsRequest = async { runCatching { musicSource.searchSongs(cleaned) } }
            val artistsRequest = async { runCatching { musicSource.searchArtists(cleaned) } }
            val playlistsRequest = async { runCatching { musicSource.searchPlaylists(cleaned) } }

            val songs = songsRequest.await()
            val artists = artistsRequest.await()
            val playlists = playlistsRequest.await()

            if (state.submittedQuery != cleaned || state.query.trim() != cleaned) return@launch

            val anySuccess = songs.isSuccess || artists.isSuccess || playlists.isSuccess
            state = state.copy(
                songs = songs.getOrDefault(emptyList()),
                artists = artists.getOrDefault(emptyList()),
                playlists = playlists.getOrDefault(emptyList()),
                isLoading = false,
                error = if (anySuccess) null else "Gagal mencari. Periksa koneksi internet.",
            )
        }
    }

    fun selectSuggestion(suggestion: String) {
        search(suggestion)
    }

    fun clear() {
        suggestionJob?.cancel()
        searchJob?.cancel()
        state = SearchUiState()
    }

    fun play(track: Track) {
        val index = state.songs.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        playbackManager.play(state.songs, index)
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
