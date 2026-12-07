package com.kkphim.app.ui.browse

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.LocalMovies
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kkphim.app.data.model.Movie
import com.kkphim.app.ui.components.AppTopBar
import com.kkphim.app.ui.components.EmptyView
import com.kkphim.app.ui.components.ErrorView
import com.kkphim.app.ui.components.LoadingView
import com.kkphim.app.ui.components.MovieGridCard
import com.kkphim.app.ui.theme.Primary
import com.kkphim.app.ui.theme.SurfaceDark
import com.kkphim.app.ui.theme.SurfaceElevated
import com.kkphim.app.ui.theme.TextPrimary
import com.kkphim.app.ui.theme.TextSecondary
import kotlinx.coroutines.flow.distinctUntilChanged

private val typeOptions = listOf(
    "" to "Tất cả",
    "phim-bo" to "Phim bộ",
    "phim-le" to "Phim lẻ",
    "hoat-hinh" to "Hoạt hình",
    "tv-shows" to "TV Shows",
    "phim-chieu-rap" to "Chiếu rạp",
)

@Composable
fun BrowseScreen(
    onMovieClick: (Movie) -> Unit,
) {
    val viewModel: BrowseViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()

    Column(Modifier.fillMaxSize()) {
        AppTopBar(
            title = "Khám phá",
            subtitle = "Lọc phim theo thể loại, quốc gia, năm",
        )

        FilterBar(
            state = state,
            onType = viewModel::setType,
            onCategory = viewModel::setCategory,
            onCountry = viewModel::setCountry,
            onYear = viewModel::setYear,
        )

        Spacer(Modifier.size(4.dp))

        Box(Modifier.weight(1f)) {
            when {
                state.loading && state.movies.isEmpty() -> LoadingView()

                state.error != null && state.movies.isEmpty() -> ErrorView(
                    message = state.error.orEmpty(),
                    onRetry = viewModel::refresh,
                )

                state.movies.isEmpty() -> EmptyView(
                    title = "Không có phim",
                    message = "Thử chọn bộ lọc khác nhé.",
                    icon = Icons.Rounded.LocalMovies,
                )

                else -> MovieGrid(
                    state = state,
                    onMovieClick = onMovieClick,
                    onLoadMore = viewModel::loadMore,
                    onRetry = viewModel::refresh,
                )
            }
        }
    }
}

@Composable
private fun FilterBar(
    state: BrowseUiState,
    onType: (String) -> Unit,
    onCategory: (String) -> Unit,
    onCountry: (String) -> Unit,
    onYear: (Int) -> Unit,
) {
    val categoryOptions = remember(state.categories) {
        listOf("" to "Tất cả") + state.categories.mapNotNull { category ->
            category.slug?.let { it to (category.name ?: it) }
        }
    }
    val countryOptions = remember(state.countries) {
        listOf("" to "Tất cả") + state.countries.mapNotNull { country ->
            country.slug?.let { it to (country.name ?: it) }
        }
    }
    val yearOptions = remember(state.years) {
        listOf("" to "Tất cả") + state.years.map { it.toString() to it.toString() }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FilterMenu(
            label = "Loại phim",
            options = typeOptions,
            selected = state.filters.type,
            onSelect = onType,
        )
        FilterMenu(
            label = "Thể loại",
            options = categoryOptions,
            selected = state.filters.category,
            onSelect = onCategory,
        )
        FilterMenu(
            label = "Quốc gia",
            options = countryOptions,
            selected = state.filters.country,
            onSelect = onCountry,
        )
        FilterMenu(
            label = "Năm",
            options = yearOptions,
            selected = state.filters.year.takeIf { it > 0 }?.toString().orEmpty(),
            onSelect = { value -> onYear(value.toIntOrNull() ?: 0) },
        )
    }
}

@Composable
private fun FilterMenu(
    label: String,
    options: List<Pair<String, String>>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = if (selected.isBlank()) {
        label
    } else {
        options.firstOrNull { it.first == selected }?.second ?: label
    }
    val active = selected.isNotBlank()

    Box {
        AssistChip(
            onClick = { expanded = true },
            label = {
                Text(
                    text = selectedLabel,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            trailingIcon = {
                Icon(
                    imageVector = Icons.Rounded.ArrowDropDown,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            },
            shape = RoundedCornerShape(10.dp),
            colors = AssistChipDefaults.assistChipColors(
                containerColor = if (active) Primary.copy(alpha = 0.16f) else SurfaceDark,
                labelColor = if (active) Primary else TextPrimary,
                trailingIconContentColor = if (active) Primary else TextSecondary,
            ),
        )

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(SurfaceElevated),
        ) {
            options.forEach { (value, name) ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = name,
                            color = if (value == selected) Primary else TextPrimary,
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelect(value)
                    },
                )
            }
        }
    }
}

@Composable
private fun MovieGrid(
    state: BrowseUiState,
    onMovieClick: (Movie) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = state.error.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.width(8.dp))
                    TextButton(onClick = onRetry) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Thử lại")
                    }
                }
            }
        }
    }
}
