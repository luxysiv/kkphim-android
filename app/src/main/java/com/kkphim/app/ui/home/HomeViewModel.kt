package com.kkphim.app.ui.home

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kkphim.app.KKPhimApp
import com.kkphim.app.data.model.ApiListResponse
import com.kkphim.app.data.model.Movie
import com.kkphim.app.data.repo.MovieRepository
import com.kkphim.app.util.readableMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class HomeSection(
    val title: String,
    val type: String?,
    val movies: List<Movie>,
)

data class HomeUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val error: String? = null,
    val featured: List<Movie> = emptyList(),
    val sections: List<HomeSection> = emptyList(),
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: MovieRepository = (application as KKPhimApp).container.repository

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.update {
                it.copy(
                    loading = it.sections.isEmpty(),
                    refreshing = it.sections.isNotEmpty(),
                    error = null,
                )
            }

            try {
                coroutineScope {
                    val latest = async { safe { repository.latest(1) } }
                    val series = async { safe { repository.byType("phim-bo", 1) } }
                    val single = async { safe { repository.byType("phim-le", 1) } }
                    val anime = async { safe { repository.byType("hoat-hinh", 1) } }
                    val cinema = async { safe { repository.byType("phim-chieu-rap", 1) } }
                    val shows = async { safe { repository.byType("tv-shows", 1) } }

                    val latestMovies = latest.await()
                    val seriesMovies = series.await()
                    val singleMovies = single.await()
                    val animeMovies = anime.await()
                    val cinemaMovies = cinema.await()
                    val showsMovies = shows.await()

                    val sections = buildList {
                        if (latestMovies.isNotEmpty()) {
                            add(HomeSection("Phim mới cập nhật", null, latestMovies))
                        }
                        if (seriesMovies.isNotEmpty()) {
                            add(HomeSection("Phim bộ mới", "phim-bo", seriesMovies))
                        }
                        if (singleMovies.isNotEmpty()) {
                            add(HomeSection("Phim lẻ hay", "phim-le", singleMovies))
                        }
                        if (animeMovies.isNotEmpty()) {
                            add(HomeSection("Hoạt hình", "hoat-hinh", animeMovies))
                        }
                        if (cinemaMovies.isNotEmpty()) {
                            add(HomeSection("Phim chiếu rạp", "phim-chieu-rap", cinemaMovies))
                        }
                        if (showsMovies.isNotEmpty()) {
                            add(HomeSection("TV Shows", "tv-shows", showsMovies))
                        }
                    }

                    if (sections.isEmpty()) {
                        _state.update {
                            it.copy(
                                loading = false,
                                refreshing = false,
                                error = "Không tải được dữ liệu phim.",
                            )
                        }
                        return@coroutineScope
                    }

                    val featured = latestMovies
                        .filter { !it.name.isBlank() }
                        .take(8)
                        .ifEmpty { sections.first().movies.take(8) }

                    _state.update {
                        it.copy(
                            loading = false,
                            refreshing = false,
                            error = null,
                            featured = featured,
                            sections = sections,
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        loading = false,
                        refreshing = false,
                        error = e.readableMessage(),
                    )
                }
            }
        }
    }

    private suspend fun safe(block: suspend () -> ApiListResponse): List<Movie> {
        return runCatching { block().movies }.getOrDefault(emptyList())
    }
}
