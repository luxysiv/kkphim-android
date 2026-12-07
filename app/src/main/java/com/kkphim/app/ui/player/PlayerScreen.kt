@file:OptIn(androidx.media3.common.util.UnstableApi::class)

package com.kkphim.app.ui.player

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.kkphim.app.data.remote.Network
import com.kkphim.app.ui.components.AppHeader
import com.kkphim.app.ui.components.ErrorView
import com.kkphim.app.ui.components.LoadingView
import com.kkphim.app.ui.theme.Primary
import com.kkphim.app.ui.theme.TextPrimary
import com.kkphim.app.ui.theme.TextSecondary
import com.kkphim.app.util.findActivity
import com.kkphim.app.util.openUrl

@Composable
fun PlayerScreen(
    onHome: () -> Unit,
) {
    val viewModel: PlayerViewModel = viewModel()
    val state by viewModel.state.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val lifecycleOwner = LocalLifecycleOwner.current

    // Dùng OkHttp có bộ lọc quảng cáo HLS thay cho HTTP mặc định của ExoPlayer.
    val player = remember(context) {
        val appContext = context.applicationContext
        val mediaSourceFactory = DefaultMediaSourceFactory(appContext).setDataSourceFactory(
            OkHttpDataSource.Factory(Network.mediaClient)
                .setUserAgent("KKPhimApp/1.0 (Android)"),
        )
        ExoPlayer.Builder(appContext)
            .setMediaSourceFactory(mediaSourceFactory)
            .build()
    }
    var playerError by remember { mutableStateOf<String?>(null) }
    var retryKey by remember { mutableIntStateOf(0) }

    val episode = state.currentEpisode
    val videoUrl = episode?.linkM3u8?.takeIf { it.isNotBlank() }
    val playableEpisodes = state.currentServer?.serverData.orEmpty().mapIndexedNotNull { index, item ->
        item.linkM3u8?.takeIf { it.isNotBlank() }?.let { index to it }
    }

    fun setFullscreen(fullscreen: Boolean) {
        activity?.requestedOrientation = if (fullscreen) {
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    fun buildMediaItems(): List<MediaItem> = playableEpisodes.map { (index, url) ->
        MediaItem.Builder()
            .setUri(url)
            .setMediaId(index.toString())
            .build()
    }

    // Nạp toàn bộ tập có link vào playlist của ExoPlayer để các nút prev/next
    // của trình phát (Media3) tự chuyển tập như trình phát thật.
    LaunchedEffect(state.movie?.slug, state.serverIndex, retryKey) {
        playerError = null
        if (videoUrl == null) {
            player.stop()
            player.clearMediaItems()
            if (state.movie != null) {
                playerError = if (episode?.linkEmbed.isNullOrBlank()) {
                    "Tập phim này chưa có link phát."
                } else {
                    "Tập phim chỉ có link nhúng. Nhấn \"Mở trình duyệt\" để xem."
                }
            }
        } else {
            val items = buildMediaItems()
            val startIndex = playableEpisodes
                .indexOfFirst { it.first == state.episodeIndex }
                .coerceAtLeast(0)
            if (items.isEmpty()) {
                playerError = "Tập phim này chưa có link phát."
            } else {
                player.setMediaItems(items, startIndex, 0L)
                player.prepare()
                player.playWhenReady = true
            }
        }
    }

    // Chọn tập từ danh sách (chip) chỉ seek trong playlist, không nạp lại cả phim.
    LaunchedEffect(state.episodeIndex) {
        val target = playableEpisodes.indexOfFirst { it.first == state.episodeIndex }
        if (target < 0) return@LaunchedEffect
        if (player.mediaItemCount == 0) {
            val items = buildMediaItems()
            if (items.isNotEmpty()) {
                player.setMediaItems(items, target, 0L)
                player.prepare()
                player.playWhenReady = true
            }
        } else if (player.currentMediaItemIndex != target) {
            player.seekTo(target, 0L)
            player.playWhenReady = true
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                playerError = error.localizedMessage ?: "Không phát được video."
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) playerError = null
            }

            // Nút prev/next của trình phát đổi media item -> cập nhật tập đang xem
            // để lưu lịch sử và đồng bộ danh sách tập bên dưới.
            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val index = mediaItem?.mediaId?.toIntOrNull() ?: return
                viewModel.selectEpisode(index)
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            player.release()
        }
    }

    DisposableEffect(lifecycleOwner, player) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                player.pause()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(activity) {
        val window = activity?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose {
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    // Chỉ ẩn thanh hệ thống khi xem toàn màn hình ngang.
    // Ở chế độ dọc vẫn hiện thanh trạng thái để header hiển thị đúng.
    DisposableEffect(activity, isLandscape) {
        val window = activity?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        if (controller != null) {
            if (isLandscape) {
                controller.hide(WindowInsetsCompat.Type.systemBars())
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    BackHandler(enabled = isLandscape) {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(if (isLandscape) Color.Black else MaterialTheme.colorScheme.background),
    ) {
        when {
            state.loading && state.movie == null -> LoadingView(text = "Đang tải phim...")

            state.movie == null -> ErrorView(
                message = state.error ?: "Không tải được phim.",
                onRetry = viewModel::retry,
            )

            isLandscape -> {
                LandscapePlayer(
                    player = player,
                    playerError = playerError,
                    episode = episode,
                    onRetry = { retryKey++ },
                    onFullscreenChange = ::setFullscreen,
                    onOpenEmbed = { context.openUrl(episode?.linkEmbed) },
                )
            }

            else -> {
                Column(Modifier.fillMaxSize()) {
                    AppHeader(onHome = onHome)

                    Box(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .background(Color.Black),
                    ) {
                        PlayerSurface(
                            player = player,
                            isLandscape = false,
                            onFullscreenChange = ::setFullscreen,
                            modifier = Modifier.fillMaxSize(),
                        )

                        if (playerError != null) {
                            PlayerErrorOverlay(
                                message = playerError.orEmpty(),
                                canOpenEmbed = !episode?.linkEmbed.isNullOrBlank(),
                                onRetry = { retryKey++ },
                                onOpenEmbed = { context.openUrl(episode?.linkEmbed) },
                                modifier = Modifier.matchParentSize(),
                            )
                        }
                    }

                    PlayerInfo(
                        state = state,
                        onSelectServer = viewModel::selectServer,
                        onSelectEpisode = viewModel::selectEpisode,
                        onNext = viewModel::nextEpisode,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun LandscapePlayer(
    player: ExoPlayer,
    playerError: String?,
    episode: com.kkphim.app.data.model.Episode?,
    onRetry: () -> Unit,
    onFullscreenChange: (Boolean) -> Unit,
    onOpenEmbed: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        PlayerSurface(
            player = player,
            isLandscape = true,
            onFullscreenChange = onFullscreenChange,
            modifier = Modifier.fillMaxSize(),
        )

        if (playerError != null) {
            PlayerErrorOverlay(
                message = playerError,
                canOpenEmbed = !episode?.linkEmbed.isNullOrBlank(),
                onRetry = onRetry,
                onOpenEmbed = onOpenEmbed,
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

@Composable
private fun PlayerSurface(
    player: ExoPlayer,
    isLandscape: Boolean,
    onFullscreenChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val fullscreenCallback = rememberUpdatedState(onFullscreenChange)
    AndroidView(
        factory = { context ->
            PlayerView(context).apply {
                useController = true
                setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                controllerShowTimeoutMs = 2500
                // Dùng nút toàn màn hình có sẵn của Media3 thay cho nút tự vẽ.
                setFullscreenButtonClickListener { fullscreen ->
                    fullscreenCallback.value(fullscreen)
                }
                setFullscreenButtonState(isLandscape)
                this.player = player
            }
        },
        update = { view ->
            view.player = player
            view.setFullscreenButtonState(isLandscape)
        },
        modifier = modifier,
    )
}

@Composable
private fun PlayerErrorOverlay(
    message: String,
    canOpenEmbed: Boolean,
    onRetry: () -> Unit,
    onOpenEmbed: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .background(Color(0xE6000000))
            .padding(16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "Không phát được video",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFDCE3EC),
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(containerColor = Primary),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Thử lại")
                }
                if (canOpenEmbed) {
                    OutlinedButton(
                        onClick = onOpenEmbed,
                        shape = RoundedCornerShape(10.dp),
                    ) {
                        Text("Mở trình duyệt")
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayerInfo(
    state: PlayerUiState,
    onSelectServer: (Int) -> Unit,
    onSelectEpisode: (Int) -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val movie = state.movie ?: return
    val server = state.currentServer
    val episode = state.currentEpisode
    val servers = movie.episodes
    val episodes = server?.serverData.orEmpty()
    val hasNext = state.episodeIndex + 1 < episodes.size

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
    ) {
        Text(
            text = movie.name,
            style = MaterialTheme.typography.titleLarge,
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = buildList {
                server?.serverName?.takeIf { it.isNotBlank() }?.let { add(it) }
                episode?.name?.takeIf { it.isNotBlank() }?.let { add(it) }
                movie.year?.let { add(it.toString()) }
            }.joinToString("  •  "),
            style = MaterialTheme.typography.labelMedium,
            color = TextSecondary,
        )

        if (servers.size > 1) {
            Spacer(Modifier.height(18.dp))
            Text(
                text = "Nguồn phát",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary,
            )
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                servers.forEachIndexed { index, item ->
                    FilterChip(
                        selected = index == state.serverIndex,
                        onClick = { onSelectServer(index) },
                        label = {
                            Text(
                                text = item.serverName ?: "Server ${index + 1}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                    )
                }
            }
        }

        if (episodes.isNotEmpty()) {
            Spacer(Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Tập phim (${episodes.size})",
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                if (hasNext) {
                    TextButton(onClick = onNext) {
                        Text("Tập tiếp")
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                itemsIndexed(episodes) { index, item ->
                    FilterChip(
                        selected = index == state.episodeIndex,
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

        Spacer(Modifier.height(24.dp))
        Text(
            text = "Mẹo: xoay ngang hoặc nhấn nút toàn màn hình để xem phim rõ hơn.",
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
        )
    }
}
