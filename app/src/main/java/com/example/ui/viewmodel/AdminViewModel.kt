package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserSettings
import com.example.data.model.BlockedIpEntity
import com.example.data.model.ChannelEntity
import com.example.data.model.ChatMessageEntity
import com.example.data.model.PopupMessageEntity
import com.example.data.model.UserProfileEntity
import com.example.data.model.WatchLogEntity
import com.example.data.repository.MarkoKingRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class AdminUiState(
    val isAuthenticated: Boolean = false,
    val loginError: String? = null,
    val settings: UserSettings = UserSettings(),
    val users: List<UserProfileEntity> = emptyList(),
    val blockedIps: List<BlockedIpEntity> = emptyList(),
    val channels: List<ChannelEntity> = emptyList(),
    val watchLogs: List<WatchLogEntity> = emptyList(),
    val chats: List<ChatMessageEntity> = emptyList(),
    val popups: List<PopupMessageEntity> = emptyList(),
    val userSearchQuery: String = "",
    val userFilter: String = "ALL", // ALL, ONLINE, BLOCKED, WARNED
    val isSyncing: Boolean = false,
    val statusMessage: String? = null,
    val challengeUrl: String? = null
) {
    val totalWatchSeconds: Long
        get() = users.sumOf { it.totalWatchSeconds }

    val onlineUsersCount: Int
        get() {
            val cutoff = System.currentTimeMillis() - 90_000L
            return users.count { it.isOnline && it.lastSeenAt >= cutoff && !it.isBlocked }
        }

    val blockedUsersCount: Int
        get() = users.count { it.isBlocked }

    val unreadChatsCount: Int
        get() = chats.count { !it.fromAdmin && !it.readByAdmin }

    val filteredUsers: List<UserProfileEntity>
        get() = users.filter { user ->
            val matchesQuery = userSearchQuery.isBlank() ||
                user.name.contains(userSearchQuery, ignoreCase = true) ||
                user.userId.contains(userSearchQuery, ignoreCase = true) ||
                user.ipAddress.contains(userSearchQuery, ignoreCase = true) ||
                user.currentChannelName.contains(userSearchQuery, ignoreCase = true)
            val cutoff = System.currentTimeMillis() - 90_000L
            val matchesFilter = when (userFilter) {
                "ONLINE" -> user.isOnline && user.lastSeenAt >= cutoff && !user.isBlocked
                "BLOCKED" -> user.isBlocked
                "WARNED" -> user.warningMessage.isNotBlank()
                else -> true
            }
            matchesQuery && matchesFilter
        }
}

class AdminViewModel(private val repo: MarkoKingRepository) : ViewModel() {

    private val _isAuth = MutableStateFlow(false)
    private val _loginError = MutableStateFlow<String?>(null)
    private val _userSearch = MutableStateFlow("")
    private val _userFilter = MutableStateFlow("ALL")
    private val _isSyncing = MutableStateFlow(false)
    private val _statusMessage = MutableStateFlow<String?>(null)
    private val _challengeUrl = MutableStateFlow<String?>(null)

    val uiState: StateFlow<AdminUiState> = combine(
        _isAuth,
        _loginError,
        repo.settingsFlow,
        repo.allUsersFlow,
        repo.blockedIpsFlow,
        repo.allChannelsFlow,
        repo.recentLogsFlow,
        repo.allChatsFlow,
        repo.allPopupsFlow,
        _userSearch,
        _userFilter,
        _isSyncing,
        _statusMessage,
        _challengeUrl
    ) { arr ->
        @Suppress("UNCHECKED_CAST")
        AdminUiState(
            isAuthenticated = arr[0] as Boolean,
            loginError = arr[1] as String?,
            settings = arr[2] as UserSettings,
            users = arr[3] as List<UserProfileEntity>,
            blockedIps = arr[4] as List<BlockedIpEntity>,
            channels = arr[5] as List<ChannelEntity>,
            watchLogs = arr[6] as List<WatchLogEntity>,
            chats = arr[7] as List<ChatMessageEntity>,
            popups = arr[8] as List<PopupMessageEntity>,
            userSearchQuery = arr[9] as String,
            userFilter = arr[10] as String,
            isSyncing = arr[11] as Boolean,
            statusMessage = arr[12] as String?,
            challengeUrl = arr[13] as String?
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AdminUiState())

    fun login(password: String) {
        viewModelScope.launch {
            val expected = repo.settingsFlow.first().adminPassword
            if (password.trim() == expected) {
                _isAuth.value = true
                _loginError.value = null
                syncWithInfinityFree()
            } else {
                _loginError.value = "Incorrect Admin Password"
            }
        }
    }

    fun logout() {
        _isAuth.value = false
    }

    fun setUserSearch(q: String) { _userSearch.value = q }
    fun setUserFilter(f: String) { _userFilter.value = f }
    fun clearStatus() { _statusMessage.value = null }

    fun syncWithInfinityFree() {
        viewModelScope.launch {
            _isSyncing.value = true
            val settings = repo.settingsFlow.first()
            val res = repo.adminSyncDashboard(settings.adminPassword)
            _isSyncing.value = false
            res.onSuccess { msg -> _statusMessage.value = msg }
                .onFailure { err ->
                    if (err.message == "CHALLENGE_REQUIRED") {
                        _challengeUrl.value = settings.serverUrl.ifBlank { null }
                    } else {
                        _statusMessage.value = "Sync failed: ${err.message}"
                    }
                }
        }
    }

    fun clearChallenge(retrySync: Boolean = true) {
        _challengeUrl.value = null
        if (retrySync) syncWithInfinityFree()
    }

    fun toggleBlockUser(user: UserProfileEntity, reason: String) {
        viewModelScope.launch {
            val pass = repo.settingsFlow.first().adminPassword
            val newState = !user.isBlocked
            repo.adminSetUserBlocked(user, newState, reason.ifBlank { "Blocked by Admin" }, pass)
            _statusMessage.value = if (newState) "Blocked ${user.name}" else "Unblocked ${user.name}"
        }
    }

    fun toggleBlockIp(ip: String, block: Boolean, reason: String) {
        viewModelScope.launch {
            val pass = repo.settingsFlow.first().adminPassword
            repo.adminSetIpBlocked(ip, block, reason.ifBlank { "IP banned by Admin" }, pass)
            _statusMessage.value = if (block) "Banned IP $ip" else "Unbanned IP $ip"
        }
    }

    fun sendWarning(userId: String, warningText: String) {
        if (warningText.isBlank()) return
        viewModelScope.launch {
            val pass = repo.settingsFlow.first().adminPassword
            repo.adminSendWarning(userId, warningText.trim(), pass)
            _statusMessage.value = "Warning sent to User #$userId"
        }
    }

    fun replyChat(userId: String, message: String) {
        if (message.isBlank()) return
        viewModelScope.launch {
            val pass = repo.settingsFlow.first().adminPassword
            repo.adminReplyChat(userId, message.trim(), pass)
            _statusMessage.value = "Reply sent to User #$userId"
        }
    }

    fun sendBroadcastPopup(targetUserId: String, title: String, message: String, mediaUrl: String, link: String) {
        if (message.isBlank()) return
        viewModelScope.launch {
            val pass = repo.settingsFlow.first().adminPassword
            repo.adminSendBroadcastPopup(targetUserId, title, message.trim(), mediaUrl.trim(), link.trim(), pass)
            _statusMessage.value = "Broadcast notification dispatched"
        }
    }

    fun saveChannel(channel: ChannelEntity) {
        viewModelScope.launch {
            val pass = repo.settingsFlow.first().adminPassword
            repo.adminSaveChannel(channel, pass)
            _statusMessage.value = "Saved channel ${channel.name}"
        }
    }

    fun deleteChannel(channelId: String) {
        viewModelScope.launch {
            val pass = repo.settingsFlow.first().adminPassword
            repo.adminDeleteChannel(channelId, pass)
            _statusMessage.value = "Deleted channel"
        }
    }

    fun updateAppVersion(version: String) {
        if (version.isBlank()) return
        viewModelScope.launch {
            val pass = repo.settingsFlow.first().adminPassword
            repo.adminUpdateVersion(version.trim(), pass)
            _statusMessage.value = "Pushed App Version $version"
        }
    }

    fun saveServerUrl(url: String) {
        viewModelScope.launch {
            repo.saveServerUrl(url)
            _statusMessage.value = "Saved InfinityFree URL"
            syncWithInfinityFree()
        }
    }

    fun updateAdminPassword(newPass: String) {
        if (newPass.length < 4) {
            _statusMessage.value = "Password must be at least 4 characters"
            return
        }
        viewModelScope.launch {
            repo.saveAdminPassword(newPass)
            _statusMessage.value = "Admin password updated"
        }
    }

    class Factory(private val repo: MarkoKingRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = AdminViewModel(repo) as T
    }
}
