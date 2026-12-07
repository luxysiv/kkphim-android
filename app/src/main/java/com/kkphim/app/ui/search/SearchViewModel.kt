package com.kkphim.app.ui.search

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.kkphim.app.KKPhimApp
import com.kkphim.app.data.model.Movie
import com.kkphim.app.data.repo.MovieRepository
import com.kkphim.app.util.readableMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchUiState(
    val query: String = "",
    val movies: List<Movie> = emptyList(),
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val page: Int = 1,
    val totalPages: Int = 1,
)

@OptIn(FlowPreview::class)
class SearchViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: MovieRepository = (application as KKPhimApp).container.repository

    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    private val queryFlow = MutableStateFlow("")
    private var searchJob: Job? = null

    init {
        viewModelScope.launch {
            queryFlow
                .debounce(450)
                .distinctUntilChanged()
                .collectLatest { raw ->
                    val keyword = raw.trim()
                    if (keyword.length < 2) {
                        searchJob?.cancel()
                        _state.update {
                            it.copy(
                                movies = emptyList(),
                                loading = false,
                                loadingMore = false,
                                error = null,
                                page = 1,
                                totalPages = 1,
                            )
                        }
                    } else {
                        runSearch(keyword, reset = true)
                    }
                }
        }
    }

    fun onQueryChange(value: String) {
        val searching = value.trim().length >= 2
        _state.update {
            it.copy(
                query = value,
                loading = searching,
                error = null,
            )
        }
        queryFlow.value = value
    }

    fun clear() {
        queryFlow.value = ""
        onQueryChange("")
    }

    fun retry() {
        val keyword = _state.value.query.trim()
        if (keyword.length >= 2) runSearch(keyword, reset = true)
    }

    fun loadMore() {
        val current = _state.value
        val keyword = current.query.trim()
        if (keyword.length < 2) return
        if (current.loading || current.loadingMore || current.page >= current.totalPages) return
        runSearch(keyword, reset = false)
    }

    private fun runSearch(keyword: String, reset: Boolean) {
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            val page = if (reset) 1 else _state.value.page + 1
            _state.update {
                if (reset) {
                    it.copy(loading = true, loadingMore = false, error = null, page = 1)
                } else {
                    it.copy(loadingMore = true, error = null)
                }
            }

            try {
                val response = repository.search(keyword = keyword, page = page, limit = 24)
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
