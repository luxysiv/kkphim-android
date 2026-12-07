package com.kkphim.app.ui.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kkphim.app.data.local.FavoriteEntry
import com.kkphim.app.data.local.HistoryEntry
import com.kkphim.app.data.model.Movie
import com.kkphim.app.ui.components.AppTopBar
import com.kkphim.app.ui.components.EmptyView
import com.kkphim.app.ui.components.MovieListRow
import com.kkphim.app.ui.theme.Primary
import com.kkphim.app.ui.theme.TextPrimary
import com.kkphim.app.ui.theme.TextSecondary

@Composable
fun LibraryScreen(
    onMovieClick: (Movie) -> Unit,
    onResume: (HistoryEntry) -> Unit,
) {
    val viewModel: LibraryViewModel = viewModel()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableStateOf(0) }

    Column(Modifier.fillMaxSize()) {
        AppTopBar(
            title = "Thư viện",
            subtitle = "Phim yêu thích và lịch sử xem",
        )

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
            contentColor = Primary,
        ) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = {
                    Text(
                        text = "Yêu thích (${favorites.size})",
                        color = if (selectedTab == 0) Primary else TextSecondary,
                    )
                },
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = {
                    Text(
                        text = "Lịch sử (${history.size})",
                        color = if (selectedTab == 1) Primary else TextSecondary,
                    )
                },
            )
        }

        Box(Modifier.weight(1f)) {
            if (selectedTab == 0) {
                FavoritesTab(
                    favorites = favorites,
                    onMovieClick = onMovieClick,
                    onRemove = viewModel::removeFavorite,
                )
            } else {
                HistoryTab(
                    history = history,
                    onResume = onResume,
                    onRemove = viewModel::removeHistory,
                    onClear = viewModel::clearHistory,
                )
            }
        }
    }
}

@Composable
private fun FavoritesTab(
    favorites: List<FavoriteEntry>,
    onMovieClick: (Movie) -> Unit,
    onRemove: (String) -> Unit,
) {
    if (favorites.isEmpty()) {
        EmptyView(
            title = "Chưa có phim yêu thích",
            message = "Nhấn biểu tượng dấu trang ở trang chi tiết phim để lưu lại.",
            icon = Icons.Rounded.BookmarkBorder,
        )
        return
    }

    LazyColumn(Modifier.fillMaxSize()) {
        items(
            items = favorites,
            key = { it.movie.slug },
        ) { entry ->
            MovieListRow(
                movie = entry.movie,
                onClick = { onMovieClick(entry.movie) },
                trailing = {
                    IconButton(onClick = { onRemove(entry.movie.slug) }) {
                        Icon(
                            imageVector = Icons.Rounded.Bookmark,
                            contentDescription = "Bỏ yêu thích",
                            tint = Primary,
                        )
                    }
                },
            )
        }
    }
}

@Composable
private fun HistoryTab(
    history: List<HistoryEntry>,
    onResume: (HistoryEntry) -> Unit,
    onRemove: (String) -> Unit,
    onClear: () -> Unit,
) {
    if (history.isEmpty()) {
        EmptyView(
            title = "Chưa có lịch sử xem",
            message = "Các phim bạn đã xem sẽ xuất hiện ở đây để xem tiếp.",
            icon = Icons.Rounded.History,
        )
        return
    }

    LazyColumn(Modifier.fillMaxSize()) {
        item(key = "history_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Xem tiếp",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = onClear) {
                    Text("Xoá tất cả", color = TextSecondary)
                }
            }
        }

        items(
            items = history,
            key = { it.movie.slug },
        ) { entry ->
            val subtitle = buildList {
                entry.serverName?.takeIf { it.isNotBlank() }?.let { add(it) }
                entry.episodeName?.takeIf { it.isNotBlank() }?.let { add(it) }
            }.joinToString("  •  ")

            MovieListRow(
                movie = entry.movie,
                onClick = { onResume(entry) },
                subtitle = subtitle.ifBlank { null },
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onResume(entry) }) {
                            Icon(
                                imageVector = Icons.Rounded.PlayArrow,
                                contentDescription = "Xem tiếp",
                                tint = Primary,
                            )
                        }
                        Spacer(Modifier.width(2.dp))
                        IconButton(onClick = { onRemove(entry.movie.slug) }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Xoá khỏi lịch sử",
                                tint = TextSecondary,
                            )
                        }
                    }
                },
            )
        }
    }
}
