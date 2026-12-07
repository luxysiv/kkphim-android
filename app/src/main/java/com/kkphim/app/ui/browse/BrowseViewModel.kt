package com.kkphim.app.ui.browse

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.kkphim.app.KKPhimApp
import com.kkphim.app.data.model.Movie
import com.kkphim.app.data.model.Taxonomy
import com.kkphim.app.data.repo.MovieRepository
import com.kkphim.app.util.readableMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BrowseFilters(
    val type: String = "",
    val category: String = "",
    val country: String = "",
    val year: Int = 0,
)

data class BrowseUiState(
    val loadingFilters: Boolean = true,
    val categories: List<Taxonomy> = emptyList(),
    val countries: List<Taxonomy> = emptyList(),
    val years: List<Int> = emptyList(),
    val filters: BrowseFilters = BrowseFilters(),
    val movies: List<Movie> = emptyList(),
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val page: Int = 1,
    val totalPages: Int = 1,
)

class BrowseViewModel(
    application: Application,
    savedStateHandle: SavedStateHandle,
) : AndroidViewModel(application) {

    private val repository: MovieRepository = (application as KKPhimApp).container.repository

    private val initialFilters = BrowseFilters(
        type = savedStateHandle.get<String>("type").orEmpty(),
        category = savedStateHandle.get<String>("category").orEmpty(),
        country = savedStateHandle.get<String>("country").orEmpty(),
        year = savedStateHandle.get<Int>("year")?.takeIf { it > 0 } ?: 0,
    )

    private val _state = MutableStateFlow(BrowseUiState(filters = initialFilters))
    val state: StateFlow<BrowseUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        loadFilters()
        load(reset = true)
    }

    fun setType(type: String) = updateFilters { it.copy(type = type) }

    fun setCategory(category: String) = updateFilters { it.copy(category = category) }

    fun setCountry(country: String) = updateFilters { it.copy(country = country) }

    fun setYear(year: Int) = updateFilters { it.copy(year = year) }

    fun refresh() = load(reset = true)

    fun loadMore() {
        val current = _state.value
        if (current.loading || current.loadingMore || current.page >= current.totalPages) return
        load(reset = false)
    }

    private fun updateFilters(transform: (BrowseFilters) -> BrowseFilters) {
        val newFilters = transform(_state.value.filters)
        if (newFilters == _state.value.filters) return
        _state.update { it.copy(filters = newFilters) }
        load(reset = true)
    }

    private fun loadFilters() {
        viewModelScope.launch {
            val result = coroutineScope {
                val categories = async { runCatching { repository.categories() }.getOrDefault(emptyList()) }
                val countries = async { runCatching { repository.countries() }.getOrDefault(emptyList()) }
                val years = async { runCatching { repository.years() }.getOrDefault(emptyList()) }
                Triple(categories.await(), countries.await(), years.await())
            }
            _state.update {
                it.copy(
                    loadingFilters = false,
                    categories = result.first,
                    countries = result.second,
                    years = result.third,
                )
            }
        }
    }

    private fun load(reset: Boolean) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val page = if (reset) 1 else _state.value.page + 1
            _state.update {
                if (reset) {
                    it.copy(
                        loading = true,
                        loadingMore = false,
                        error = null,
                        page = 1,
                        totalPages = 1,
                        movies = emptyList(),
                    )
                } else {
                    it.copy(loadingMore = true, error = null)
                }
            }

            try {
                val filters = _state.value.filters
                val response = repository.discover(
                    page = page,
                    type = filters.type.ifBlank { null },
                    category = filters.category.ifBlank { null },
                    country = filters.country.ifBlank { null },
                    year = filters.year.takeIf { it > 0 }?.toString(),
                )

                val incoming = response.movies
                val totalPages = response.pageInfo?.totalPages ?: 1

                _state.update { current ->
                    val merged = if (reset) {
                        incoming
                    } else {
                        (current.movies + incoming).distinctBy { it.slug }
                    }
                    current.copy(
                        movies = merged,
                        loading = false,
                        loadingMore = false,
                        error = null,
                        page = page,
                        totalPages = totalPages.coerceAtLeast(1),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        loading = false,
                        loadingMore = false,
                        error = e.readableMessage(),
                    )
                }
            }
        }
    }
}
