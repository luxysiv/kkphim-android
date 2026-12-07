package com.kkphim.app.ui.detail

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.kkphim.app.data.model.Movie
import com.kkphim.app.data.model.Server
import com.kkphim.app.ui.components.ErrorView
import com.kkphim.app.ui.components.LoadingView
import com.kkphim.app.ui.components.RoundIconButton
import com.kkphim.app.ui.theme.Ink
import com.kkphim.app.ui.theme.Outline
import com.kkphim.app.ui.theme.Primary
import com.kkphim.app.ui.theme.Secondary
import com.kkphim.app.ui.theme.SurfaceDark
import com.kkphim.app.ui.theme.SurfaceElevated
import com.kkphim.app.ui.theme.TextPrimary
import com.kkphim.app.ui.theme.TextSecondary
import com.kkphim.app.util.ImageUrl
import com.kkphim.app.util.openUrl
import com.kkphim.app.util.stripHtml
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailScreen(
    onBack: () -> Unit,
    onPlay: (String, Int, Int) -> Unit,
) {
    val viewModel: DetailViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val movie = state.movie
    val context = LocalContext.current

    var showEpisodes by rememberSaveable { mutableStateOf(false) }
    var descriptionExpanded by rememberSaveable { mutableStateOf(false) }

    Box(Modifier.fillMaxSize()) {
        when {
            state.loading && movie == null -> {
                LoadingView()
                RoundIconButton(
                    icon = Icons.Rounded.ArrowBack,
                    contentDescription = "Quay lại",
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(8.dp),
                )
            }

            movie == null -> {
                ErrorView(
                    message = state.error ?: "Không tìm thấy thông tin phim.",
                    onRetry = viewModel::retry,
                )
                RoundIconButton(
                    icon = Icons.Rounded.ArrowBack,
                    contentDescription = "Quay lại",
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(8.dp),
                )
            }

            else -> {
                DetailContent(
                    state = state,
                    movie = movie,
                    descriptionExpanded = descriptionExpanded,
                    onToggleDescription = { descriptionExpanded = !descriptionExpanded },
                    onBack = onBack,
                    onToggleFavorite = viewModel::toggleFavorite,
                    onShowEpisodes = { showEpisodes = true },
                    onPlay = { onPlay(movie.slug, state.selectedServer, state.selectedEpisode) },
                    onSelectEpisode = viewModel::selectEpisode,
                    onTrailer = { context.openUrl(movie.trailerUrl) },
                )

                if (showEpisodes) {
                    EpisodeSheet(
                        servers = movie.episodes,
                        selectedServer = state.selectedServer,
                        selectedEpisode = state.selectedEpisode,
                        onSelectServer = viewModel::selectServer,
                        onSelectEpisode = viewModel::selectEpisode,
                        onDismiss = { showEpisodes = false },
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailContent(
    state: DetailUiState,
    movie: Movie,
    descriptionExpanded: Boolean,
    onToggleDescription: () -> Unit,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onShowEpisodes: () -> Unit,
    onPlay: () -> Unit,
    onSelectEpisode: (Int) -> Unit,
    onTrailer: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .navigationBarsPadding(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 28.dp),
        ) {
            item(key = "hero") {
                Hero(
                    movie = movie,
                    isFavorite = state.isFavorite,
                    onBack = onBack,
                    onToggleFavorite = onToggleFavorite,
                )
            }

            item(key = "info") {
                MovieInfo(movie)
            }

            item(key = "actions") {
                Actions(
                    state = state,
                    movie = movie,
                    onPlay = onPlay,
                    onShowEpisodes = onShowEpisodes,
                    onSelectEpisode = onSelectEpisode,
                    onTrailer = onTrailer,
                )
            }

            item(key = "description") {
                val description = movie.content.stripHtml()
                if (description.isNotBlank()) {
                    Column(
                        Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Text(
                            text = "Nội dung",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            maxLines = if (descriptionExpanded) Int.MAX_VALUE else 6,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (description.length > 220) {
                            TextButton(
                                onClick = onToggleDescription,
                                contentPadding = PaddingValues(0.dp),
                            ) {
                                Text(
                                    text = if (descriptionExpanded) "Thu gọn" else "Xem thêm",
                                    color = Primary,
                                )
                            }
                        }
                    }
                }
            }

            item(key = "cast") {
                CastInfo(movie)
            }
        }
    }
}

@Composable
private fun Hero(
    movie: Movie,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(380.dp),
    ) {
        AsyncImage(
            model = ImageUrl.of(movie.displayThumb),
            contentDescription = movie.name,
            contentScale = ContentScale.Crop,
            placeholder = ColorPainter(SurfaceElevated),
            error = ColorPainter(SurfaceElevated),
            modifier = Modifier.fillMaxSize(),
        )

        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x99070B10),
                            Color(0x22070B10),
                            Ink,
                        ),
                    ),
                ),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoundIconButton(
                icon = Icons.Rounded.ArrowBack,
                contentDescription = "Quay lại",
                onClick = onBack,
            )
            Spacer(Modifier.weight(1f))
            RoundIconButton(
                icon = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                contentDescription = if (isFavorite) "Bỏ yêu thích" else "Yêu thích",
                onClick = onToggleFavorite,
                background = if (isFavorite) Primary else Color(0x99000000),
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Text(
                text = movie.name,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Black,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            if (!movie.originName.isNullOrBlank() && movie.originName != movie.name) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = movie.originName.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun MovieInfo(movie: Movie) {
    Column(Modifier.padding(horizontal = 16.dp)) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            movie.year?.let { MetaChip(it.toString()) }
            movie.time?.takeIf { it.isNotBlank() }?.let { MetaChip(it) }
            movie.quality?.takeIf { it.isNotBlank() }?.let { MetaChip(it) }
            movie.lang?.takeIf { it.isNotBlank() }?.let { MetaChip(it) }
            movie.episodeCurrent?.takeIf { it.isNotBlank() }?.let { MetaChip(it) }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val imdb = movie.imdb?.voteAverage ?: 0.0
            val tmdb = movie.tmdb?.voteAverage ?: 0.0
            if (imdb > 0) RatingBadge(label = "IMDb", score = imdb)
            if (tmdb > 0) RatingBadge(label = "TMDB", score = tmdb)
            val views = movie.view ?: 0L
            if (views > 0) {
                Text(
                    text = "$views lượt xem",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                )
            }
        }

        if (movie.genresText.isNotBlank()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = movie.genresText,
                style = MaterialTheme.typography.labelMedium,
                color = Primary,
            )
        }

        if (movie.countriesText.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Quốc gia: ${movie.countriesText}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun Actions(
    state: DetailUiState,
    movie: Movie,
    onPlay: () -> Unit,
    onShowEpisodes: () -> Unit,
    onSelectEpisode: (Int) -> Unit,
    onTrailer: () -> Unit,
) {
    val server: Server? = movie.episodes.getOrNull(state.selectedServer)
    val episode = server?.serverData?.getOrNull(state.selectedEpisode)
    val hasEpisode = episode != null

    Column(Modifier.padding(horizontal = 16.dp, vertical = 16.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(
                onClick = onPlay,
                enabled = hasEpisode,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Primary,
                    contentColor = Color.White,
                    disabledContainerColor = SurfaceElevated,
                    disabledContentColor = TextSecondary,
                ),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text("Xem phim", fontWeight = FontWeight.SemiBold)
            }

            if (movie.episodes.isNotEmpty()) {
                OutlinedButton(
                    onClick = onShowEpisodes,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Outline),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.FormatListBulleted,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = TextPrimary,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Chọn tập", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        if (hasEpisode) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "${server?.serverName.orEmpty()}  •  ${episode?.name.orEmpty()}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
            )
        }

        if (!movie.trailerUrl.isNullOrBlank()) {
            TextButton(
                onClick = onTrailer,
                contentPadding = PaddingValues(horizontal = 0.dp, vertical = 4.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = Primary,
                )
                Spacer(Modifier.width(6.dp))
                Text("Xem trailer", color = Primary)
            }
        }

        val episodes = movie.episodes.getOrNull(state.selectedServer)?.serverData.orEmpty()
        if (episodes.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Tập phim",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                episodes.take(20).forEachIndexed { index, item ->
                    FilterChip(
                        selected = index == state.selectedEpisode,
                        onClick = { onSelectEpisode(index) },
                        label = {
                            Text(
                                text = item.name ?: "Tập ${index + 1}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CastInfo(movie: Movie) {
    val directors = movie.director.orEmpty().filter { it.isNotBlank() }
    val actors = movie.actor.orEmpty().filter { it.isNotBlank() }
    if (directors.isEmpty() && actors.isEmpty()) return

    Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
        if (directors.isNotEmpty()) {
            InfoLine(label = "Đạo diễn", value = directors.joinToString(", "))
        }
        if (actors.isNotEmpty()) {
            InfoLine(label = "Diễn viên", value = actors.joinToString(", "))
        }
    }
}

@Composable
private fun InfoLine(label: String, value: String) {
    Row(Modifier.padding(vertical = 4.dp)) {
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.labelMedium,
            color = Primary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )
    }
}

@Composable
private fun MetaChip(text: String) {
    Surface(
        color = SurfaceElevated,
        shape = RoundedCornerShape(6.dp),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = TextPrimary,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun RatingBadge(label: String, score: Double) {
    Surface(
        color = SurfaceElevated,
        shape = RoundedCornerShape(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Star,
                contentDescription = null,
                tint = Secondary,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "$label ${String.format(Locale.US, "%.1f", score)}",
                style = MaterialTheme.typography.labelMedium,
                color = TextPrimary,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EpisodeSheet(
    servers: List<Server>,
    selectedServer: Int,
    selectedEpisode: Int,
    onSelectServer: (Int) -> Unit,
    onSelectEpisode: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val server = servers.getOrNull(selectedServer)
    val episodes = server?.serverData.orEmpty()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = SurfaceDark,
        contentColor = TextPrimary,
        dragHandle = { BottomSheetDefaults.DragHandle() },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .padding(horizontal = 16.dp),
        ) {
            Text(
                text = "Chọn tập phim",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
            )
            Spacer(Modifier.height(12.dp))

            if (servers.size > 1) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    servers.forEachIndexed { index, item ->
                        FilterChip(
                            selected = index == selectedServer,
                            onClick = { onSelectServer(index) },
                            label = {
                                Text(item.serverName ?: "Server ${index + 1}")
                            },
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
            }

            Text(
                text = "${episodes.size} tập • ${server?.serverName.orEmpty()}",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary,
            )
            Spacer(Modifier.height(8.dp))

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentPadding = PaddingValues(bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(
                    items = episodes,
                    key = { index, item -> "${item.slug ?: "tap"}-$index" },
                ) { index, item ->
                    val selected = index == selectedEpisode
                    Surface(
                        onClick = {
                            onSelectEpisode(index)
                            onDismiss()
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) Primary else SurfaceElevated,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = item.name ?: "Tập ${index + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) Color.White else TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}
