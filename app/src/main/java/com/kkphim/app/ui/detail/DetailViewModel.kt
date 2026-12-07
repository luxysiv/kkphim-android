package com.kkphim.app.ui.detail

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.kkphim.app.KKPhimApp
import com.kkphim.app.data.local.LocalStore
import com.kkphim.app.data.model.Movie
import com.kkphim.app.data.repo.MovieRepository
import com.kkphim.app.util.firstPlayable
import com.kkphim.app.util.readableMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DetailUiState(
    val loading: Boolean = true,
    val movie: Movie? = null,
    val error: String? = null,
    val isFavorite: Boolean = false,
    val selectedServer: Int = 0,
    val selectedEpisode: Int = 0,
)

class DetailViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle,
) : AndroidViewModel(application) {

    private val slug: String = savedStateHandle.get<String>("slug").orEmpty()
    private val repository: MovieRepository = (application as KKPhimApp).container.repository
    private val store: LocalStore = (application as KKPhimApp).container.localStore

    private val _state = MutableStateFlow(
        DetailUiState(isFavorite = store.isFavorite(slug)),
    )
    val state: StateFlow<DetailUiState> = _state.asStateFlow()

    init {
        load()
        viewModelScope.launch {
            store.favorites.collect { favorites ->
                val favorite = favorites.any { it.movie.slug == slug }
                _state.update { it.copy(isFavorite = favorite) }
            }
        }
    }

    fun retry() = load()

    fun selectServer(index: Int) {
        _state.update { current ->
            val server = current.movie?.episodes?.getOrNull(index)
            if (server == null || server.serverData.isEmpty()) {
                current
            } else {
                current.copy(selectedServer = index, selectedEpisode = 0)
            }
        }
    }

    fun selectEpisode(index: Int) {
        _state.update { current ->
            val server = current.movie?.episodes?.getOrNull(current.selectedServer)
            if (server == null || index !in server.serverData.indices) {
                current
            } else {
                current.copy(selectedEpisode = index)
            }
        }
    }

    fun toggleFavorite() {
        val movie = _state.value.movie ?: return
        store.toggleFavorite(movie)
    }

    private fun load() {
        if (slug.isBlank()) {
            _state.update {
                it.copy(loading = false, error = "Không tìm thấy thông tin phim.")
            }
            return
        }

        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                val movie = repository.detail(slug)
                if (movie == null) {
                    _state.update {
                        it.copy(loading = false, error = "Không tìm thấy thông tin phim.")
                    }
                    return@launch
                }

                val firstPlayable = movie.firstPlayable()
                var serverIndex = firstPlayable?.first ?: 0
                var episodeIndex = firstPlayable?.second ?: 0

                val history = store.history.value.firstOrNull { it.movie.slug == slug }
                if (history != null) {
                    val server = movie.episodes.getOrNull(history.serverIndex)
                    if (server != null && server.serverData.isNotEmpty()) {
                        serverIndex = history.serverIndex
                        episodeIndex = history.episodeIndex
                            .coerceIn(0, server.serverData.lastIndex)
                    }
                }

                _state.update {
                    it.copy(
                        loading = false,
                        movie = movie,
                        error = null,
                        selectedServer = serverIndex,
                        selectedEpisode = episodeIndex,
                    )
                }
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
}
