package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "channels")
data class ChannelEntity(
    @PrimaryKey val id: String,
    val name: String,
    val network: String, // "jazz_tv" or "zong_tv"
    val mainCategory: String, // "news", "sports", "drama", "movies", "islamic", "music", "entertainment", "others"
    val logo: String,
    val baseLink: String = "",
    val fastLink: String = "",
    val isFavorite: Boolean = false,
    val sortOrder: Int = 0,
    val lastWatchedAt: Long = 0L,
    val totalChannelWatchSeconds: Long = 0L
) {
    fun resolveQualityUrls(): Map<String, String> {
        val map = linkedMapOf<String, String>()
        val base = baseLink.trim()
        val fast = fastLink.trim()

        if (base.isNotEmpty()) {
            if (!base.endsWith(".m3u8", ignoreCase = true)) {
                map["High (HD)"] = "${base}H/chunks.m3u8"
                map["Normal"] = "${base}M/chunks.m3u8"
                map["Low"] = "${base}L/chunks.m3u8"
            } else {
                map["High (HD)"] = base
                map["Normal"] = base
            }
        }
        if (fast.isNotEmpty()) {
            map["Fast Mode"] = fast
            if (map.isEmpty()) {
                map["Auto"] = fast
            }
        }
        return map
    }

    fun resolveBestUrl(quality: String): String? {
        val urls = resolveQualityUrls()
        return when (quality) {
            "Auto" -> urls["Fast Mode"] ?: urls["High (HD)"] ?: urls["Normal"] ?: urls.values.firstOrNull()
            else -> urls[quality] ?: urls.values.firstOrNull()
        }
    }
}

@Entity(tableName = "users")
data class UserProfileEntity(
    @PrimaryKey val userId: String,
    val name: String,
    val whatsapp: String = "",
    val ipAddress: String = "0.0.0.0",
    val localIpAddress: String = "0.0.0.0",
    val deviceInfo: String = "",
    val networkMode: String = "jazz_tv",
    val joinDate: String = "",
    val lastSeenAt: Long = System.currentTimeMillis(),
    val currentChannelId: String = "",
    val currentChannelName: String = "Idle",
    val totalWatchSeconds: Long = 0L,
    val isBlocked: Boolean = false,
    val blockReason: String = "",
    val warningMessage: String = "",
    val warningAcked: Boolean = true,
    val isOnline: Boolean = false
)

@Entity(tableName = "watch_logs")
data class WatchLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String,
    val userName: String,
    val ipAddress: String,
    val channelId: String,
    val channelName: String,
    val network: String,
    val durationSeconds: Long,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "chats")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val userId: String,
    val userName: String,
    val whatsapp: String = "",
    val message: String,
    val fromAdmin: Boolean = false,
    val readByAdmin: Boolean = false,
    val dateLabel: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "popups")
data class PopupMessageEntity(
    @PrimaryKey val id: Long,
    val targetUserId: String, // "all" or specific userId
    val title: String,
    val message: String,
    val mediaUrl: String = "",
    val mediaType: String = "none", // "none", "image", "video"
    val actionLink: String = "",
    val isRead: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "blocked_ips")
data class BlockedIpEntity(
    @PrimaryKey val ipAddress: String,
    val reason: String = "Blocked by Admin",
    val blockedAt: Long = System.currentTimeMillis()
)

data class IpInspectionResult(
    val publicIp: String,
    val localIp: String,
    val deviceInfo: String,
    val isReachable: Boolean
)

enum class AspectResizeMode(val label: String) {
    FIT("Fit"),
    STRETCH("Stretch"),
    CROP("Crop Zoom")
}

object ChannelCategories {
    val ordered = listOf(
        "all" to "All",
        "favorites" to "Favorites",
        "sports" to "Sports",
        "news" to "News",
        "drama" to "Drama",
        "entertainment" to "Entertainment",
        "islamic" to "Islamic",
        "movies" to "Movies",
        "music" to "Music",
        "others" to "Others"
    )
}

fun formatDuration(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0L)
    val hrs = safe / 3600
    val mins = (safe % 3600) / 60
    val secs = safe % 60
    return when {
        hrs > 0 -> String.format("%dh %02dm %02ds", hrs, mins, secs)
        mins > 0 -> String.format("%02dm %02ds", mins, secs)
        else -> String.format("%02ds", secs)
    }
}
