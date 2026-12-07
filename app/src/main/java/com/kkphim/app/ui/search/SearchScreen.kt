package com.kkphim.app.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kkphim.app.data.model.Movie
import com.kkphim.app.ui.components.AppTopBar
import com.kkphim.app.ui.components.EmptyView
import com.kkphim.app.ui.components.ErrorView
import com.kkphim.app.ui.components.LoadingView
import com.kkphim.app.ui.components.MovieGridCard
import com.kkphim.app.ui.theme.Outline
import com.kkphim.app.ui.theme.Primary
import com.kkphim.app.ui.theme.SurfaceDark
import com.kkphim.app.ui.theme.SurfaceElevated
import com.kkphim.app.ui.theme.TextPrimary
import com.kkphim.app.ui.theme.TextSecondary
import kotlinx.coroutines.flow.distinctUntilChanged

@Composable
fun SearchScreen(
    onMovieClick: (Movie) -> Unit,
) {
    val viewModel: SearchViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        AppTopBar(
            title = "Tìm kiếm",
            subtitle = "Tìm theo tên phim hoặc tên gốc",
        )

        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::onQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            placeholder = {
                Text(
                    text = "Nhập tên phim...",
                    color = TextSecondary,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = TextSecondary,
                )
            },
            trailingIcon = {
                if (state.query.isNotBlank()) {
                    IconButton(onClick = viewModel::clear) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Xoá",
                            tint = TextSecondary,
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = Primary,
                unfocusedBorderColor = Outline,
                focusedContainerColor = SurfaceDark,
                unfocusedContainerColor = SurfaceDark,
                cursorColor = Primary,
                focusedTextColor = TextPrimary,
                unfocusedTextColor = TextPrimary,
            ),
        )

        Spacer(Modifier.height(8.dp))

        Box(Modifier.weight(1f)) {
            when {
                state.query.trim().length < 2 -> EmptyView(
                    title = "Bạn muốn xem phim gì?",
                    message = "Nhập ít nhất 2 ký tự để bắt đầu tìm kiếm.",
                    icon = Icons.Rounded.Search,
                )

                state.loading && state.movies.isEmpty() -> LoadingView(text = "Đang tìm kiếm...")

                state.error != null && state.movies.isEmpty() -> ErrorView(
                    message = state.error.orEmpty(),
                    onRetry = viewModel::retry,
                )

                state.movies.isEmpty() -> EmptyView(
                    title = "Không tìm thấy phim",
                    message = "Thử từ khoá khác hoặc kiểm tra chính tả.",
                    icon = Icons.Rounded.SearchOff,
                )

                else -> SearchResults(
                    state = state,
                    onMovieClick = onMovieClick,
                    onLoadMore = viewModel::loadMore,
                )
            }
        }
    }
}

@Composable
private fun SearchResults(
    state: SearchUiState,
    onMovieClick: (Movie) -> Unit,
    onLoadMore: () -> Unit,
) {
    val gridState = rememberLazyGridState()
    val moviesState by rememberUpdatedState(state.movies)

    LaunchedEffect(gridState) {
        snapshotFlow { gridState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0 }
            .distinctUntilChanged()
            .collect { lastVisible ->
                if (lastVisible >= moviesState.size - 7) {
                    onLoadMore()
                }
            }
    }

    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        items(
            items = state.movies,
            key = { it.slug },
        ) { movie ->
            MovieGridCard(
                movie = movie,
                onClick = { onMovieClick(movie) },
            )
        }

        if (state.loadingMore) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(
                        color = Primary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }

        if (state.error != null && state.movies.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    text = state.error.orEmpty(),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(SurfaceElevated, RoundedCornerShape(10.dp))
                        .padding(12.dp),
                )
            }
        }
    }
}
