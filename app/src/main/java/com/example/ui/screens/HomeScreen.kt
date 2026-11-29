package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AspectResizeMode
import com.example.data.model.ChannelCategories
import com.example.data.model.ChannelEntity
import com.example.data.model.formatDuration
import com.example.data.remote.InMemoryCookieJar
import com.example.ui.components.AdminBroadcastPopupDialog
import com.example.ui.components.AdminWarningDialog
import com.example.ui.components.BlockedUserOverlay
import com.example.ui.components.CreateAccountDialog
import com.example.ui.components.ExoVideoPlayer
import com.example.ui.components.InfinityFreeChallengeBridgeDialog
import com.example.ui.components.NetworkPickerDialog
import com.example.ui.components.NotificationsSheet
import com.example.ui.components.SleepTimerDialog
import com.example.ui.components.SupportChatSheet
import com.example.ui.components.WelcomeAndAboutDialog
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.JazzMagenta
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.ZongLime
import com.example.ui.viewmodel.TvUiState
import com.example.ui.viewmodel.TvViewModel

@Composable
fun HomeScreen(
    uiState: TvUiState,
    viewModel: TvViewModel,
    cookieJar: InMemoryCookieJar,
    onOpenAdminPanel: () -> Unit,
    onEnterPip: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var showOverflowMenu by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showWarningModal by remember(uiState.activeWarning) { mutableStateOf(uiState.activeWarning != null) }

    val aspectMode = remember(uiState.settings.aspectMode) {
        runCatching { AspectResizeMode.valueOf(uiState.settings.aspectMode) }
            .getOrDefault(AspectResizeMode.FIT)
    }

    LaunchedEffect(uiState.toastMessage) {
        val msg = uiState.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    if (uiState.isFullscreen) {
        BackHandler { viewModel.setFullscreen(false) }
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            ExoVideoPlayer(
                channel = uiState.currentChannel,
                allChannels = uiState.filteredChannels,
                qualityMode = uiState.settings.qualityMode,
                aspectMode = aspectMode,
                isFullscreen = true,
                isBlocked = uiState.isBlocked,
                shouldAutoPlay = !uiState.showNetworkDialog && !uiState.showAccountDialog && !uiState.isBlocked,
                sessionWatchSeconds = uiState.sessionWatchSeconds,
                sleepTimerRemainingSec = uiState.sleepTimerRemainingSec,
                onPlayingChanged = viewModel::setPlayingState,
                onBufferingChanged = viewModel::setBufferingState,
                onError = viewModel::setPlayerError,
                onToggleFullscreen = { viewModel.setFullscreen(false) },
                onCycleAspect = viewModel::cycleAspectMode,
                onSelectQuality = viewModel::setQualityMode,
                onSelectChannel = viewModel::selectChannel,
                onSwitchAdjacent = viewModel::switchAdjacentChannel,
                onOpenSleepTimer = { showSleepDialog = true },
                onEnterPip = onEnterPip,
                modifier = Modifier.fillMaxSize()
            )
        }
    } else {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing.only(
                WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom
            ),
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                HomeTopBar(
                    uiState = uiState,
                    showOverflowMenu = showOverflowMenu,
                    onToggleOverflow = { showOverflowMenu = it },
                    onSwitchNetwork = viewModel::toggleNetworkMode,
                    onOpenNotifications = { viewModel.openNotifications(true) },
                    onOpenAdminPanel = onOpenAdminPanel,
                    onToggleTheme = viewModel::toggleTheme,
                    onOpenChat = { viewModel.openChatSheet(true) },
                    onOpenAbout = { viewModel.openAboutDialog(true) },
                    onOpenAccount = { viewModel.openAccountDialog(true) }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (uiState.isBlocked && uiState.activeUser != null) {
                    BlockedUserOverlay(
                        user = uiState.activeUser,
                        onAppealToAdmin = { viewModel.openChatSheet(true) }
                    )
                } else {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val isWideDesktopLayout = maxWidth >= 720.dp

                        if (isWideDesktopLayout) {
                            // PC / Tablet Split-Screen Layout
                            Row(modifier = Modifier.fillMaxSize()) {
                                Column(
                                    modifier = Modifier
                                        .weight(0.62f)
                                        .fillMaxHeight()
                                        .padding(12.dp)
                                ) {
                                    if (uiState.activeWarning != null) {
                                        WarningStrip(
                                            message = uiState.activeWarning!!,
                                            onReview = { showWarningModal = true }
                                        )
                                        Spacer(Modifier.height(8.dp))
                                    }
                                    ExoVideoPlayer(
                                        channel = uiState.currentChannel,
                                        allChannels = uiState.filteredChannels,
                                        qualityMode = uiState.settings.qualityMode,
                                        aspectMode = aspectMode,
                                        isFullscreen = false,
                                        isBlocked = uiState.isBlocked,
                                        shouldAutoPlay = !uiState.showNetworkDialog && !uiState.showAccountDialog && !uiState.isBlocked,
                                        sessionWatchSeconds = uiState.sessionWatchSeconds,
                                        sleepTimerRemainingSec = uiState.sleepTimerRemainingSec,
                                        onPlayingChanged = viewModel::setPlayingState,
                                        onBufferingChanged = viewModel::setBufferingState,
                                        onError = viewModel::setPlayerError,
                                        onToggleFullscreen = { viewModel.setFullscreen(true) },
                                        onCycleAspect = viewModel::cycleAspectMode,
                                        onSelectQuality = viewModel::setQualityMode,
                                        onSelectChannel = viewModel::selectChannel,
                                        onSwitchAdjacent = viewModel::switchAdjacentChannel,
                                        onOpenSleepTimer = { showSleepDialog = true },
                                        onEnterPip = onEnterPip,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                            .clip(MaterialTheme.shapes.medium)
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    TickerAndUserStatsStrip(uiState = uiState)
                                }

                                VerticalDivider(color = MaterialTheme.colorScheme.outline)

                                Column(
                                    modifier = Modifier
                                        .weight(0.38f)
                                        .fillMaxHeight()
                                ) {
                                    ChannelBrowserPane(
                                        uiState = uiState,
                                        columns = 3,
                                        onSelectCategory = viewModel::setCategory,
                                        onSearchChange = viewModel::setSearchQuery,
                                        onSelectChannel = viewModel::selectChannel,
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onRequestChannel = { viewModel.openChatSheet(true) }
                                    )
                                }
                            }
                        } else {
                            // Mobile Portrait Layout
                            Column(modifier = Modifier.fillMaxSize()) {
                                if (uiState.activeWarning != null) {
                                    WarningStrip(
                                        message = uiState.activeWarning!!,
                                        onReview = { showWarningModal = true }
                                    )
                                }
                                ExoVideoPlayer(
                                    channel = uiState.currentChannel,
                                    allChannels = uiState.filteredChannels,
                                    qualityMode = uiState.settings.qualityMode,
                                    aspectMode = aspectMode,
                                    isFullscreen = false,
                                    isBlocked = uiState.isBlocked,
                                    shouldAutoPlay = !uiState.showNetworkDialog && !uiState.showAccountDialog && !uiState.isBlocked,
                                    sessionWatchSeconds = uiState.sessionWatchSeconds,
                                    sleepTimerRemainingSec = uiState.sleepTimerRemainingSec,
                                    onPlayingChanged = viewModel::setPlayingState,
                                    onBufferingChanged = viewModel::setBufferingState,
                                    onError = viewModel::setPlayerError,
                                    onToggleFullscreen = { viewModel.setFullscreen(true) },
                                    onCycleAspect = viewModel::cycleAspectMode,
                                    onSelectQuality = viewModel::setQualityMode,
                                    onSelectChannel = viewModel::selectChannel,
                                    onSwitchAdjacent = viewModel::switchAdjacentChannel,
                                    onOpenSleepTimer = { showSleepDialog = true },
                                    onEnterPip = onEnterPip,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(16f / 9f)
                                )
                                TickerAndUserStatsStrip(uiState = uiState)
                                Box(modifier = Modifier.weight(1f)) {
                                    ChannelBrowserPane(
                                        uiState = uiState,
                                        columns = 3,
                                        onSelectCategory = viewModel::setCategory,
                                        onSearchChange = viewModel::setSearchQuery,
                                        onSelectChannel = viewModel::selectChannel,
                                        onToggleFavorite = viewModel::toggleFavorite,
                                        onRequestChannel = { viewModel.openChatSheet(true) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs & Sheets
    if (uiState.showNetworkDialog) {
        NetworkPickerDialog(
            onSelect = viewModel::selectNetwork,
            onDismiss = {
                if (uiState.settings.networkMode.isNotBlank()) {
                    viewModel.openNetworkDialog(false)
                }
            }
        )
    }

    if (uiState.showAccountDialog) {
        CreateAccountDialog(
            ipInspection = uiState.ipInspection,
            isCheckingIp = uiState.isCheckingIp,
            onRetryIpCheck = viewModel::runIpCheck,
            onSubmit = viewModel::createAccount
        )
    }

    if (showWarningModal && uiState.activeWarning != null) {
        AdminWarningDialog(
            warningMessage = uiState.activeWarning!!,
            onAcknowledge = {
                showWarningModal = false
                viewModel.acknowledgeWarning()
            },
            onReplyAdmin = {
                showWarningModal = false
                viewModel.openChatSheet(true)
            }
        )
    }

    if (uiState.activePopup != null) {
        AdminBroadcastPopupDialog(
            popup = uiState.activePopup,
            onDismiss = viewModel::dismissPopup,
            onQuickReply = { text -> viewModel.sendChat("", "Reply: $text") }
        )
    }

    if (uiState.showChatSheet) {
        SupportChatSheet(
            user = uiState.activeUser,
            chats = uiState.userChats,
            onSend = viewModel::sendChat,
            onDismiss = { viewModel.openChatSheet(false) }
        )
    }

    if (uiState.showNotificationsSheet) {
        NotificationsSheet(
            popups = uiState.userPopups,
            onSelectPopup = viewModel::showPopup,
            onDismiss = { viewModel.openNotifications(false) }
        )
    }

    if (uiState.showWelcomeDialog || uiState.showAboutDialog) {
        WelcomeAndAboutDialog(
            user = uiState.activeUser,
            totalMembers = uiState.totalUsersCount,
            appVersion = uiState.settings.appVersion,
            onDismiss = {
                viewModel.dismissWelcome()
                viewModel.openAboutDialog(false)
            }
        )
    }

    if (showSleepDialog) {
        SleepTimerDialog(
            currentRemainingSec = uiState.sleepTimerRemainingSec,
            onSelectMinutes = viewModel::setSleepTimerMinutes,
            onDismiss = { showSleepDialog = false }
        )
    }

    if (uiState.infinityFreeChallengeUrl != null) {
        InfinityFreeChallengeBridgeDialog(
            url = uiState.infinityFreeChallengeUrl,
            cookieJar = cookieJar,
            onResolved = viewModel::clearChallenge,
            onDismiss = viewModel::clearChallenge
        )
    }
}

@Composable
private fun HomeTopBar(
    uiState: TvUiState,
    showOverflowMenu: Boolean,
    onToggleOverflow: (Boolean) -> Unit,
    onSwitchNetwork: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAdminPanel: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenChat: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenAccount: () -> Unit
) {
    val isJazz = uiState.settings.networkMode != "zong_tv"
    val badgeColor by animateColorAsState(if (isJazz) JazzMagenta else ZongLime, label = "netColor")

    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 6.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.img_marko_brand),
                    contentDescription = "MarkoKING TV",
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.width(8.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = uiState.activeUser?.let { "${it.name} • #${it.userId}" } ?: "Guest Viewer",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Network Switcher Chip
                Surface(
                    onClick = onSwitchNetwork,
                    color = badgeColor.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .border(1.dp, badgeColor, RoundedCornerShape(20.dp))
                        .testTag("network_switcher_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = badgeColor, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (isJazz) "Jazz" else "Zong",
                            color = badgeColor,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                // Notifications Bell
                IconButton(
                    onClick = onOpenNotifications,
                    modifier = Modifier.testTag("notifications_bell_btn")
                ) {
                    BadgedBox(
                        badge = {
                            if (uiState.unreadPopupCount > 0) {
                                Badge { Text(uiState.unreadPopupCount.toString()) }
                            }
                        }
                    ) {
                        Icon(Icons.Default.Notifications, contentDescription = "Notifications")
                    }
                }

                // Admin Panel Quick Button
                IconButton(
                    onClick = onOpenAdminPanel,
                    modifier = Modifier.testTag("open_admin_panel_btn")
                ) {
                    Icon(
                        Icons.Default.AdminPanelSettings,
                        contentDescription = "Admin Panel",
                        tint = NeonAmber
                    )
                }

                // Overflow Menu
                Box {
                    IconButton(
                        onClick = { onToggleOverflow(true) },
                        modifier = Modifier.testTag("header_overflow_btn")
                    ) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Menu")
                    }
                    DropdownMenu(
                        expanded = showOverflowMenu,
                        onDismissRequest = { onToggleOverflow(false) }
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (uiState.settings.isDarkTheme) "Light Mode" else "Dark Mode") },
                            leadingIcon = {
                                Icon(
                                    if (uiState.settings.isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                onToggleOverflow(false)
                                onToggleTheme()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Support & Channel Request") },
                            leadingIcon = { Icon(Icons.Default.SupportAgent, contentDescription = null) },
                            onClick = {
                                onToggleOverflow(false)
                                onOpenChat()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Account & IP Info") },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                            onClick = {
                                onToggleOverflow(false)
                                onOpenAccount()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Admin Control Panel") },
                            leadingIcon = { Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = NeonAmber) },
                            onClick = {
                                onToggleOverflow(false)
                                onOpenAdminPanel()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("About MarkoKING TV") },
                            leadingIcon = { Icon(Icons.Default.Info, contentDescription = null) },
                            onClick = {
                                onToggleOverflow(false)
                                onOpenAbout()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WarningStrip(message: String, onReview: () -> Unit) {
    Surface(
        color = NeonAmber.copy(alpha = 0.18f),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onReview)
            .border(1.dp, NeonAmber)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Default.Warning, contentDescription = "Warning", tint = NeonAmber, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Admin Warning: $message",
                color = NeonAmber,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text("VIEW", color = NeonAmber, fontWeight = FontWeight.Bold, fontSize = 11.sp)
        }
    }
}

@Composable
private fun TickerAndUserStatsStrip(uiState: TvUiState) {
    Column(modifier = Modifier.fillMaxWidth()) {
        // Hero Banner + Ticker
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
        ) {
            Image(
                painter = painterResource(R.drawable.img_hero_stream),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f)),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = stringResource(R.string.tagline_ticker),
                    color = ElectricCyan,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    modifier = Modifier
                        .padding(horizontal = 10.dp)
                        .basicMarquee()
                )
            }
        }

        // User IP & Watch Time Telemetry Bar
        uiState.activeUser?.let { user ->
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Public, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("IP: ${user.ipAddress}", style = MaterialTheme.typography.labelSmall)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Timer, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "Total Watch: ${formatDuration(user.totalWatchSeconds)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NeonAmber
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelBrowserPane(
    uiState: TvUiState,
    columns: Int,
    onSelectCategory: (String) -> Unit,
    onSearchChange: (String) -> Unit,
    onSelectChannel: (ChannelEntity) -> Unit,
    onToggleFavorite: (ChannelEntity) -> Unit,
    onRequestChannel: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        // Category Filter Pills
        LazyRow(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ChannelCategories.ordered, key = { it.first }) { (key, label) ->
                val selected = uiState.activeCategory == key
                FilterChip(
                    selected = selected,
                    onClick = { onSelectCategory(key) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier.testTag("category_chip_$key")
                )
            }
        }

        // Search Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(end = 8.dp)
            ) {
                Icon(Icons.Default.LiveTv, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Channels (${uiState.filteredChannels.size})",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1
                )
            }
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier
                    .weight(1f)
                    .widthIn(max = 200.dp)
                    .height(40.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(22.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (uiState.searchQuery.isEmpty()) {
                            Text(
                                text = "Search channel...",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = uiState.searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(
                                color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 13.sp
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("channel_search_input")
                        )
                    }
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(
                            onClick = { onSearchChange("") },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Clear Search", modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        if (uiState.filteredChannels.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.LiveTv, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.no_channels_found), style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onRequestChannel, modifier = Modifier.testTag("request_channel_btn")) {
                    Text("Request Admin to Add Channel")
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(uiState.filteredChannels, key = { it.id }) { ch ->
                    val isActive = ch.id == uiState.currentChannel?.id
                    ChannelGridCard(
                        channel = ch,
                        isActive = isActive,
                        onClick = { onSelectChannel(ch) },
                        onToggleFavorite = { onToggleFavorite(ch) }
                    )
                }
            }
        }
    }
}

@Composable
private fun ChannelGridCard(
    channel: ChannelEntity,
    isActive: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit
) {
    val pulseTransition = rememberInfiniteTransition(label = "activeRing")
    val ringScale by pulseTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.03f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "scale"
    )
    val accent = MaterialTheme.colorScheme.primary

    Card(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface
        ),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.92f)
            .then(
                if (isActive) Modifier.border(2.dp, accent, MaterialTheme.shapes.medium)
                else Modifier.border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.medium)
            )
            .testTag("channel_card_${channel.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = channel.logo,
                        contentDescription = channel.name,
                        placeholder = painterResource(R.drawable.img_marko_brand),
                        error = painterResource(R.drawable.img_marko_brand),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (isActive) Modifier.scale(ringScale).clip(CircleShape).border(2.dp, accent, CircleShape) else Modifier.clip(RoundedCornerShape(10.dp)))
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 4.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = channel.name,
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.sp),
                        color = if (isActive) accent else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
            }

            IconButton(
                onClick = onToggleFavorite,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(38.dp)
                    .testTag("favorite_btn_${channel.id}")
            ) {
                Icon(
                    imageVector = if (channel.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Favorite",
                    tint = if (channel.isFavorite) JazzMagenta else Color.White.copy(alpha = 0.65f),
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
