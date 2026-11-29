package com.example.ui.components

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.ViewGroup
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.model.AspectResizeMode
import com.example.data.model.ChannelEntity
import com.example.data.model.formatDuration
import kotlinx.coroutines.delay

@OptIn(UnstableApi::class)
@Composable
fun ExoVideoPlayer(
    channel: ChannelEntity?,
    allChannels: List<ChannelEntity>,
    qualityMode: String,
    aspectMode: AspectResizeMode,
    isFullscreen: Boolean,
    isBlocked: Boolean,
    sessionWatchSeconds: Long,
    sleepTimerRemainingSec: Long,
    onPlayingChanged: (Boolean) -> Unit,
    onBufferingChanged: (Boolean) -> Unit,
    onError: (String?) -> Unit,
    onToggleFullscreen: () -> Unit,
    onCycleAspect: () -> Unit,
    onSelectQuality: (String) -> Unit,
    onSelectChannel: (ChannelEntity) -> Unit,
    onSwitchAdjacent: (Boolean) -> Unit,
    onOpenSleepTimer: () -> Unit,
    onEnterPip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity

    var controlsVisible by remember { mutableStateOf(true) }
    var controlsLocked by remember { mutableStateOf(false) }
    var showQualityMenu by remember { mutableStateOf(false) }
    var showFsChannelDrawer by remember { mutableStateOf(false) }
    var brightnessDim by remember { mutableFloatStateOf(0f) } // 0 = bright, 0.75 = dim
    var volumeLevel by remember { mutableFloatStateOf(1f) }
    var gestureHudText by remember { mutableStateOf<String?>(null) }
    var gestureIsBrightness by remember { mutableStateOf(false) }
    var localBuffering by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var localPlaying by remember { mutableStateOf(false) }

    val streamUrl = remember(channel?.id, qualityMode) {
        channel?.resolveBestUrl(qualityMode)
    }

    val exoPlayer = remember(context) {
        ExoPlayer.Builder(context).build().apply {
            playWhenReady = true
            volume = 1f
        }
    }

    // Manage system bars & orientation on fullscreen toggle
    DisposableEffect(isFullscreen) {
        if (activity != null) {
            val window = activity.window
            val controller = WindowCompat.getInsetsController(window, window.decorView)
            if (isFullscreen) {
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
                activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                showFsChannelDrawer = false
            }
        }
        onDispose { }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                localPlaying = isPlaying
                onPlayingChanged(isPlaying)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                val buffering = playbackState == Player.STATE_BUFFERING
                localBuffering = buffering
                onBufferingChanged(buffering)
                if (playbackState == Player.STATE_READY) {
                    localError = null
                    onError(null)
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                localBuffering = false
                val msg = "Stream unavailable (${error.errorCodeName}). Tap Retry or switch Fast Mode."
                localError = msg
                onError(msg)
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    // Load stream when channel/quality/block changes
    LaunchedEffect(streamUrl, isBlocked) {
        if (isBlocked) {
            exoPlayer.pause()
            return@LaunchedEffect
        }
        if (!streamUrl.isNullOrBlank()) {
            localError = null
            localBuffering = true
            val dataSourceFactory = DefaultHttpDataSource.Factory()
                .setUserAgent("Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124.0 Mobile Safari/537.36")
                .setAllowCrossProtocolRedirects(true)
            val mediaItem = MediaItem.fromUri(streamUrl)
            val mediaSource = HlsMediaSource.Factory(dataSourceFactory)
                .setAllowChunklessPreparation(true)
                .createMediaSource(mediaItem)
            exoPlayer.setMediaSource(mediaSource)
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        }
    }

    // Auto-hide controls after 4 seconds while playing
    LaunchedEffect(controlsVisible, localPlaying, showQualityMenu) {
        if (controlsVisible && localPlaying && !showQualityMenu) {
            delay(4500L)
            controlsVisible = false
        }
    }

    // Auto-hide gesture HUD
    LaunchedEffect(gestureHudText) {
        if (gestureHudText != null) {
            delay(900L)
            gestureHudText = null
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .background(Color.Black)
            .pointerInput(controlsLocked) {
                detectTapGestures(
                    onTap = { controlsVisible = !controlsVisible },
                    onDoubleTap = {
                        if (!controlsLocked) {
                            if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                        }
                    }
                )
            }
            .pointerInput(controlsLocked, isFullscreen) {
                if (controlsLocked) return@pointerInput
                detectVerticalDragGestures { change, dragAmount ->
                    val width = size.width.toFloat().coerceAtLeast(1f)
                    val delta = -dragAmount / 450f
                    if (change.position.x < width / 2f) {
                        // Brightness control (left half)
                        brightnessDim = (brightnessDim - delta).coerceIn(0f, 0.78f)
                        val pct = ((1f - brightnessDim / 0.78f) * 100).toInt().coerceIn(5, 100)
                        gestureIsBrightness = true
                        gestureHudText = "$pct%"
                    } else {
                        // Volume control (right half)
                        volumeLevel = (volumeLevel + delta).coerceIn(0f, 1f)
                        exoPlayer.volume = volumeLevel
                        val pct = (volumeLevel * 100).toInt()
                        gestureIsBrightness = false
                        gestureHudText = "$pct%"
                    }
                }
            }
    ) {
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    player = exoPlayer
                }
            },
            update = { view ->
                view.resizeMode = when (aspectMode) {
                    AspectResizeMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                    AspectResizeMode.STRETCH -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                    AspectResizeMode.CROP -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // Software brightness overlay
        if (brightnessDim > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = brightnessDim))
            )
        }

        // Top & Bottom Controls Overlay
        AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.75f),
                                Color.Transparent,
                                Color.Black.copy(alpha = 0.80f)
                            )
                        )
                    )
            ) {
                if (!controlsLocked) {
                    // Top HUD bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isFullscreen) {
                                IconButton(
                                    onClick = { showFsChannelDrawer = !showFsChannelDrawer },
                                    modifier = Modifier.testTag("fs_channel_drawer_btn")
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.QueueMusic,
                                        contentDescription = "Fullscreen Channels",
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                            Surface(
                                color = Color(0xFFFF1E6E),
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "LIVE",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = channel?.name ?: "Select a Channel",
                                    color = Color.White,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Watch: ${formatDuration(sessionWatchSeconds)}" +
                                        if (sleepTimerRemainingSec > 0) " • Sleep ${formatDuration(sleepTimerRemainingSec)}" else "",
                                    color = Color(0xFF00F0FF),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Quality selector
                            Box {
                                IconButton(
                                    onClick = { showQualityMenu = true },
                                    modifier = Modifier.testTag("player_quality_btn")
                                ) {
                                    Icon(
                                        if (qualityMode == "Fast Mode") Icons.Default.Bolt else Icons.Default.HighQuality,
                                        contentDescription = "Stream Quality",
                                        tint = if (qualityMode == "Fast Mode") Color(0xFFFFAA00) else Color.White
                                    )
                                }
                                DropdownMenu(
                                    expanded = showQualityMenu,
                                    onDismissRequest = { showQualityMenu = false }
                                ) {
                                    val available = buildList {
                                        add("Auto")
                                        channel?.resolveQualityUrls()?.keys?.forEach { if (it != "Auto") add(it) }
                                    }
                                    available.forEach { q ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = if (q == qualityMode) "$q (Active)" else q,
                                                    fontWeight = if (q == qualityMode) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            onClick = {
                                                showQualityMenu = false
                                                onSelectQuality(q)
                                            }
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = onOpenSleepTimer,
                                modifier = Modifier.testTag("player_sleep_btn")
                            ) {
                                Icon(
                                    Icons.Default.Bedtime,
                                    contentDescription = "Sleep Timer",
                                    tint = if (sleepTimerRemainingSec > 0) Color(0xFFFFAA00) else Color.White
                                )
                            }

                            IconButton(
                                onClick = onEnterPip,
                                modifier = Modifier.testTag("player_pip_btn")
                            ) {
                                Icon(
                                    Icons.Default.PictureInPictureAlt,
                                    contentDescription = "Picture in Picture",
                                    tint = Color.White
                                )
                            }

                            IconButton(
                                onClick = { controlsLocked = true },
                                modifier = Modifier.testTag("player_lock_btn")
                            ) {
                                Icon(
                                    Icons.Default.LockOpen,
                                    contentDescription = "Lock Controls",
                                    tint = Color.White
                                )
                            }
                        }
                    }

                    // Center playback controls
                    Row(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onSwitchAdjacent(false) },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.5f))
                                .testTag("player_prev_btn")
                        ) {
                            Icon(Icons.Default.SkipPrevious, contentDescription = "Previous Channel", tint = Color.White)
                        }

                        IconButton(
                            onClick = {
                                if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play()
                            },
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.9f))
                                .testTag("player_play_pause_btn")
                        ) {
                            Icon(
                                if (localPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (localPlaying) "Pause" else "Play",
                                tint = Color.Black,
                                modifier = Modifier.size(32.dp)
                            )
                        }

                        IconButton(
                            onClick = { onSwitchAdjacent(true) },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.5f))
                                .testTag("player_next_btn")
                        ) {
                            Icon(Icons.Default.SkipNext, contentDescription = "Next Channel", tint = Color.White)
                        }
                    }

                    // Bottom bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .align(Alignment.BottomCenter)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Quality: $qualityMode • Swipe L: Light / R: Vol",
                            color = Color.White.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.labelSmall
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = onCycleAspect,
                                modifier = Modifier.testTag("player_aspect_btn")
                            ) {
                                Icon(
                                    Icons.Default.AspectRatio,
                                    contentDescription = "Aspect Ratio",
                                    tint = Color.White
                                )
                            }
                            IconButton(
                                onClick = onToggleFullscreen,
                                modifier = Modifier.testTag("player_fullscreen_btn")
                            ) {
                                Icon(
                                    if (isFullscreen) Icons.Default.FullscreenExit else Icons.Default.Fullscreen,
                                    contentDescription = "Toggle Fullscreen",
                                    tint = Color.White
                                )
                            }
                        }
                    }
                } else {
                    // Locked mode button
                    IconButton(
                        onClick = { controlsLocked = false },
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.65f))
                            .testTag("player_unlock_btn")
                    ) {
                        Icon(Icons.Default.Lock, contentDescription = "Unlock Controls", tint = Color(0xFFFFAA00))
                    }
                }
            }
        }

        // Buffering Indicator
        if (localBuffering && localError == null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black.copy(alpha = 0.72f))
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                CircularProgressIndicator(
                    color = Color(0xFF00F0FF),
                    modifier = Modifier.size(34.dp),
                    strokeWidth = 3.dp
                )
                Spacer(Modifier.height(8.dp))
                Text("Buffering Stream...", color = Color(0xFF00F0FF), style = MaterialTheme.typography.labelSmall)
            }
        }

        // Error overlay with Retry & Fast Mode switch
        if (localError != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.84f))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.WifiOff, contentDescription = "Stream Error", tint = Color(0xFFFF2A55), modifier = Modifier.size(36.dp))
                Spacer(Modifier.height(8.dp))
                Text(
                    text = localError ?: "Stream error",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            localError = null
                            exoPlayer.prepare()
                            exoPlayer.play()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.testTag("player_retry_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Retry")
                    }
                    Button(
                        onClick = { onSelectQuality("Fast Mode") },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFAA00), contentColor = Color.Black),
                        modifier = Modifier.testTag("player_fast_mode_btn")
                    ) {
                        Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Fast Mode")
                    }
                }
            }
        }

        // Gesture Brightness / Volume HUD
        if (gestureHudText != null) {
            Surface(
                color = Color.Black.copy(alpha = 0.78f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        if (gestureIsBrightness) Icons.Default.BrightnessHigh else Icons.Default.VolumeUp,
                        contentDescription = null,
                        tint = Color(0xFF00F0FF),
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = gestureHudText.orEmpty(),
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge
                    )
                }
            }
        }

        // Fullscreen Channel Switcher Drawer
        if (isFullscreen && showFsChannelDrawer) {
            Surface(
                color = Color(0xFF0A1020).copy(alpha = 0.95f),
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(260.dp)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Live Channels (${allChannels.size})",
                            color = Color(0xFF00F0FF),
                            style = MaterialTheme.typography.titleMedium
                        )
                        IconButton(onClick = { showFsChannelDrawer = false }) {
                            Icon(Icons.Default.Close, contentDescription = "Close Drawer", tint = Color.White)
                        }
                    }
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        items(allChannels, key = { it.id }) { ch ->
                            val active = ch.id == channel?.id
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelectChannel(ch)
                                        showFsChannelDrawer = false
                                    }
                                    .background(if (active) Color(0xFF00F0FF).copy(alpha = 0.16f) else Color.Transparent)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = ch.name,
                                    color = if (active) Color(0xFF00F0FF) else Color.White,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
