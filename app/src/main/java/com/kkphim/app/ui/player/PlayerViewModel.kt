package com.kkphim.app.ui.player

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.kkphim.app.KKPhimApp
import com.kkphim.app.data.local.LocalStore
import com.kkphim.app.data.model.Episode
import com.kkphim.app.data.model.Movie
import com.kkphim.app.data.model.Server
import com.kkphim.app.data.repo.MovieRepository
import com.kkphim.app.util.readableMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PlayerUiState(
    val loading: Boolean = true,
    val movie: Movie? = null,
    val error: String? = null,
    val serverIndex: Int = 0,
    val episodeIndex: Int = 0,
) {
    val currentServer: Server?
        get() = movie?.episodes?.getOrNull(serverIndex)

    val currentEpisode: Episode?
        get() = currentServer?.serverData?.getOrNull(episodeIndex)
}

class PlayerViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle,
) : AndroidViewModel(application) {

    private val slug: String = savedStateHandle.get<String>("slug").orEmpty()
    private val startServer: Int = savedStateHandle.get<Int>("serverIndex") ?: 0
    private val startEpisode: Int = savedStateHandle.get<Int>("episodeIndex") ?: 0

    private val repository: MovieRepository = (application as KKPhimApp).container.repository
    private val store: LocalStore = (application as KKPhimApp).container.localStore

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun retry() = load()

    fun selectServer(index: Int) {
        val movie = _state.value.movie ?: return
        val server = movie.episodes.getOrNull(index) ?: return
        if (server.serverData.isEmpty()) return
        if (index == _state.value.serverIndex) return
        _state.update { it.copy(serverIndex = index, episodeIndex = 0) }
        recordHistory()
    }

    fun selectEpisode(index: Int) {
        val server = _state.value.currentServer ?: return
        if (index !in server.serverData.indices) return
        if (index == _state.value.episodeIndex) return
        _state.update { it.copy(episodeIndex = index) }
        recordHistory()
    }

    fun nextEpisode() {
        val server = _state.value.currentServer ?: return
        val next = _state.value.episodeIndex + 1
        if (next in server.serverData.indices) {
            _state.update { it.copy(episodeIndex = next) }
            recordHistory()
        }
    }

    private fun load() {
        if (slug.isBlank()) {
            _state.update {
                it.copy(loading = false, error = "Không tìm thấy phim.")
            }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                val movie = repository.detail(slug)
                if (movie == null) {
                    _state.update {
                        it.copy(loading = false, error = "Không tìm thấy phim.")
                    }
                    return@launch
                }

                var serverIndex = 0
                var episodeIndex = 0

                if (movie.episodes.isNotEmpty()) {
                    serverIndex = startServer.coerceIn(0, movie.episodes.lastIndex)
                    val server = movie.episodes[serverIndex]
                    if (server.serverData.isEmpty()) {
                        serverIndex = movie.episodes
                            .indexOfFirst { it.serverData.isNotEmpty() }
                            .takeIf { it >= 0 } ?: 0
                    }
                    val targetServer = movie.episodes.getOrNull(serverIndex)
                    if (targetServer != null && targetServer.serverData.isNotEmpty()) {
                        episodeIndex = startEpisode.coerceIn(0, targetServer.serverData.lastIndex)
                    }
                }

                _state.update {
                    it.copy(
                        loading = false,
                        movie = movie,
                        error = null,
                        serverIndex = serverIndex,
                        episodeIndex = episodeIndex,
                    )
                }
                recordHistory()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        loading = false,
                        error = e.readableMessage(),
                    )
                }
            }
        }
    }

    private fun recordHistory() {
        val current = _state.value
        val movie = current.movie ?: return
        val episode = current.currentEpisode ?: return
        if (episode.linkM3u8.isNullOrBlank() && episode.linkEmbed.isNullOrBlank()) return
        store.recordHistory(movie, current.serverIndex, current.episodeIndex)
    }
}
