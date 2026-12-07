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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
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
import com.kkphim.app.data.remote.HlsAdFilter
import com.kkphim.app.data.remote.Network
import com.kkphim.app.ui.components.ErrorView
import com.kkphim.app.ui.components.LoadingView
import com.kkphim.app.ui.components.RoundIconButton
import com.kkphim.app.ui.theme.Primary
import com.kkphim.app.ui.theme.TextPrimary
import com.kkphim.app.ui.theme.TextSecondary
import com.kkphim.app.util.findActivity
import com.kkphim.app.util.openUrl
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun PlayerScreen(
    onBack: () -> Unit,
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

    // Khoảng thời gian có banner chữ quảng cáo + trạng thái che banner.
    var bannerRanges by remember { mutableStateOf<List<LongRange>>(emptyList()) }
    var showBannerCover by remember { mutableStateOf(false) }

    val episode = state.currentEpisode
    val videoUrl = episode?.linkM3u8?.takeIf { it.isNotBlank() }

    fun toggleFullscreen() {
        activity?.requestedOrientation = if (isLandscape) {
            ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }
    }

    LaunchedEffect(state.serverIndex, state.episodeIndex, videoUrl, retryKey, state.movie?.slug) {
        playerError = null
        HlsAdFilter.clear()
        bannerRanges = emptyList()
        showBannerCover = false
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
            player.setMediaItem(MediaItem.fromUri(videoUrl))
            player.prepare()
            player.playWhenReady = true
        }
    }

    // Theo dõi thời điểm phát để hiện lớp che banner chữ quảng cáo đúng lúc.
    LaunchedEffect(player, videoUrl) {
        while (isActive) {
            val ranges = HlsAdFilter.bannerRangesMs
            if (ranges != bannerRanges) bannerRanges = ranges
            showBannerCover = if (videoUrl != null && ranges.isNotEmpty()) {
                val position = player.currentPosition
                ranges.any { position in it }
            } else {
                false
            }
            delay(200)
        }
    }

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                playerError = error.localizedMessage ?: "Không phát được video."
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                when (playbackState) {
                    Player.STATE_READY -> playerError = null
                    // Hết tập hiện tại thì tự chuyển sang tập kế tiếp (nếu có).
                    Player.STATE_ENDED -> viewModel.nextEpisode()
                }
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
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            controller.hide(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            if (window != null) {
                WindowCompat.getInsetsController(window, window.decorView)
                    .show(WindowInsetsCompat.Type.systemBars())
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    BackHandler(enabled = isLandscape) {
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black),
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
                    showBannerCover = showBannerCover,
                    onRetry = { retryKey++ },
                    onBack = onBack,
                    onToggleFullscreen = ::toggleFullscreen,
                    onOpenEmbed = { context.openUrl(episode?.linkEmbed) },
                )
            }

            else -> {
                Column(Modifier.fillMaxSize()) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .background(Color.Black),
                    ) {
                        PlayerSurface(
                            player = player,
                            modifier = Modifier.fillMaxSize(),
                        )

                        BannerCover(
                            player = player,
                            visible = showBannerCover,
                            modifier = Modifier.matchParentSize(),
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

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RoundIconButton(
                                icon = Icons.Rounded.ArrowBack,
                                contentDescription = "Quay lại",
                                onClick = onBack,
                            )
                            Spacer(Modifier.weight(1f))
                            RoundIconButton(
                                icon = Icons.Rounded.Fullscreen,
                                contentDescription = "Toàn màn hình",
                                onClick = ::toggleFullscreen,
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
    showBannerCover: Boolean,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    onToggleFullscreen: () -> Unit,
    onOpenEmbed: () -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        PlayerSurface(
            player = player,
            modifier = Modifier.fillMaxSize(),
        )

        BannerCover(
            player = player,
            visible = showBannerCover,
            modifier = Modifier.matchParentSize(),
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

        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            RoundIconButton(
                icon = Icons.Rounded.ArrowBack,
                contentDescription = "Quay lại",
                onClick = onBack,
            )
            Spacer(Modifier.weight(1f))
            RoundIconButton(
                icon = Icons.Rounded.FullscreenExit,
                contentDescription = "Thoát toàn màn hình",
                onClick = onToggleFullscreen,
            )
        }
    }
}

@Composable
private fun PlayerSurface(
    player: ExoPlayer,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        factory = { context ->
            PlayerView(context).apply {
                useController = true
                setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
                controllerShowTimeoutMs = 2500
                this.player = player
            }
        },
        update = { view ->
            view.player = player
        },
        modifier = modifier,
    )
}

/**
 * Che vùng banner chữ quảng cáo ở phía trên khung hình.
 *
 * Banner chỉ xuất hiện trong một số đoạn phim (xem [HlsAdFilter.bannerRangesMs])
 * nên lớp che chỉ bật trong đúng khoảng thời gian đó. Kích thước được tính theo
 * vùng hiển thị thực tế của video (xử lý cả letterbox/pillarbox).
 */
@Composable
private fun BannerCover(
    player: ExoPlayer,
    visible: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!visible) return
    BoxWithConstraints(modifier) {
        val containerWidth = constraints.maxWidth.toFloat()
        val containerHeight = constraints.maxHeight.toFloat()
        if (containerWidth <= 0f || containerHeight <= 0f) return@BoxWithConstraints

        val video = player.videoSize
        // Mặc định 16:9 nếu video chưa sẵn sàng.
        val rotated = video.unappliedRotationDegrees == 90 || video.unappliedRotationDegrees == 270
        val videoWidth = when {
            rotated && video.height > 0 -> video.height.toFloat()
            video.width > 0 -> video.width.toFloat()
            else -> 16f
        }
        val videoHeight = when {
            rotated && video.width > 0 -> video.width.toFloat()
            video.height > 0 -> video.height.toFloat()
            else -> 9f
        }

        val scale = min(containerWidth / videoWidth, containerHeight / videoHeight)
        val displayWidth = videoWidth * scale
        val displayHeight = videoHeight * scale
        val offsetX = (containerWidth - displayWidth) / 2f
        val offsetY = (containerHeight - displayHeight) / 2f

        // Banner chữ nằm trong khoảng 7%..20% phía trên; che 22% cho chắc chắn kín chữ.
        val coverHeight = displayHeight * 0.22f

        val density = LocalDensity.current
        Box(
            Modifier
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .size(
                    width = with(density) { displayWidth.toDp() },
                    height = with(density) { coverHeight.toDp() },
                )
                .background(Color.Black),
        )
    }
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
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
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
