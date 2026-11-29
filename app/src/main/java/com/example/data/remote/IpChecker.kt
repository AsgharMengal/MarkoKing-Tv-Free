package com.example.data.remote

import android.os.Build
import com.example.data.model.IpInspectionResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.net.Inet4Address
import java.net.NetworkInterface
import java.util.concurrent.TimeUnit

class IpChecker(private val httpClient: OkHttpClient) {

    fun getDeviceInfo(): String {
        val manu = Build.MANUFACTURER.replaceFirstChar { it.uppercase() }
        val model = Build.MODEL
        val androidVer = Build.VERSION.RELEASE
        return "$manu $model (Android $androidVer)"
    }

    fun getLocalIpv4(): String {
        return try {
            val interfaces = NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
            for (intf in interfaces) {
                if (!intf.isUp || intf.isLoopback) continue
                val addrs = intf.inetAddresses.toList()
                for (addr in addrs) {
                    if (!addr.isLoopbackAddress && addr is Inet4Address) {
                        val host = addr.hostAddress
                        if (!host.isNullOrBlank()) return host
                    }
                }
            }
            "127.0.0.1"
        } catch (_: Exception) {
            "127.0.0.1"
        }
    }

    suspend fun inspectIp(serverBaseUrl: String = ""): IpInspectionResult = withContext(Dispatchers.IO) {
        val localIp = getLocalIpv4()
        val deviceInfo = getDeviceInfo()
        val quickClient = httpClient.newBuilder()
            .connectTimeout(3, TimeUnit.SECONDS)
            .readTimeout(3, TimeUnit.SECONDS)
            .build()

        // 1. Prefer InfinityFree server's own IP endpoint if configured
        if (serverBaseUrl.isNotBlank()) {
            try {
                val apiUrl = normalizeApiUrl(serverBaseUrl) + "?action=get_ip"
                val req = Request.Builder().url(apiUrl).get().build()
                quickClient.newCall(req).execute().use { resp ->
                    val body = resp.body?.string().orEmpty()
                    if (resp.isSuccessful && body.trimStart().startsWith("{")) {
                        val json = JSONObject(body)
                        val ip = json.optString("ip").ifBlank { localIp }
                        return@withContext IpInspectionResult(
                            publicIp = ip,
                            localIp = localIp,
                            deviceInfo = deviceInfo,
                            isReachable = true
                        )
                    }
                }
            } catch (_: Exception) {
                // Fallback to ipify
            }
        }

        // 2. Fallback to public IPv4 lookup
        try {
            val req = Request.Builder()
                .url("https://api.ipify.org?format=json")
                .get()
                .build()
            quickClient.newCall(req).execute().use { resp ->
                val body = resp.body?.string().orEmpty()
                if (resp.isSuccessful && body.trimStart().startsWith("{")) {
                    val ip = JSONObject(body).optString("ip").ifBlank { localIp }
                    return@withContext IpInspectionResult(
                        publicIp = ip,
                        localIp = localIp,
                        deviceInfo = deviceInfo,
                        isReachable = true
                    )
                }
            }
        } catch (_: Exception) {
            // Offline or sandboxed
        }

        IpInspectionResult(
            publicIp = localIp,
            localIp = localIp,
            deviceInfo = deviceInfo,
            isReachable = false
        )
    }

    companion object {
        fun normalizeApiUrl(baseUrl: String): String {
            val trimmed = baseUrl.trim().trimEnd('/')
            return if (trimmed.endsWith(".php", ignoreCase = true)) trimmed else "$trimmed/api.php"
        }
    }
}
