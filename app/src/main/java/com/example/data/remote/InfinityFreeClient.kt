package com.example.data.remote

import com.example.data.model.ChannelEntity
import com.example.data.model.ChatMessageEntity
import com.example.data.model.PopupMessageEntity
import com.example.data.model.UserProfileEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

class InMemoryCookieJar : CookieJar {
    private val store = ConcurrentHashMap<String, MutableList<Cookie>>()

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        val list = store.getOrPut(url.host) { mutableListOf() }
        synchronized(list) {
            for (cookie in cookies) {
                list.removeAll { it.name == cookie.name && it.path == cookie.path }
                list.add(cookie)
            }
        }
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        val list = store[url.host] ?: return emptyList()
        return synchronized(list) {
            list.removeAll { it.expiresAt < now }
            list.toList()
        }
    }

    fun setRawCookie(host: String, name: String, value: String) {
        val list = store.getOrPut(host) { mutableListOf() }
        synchronized(list) {
            list.removeAll { it.name == name }
            list.add(
                Cookie.Builder()
                    .hostOnlyDomain(host)
                    .path("/")
                    .name(name)
                    .value(value)
                    .build()
            )
        }
    }
}

sealed class RemoteCallResult<out T> {
    data class Success<T>(val data: T) : RemoteCallResult<T>()
    data class ChallengeRequired(val url: String) : RemoteCallResult<Nothing>()
    data class Error(val message: String) : RemoteCallResult<Nothing>()
}

data class RegisterResponse(
    val userId: String,
    val totalUsers: Int,
    val isBlocked: Boolean,
    val blockReason: String,
    val warningMessage: String,
    val detectedIp: String
)

data class HeartbeatResponse(
    val isBlocked: Boolean,
    val blockReason: String,
    val warningMessage: String,
    val warningAcked: Boolean,
    val appVersion: String
)

data class AdminDashboardPayload(
    val users: List<UserProfileEntity>,
    val blockedIps: List<Pair<String, String>>,
    val chats: List<ChatMessageEntity>,
    val channels: List<ChannelEntity>,
    val appVersion: String
)

class InfinityFreeClient(
    val cookieJar: InMemoryCookieJar = InMemoryCookieJar()
) {
    val httpClient: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .addInterceptor { chain ->
            val req = chain.request().newBuilder()
                .header(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; MarkoKINGTV) AppleWebKit/537.36 Chrome/124.0 Mobile Safari/537.36"
                )
                .header("Accept", "application/json, text/plain, */*")
                .build()
            chain.proceed(req)
        }
        .build()

    private fun isInfinityFreeChallenge(body: String): Boolean {
        return body.contains("aes.js", ignoreCase = true) ||
            body.contains("__test=", ignoreCase = true) ||
            body.contains("This site requires Javascript to work", ignoreCase = true)
    }

    private suspend fun executeJsonGet(url: String): RemoteCallResult<String> = withContext(Dispatchers.IO) {
        try {
            val req = Request.Builder().url(url).get().build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (isInfinityFreeChallenge(body)) {
                    return@withContext RemoteCallResult.ChallengeRequired(url)
                }
                if (!resp.isSuccessful) {
                    return@withContext RemoteCallResult.Error("HTTP ${resp.code}")
                }
                RemoteCallResult.Success(body)
            }
        } catch (e: Exception) {
            RemoteCallResult.Error(e.message ?: "Network error")
        }
    }

    private suspend fun executeJsonPost(
        url: String,
        fields: Map<String, String>
    ): RemoteCallResult<String> = withContext(Dispatchers.IO) {
        try {
            val form = FormBody.Builder().apply {
                fields.forEach { (k, v) -> add(k, v) }
            }.build()
            val req = Request.Builder().url(url).post(form).build()
            httpClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (isInfinityFreeChallenge(body)) {
                    return@withContext RemoteCallResult.ChallengeRequired(url)
                }
                if (!resp.isSuccessful) {
                    return@withContext RemoteCallResult.Error("HTTP ${resp.code}")
                }
                RemoteCallResult.Success(body)
            }
        } catch (e: Exception) {
            RemoteCallResult.Error(e.message ?: "Network error")
        }
    }

    suspend fun fetchChannels(baseUrl: String): RemoteCallResult<List<ChannelEntity>> {
        val api = IpChecker.normalizeApiUrl(baseUrl)
        return when (val res = executeJsonGet("$api?action=get_channels")) {
            is RemoteCallResult.ChallengeRequired -> res
            is RemoteCallResult.Error -> res
            is RemoteCallResult.Success -> {
                try {
                    val arr = JSONArray(res.data)
                    val list = buildList {
                        for (i in 0 until arr.length()) {
                            val obj = arr.getJSONObject(i)
                            add(
                                ChannelEntity(
                                    id = obj.optString("id"),
                                    name = obj.optString("name"),
                                    network = obj.optString("network", "jazz_tv"),
                                    mainCategory = obj.optString("main_category", "others"),
                                    logo = obj.optString("logo"),
                                    baseLink = obj.optString("base_link"),
                                    fastLink = obj.optString("fast_link"),
                                    sortOrder = i + 1
                                )
                            )
                        }
                    }
                    RemoteCallResult.Success(list)
                } catch (e: Exception) {
                    RemoteCallResult.Error("Invalid channels JSON")
                }
            }
        }
    }

    suspend fun registerUser(
        baseUrl: String,
        userId: String,
        username: String,
        whatsapp: String,
        ipAddress: String,
        localIp: String,
        deviceInfo: String,
        network: String
    ): RemoteCallResult<RegisterResponse> {
        val api = IpChecker.normalizeApiUrl(baseUrl)
        val res = executeJsonPost(
            api,
            mapOf(
                "action" to "register_user",
                "userid" to userId,
                "username" to username,
                "wa" to whatsapp,
                "ip" to ipAddress,
                "local_ip" to localIp,
                "device" to deviceInfo,
                "network" to network
            )
        )
        return when (res) {
            is RemoteCallResult.ChallengeRequired -> res
            is RemoteCallResult.Error -> res
            is RemoteCallResult.Success -> {
                try {
                    val obj = JSONObject(res.data)
                    RemoteCallResult.Success(
                        RegisterResponse(
                            userId = obj.optString("userid", userId),
                            totalUsers = obj.optInt("total_users", 1),
                            isBlocked = obj.optBoolean("blocked", false),
                            blockReason = obj.optString("block_reason"),
                            warningMessage = obj.optString("warning_msg"),
                            detectedIp = obj.optString("ip", ipAddress)
                        )
                    )
                } catch (_: Exception) {
                    RemoteCallResult.Error("Invalid register JSON")
                }
            }
        }
    }

    suspend fun sendHeartbeat(
        baseUrl: String,
        userId: String,
        ipAddress: String,
        channelId: String,
        channelName: String,
        watchSecondsDelta: Long,
        network: String,
        deviceInfo: String
    ): RemoteCallResult<HeartbeatResponse> {
        val api = IpChecker.normalizeApiUrl(baseUrl)
        val res = executeJsonPost(
            api,
            mapOf(
                "action" to "heartbeat",
                "userid" to userId,
                "ip" to ipAddress,
                "channel_id" to channelId,
                "channel_name" to channelName,
                "watch_seconds" to watchSecondsDelta.toString(),
                "network" to network,
                "device" to deviceInfo
            )
        )
        return when (res) {
            is RemoteCallResult.ChallengeRequired -> res
            is RemoteCallResult.Error -> res
            is RemoteCallResult.Success -> {
                try {
                    val obj = JSONObject(res.data)
                    RemoteCallResult.Success(
                        HeartbeatResponse(
                            isBlocked = obj.optBoolean("blocked", false),
                            blockReason = obj.optString("block_reason"),
                            warningMessage = obj.optString("warning_msg"),
                            warningAcked = obj.optBoolean("warning_acked", true),
                            appVersion = obj.optString("version", "5.0")
                        )
                    )
                } catch (_: Exception) {
                    RemoteCallResult.Error("Invalid heartbeat JSON")
                }
            }
        }
    }

    suspend fun acknowledgeWarning(baseUrl: String, userId: String): RemoteCallResult<Boolean> {
        val api = IpChecker.normalizeApiUrl(baseUrl)
        return when (val res = executeJsonPost(api, mapOf("action" to "ack_warning", "userid" to userId))) {
            is RemoteCallResult.ChallengeRequired -> res
            is RemoteCallResult.Error -> res
            is RemoteCallResult.Success -> RemoteCallResult.Success(true)
        }
    }

    suspend fun sendChat(
        baseUrl: String,
        userId: String,
        username: String,
        whatsapp: String,
        message: String
    ): RemoteCallResult<Boolean> {
        val api = IpChecker.normalizeApiUrl(baseUrl)
        return when (
            val res = executeJsonPost(
                api,
                mapOf(
                    "action" to "send_chat",
                    "userid" to userId,
                    "username" to username,
                    "wa" to whatsapp,
                    "msg" to message
                )
            )
        ) {
            is RemoteCallResult.ChallengeRequired -> res
            is RemoteCallResult.Error -> res
            is RemoteCallResult.Success -> RemoteCallResult.Success(true)
        }
    }

    suspend fun fetchUserPopups(baseUrl: String, userId: String): RemoteCallResult<List<PopupMessageEntity>> {
        val api = IpChecker.normalizeApiUrl(baseUrl)
        return when (val res = executeJsonGet("$api?action=check_popups&userid=$userId")) {
            is RemoteCallResult.ChallengeRequired -> res
            is RemoteCallResult.Error -> res
            is RemoteCallResult.Success -> {
                try {
                    val arr = JSONObject(res.data).optJSONArray("popups") ?: JSONArray()
                    val list = buildList {
                        for (i in 0 until arr.length()) {
                            val o = arr.getJSONObject(i)
                            add(
                                PopupMessageEntity(
                                    id = o.optLong("id", System.currentTimeMillis()),
                                    targetUserId = o.optString("target", "all"),
                                    title = if (o.optString("target") == "all") "Global Broadcast" else "Admin Message",
                                    message = o.optString("msg"),
                                    mediaUrl = o.optString("media_url"),
                                    mediaType = o.optString("media_type", "none"),
                                    actionLink = o.optString("link"),
                                    isRead = false
                                )
                            )
                        }
                    }
                    RemoteCallResult.Success(list)
                } catch (_: Exception) {
                    RemoteCallResult.Error("Invalid popups JSON")
                }
            }
        }
    }

    suspend fun fetchAdminDashboard(
        baseUrl: String,
        adminPassword: String
    ): RemoteCallResult<AdminDashboardPayload> {
        val api = IpChecker.normalizeApiUrl(baseUrl)
        val res = executeJsonPost(
            api,
            mapOf(
                "action" to "admin_dashboard",
                "admin_pass" to adminPassword
            )
        )
        return when (res) {
            is RemoteCallResult.ChallengeRequired -> res
            is RemoteCallResult.Error -> res
            is RemoteCallResult.Success -> {
                try {
                    val obj = JSONObject(res.data)
                    if (obj.optString("status") == "unauthorized") {
                        return RemoteCallResult.Error("Invalid Admin Password on Server")
                    }
                    val usersArr = obj.optJSONArray("users") ?: JSONArray()
                    val users = buildList {
                        for (i in 0 until usersArr.length()) {
                            val u = usersArr.getJSONObject(i)
                            add(
                                UserProfileEntity(
                                    userId = u.optString("id"),
                                    name = u.optString("name", "Guest"),
                                    whatsapp = u.optString("wa"),
                                    ipAddress = u.optString("ip", "0.0.0.0"),
                                    localIpAddress = u.optString("local_ip", ""),
                                    deviceInfo = u.optString("device", "Web/Mobile"),
                                    networkMode = u.optString("network", "jazz_tv"),
                                    joinDate = u.optString("date"),
                                    lastSeenAt = u.optLong("last_seen_ts", 0L) * 1000L,
                                    currentChannelId = u.optString("current_channel_id"),
                                    currentChannelName = u.optString("current_channel", "Idle"),
                                    totalWatchSeconds = u.optLong("watch_seconds", 0L),
                                    isBlocked = u.optBoolean("blocked", false),
                                    blockReason = u.optString("block_reason"),
                                    warningMessage = u.optString("warning_msg"),
                                    warningAcked = u.optBoolean("warning_acked", true),
                                    isOnline = u.optBoolean("is_online", false)
                                )
                            )
                        }
                    }

                    val blockedArr = obj.optJSONArray("blocked_ips") ?: JSONArray()
                    val blockedIps = buildList {
                        for (i in 0 until blockedArr.length()) {
                            val b = blockedArr.getJSONObject(i)
                            add(b.optString("ip") to b.optString("reason", "Blocked by Admin"))
                        }
                    }

                    val chatsArr = obj.optJSONArray("chats") ?: JSONArray()
                    val chats = buildList {
                        for (i in 0 until chatsArr.length()) {
                            val c = chatsArr.getJSONObject(i)
                            add(
                                ChatMessageEntity(
                                    id = c.optLong("id", i.toLong() + 1),
                                    userId = c.optString("userid"),
                                    userName = c.optString("user"),
                                    whatsapp = c.optString("wa"),
                                    message = c.optString("msg"),
                                    fromAdmin = c.optBoolean("from_admin", false),
                                    readByAdmin = c.optBoolean("read_by_admin", false),
                                    dateLabel = c.optString("date")
                                )
                            )
                        }
                    }

                    val chArr = obj.optJSONArray("channels") ?: JSONArray()
                    val channels = buildList {
                        for (i in 0 until chArr.length()) {
                            val ch = chArr.getJSONObject(i)
                            add(
                                ChannelEntity(
                                    id = ch.optString("id"),
                                    name = ch.optString("name"),
                                    network = ch.optString("network", "jazz_tv"),
                                    mainCategory = ch.optString("main_category", "others"),
                                    logo = ch.optString("logo"),
                                    baseLink = ch.optString("base_link"),
                                    fastLink = ch.optString("fast_link"),
                                    sortOrder = i + 1
                                )
                            )
                        }
                    }

                    RemoteCallResult.Success(
                        AdminDashboardPayload(
                            users = users,
                            blockedIps = blockedIps,
                            chats = chats,
                            channels = channels,
                            appVersion = obj.optString("version", "5.0")
                        )
                    )
                } catch (e: Exception) {
                    RemoteCallResult.Error("Failed to parse dashboard: ${e.message}")
                }
            }
        }
    }

    suspend fun adminPostAction(
        baseUrl: String,
        adminPassword: String,
        action: String,
        params: Map<String, String>
    ): RemoteCallResult<Boolean> {
        val api = IpChecker.normalizeApiUrl(baseUrl)
        val body = params.toMutableMap()
        body["action"] = action
        body["admin_pass"] = adminPassword
        return when (val res = executeJsonPost(api, body)) {
            is RemoteCallResult.ChallengeRequired -> res
            is RemoteCallResult.Error -> res
            is RemoteCallResult.Success -> RemoteCallResult.Success(true)
        }
    }
}
