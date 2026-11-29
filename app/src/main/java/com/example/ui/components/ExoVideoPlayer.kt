package com.example.ui.components

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bedtime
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
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackGroup
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.AdaptiveTrackSelection
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.model.AspectResizeMode
import com.example.data.model.ChannelEntity
import com.example.data.model.formatDuration
import kotlinx.coroutines.delay

private data class PlayerVideoQuality(
    val label: String,
    val height: Int,
    val bitrate: Int,
    val trackGroup: TrackGroup,
    val trackIndex: Int
)

private enum class NetworkSpeedTier(val label: String) {
    HIGH("Fast Net"),
    MEDIUM("Balanced Net"),
    LOW("Low-Data Net")
}

private fun detectNetworkSpeedTier(context: Context, estimatedBitrateBps: Long): NetworkSpeedTier {
    val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
    val downKbps = caps?.linkDownstreamBandwidthKbps ?: 0
    val isWifiOrEthernet = caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true ||
        caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true

    if (estimatedBitrateBps > 0L) {
        return when {
            estimatedBitrateBps >= 2_500_000L -> NetworkSpeedTier.HIGH
            estimatedBitrateBps >= 950_000L -> NetworkSpeedTier.MEDIUM
            else -> NetworkSpeedTier.LOW
        }
    }
    return when {
        isWifiOrEthernet || downKbps >= 8_000 -> NetworkSpeedTier.HIGH
        downKbps in 2_000..7_999 -> NetworkSpeedTier.MEDIUM
        downKbps in 1..1_999 -> NetworkSpeedTier.LOW
        else -> NetworkSpeedTier.MEDIUM
    }
}

@OptIn(UnstableApi::class)
private fun buildHttpDataSourceFactory(
    url: String,
    includeOriginHeaders: Boolean = true
): DefaultHttpDataSource.Factory {
    val headers = linkedMapOf("Accept" to "*/*")
    if (includeOriginHeaders) {
        val lower = url.lowercase()
        when {
            "tamashaweb.com" in lower -> {
                headers["Referer"] = "https://tamashaweb.com/"
                headers["Origin"] = "https://tamashaweb.com"
            }
            "mjunoon.tv" in lower -> {
                headers["Referer"] = "https://mjunoon.tv/"
                headers["Origin"] = "https://mjunoon.tv"
            }
            "aryzap.com" in lower -> {
                headers["Referer"] = "https://aryzap.com/"
                headers["Origin"] = "https://aryzap.com"
            }
        }
    }
    return DefaultHttpDataSource.Factory()
        .setUserAgent(
            "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Mobile Safari/537.36"
        )
        .setDefaultRequestProperties(headers)
        .setConnectTimeoutMs(12_000)
        .setReadTimeoutMs(15_000)
        .setAllowCrossProtocolRedirects(true)
        .setKeepPostFor302Redirects(true)
}

@OptIn(UnstableApi::class)
private fun loadMediaUrl(
    exoPlayer: ExoPlayer,
    url: String,
    includeOriginHeaders: Boolean = true
) {
    val dataSourceFactory = buildHttpDataSourceFactory(url, includeOriginHeaders)
    val isHls = url.contains(".m3u8", ignoreCase = true)
    val mediaItem = if (isHls) {
        MediaItem.Builder().setUri(url).setMimeType(MimeTypes.APPLICATION_M3U8).build()
    } else {
        MediaItem.fromUri(url)
    }
    val mediaSource = if (isHls) {
        HlsMediaSource.Factory(dataSourceFactory)
            .setAllowChunklessPreparation(true)
            .createMediaSource(mediaItem)
    } else {
        DefaultMediaSourceFactory(dataSourceFactory).createMediaSource(mediaItem)
    }
    exoPlayer.setMediaSource(mediaSource)
    exoPlayer.prepare()
    exoPlayer.playWhenReady = true
}

@OptIn(UnstableApi::class)
@Composable
fun ExoVideoPlayer(
    channel: ChannelEntity?,
    allChannels: List<ChannelEntity>,
    qualityMode: String,
    aspectMode: AspectResizeMode,
    isFullscreen: Boolean,
    isBlocked: Boolean,
    shouldAutoPlay: Boolean,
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
    var brightnessDim by remember { mutableFloatStateOf(0f) }
    var volumeLevel by remember { mutableFloatStateOf(1f) }
    var gestureHudText by remember { mutableStateOf<String?>(null) }
    var gestureIsBrightness by remember { mutableStateOf(false) }
    var localBuffering by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var localPlaying by remember { mutableStateOf(false) }

    var availableQualities by remember { mutableStateOf<List<PlayerVideoQuality>>(emptyList()) }
    var activeTrackResolution by remember { mutableStateOf<String?>(null) }
    var networkTier by remember { mutableStateOf(NetworkSpeedTier.MEDIUM) }
    var triedBackupUrl by remember(channel?.id) { mutableStateOf(false) }
    var triedHeaderFallback by remember(channel?.id) { mutableStateOf(false) }
    var includeOriginHeaders by remember(channel?.id) { mutableStateOf(true) }
    var activeStreamUrl by remember(channel?.id, channel?.fastLink, channel?.baseLink) {
        mutableStateOf(channel?.resolvePrimaryUrl())
    }
    var reloadNonce by remember { mutableIntStateOf(0) }

    val bandwidthMeter = remember(context) {
        DefaultBandwidthMeter.Builder(context)
            .setResetOnNetworkTypeChange(true)
            .build()
    }

    val trackSelector = remember(context) {
        DefaultTrackSelector(context, AdaptiveTrackSelection.Factory())
    }

    val exoPlayer = remember(context, trackSelector, bandwidthMeter) {
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(6_000, 24_000, 1_200, 2_500)
            .build()
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()
        ExoPlayer.Builder(context)
            .setTrackSelector(trackSelector)
            .setBandwidthMeter(bandwidthMeter)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                playWhenReady = true
                volume = 1f
            }
    }

    // Apply player-native Auto adaptive bitrate OR user-selected track resolution
    LaunchedEffect(qualityMode, availableQualities, networkTier) {
        val builder = trackSelector.buildUponParameters()
            .clearOverridesOfType(C.TRACK_TYPE_VIDEO)

        if (qualityMode == "Auto" || qualityMode.isBlank()) {
            when (networkTier) {
                NetworkSpeedTier.HIGH -> {
                    builder.clearVideoSizeConstraints()
                    builder.setMaxVideoBitrate(Int.MAX_VALUE)
                }
                NetworkSpeedTier.MEDIUM -> {
                    builder.setMaxVideoSize(1280, 720)
                    builder.setMaxVideoBitrate(2_500_000)
                }
                NetworkSpeedTier.LOW -> {
                    builder.setMaxVideoSize(854, 480)
                    builder.setMaxVideoBitrate(950_000)
                }
            }
        } else {
            val matched = availableQualities.firstOrNull { it.label == qualityMode }
            if (matched != null) {
                builder.clearVideoSizeConstraints()
                builder.setMaxVideoBitrate(Int.MAX_VALUE)
                builder.addOverride(TrackSelectionOverride(matched.trackGroup, matched.trackIndex))
            } else {
                // Fallback if switched channel doesn't have the exact previous height
                val targetHeight = qualityMode.removeSuffix("p").toIntOrNull()
                if (targetHeight != null) {
                    builder.setMaxVideoSize(Int.MAX_VALUE, targetHeight)
                }
            }
        }
        trackSelector.parameters = builder.build()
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
                    networkTier = detectNetworkSpeedTier(context, bandwidthMeter.bitrateEstimate)
                } else if (playbackState == Player.STATE_ENDED) {
                    exoPlayer.seekToDefaultPosition()
                    exoPlayer.prepare()
                    exoPlayer.play()
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                val collected = linkedMapOf<String, PlayerVideoQuality>()
                var currentSelected: String? = null

                for (group in tracks.groups) {
                    if (group.type != C.TRACK_TYPE_VIDEO) continue
                    for (idx in 0 until group.length) {
                        if (!group.isTrackSupported(idx)) continue
                        val format = group.getTrackFormat(idx)
                        val height = format.height
                        val bitrate = format.bitrate.coerceAtLeast(0)
                        val label = when {
                            height > 0 -> "${height}p"
                            bitrate > 0 -> "${(bitrate / 1000).coerceAtLeast(100)}kbps"
                            else -> "Standard"
                        }
                        if (group.isTrackSelected(idx)) {
                            currentSelected = label
                        }
                        val existing = collected[label]
                        if (existing == null || bitrate > existing.bitrate) {
                            collected[label] = PlayerVideoQuality(
                                label = label,
                                height = height,
                                bitrate = bitrate,
                                trackGroup = group.mediaTrackGroup,
                                trackIndex = idx
                            )
                        }
                    }
                }

                availableQualities = collected.values.sortedWith(
                    compareByDescending<PlayerVideoQuality> { it.height }.thenByDescending { it.bitrate }
                )
                activeTrackResolution = currentSelected
                networkTier = detectNetworkSpeedTier(context, bandwidthMeter.bitrateEstimate)
            }

            override fun onPlayerError(error: PlaybackException) {
                if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
                    localError = null
                    exoPlayer.seekToDefaultPosition()
                    exoPlayer.prepare()
                    exoPlayer.play()
                    return
                }

                val httpCause = generateSequence<Throwable>(error) { it.cause }
                    .filterIsInstance<HttpDataSource.InvalidResponseCodeException>()
                    .firstOrNull()

                if (httpCause != null && (httpCause.responseCode == 403 || httpCause.responseCode == 401) && !triedHeaderFallback) {
                    val currentUrl = activeStreamUrl
                    if (!currentUrl.isNullOrBlank()) {
                        triedHeaderFallback = true
                        includeOriginHeaders = !includeOriginHeaders
                        localError = null
                        localBuffering = true
                        loadMediaUrl(exoPlayer, currentUrl, includeOriginHeaders)
                        return
                    }
                }

                val backup = channel?.resolveBackupUrl()
                if (!triedBackupUrl && !backup.isNullOrBlank() && backup != activeStreamUrl) {
                    triedBackupUrl = true
                    triedHeaderFallback = false
                    includeOriginHeaders = true
                    activeStreamUrl = backup
                    localError = null
                    localBuffering = true
                    loadMediaUrl(exoPlayer, backup, includeOriginHeaders)
                    return
                }

                localBuffering = false
                val msg = if (httpCause != null && (httpCause.responseCode == 403 || httpCause.responseCode == 401)) {
                    "Access denied (HTTP ${httpCause.responseCode}). Stream token expired or network-restricted — try Next Channel."
                } else {
                    "Stream unavailable (${error.errorCodeName}). Tap Retry or switch channel."
                }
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

    // Load stream when channel, URL, block state, onboarding gate, or manual retry changes
    LaunchedEffect(activeStreamUrl, isBlocked, shouldAutoPlay, reloadNonce) {
        if (isBlocked || !shouldAutoPlay) {
            exoPlayer.pause()
            return@LaunchedEffect
        }
        val url = activeStreamUrl
        if (!url.isNullOrBlank()) {
            localError = null
            localBuffering = true
            availableQualities = emptyList()
            activeTrackResolution = null
            networkTier = detectNetworkSpeedTier(context, bandwidthMeter.bitrateEstimate)
            loadMediaUrl(exoPlayer, url, includeOriginHeaders)
        }
    }

    // Periodically refresh network tier while playing in Auto mode so quality adjusts to changing network
    LaunchedEffect(localPlaying, qualityMode) {
        while (localPlaying) {
            delay(8_000L)
            networkTier = detectNetworkSpeedTier(context, bandwidthMeter.bitrateEstimate)
        }
    }

    // Auto-hide controls after 4.5 seconds while playing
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

    val effectiveQualityBadge = remember(qualityMode, activeTrackResolution, networkTier) {
        when {
            qualityMode == "Auto" && !activeTrackResolution.isNullOrBlank() ->
                "Auto ($activeTrackResolution) • ${networkTier.label}"
            qualityMode == "Auto" -> "Auto • ${networkTier.label}"
            else -> qualityMode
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
                        brightnessDim = (brightnessDim - delta).coerceIn(0f, 0.78f)
                        val pct = ((1f - brightnessDim / 0.78f) * 100).toInt().coerceIn(5, 100)
                        gestureIsBrightness = true
                        gestureHudText = "$pct%"
                    } else {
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
                            .then(if (isFullscreen) Modifier.statusBarsPadding() else Modifier)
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
                            // Player-native adaptive quality selector
                            Box {
                                IconButton(
                                    onClick = { showQualityMenu = true },
                                    modifier = Modifier.testTag("player_quality_btn")
                                ) {
                                    Icon(
                                        if (qualityMode == "Auto") Icons.Default.AutoAwesome else Icons.Default.HighQuality,
                                        contentDescription = "Stream Quality",
                                        tint = if (qualityMode == "Auto") Color(0xFF00F0FF) else Color(0xFFFFAA00)
                                    )
                                }
                                DropdownMenu(
                                    expanded = showQualityMenu,
                                    onDismissRequest = { showQualityMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            val autoLabel = if (!activeTrackResolution.isNullOrBlank()) {
                                                "Auto ($activeTrackResolution • ${networkTier.label})"
                                            } else {
                                                "Auto (${networkTier.label})"
                                            }
                                            Text(
                                                text = if (qualityMode == "Auto") "$autoLabel ✓" else autoLabel,
                                                fontWeight = if (qualityMode == "Auto") FontWeight.Bold else FontWeight.Normal,
                                                color = if (qualityMode == "Auto") Color(0xFF00F0FF) else MaterialTheme.colorScheme.onSurface
                                            )
                                        },
                                        onClick = {
                                            showQualityMenu = false
                                            onSelectQuality("Auto")
                                        }
                                    )
                                    availableQualities.forEach { q ->
                                        val isSelected = qualityMode == q.label
                                        val kbps = if (q.bitrate > 0) " • ${q.bitrate / 1000} kbps" else ""
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = if (isSelected) "${q.label}$kbps ✓" else "${q.label}$kbps",
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                                )
                                            },
                                            onClick = {
                                                showQualityMenu = false
                                                onSelectQuality(q.label)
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
                            text = effectiveQualityBadge,
                            color = Color.White.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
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

        // Standby Preview Poster when waiting behind onboarding dialog
        if (!shouldAutoPlay && !isBlocked && localError == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF0A1224), Color(0xFF060B18))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.PlayArrow,
                                contentDescription = "Ready to Play",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = channel?.name ?: "MarkoKING Live TV",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Adaptive Auto Quality Ready",
                        color = Color(0xFF00F0FF),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }
        }

        // Buffering Indicator
        if (shouldAutoPlay && localBuffering && localError == null) {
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
                Text("Loading Stream...", color = Color(0xFF00F0FF), style = MaterialTheme.typography.labelSmall)
            }
        }

        // Error overlay with Retry & Next Channel (no Fast Mode)
        if (localError != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.86f))
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.WifiOff, contentDescription = "Stream Error", tint = Color(0xFFFF2A55), modifier = Modifier.size(36.dp))
                Spacer(Modifier.height(8.dp))
                Text(
                    text = localError ?: "Stream error",
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            localError = null
                            triedBackupUrl = false
                            triedHeaderFallback = false
                            includeOriginHeaders = true
                            activeStreamUrl = channel?.resolvePrimaryUrl()
                            reloadNonce++
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier.testTag("player_retry_btn")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Retry")
                    }
                    OutlinedButton(
                        onClick = { onSwitchAdjacent(true) },
                        modifier = Modifier.testTag("player_next_on_error_btn")
                    ) {
                        Icon(Icons.Default.SkipNext, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Next Channel", color = Color.White)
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
                        if (gestureIsBrightness) Icons.Default.BrightnessHigh else Icons.AutoMirrored.Filled.VolumeUp,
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
