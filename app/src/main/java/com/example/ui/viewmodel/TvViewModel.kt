package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.local.UserSettings
import com.example.data.model.AspectResizeMode
import com.example.data.model.ChannelEntity
import com.example.data.model.ChatMessageEntity
import com.example.data.model.IpInspectionResult
import com.example.data.model.PopupMessageEntity
import com.example.data.model.UserProfileEntity
import com.example.data.repository.MarkoKingRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TvUiState(
    val settings: UserSettings = UserSettings(),
    val activeUser: UserProfileEntity? = null,
    val totalUsersCount: Int = 0,
    val filteredChannels: List<ChannelEntity> = emptyList(),
    val allNetworkChannels: List<ChannelEntity> = emptyList(),
    val currentChannel: ChannelEntity? = null,
    val activeCategory: String = "all",
    val searchQuery: String = "",
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val isFullscreen: Boolean = false,
    val playerError: String? = null,
    val sessionWatchSeconds: Long = 0L,
    val sleepTimerRemainingSec: Long = 0L,
    val ipInspection: IpInspectionResult? = null,
    val isCheckingIp: Boolean = false,
    val showAccountDialog: Boolean = false,
    val showNetworkDialog: Boolean = false,
    val showWelcomeDialog: Boolean = false,
    val showChatSheet: Boolean = false,
    val showNotificationsSheet: Boolean = false,
    val showAboutDialog: Boolean = false,
    val activePopup: PopupMessageEntity? = null,
    val userChats: List<ChatMessageEntity> = emptyList(),
    val userPopups: List<PopupMessageEntity> = emptyList(),
    val toastMessage: String? = null,
    val infinityFreeChallengeUrl: String? = null
) {
    val unreadPopupCount: Int
        get() = userPopups.count { !it.isRead }

    val activeWarning: String?
        get() = activeUser?.let {
            if (it.warningMessage.isNotBlank() && !it.warningAcked) it.warningMessage else null
        }

    val isBlocked: Boolean
        get() = activeUser?.isBlocked == true
}

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class TvViewModel(private val repo: MarkoKingRepository) : ViewModel() {

    private val _selectedCategory = MutableStateFlow("all")
    private val _searchQuery = MutableStateFlow("")
    private val _currentChannelId = MutableStateFlow<String?>(null)
    private val _isPlaying = MutableStateFlow(false)
    private val _isBuffering = MutableStateFlow(false)
    private val _isFullscreen = MutableStateFlow(false)
    private val _playerError = MutableStateFlow<String?>(null)
    private val _sessionWatchSeconds = MutableStateFlow(0L)
    private val _sleepTimerSec = MutableStateFlow(0L)
    private val _ipInspection = MutableStateFlow<IpInspectionResult?>(null)
    private val _isCheckingIp = MutableStateFlow(false)
    private val _modals = MutableStateFlow(ModalState())
    private val _toast = MutableStateFlow<String?>(null)
    private val _challengeUrl = MutableStateFlow<String?>(null)

    private var tickerJob: Job? = null
    private var pendingWatchDelta = 0L

    private data class ModalState(
        val showAccount: Boolean = false,
        val showNetwork: Boolean = false,
        val showWelcome: Boolean = false,
        val showChat: Boolean = false,
        val showNotifs: Boolean = false,
        val showAbout: Boolean = false,
        val activePopup: PopupMessageEntity? = null
    )

    private val activeUserFlow = repo.settingsFlow.flatMapLatest { settings ->
        if (settings.activeUserId.isBlank()) flowOf(null)
        else repo.observeUser(settings.activeUserId)
    }

    private val userChatsFlow = repo.settingsFlow.flatMapLatest { settings ->
        if (settings.activeUserId.isBlank()) flowOf(emptyList())
        else repo.observeUserChats(settings.activeUserId)
    }

    private val userPopupsFlow = repo.settingsFlow.flatMapLatest { settings ->
        if (settings.activeUserId.isBlank()) flowOf(emptyList())
        else repo.observeUserPopups(settings.activeUserId)
    }

    val uiState: StateFlow<TvUiState> = combine(
        repo.settingsFlow,
        activeUserFlow,
        repo.allUsersFlow,
        repo.allChannelsFlow,
        _selectedCategory,
        _searchQuery,
        _currentChannelId,
        _isPlaying,
        _isBuffering,
        _isFullscreen,
        _playerError,
        _sessionWatchSeconds,
        _sleepTimerSec,
        _ipInspection,
        _isCheckingIp,
        _modals,
        userChatsFlow,
        userPopupsFlow,
        _toast,
        _challengeUrl
    ) { arr ->
        val settings = arr[0] as UserSettings
        val activeUser = arr[1] as UserProfileEntity?
        @Suppress("UNCHECKED_CAST")
        val allUsers = arr[2] as List<UserProfileEntity>
        @Suppress("UNCHECKED_CAST")
        val allChannels = arr[3] as List<ChannelEntity>
        val category = arr[4] as String
        val query = arr[5] as String
        val currentChId = arr[6] as String?
        val isPlaying = arr[7] as Boolean
        val isBuffering = arr[8] as Boolean
        val isFullscreen = arr[9] as Boolean
        val playerError = arr[10] as String?
        val sessionWatch = arr[11] as Long
        val sleepTimer = arr[12] as Long
        val ipInfo = arr[13] as IpInspectionResult?
        val checkingIp = arr[14] as Boolean
        val modals = arr[15] as ModalState
        @Suppress("UNCHECKED_CAST")
        val chats = arr[16] as List<ChatMessageEntity>
        @Suppress("UNCHECKED_CAST")
        val popups = arr[17] as List<PopupMessageEntity>
        val toast = arr[18] as String?
        val challengeUrl = arr[19] as String?

        val net = settings.networkMode.ifBlank { "jazz_tv" }
        val networkChannels = allChannels.filter { it.network == net }
        val filtered = networkChannels.filter { ch ->
            val matchesCat = when (category) {
                "all" -> true
                "favorites" -> ch.isFavorite
                else -> ch.mainCategory.equals(category, ignoreCase = true)
            }
            val matchesSearch = query.isBlank() || ch.name.contains(query, ignoreCase = true)
            matchesCat && matchesSearch
        }

        val currentCh = allChannels.firstOrNull { it.id == currentChId } ?: networkChannels.firstOrNull()

        TvUiState(
            settings = settings,
            activeUser = activeUser,
            totalUsersCount = allUsers.size,
            filteredChannels = filtered,
            allNetworkChannels = networkChannels,
            currentChannel = currentCh,
            activeCategory = category,
            searchQuery = query,
            isPlaying = isPlaying,
            isBuffering = isBuffering,
            isFullscreen = isFullscreen,
            playerError = playerError,
            sessionWatchSeconds = sessionWatch,
            sleepTimerRemainingSec = sleepTimer,
            ipInspection = ipInfo,
            isCheckingIp = checkingIp,
            showAccountDialog = modals.showAccount,
            showNetworkDialog = modals.showNetwork,
            showWelcomeDialog = modals.showWelcome,
            showChatSheet = modals.showChat,
            showNotificationsSheet = modals.showNotifs,
            showAboutDialog = modals.showAbout,
            activePopup = modals.activePopup,
            userChats = chats,
            userPopups = popups,
            toastMessage = toast,
            infinityFreeChallengeUrl = challengeUrl
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), TvUiState())

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
            val settings = repo.settingsFlow.first()
            if (settings.networkMode.isBlank()) {
                _modals.update { it.copy(showNetwork = true) }
            } else if (settings.activeUserId.isBlank()) {
                _modals.update { it.copy(showAccount = true) }
                runIpCheck()
            }
            syncFromServerSilently()
        }
        startWatchTicker()
    }

    private fun startWatchTicker() {
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val state = uiState.value

                // Sleep timer countdown
                if (state.sleepTimerRemainingSec > 0L) {
                    val next = state.sleepTimerRemainingSec - 1L
                    _sleepTimerSec.value = next
                    if (next == 0L) {
                        _isPlaying.value = false
                        showToast("Sleep timer reached — playback paused")
                    }
                }

                // Track watch time only when actively playing & not blocked
                if (state.isPlaying && !state.isBlocked && state.currentChannel != null && state.activeUser != null) {
                    _sessionWatchSeconds.update { it + 1L }
                    pendingWatchDelta += 1L
                    if (pendingWatchDelta >= 10L) {
                        val delta = pendingWatchDelta
                        pendingWatchDelta = 0L
                        val ip = state.ipInspection?.publicIp ?: state.activeUser.ipAddress
                        repo.recordWatchHeartbeat(
                            userId = state.activeUser.userId,
                            channel = state.currentChannel,
                            deltaSeconds = delta,
                            networkMode = state.settings.networkMode.ifBlank { "jazz_tv" },
                            ipAddress = ip
                        )
                    }
                }
            }
        }
    }

    fun syncFromServerSilently() {
        viewModelScope.launch {
            val res = repo.syncChannelsFromServer()
            if (res == "CHALLENGE_REQUIRED") {
                val url = repo.settingsFlow.first().serverUrl
                if (url.isNotBlank()) _challengeUrl.value = url
            }
            val uid = repo.settingsFlow.first().activeUserId
            if (uid.isNotBlank()) {
                repo.syncPopupsFromServer(uid)
            }
        }
    }

    fun clearChallenge() {
        _challengeUrl.value = null
        syncFromServerSilently()
    }

    fun runIpCheck() {
        viewModelScope.launch {
            _isCheckingIp.value = true
            val result = repo.inspectDeviceIp()
            _ipInspection.value = result
            _isCheckingIp.value = false
        }
    }

    fun selectNetwork(network: String) {
        viewModelScope.launch {
            repo.saveNetworkMode(network)
            _selectedCategory.value = "all"
            _currentChannelId.value = null
            _modals.update { it.copy(showNetwork = false) }
            val uid = repo.settingsFlow.first().activeUserId
            if (uid.isBlank()) {
                _modals.update { it.copy(showAccount = true) }
                runIpCheck()
            }
            showToast(if (network == "jazz_tv") "Switched to Jazz TV" else "Switched to Zong TV")
        }
    }

    fun toggleNetworkMode() {
        val current = uiState.value.settings.networkMode.ifBlank { "jazz_tv" }
        selectNetwork(if (current == "jazz_tv") "zong_tv" else "jazz_tv")
    }

    fun createAccount(name: String, whatsapp: String) {
        viewModelScope.launch {
            val ipInfo = _ipInspection.value ?: repo.inspectDeviceIp().also { _ipInspection.value = it }
            val net = uiState.value.settings.networkMode.ifBlank { "jazz_tv" }
            val result = repo.registerOrLoginUser(name, whatsapp, ipInfo, net)
            result.onSuccess { user ->
                _modals.update { it.copy(showAccount = false, showWelcome = !uiState.value.settings.welcomeShown) }
                if (user.isBlocked) {
                    showToast("Your account or IP is blocked by Admin")
                } else {
                    showToast("Welcome ${user.name}! IP verified: ${user.ipAddress}")
                }
            }.onFailure { err ->
                showToast(err.message ?: "Enter a valid name")
            }
        }
    }

    fun selectChannel(channel: ChannelEntity) {
        if (uiState.value.isBlocked) {
            showToast("Playback disabled: Account blocked by Admin")
            return
        }
        _currentChannelId.value = channel.id
        _playerError.value = null
        _isBuffering.value = true
        _isPlaying.value = true
        viewModelScope.launch {
            val user = uiState.value.activeUser ?: return@launch
            val ip = _ipInspection.value?.publicIp ?: user.ipAddress
            repo.recordWatchHeartbeat(
                userId = user.userId,
                channel = channel,
                deltaSeconds = 1L,
                networkMode = uiState.value.settings.networkMode.ifBlank { "jazz_tv" },
                ipAddress = ip
            )
        }
    }

    fun switchAdjacentChannel(next: Boolean) {
        val list = uiState.value.filteredChannels
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.id == uiState.value.currentChannel?.id }
        val nextIdx = if (idx < 0) 0 else if (next) (idx + 1) % list.size else (idx - 1 + list.size) % list.size
        selectChannel(list[nextIdx])
    }

    fun setCategory(category: String) { _selectedCategory.value = category }
    fun setSearchQuery(q: String) { _searchQuery.value = q }
    fun setPlayingState(playing: Boolean) { _isPlaying.value = playing }
    fun setBufferingState(buffering: Boolean) { _isBuffering.value = buffering }
    fun setPlayerError(error: String?) { _playerError.value = error }
    fun setFullscreen(fs: Boolean) { _isFullscreen.value = fs }

    fun toggleFavorite(channel: ChannelEntity) {
        viewModelScope.launch { repo.toggleFavorite(channel) }
    }

    fun setQualityMode(quality: String) {
        viewModelScope.launch {
            repo.saveQualityMode(quality)
            showToast("Stream quality: $quality")
        }
    }

    fun cycleAspectMode() {
        viewModelScope.launch {
            val modes = AspectResizeMode.entries
            val current = runCatching { AspectResizeMode.valueOf(uiState.value.settings.aspectMode) }
                .getOrDefault(AspectResizeMode.FIT)
            val next = modes[(current.ordinal + 1) % modes.size]
            repo.saveAspectMode(next.name)
            showToast("Aspect: ${next.label}")
        }
    }

    fun setSleepTimerMinutes(minutes: Int) {
        _sleepTimerSec.value = minutes * 60L
        showToast(if (minutes > 0) "Sleep timer set for $minutes min" else "Sleep timer turned off")
    }

    fun toggleTheme() {
        viewModelScope.launch {
            val next = !uiState.value.settings.isDarkTheme
            repo.saveDarkTheme(next)
        }
    }

    fun acknowledgeWarning() {
        val uid = uiState.value.activeUser?.userId ?: return
        viewModelScope.launch { repo.acknowledgeWarning(uid) }
    }

    fun sendChat(whatsapp: String, msg: String) {
        val user = uiState.value.activeUser
        val uid = user?.userId ?: "guest"
        val name = user?.name ?: "Guest"
        val clean = msg.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            repo.sendSupportMessage(uid, name, whatsapp, clean)
            showToast("Message sent to Admin")
        }
    }

    fun openChatSheet(show: Boolean) { _modals.update { it.copy(showChat = show) } }
    fun openNotifications(show: Boolean) { _modals.update { it.copy(showNotifs = show) } }
    fun openAboutDialog(show: Boolean) { _modals.update { it.copy(showAbout = show) } }
    fun openNetworkDialog(show: Boolean) { _modals.update { it.copy(showNetwork = show) } }
    fun openAccountDialog(show: Boolean) {
        if (show) runIpCheck()
        _modals.update { it.copy(showAccount = show) }
    }
    fun dismissWelcome() {
        viewModelScope.launch { repo.saveWelcomeShown(true) }
        _modals.update { it.copy(showWelcome = false) }
    }
    fun showPopup(popup: PopupMessageEntity) {
        _modals.update { it.copy(activePopup = popup, showNotifs = false) }
    }
    fun dismissPopup() {
        val p = _modals.value.activePopup
        _modals.update { it.copy(activePopup = null) }
        if (p != null) {
            viewModelScope.launch { repo.markPopupRead(p.id) }
        }
    }

    fun showToast(msg: String) { _toast.value = msg }
    fun clearToast() { _toast.value = null }

    class Factory(private val repo: MarkoKingRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = TvViewModel(repo) as T
    }
}
