package com.example.data.repository

import com.example.data.local.AppDatabase
import com.example.data.local.DefaultChannelsSeed
import com.example.data.local.PreferencesManager
import com.example.data.local.UserSettings
import com.example.data.model.BlockedIpEntity
import com.example.data.model.ChannelEntity
import com.example.data.model.ChatMessageEntity
import com.example.data.model.IpInspectionResult
import com.example.data.model.PopupMessageEntity
import com.example.data.model.UserProfileEntity
import com.example.data.model.WatchLogEntity
import com.example.data.remote.InfinityFreeClient
import com.example.data.remote.IpChecker
import com.example.data.remote.RemoteCallResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class MarkoKingRepository(
    private val db: AppDatabase,
    private val prefs: PreferencesManager,
    val remote: InfinityFreeClient,
    val ipChecker: IpChecker
) {
    private var lastRemoteHeartbeatAtMs = 0L
    private var lastRemoteChannelId = ""

    val settingsFlow: Flow<UserSettings> = prefs.settingsFlow
    val allChannelsFlow: Flow<List<ChannelEntity>> = db.channelDao().observeAllChannels()
    val allUsersFlow: Flow<List<UserProfileEntity>> = db.userDao().observeAllUsers()
    val recentLogsFlow: Flow<List<WatchLogEntity>> = db.watchLogDao().observeRecentLogs()
    val allChatsFlow: Flow<List<ChatMessageEntity>> = db.chatDao().observeAllChats()
    val blockedIpsFlow: Flow<List<BlockedIpEntity>> = db.blockedIpDao().observeBlockedIps()
    val allPopupsFlow: Flow<List<PopupMessageEntity>> = db.popupDao().observeAllPopups()

    fun observeUser(userId: String): Flow<UserProfileEntity?> = db.userDao().observeUserById(userId)
    fun observeUserChats(userId: String): Flow<List<ChatMessageEntity>> = db.chatDao().observeUserChats(userId)
    fun observeUserPopups(userId: String): Flow<List<PopupMessageEntity>> = db.popupDao().observeUserPopups(userId)

    suspend fun ensureSeeded() {
        if (db.channelDao().countChannels() == 0) {
            db.channelDao().insertAll(DefaultChannelsSeed.getAll())
        }
    }

    suspend fun inspectDeviceIp(): IpInspectionResult {
        val serverUrl = prefs.settingsFlow.first().serverUrl
        return ipChecker.inspectIp(serverUrl)
    }

    suspend fun registerOrLoginUser(
        name: String,
        whatsapp: String,
        ipInfo: IpInspectionResult,
        networkMode: String
    ): Result<UserProfileEntity> {
        val cleanName = name.trim()
        if (cleanName.length < 3) {
            return Result.failure(IllegalArgumentException("Name must be at least 3 characters"))
        }

        // Check local IP blocklist first
        val blockedLocalIp = db.blockedIpDao().findBlockedIp(ipInfo.publicIp)
        val existingByIp = db.userDao().getUserByIp(ipInfo.publicIp)

        val userId = existingByIp?.userId ?: Random.nextInt(100000, 999999).toString()
        val nowFormatted = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())

        var entity = UserProfileEntity(
            userId = userId,
            name = cleanName,
            whatsapp = whatsapp.trim(),
            ipAddress = ipInfo.publicIp,
            localIpAddress = ipInfo.localIp,
            deviceInfo = ipInfo.deviceInfo,
            networkMode = networkMode.ifBlank { "jazz_tv" },
            joinDate = existingByIp?.joinDate?.ifBlank { nowFormatted } ?: nowFormatted,
            lastSeenAt = System.currentTimeMillis(),
            currentChannelId = existingByIp?.currentChannelId ?: "",
            currentChannelName = existingByIp?.currentChannelName ?: "Home",
            totalWatchSeconds = existingByIp?.totalWatchSeconds ?: 0L,
            isBlocked = (blockedLocalIp != null) || (existingByIp?.isBlocked == true),
            blockReason = blockedLocalIp?.reason ?: existingByIp?.blockReason.orEmpty(),
            warningMessage = existingByIp?.warningMessage.orEmpty(),
            warningAcked = existingByIp?.warningAcked ?: true,
            isOnline = true
        )

        val serverUrl = prefs.settingsFlow.first().serverUrl
        if (serverUrl.isNotBlank()) {
            when (
                val res = remote.registerUser(
                    baseUrl = serverUrl,
                    userId = userId,
                    username = cleanName,
                    whatsapp = whatsapp.trim(),
                    ipAddress = ipInfo.publicIp,
                    localIp = ipInfo.localIp,
                    deviceInfo = ipInfo.deviceInfo,
                    network = networkMode.ifBlank { "jazz_tv" }
                )
            ) {
                is RemoteCallResult.Success -> {
                    val data = res.data
                    entity = entity.copy(
                        userId = data.userId,
                        ipAddress = data.detectedIp,
                        isBlocked = entity.isBlocked || data.isBlocked,
                        blockReason = data.blockReason.ifBlank { entity.blockReason },
                        warningMessage = data.warningMessage.ifBlank { entity.warningMessage },
                        warningAcked = data.warningMessage.isBlank()
                    )
                }
                else -> Unit
            }
        }

        db.userDao().upsertUser(entity)
        prefs.setActiveUserId(entity.userId)
        return Result.success(entity)
    }

    suspend fun recordWatchHeartbeat(
        userId: String,
        channel: ChannelEntity,
        deltaSeconds: Long,
        networkMode: String,
        ipAddress: String
    ): Boolean {
        val now = System.currentTimeMillis()
        val user = db.userDao().getUserById(userId) ?: return false

        db.userDao().recordHeartbeat(
            userId = userId,
            chId = channel.id,
            chName = channel.name,
            deltaSec = deltaSeconds,
            ts = now,
            network = networkMode,
            ip = ipAddress
        )
        db.channelDao().recordWatch(channel.id, now, deltaSeconds)
        db.watchLogDao().insertLog(
            WatchLogEntity(
                userId = userId,
                userName = user.name,
                ipAddress = ipAddress,
                channelId = channel.id,
                channelName = channel.name,
                network = networkMode,
                durationSeconds = deltaSeconds,
                timestamp = now
            )
        )

        val settings = prefs.settingsFlow.first()
        val shouldPingRemote = settings.serverUrl.isNotBlank() &&
            (channel.id != lastRemoteChannelId || (now - lastRemoteHeartbeatAtMs) >= 60_000L)
        if (shouldPingRemote) {
            lastRemoteHeartbeatAtMs = now
            lastRemoteChannelId = channel.id
            val res = remote.sendHeartbeat(
                baseUrl = settings.serverUrl,
                userId = userId,
                ipAddress = ipAddress,
                channelId = channel.id,
                channelName = channel.name,
                watchSecondsDelta = deltaSeconds,
                network = networkMode,
                deviceInfo = ipChecker.getDeviceInfo()
            )
            if (res is RemoteCallResult.Success) {
                val hb = res.data
                db.userDao().setUserBlocked(userId, hb.isBlocked, hb.blockReason)
                if (hb.warningMessage.isNotBlank() && !hb.warningAcked) {
                    db.userDao().sendWarning(userId, hb.warningMessage)
                }
                return true
            }
        }
        return false
    }

    suspend fun acknowledgeWarning(userId: String) {
        db.userDao().acknowledgeWarning(userId)
        val serverUrl = prefs.settingsFlow.first().serverUrl
        if (serverUrl.isNotBlank()) {
            remote.acknowledgeWarning(serverUrl, userId)
        }
    }

    suspend fun toggleFavorite(channel: ChannelEntity) {
        db.channelDao().setFavorite(channel.id, !channel.isFavorite)
    }

    suspend fun sendSupportMessage(userId: String, userName: String, whatsapp: String, message: String) {
        val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        db.chatDao().insertMessage(
            ChatMessageEntity(
                userId = userId,
                userName = userName,
                whatsapp = whatsapp,
                message = message,
                fromAdmin = false,
                readByAdmin = false,
                dateLabel = dateStr
            )
        )
        val serverUrl = prefs.settingsFlow.first().serverUrl
        if (serverUrl.isNotBlank()) {
            remote.sendChat(serverUrl, userId, userName, whatsapp, message)
        }
    }

    suspend fun markPopupRead(popupId: Long) {
        db.popupDao().markPopupRead(popupId)
    }

    suspend fun syncPopupsFromServer(userId: String) {
        val serverUrl = prefs.settingsFlow.first().serverUrl
        if (serverUrl.isBlank() || userId.isBlank()) return
        val res = remote.fetchUserPopups(serverUrl, userId)
        if (res is RemoteCallResult.Success) {
            res.data.forEach { db.popupDao().insertPopup(it) }
        }
    }

    suspend fun syncChannelsFromServer(): String? {
        val serverUrl = prefs.settingsFlow.first().serverUrl
        if (serverUrl.isBlank()) return null
        return when (val res = remote.fetchChannels(serverUrl)) {
            is RemoteCallResult.Success -> {
                if (res.data.isNotEmpty()) {
                    val existing = db.channelDao().getAllSnapshot().associateBy { it.id }
                    val merged = res.data.map { ch ->
                        val prev = existing[ch.id]
                        if (prev != null) {
                            ch.copy(
                                isFavorite = prev.isFavorite,
                                lastWatchedAt = prev.lastWatchedAt,
                                totalChannelWatchSeconds = prev.totalChannelWatchSeconds
                            )
                        } else ch
                    }
                    db.channelDao().insertAll(merged)
                }
                null
            }
            is RemoteCallResult.ChallengeRequired -> "CHALLENGE_REQUIRED"
            is RemoteCallResult.Error -> res.message
        }
    }

    // ================= ADMIN OPERATIONS =================

    suspend fun adminSyncDashboard(adminPassword: String): Result<String> {
        val serverUrl = prefs.settingsFlow.first().serverUrl
        if (serverUrl.isBlank()) return Result.success("Local Mode Active (No InfinityFree URL set)")
        return when (val res = remote.fetchAdminDashboard(serverUrl, adminPassword)) {
            is RemoteCallResult.Success -> {
                val payload = res.data
                if (payload.users.isNotEmpty()) db.userDao().upsertUsers(payload.users)
                if (payload.channels.isNotEmpty()) {
                    val existing = db.channelDao().getAllSnapshot().associateBy { it.id }
                    val merged = payload.channels.map { ch ->
                        val prev = existing[ch.id]
                        if (prev != null) {
                            ch.copy(
                                isFavorite = prev.isFavorite,
                                lastWatchedAt = prev.lastWatchedAt,
                                totalChannelWatchSeconds = prev.totalChannelWatchSeconds
                            )
                        } else ch
                    }
                    db.channelDao().insertAll(merged)
                }
                payload.blockedIps.forEach { (ip, reason) ->
                    db.blockedIpDao().blockIp(BlockedIpEntity(ip, reason))
                }
                payload.chats.forEach { db.chatDao().insertMessage(it) }
                prefs.setAppVersion(payload.appVersion)
                Result.success("Synced ${payload.users.size} users & ${payload.channels.size} channels from InfinityFree")
            }
            is RemoteCallResult.ChallengeRequired -> Result.failure(IllegalStateException("CHALLENGE_REQUIRED"))
            is RemoteCallResult.Error -> Result.failure(IllegalStateException(res.message))
        }
    }

    suspend fun adminSetUserBlocked(user: UserProfileEntity, block: Boolean, reason: String, adminPass: String) {
        db.userDao().setUserBlocked(user.userId, block, if (block) reason else "")
        val serverUrl = prefs.settingsFlow.first().serverUrl
        if (serverUrl.isNotBlank()) {
            remote.adminPostAction(
                serverUrl,
                adminPass,
                "admin_block_user",
                mapOf(
                    "userid" to user.userId,
                    "blocked" to if (block) "1" else "0",
                    "reason" to reason
                )
            )
        }
    }

    suspend fun adminSetIpBlocked(ip: String, block: Boolean, reason: String, adminPass: String) {
        if (block) {
            db.blockedIpDao().blockIp(BlockedIpEntity(ip, reason))
        } else {
            db.blockedIpDao().unblockIp(ip)
        }
        val serverUrl = prefs.settingsFlow.first().serverUrl
        if (serverUrl.isNotBlank()) {
            remote.adminPostAction(
                serverUrl,
                adminPass,
                "admin_block_ip",
                mapOf(
                    "ip" to ip,
                    "blocked" to if (block) "1" else "0",
                    "reason" to reason
                )
            )
        }
    }

    suspend fun adminSendWarning(userId: String, warningText: String, adminPass: String) {
        db.userDao().sendWarning(userId, warningText)
        val serverUrl = prefs.settingsFlow.first().serverUrl
        if (serverUrl.isNotBlank()) {
            remote.adminPostAction(
                serverUrl,
                adminPass,
                "admin_warn_user",
                mapOf("userid" to userId, "warning" to warningText)
            )
        }
    }

    suspend fun adminReplyChat(userId: String, message: String, adminPass: String) {
        val dateStr = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
        db.chatDao().markUserChatsRead(userId)
        db.chatDao().insertMessage(
            ChatMessageEntity(
                userId = userId,
                userName = "Admin",
                message = message,
                fromAdmin = true,
                readByAdmin = true,
                dateLabel = dateStr
            )
        )
        db.popupDao().insertPopup(
            PopupMessageEntity(
                id = System.currentTimeMillis(),
                targetUserId = userId,
                title = "Admin Reply",
                message = message
            )
        )
        val serverUrl = prefs.settingsFlow.first().serverUrl
        if (serverUrl.isNotBlank()) {
            remote.adminPostAction(
                serverUrl,
                adminPass,
                "admin_reply_chat",
                mapOf("userid" to userId, "msg" to message)
            )
        }
    }

    suspend fun adminSendBroadcastPopup(
        targetUserId: String,
        title: String,
        message: String,
        mediaUrl: String,
        actionLink: String,
        adminPass: String
    ) {
        db.popupDao().insertPopup(
            PopupMessageEntity(
                id = System.currentTimeMillis(),
                targetUserId = targetUserId.ifBlank { "all" },
                title = title.ifBlank { "Admin Broadcast" },
                message = message,
                mediaUrl = mediaUrl,
                mediaType = if (mediaUrl.isNotBlank()) "image" else "none",
                actionLink = actionLink
            )
        )
        val serverUrl = prefs.settingsFlow.first().serverUrl
        if (serverUrl.isNotBlank()) {
            remote.adminPostAction(
                serverUrl,
                adminPass,
                "admin_send_popup",
                mapOf(
                    "target" to targetUserId.ifBlank { "all" },
                    "msg" to message,
                    "media_url" to mediaUrl,
                    "link" to actionLink
                )
            )
        }
    }

    suspend fun adminSaveChannel(channel: ChannelEntity, adminPass: String) {
        db.channelDao().upsertChannel(channel)
        val serverUrl = prefs.settingsFlow.first().serverUrl
        if (serverUrl.isNotBlank()) {
            remote.adminPostAction(
                serverUrl,
                adminPass,
                "admin_save_channel",
                mapOf(
                    "ch_id" to channel.id,
                    "ch_name" to channel.name,
                    "ch_network" to channel.network,
                    "ch_category" to channel.mainCategory,
                    "ch_logo" to channel.logo,
                    "ch_base" to channel.baseLink,
                    "ch_fast" to channel.fastLink
                )
            )
        }
    }

    suspend fun adminDeleteChannel(channelId: String, adminPass: String) {
        db.channelDao().deleteById(channelId)
        val serverUrl = prefs.settingsFlow.first().serverUrl
        if (serverUrl.isNotBlank()) {
            remote.adminPostAction(
                serverUrl,
                adminPass,
                "admin_delete_channel",
                mapOf("ch_id" to channelId)
            )
        }
    }

    suspend fun adminUpdateVersion(newVersion: String, adminPass: String) {
        prefs.setAppVersion(newVersion)
        val serverUrl = prefs.settingsFlow.first().serverUrl
        if (serverUrl.isNotBlank()) {
            remote.adminPostAction(
                serverUrl,
                adminPass,
                "admin_update_version",
                mapOf("version" to newVersion)
            )
        }
    }

    suspend fun saveServerUrl(url: String) = prefs.setServerUrl(url)
    suspend fun saveNetworkMode(mode: String) = prefs.setNetworkMode(mode)
    suspend fun saveDarkTheme(dark: Boolean) = prefs.setDarkTheme(dark)
    suspend fun saveQualityMode(q: String) = prefs.setQualityMode(q)
    suspend fun saveAspectMode(a: String) = prefs.setAspectMode(a)
    suspend fun saveWelcomeShown(shown: Boolean) = prefs.setWelcomeShown(shown)
    suspend fun saveAdminPassword(pass: String) = prefs.setAdminPassword(pass)
}
