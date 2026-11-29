package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.BlockedIpEntity
import com.example.data.model.ChannelEntity
import com.example.data.model.ChatMessageEntity
import com.example.data.model.PopupMessageEntity
import com.example.data.model.UserProfileEntity
import com.example.data.model.WatchLogEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ChannelDao {
    @Query("SELECT * FROM channels ORDER BY sortOrder ASC, name ASC")
    fun observeAllChannels(): Flow<List<ChannelEntity>>

    @Query("SELECT * FROM channels")
    suspend fun getAllSnapshot(): List<ChannelEntity>

    @Query("SELECT COUNT(*) FROM channels")
    suspend fun countChannels(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(channels: List<ChannelEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChannel(channel: ChannelEntity)

    @Query("DELETE FROM channels WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE channels SET isFavorite = :fav WHERE id = :id")
    suspend fun setFavorite(id: String, fav: Boolean)

    @Query("UPDATE channels SET lastWatchedAt = :ts, totalChannelWatchSeconds = totalChannelWatchSeconds + :deltaSec WHERE id = :id")
    suspend fun recordWatch(id: String, ts: Long, deltaSec: Long)
}

@Dao
interface UserDao {
    @Query("SELECT * FROM users ORDER BY lastSeenAt DESC")
    fun observeAllUsers(): Flow<List<UserProfileEntity>>

    @Query("SELECT * FROM users WHERE userId = :userId LIMIT 1")
    fun observeUserById(userId: String): Flow<UserProfileEntity?>

    @Query("SELECT * FROM users WHERE userId = :userId LIMIT 1")
    suspend fun getUserById(userId: String): UserProfileEntity?

    @Query("SELECT * FROM users WHERE ipAddress = :ip LIMIT 1")
    suspend fun getUserByIp(ip: String): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUser(user: UserProfileEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertUsers(users: List<UserProfileEntity>)

    @Query("UPDATE users SET isBlocked = :blocked, blockReason = :reason WHERE userId = :userId")
    suspend fun setUserBlocked(userId: String, blocked: Boolean, reason: String)

    @Query("UPDATE users SET warningMessage = :warning, warningAcked = 0 WHERE userId = :userId")
    suspend fun sendWarning(userId: String, warning: String)

    @Query("UPDATE users SET warningAcked = 1 WHERE userId = :userId")
    suspend fun acknowledgeWarning(userId: String)

    @Query("UPDATE users SET currentChannelId = :chId, currentChannelName = :chName, totalWatchSeconds = totalWatchSeconds + :deltaSec, lastSeenAt = :ts, isOnline = 1, networkMode = :network, ipAddress = :ip WHERE userId = :userId")
    suspend fun recordHeartbeat(
        userId: String,
        chId: String,
        chName: String,
        deltaSec: Long,
        ts: Long,
        network: String,
        ip: String
    )
}

@Dao
interface WatchLogDao {
    @Query("SELECT * FROM watch_logs ORDER BY timestamp DESC LIMIT 200")
    fun observeRecentLogs(): Flow<List<WatchLogEntity>>

    @Query("SELECT * FROM watch_logs WHERE userId = :userId ORDER BY timestamp DESC LIMIT 50")
    fun observeUserLogs(userId: String): Flow<List<WatchLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: WatchLogEntity)
}

@Dao
interface ChatDao {
    @Query("SELECT * FROM chats ORDER BY timestamp ASC")
    fun observeAllChats(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chats WHERE userId = :userId ORDER BY timestamp ASC")
    fun observeUserChats(userId: String): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(msg: ChatMessageEntity)

    @Query("UPDATE chats SET readByAdmin = 1 WHERE userId = :userId")
    suspend fun markUserChatsRead(userId: String)
}

@Dao
interface PopupDao {
    @Query("SELECT * FROM popups WHERE targetUserId = 'all' OR targetUserId = :userId ORDER BY createdAt DESC")
    fun observeUserPopups(userId: String): Flow<List<PopupMessageEntity>>

    @Query("SELECT * FROM popups ORDER BY createdAt DESC")
    fun observeAllPopups(): Flow<List<PopupMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPopup(popup: PopupMessageEntity)

    @Query("UPDATE popups SET isRead = 1 WHERE id = :id")
    suspend fun markPopupRead(id: Long)
}

@Dao
interface BlockedIpDao {
    @Query("SELECT * FROM blocked_ips ORDER BY blockedAt DESC")
    fun observeBlockedIps(): Flow<List<BlockedIpEntity>>

    @Query("SELECT * FROM blocked_ips WHERE ipAddress = :ip LIMIT 1")
    suspend fun findBlockedIp(ip: String): BlockedIpEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun blockIp(entity: BlockedIpEntity)

    @Query("DELETE FROM blocked_ips WHERE ipAddress = :ip")
    suspend fun unblockIp(ip: String)
}
