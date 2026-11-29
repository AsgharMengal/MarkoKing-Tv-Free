package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.BroadcastOnPersonal
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LiveTv
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.DEFAULT_INFINITYFREE_URL
import com.example.data.model.ChannelEntity
import com.example.data.model.UserProfileEntity
import com.example.data.model.formatDuration
import com.example.data.remote.InMemoryCookieJar
import com.example.ui.components.InfinityFreeChallengeBridgeDialog
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.NeonAmber
import com.example.ui.viewmodel.AdminUiState
import com.example.ui.viewmodel.AdminViewModel
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    uiState: AdminUiState,
    viewModel: AdminViewModel,
    cookieJar: InMemoryCookieJar,
    onBackToTv: () -> Unit
) {
    BackHandler { onBackToTv() }

    val snackbarHostState = remember { SnackbarHostState() }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showChannelEditor by remember { mutableStateOf<ChannelEntity?>(null) }
    var showNewChannelDialog by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatus()
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = NeonAmber)
                        Spacer(Modifier.width(8.dp))
                        Text("Admin Control Center")
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackToTv, modifier = Modifier.testTag("admin_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to TV")
                    }
                },
                actions = {
                    if (uiState.isAuthenticated) {
                        IconButton(
                            onClick = viewModel::syncWithInfinityFree,
                            modifier = Modifier.testTag("admin_sync_btn")
                        ) {
                            if (uiState.isSyncing) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Default.CloudSync, contentDescription = "Sync InfinityFree", tint = ElectricCyan)
                            }
                        }
                        IconButton(onClick = viewModel::logout, modifier = Modifier.testTag("admin_logout_btn")) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Logout")
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            if (uiState.isAuthenticated && selectedTab == 2) {
                FloatingActionButton(
                    onClick = { showNewChannelDialog = true },
                    containerColor = ElectricCyan,
                    contentColor = Color.Black,
                    modifier = Modifier.testTag("admin_add_channel_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add Channel")
                }
            }
        }
    ) { padding ->
        if (!uiState.isAuthenticated) {
            AdminLoginGate(
                error = uiState.loginError,
                onLogin = viewModel::login,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                val tabs = listOf(
                    "Live Telemetry",
                    "Users (${uiState.users.size})",
                    "Channels (${uiState.channels.size})",
                    "Alerts (${uiState.unreadChatsCount})",
                    "InfinityFree"
                )
                ScrollableTabRow(selectedTabIndex = selectedTab, edgePadding = 12.dp) {
                    tabs.forEachIndexed { idx, title ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(title, fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Normal) },
                            modifier = Modifier.testTag("admin_tab_$idx")
                        )
                    }
                }

                when (selectedTab) {
                    0 -> AdminLiveTelemetryTab(uiState)
                    1 -> AdminUsersControlTab(uiState, viewModel)
                    2 -> AdminChannelsTab(
                        channels = uiState.channels,
                        onEdit = { showChannelEditor = it },
                        onDelete = viewModel::deleteChannel
                    )
                    3 -> AdminAlertsAndChatTab(uiState, viewModel)
                    4 -> AdminInfinityFreeTab(uiState, viewModel)
                }
            }
        }
    }

    if (showNewChannelDialog) {
        ChannelEditorDialog(
            initial = null,
            onDismiss = { showNewChannelDialog = false },
            onSave = {
                viewModel.saveChannel(it)
                showNewChannelDialog = false
            }
        )
    }

    showChannelEditor?.let { ch ->
        ChannelEditorDialog(
            initial = ch,
            onDismiss = { showChannelEditor = null },
            onSave = {
                viewModel.saveChannel(it)
                showChannelEditor = null
            }
        )
    }

    if (uiState.challengeUrl != null) {
        InfinityFreeChallengeBridgeDialog(
            url = uiState.challengeUrl,
            cookieJar = cookieJar,
            onResolved = { viewModel.clearChallenge(retrySync = true) },
            onDismiss = { viewModel.clearChallenge(retrySync = false) }
        )
    }
}

@Composable
private fun AdminLoginGate(
    error: String?,
    onLogin: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var password by remember { mutableStateOf("") }
    Box(modifier = modifier.padding(24.dp), contentAlignment = Alignment.Center) {
        Card(
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .border(1.dp, NeonAmber.copy(alpha = 0.5f), MaterialTheme.shapes.large)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(48.dp))
                Spacer(Modifier.height(10.dp))
                Text("Admin Panel Login", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Enter Admin password to manage users, IP bans, warnings, watch time & InfinityFree sync.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(16.dp))
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Admin Password") },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_password_input")
                )
                if (!error.isNullOrBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(error, color = CrimsonAlert, style = MaterialTheme.typography.labelLarge)
                }
                Spacer(Modifier.height(16.dp))
                Button(
                    onClick = { onLogin(password) },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonAmber, contentColor = Color.Black),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("admin_login_submit_btn")
                ) {
                    Text("Unlock Admin Panel", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun AdminLiveTelemetryTab(uiState: AdminUiState) {
    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard("Total Users", uiState.users.size.toString(), Icons.Default.Group, ElectricCyan, Modifier.weight(1f))
                KpiCard("Online Now", uiState.onlineUsersCount.toString(), Icons.Default.BroadcastOnPersonal, EmeraldOnline, Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                KpiCard("Blocked", uiState.blockedUsersCount.toString(), Icons.Default.Block, CrimsonAlert, Modifier.weight(1f))
                KpiCard("Watch Time", formatDuration(uiState.totalWatchSeconds), Icons.Default.Timer, NeonAmber, Modifier.weight(1f))
            }
        }

        item {
            Text("Live User Activity & Current Channels", style = MaterialTheme.typography.titleLarge)
        }

        if (uiState.users.isEmpty()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "No users registered yet. Create a user account on the Home screen or sync from InfinityFree.",
                        modifier = Modifier.padding(16.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(uiState.users, key = { it.userId }) { user ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "${user.name} (#${user.userId})",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (user.isBlocked) CrimsonAlert else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                "Watching: ${user.currentChannelName.ifBlank { "Idle" }} • IP: ${user.ipAddress}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = ElectricCyan
                            )
                            Text(
                                "${user.deviceInfo} • Network: ${user.networkMode}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            color = NeonAmber.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                formatDuration(user.totalWatchSeconds),
                                color = NeonAmber,
                                style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text("Recent Watch Session Logs", style = MaterialTheme.typography.titleLarge)
        }

        items(uiState.watchLogs.take(25), key = { it.id }) { log ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${log.userName} watched ${log.channelName}", style = MaterialTheme.typography.bodyMedium)
                    Text("IP: ${log.ipAddress} • ${log.network}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text("+${log.durationSeconds}s", color = EmeraldOnline, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.border(1.dp, tint.copy(alpha = 0.35f), MaterialTheme.shapes.medium)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(6.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, color = tint, maxLines = 1)
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun AdminUsersControlTab(uiState: AdminUiState, viewModel: AdminViewModel) {
    var blockTarget by remember { mutableStateOf<UserProfileEntity?>(null) }
    var warnTarget by remember { mutableStateOf<UserProfileEntity?>(null) }
    var msgTarget by remember { mutableStateOf<UserProfileEntity?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(12.dp)) {
            OutlinedTextField(
                value = uiState.userSearchQuery,
                onValueChange = viewModel::setUserSearch,
                placeholder = { Text("Search name, User ID, IP, or channel...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_user_search_input")
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("ALL" to "All", "ONLINE" to "Online", "BLOCKED" to "Blocked", "WARNED" to "Warned").forEach { (k, label) ->
                    item {
                        FilterChip(
                            selected = uiState.userFilter == k,
                            onClick = { viewModel.setUserFilter(k) },
                            label = { Text(label) }
                        )
                    }
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(uiState.filteredUsers, key = { it.userId }) { user ->
                val isIpBanned = uiState.blockedIps.any { it.ipAddress == user.ipAddress }
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            if (user.isBlocked) CrimsonAlert else MaterialTheme.colorScheme.outline,
                            MaterialTheme.shapes.medium
                        )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.name, style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "ID: #${user.userId} • Joined: ${user.joinDate}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                color = if (user.isBlocked) CrimsonAlert.copy(alpha = 0.2f) else EmeraldOnline.copy(alpha = 0.2f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (user.isBlocked) "BLOCKED" else "ACTIVE",
                                    color = if (user.isBlocked) CrimsonAlert else EmeraldOnline,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(8.dp))
                        Text("Public IP: ${user.ipAddress} (Local: ${user.localIpAddress})", style = MaterialTheme.typography.labelLarge, color = ElectricCyan)
                        Text("Device: ${user.deviceInfo}", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Channel: ${user.currentChannelName.ifBlank { "Idle" }} • Watch Time: ${formatDuration(user.totalWatchSeconds)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = NeonAmber
                        )
                        if (user.whatsapp.isNotBlank()) {
                            Text("WhatsApp: ${user.whatsapp}", style = MaterialTheme.typography.labelSmall)
                        }
                        if (user.warningMessage.isNotBlank()) {
                            Text(
                                "Last Warning: ${user.warningMessage}",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonAmber
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (user.isBlocked) {
                                        viewModel.toggleBlockUser(user, "")
                                    } else {
                                        blockTarget = user
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("block_user_btn_${user.userId}")
                            ) {
                                Icon(
                                    if (user.isBlocked) Icons.Default.CheckCircle else Icons.Default.Block,
                                    contentDescription = null,
                                    tint = if (user.isBlocked) EmeraldOnline else CrimsonAlert,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (user.isBlocked) "Unblock" else "Block", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { warnTarget = user },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("warn_user_btn_${user.userId}")
                            ) {
                                Icon(Icons.Default.Warning, contentDescription = null, tint = NeonAmber, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Warn", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { msgTarget = user },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("msg_user_btn_${user.userId}")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Msg", fontSize = 12.sp)
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        TextButton(
                            onClick = { viewModel.toggleBlockIp(user.ipAddress, !isIpBanned, "IP banned from Admin Panel") },
                            modifier = Modifier.testTag("ban_ip_btn_${user.userId}")
                        ) {
                            Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isIpBanned) "Unban IP ${user.ipAddress}" else "Ban IP ${user.ipAddress}")
                        }
                    }
                }
            }
        }
    }

    blockTarget?.let { target ->
        var reason by remember { mutableStateOf("Violation of streaming rules") }
        AlertDialog(
            onDismissRequest = { blockTarget = null },
            title = { Text("Block ${target.name}?") },
            text = {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("Block Reason") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.toggleBlockUser(target, reason)
                        blockTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CrimsonAlert, contentColor = Color.White)
                ) { Text("Block User") }
            },
            dismissButton = { TextButton(onClick = { blockTarget = null }) { Text("Cancel") } }
        )
    }

    warnTarget?.let { target ->
        var warnText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { warnTarget = null },
            title = { Text("Send Warning to ${target.name}") },
            text = {
                OutlinedTextField(
                    value = warnText,
                    onValueChange = { warnText = it },
                    label = { Text("Warning Message") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.sendWarning(target.userId, warnText)
                        warnTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NeonAmber, contentColor = Color.Black)
                ) { Text("Send Warning") }
            },
            dismissButton = { TextButton(onClick = { warnTarget = null }) { Text("Cancel") } }
        )
    }

    msgTarget?.let { target ->
        var msgText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { msgTarget = null },
            title = { Text("Message ${target.name}") },
            text = {
                OutlinedTextField(
                    value = msgText,
                    onValueChange = { msgText = it },
                    label = { Text("Direct Message / Popup") },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.replyChat(target.userId, msgText)
                        msgTarget = null
                    }
                ) { Text("Send") }
            },
            dismissButton = { TextButton(onClick = { msgTarget = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun AdminChannelsTab(
    channels: List<ChannelEntity>,
    onEdit: (ChannelEntity) -> Unit,
    onDelete: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(channels, search) {
        channels.filter { search.isBlank() || it.name.contains(search, ignoreCase = true) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Search channels...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        )
        LazyColumn(
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filtered, key = { it.id }) { ch ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ch.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${ch.network} • ${ch.mainCategory} • Watched ${formatDuration(ch.totalChannelWatchSeconds)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            IconButton(onClick = { onEdit(ch) }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Channel", tint = NeonAmber)
                            }
                            IconButton(onClick = { onDelete(ch.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Channel", tint = CrimsonAlert)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminAlertsAndChatTab(uiState: AdminUiState, viewModel: AdminViewModel) {
    var popupTitle by remember { mutableStateOf("Announcement") }
    var popupMsg by remember { mutableStateOf("") }
    var popupMedia by remember { mutableStateOf("") }
    var popupLink by remember { mutableStateOf("") }
    var versionInput by remember(uiState.settings.appVersion) { mutableStateOf(uiState.settings.appVersion) }

    val groupedChats = remember(uiState.chats) {
        uiState.chats.groupBy { it.userId }
    }

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Global Broadcast Popup (All Users)", style = MaterialTheme.typography.titleLarge, color = ElectricCyan)
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = popupTitle,
                        onValueChange = { popupTitle = it },
                        label = { Text("Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = popupMsg,
                        onValueChange = { popupMsg = it },
                        label = { Text("Message *") },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = popupMedia,
                        onValueChange = { popupMedia = it },
                        label = { Text("Image URL (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(6.dp))
                    OutlinedTextField(
                        value = popupLink,
                        onValueChange = { popupLink = it },
                        label = { Text("Website Link URL (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            viewModel.sendBroadcastPopup("all", popupTitle, popupMsg, popupMedia, popupLink)
                            popupMsg = ""
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_send_broadcast_btn")
                    ) {
                        Text("Send Broadcast Popup")
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Push App Version Update", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = versionInput,
                            onValueChange = { versionInput = it },
                            label = { Text("Live Version") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = { viewModel.updateAppVersion(versionInput) }) {
                            Text("Push")
                        }
                    }
                }
            }
        }

        item {
            Text("User Support Chats (${groupedChats.size})", style = MaterialTheme.typography.titleLarge)
        }

        items(groupedChats.entries.toList(), key = { it.key }) { (uid, msgs) ->
            var reply by remember { mutableStateOf("") }
            val userName = msgs.firstOrNull { !it.fromAdmin }?.userName ?: "User #$uid"
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("$userName (ID: #$uid)", style = MaterialTheme.typography.titleMedium, color = NeonAmber)
                    Spacer(Modifier.height(6.dp))
                    msgs.takeLast(5).forEach { m ->
                        Text(
                            text = if (m.fromAdmin) "Admin: ${m.message}" else "User: ${m.message}",
                            color = if (m.fromAdmin) ElectricCyan else MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = reply,
                            onValueChange = { reply = it },
                            placeholder = { Text("Reply...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = {
                            viewModel.replyChat(uid, reply)
                            reply = ""
                        }) {
                            Text("Reply")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminInfinityFreeTab(uiState: AdminUiState, viewModel: AdminViewModel) {
    val context = LocalContext.current
    var serverUrl by remember(uiState.settings.serverUrl) { mutableStateOf(uiState.settings.serverUrl) }
    var newAdminPass by remember { mutableStateOf("") }

    LazyColumn(
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("InfinityFree Website Connection", style = MaterialTheme.typography.titleLarge, color = ElectricCyan)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Default website: $DEFAULT_INFINITYFREE_URL. The app automatically syncs IP checks, watch time, block status, warnings, channels, and chats with api.php.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = serverUrl,
                        onValueChange = { serverUrl = it },
                        label = { Text("InfinityFree Website URL") },
                        placeholder = { Text(DEFAULT_INFINITYFREE_URL) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("infinityfree_url_input")
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { viewModel.saveServerUrl(serverUrl) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("save_server_url_btn")
                        ) {
                            Text("Save & Sync Now")
                        }
                        OutlinedButton(
                            onClick = { viewModel.saveServerUrl("") },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Use Local Mode")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = {
                                serverUrl = DEFAULT_INFINITYFREE_URL
                                viewModel.saveServerUrl(DEFAULT_INFINITYFREE_URL)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Default (markoking.free.nf)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        OutlinedButton(
                            onClick = {
                                val target = (serverUrl.ifBlank { DEFAULT_INFINITYFREE_URL }).trimEnd('/') + "/admin.php"
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(target))) }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Open Web Admin", maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("InfinityFree Free Hosting Setup Guide", style = MaterialTheme.typography.titleMedium, color = NeonAmber)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "1. Find the 'infinityfree_web' folder at the project root (in AI Studio's left File Explorer, or download via Menu -> Export as ZIP and extract).\n" +
                            "2. Upload all 16 files inside 'infinityfree_web/' (index.html, app.js, style.css, admin.php, api.php, config.php, channels.json, users.json, chats.json, popups.json, settings.json, blocked_ips.json, watch_logs.json, manifest.json, sw.js, icon.png) into InfinityFree File Manager -> htdocs/.\n" +
                            "3. No MySQL database setup is required — the PHP API uses file-locked JSON storage that works immediately on InfinityFree free plans.\n" +
                            "4. Open $DEFAULT_INFINITYFREE_URL on PC or Mobile for the web TV player, and $DEFAULT_INFINITYFREE_URL/admin.php for the web Admin Panel.\n" +
                            "5. This Android app connects to $DEFAULT_INFINITYFREE_URL/api.php out of the box.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        }

        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Change Local Admin Password", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newAdminPass,
                            onValueChange = { newAdminPass = it },
                            label = { Text("New Password") },
                            visualTransformation = PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = {
                            viewModel.updateAdminPassword(newAdminPass)
                            newAdminPass = ""
                        }) {
                            Text("Save")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChannelEditorDialog(
    initial: ChannelEntity?,
    onDismiss: () -> Unit,
    onSave: (ChannelEntity) -> Unit
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var network by remember { mutableStateOf(initial?.network ?: "jazz_tv") }
    var category by remember { mutableStateOf(initial?.mainCategory ?: "sports") }
    var logo by remember { mutableStateOf(initial?.logo.orEmpty()) }
    var baseLink by remember { mutableStateOf(initial?.baseLink.orEmpty()) }
    var fastLink by remember { mutableStateOf(initial?.fastLink.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add New Channel" else "Edit ${initial.name}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Channel Name *") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = network == "jazz_tv", onClick = { network = "jazz_tv" }, label = { Text("Jazz TV") })
                    FilterChip(selected = network == "zong_tv", onClick = { network = "zong_tv" }, label = { Text("Zong TV") })
                }
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category (sports/news/drama/islamic/movies/music/others)") }, singleLine = true)
                OutlinedTextField(value = logo, onValueChange = { logo = it }, label = { Text("Logo URL") }, singleLine = true)
                OutlinedTextField(value = fastLink, onValueChange = { fastLink = it }, label = { Text("Primary Stream URL (.m3u8 / .mp4)") }, singleLine = true)
                OutlinedTextField(value = baseLink, onValueChange = { baseLink = it }, label = { Text("Backup Stream URL (Optional)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        onSave(
                            ChannelEntity(
                                id = initial?.id ?: "ch_${UUID.randomUUID().toString().take(8)}",
                                name = name.trim(),
                                network = network,
                                mainCategory = category.trim().lowercase().ifBlank { "others" },
                                logo = logo.trim(),
                                baseLink = baseLink.trim(),
                                fastLink = fastLink.trim(),
                                isFavorite = initial?.isFavorite ?: false,
                                sortOrder = initial?.sortOrder ?: 0
                            )
                        )
                    }
                }
            ) { Text("Save Channel") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
