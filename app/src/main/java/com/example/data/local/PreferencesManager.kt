package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "markoking_prefs")

const val DEFAULT_INFINITYFREE_URL = "https://markoking.free.nf"

data class UserSettings(
    val serverUrl: String = DEFAULT_INFINITYFREE_URL,
    val networkMode: String = "", // "" until chosen, then "jazz_tv" or "zong_tv"
    val isDarkTheme: Boolean = true,
    val activeUserId: String = "",
    val appVersion: String = "5.0",
    val qualityMode: String = "Auto",
    val aspectMode: String = "FIT",
    val adminPassword: String = "na0314",
    val welcomeShown: Boolean = false
)

class PreferencesManager(private val context: Context) {
    private object Keys {
        val SERVER_URL = stringPreferencesKey("server_url")
        val NETWORK_MODE = stringPreferencesKey("network_mode")
        val IS_DARK_THEME = booleanPreferencesKey("is_dark_theme")
        val ACTIVE_USER_ID = stringPreferencesKey("active_user_id")
        val APP_VERSION = stringPreferencesKey("app_version")
        val QUALITY_MODE = stringPreferencesKey("quality_mode")
        val ASPECT_MODE = stringPreferencesKey("aspect_mode")
        val ADMIN_PASSWORD = stringPreferencesKey("admin_password")
        val WELCOME_SHOWN = booleanPreferencesKey("welcome_shown")
    }

    val settingsFlow: Flow<UserSettings> = context.dataStore.data.map { prefs ->
        UserSettings(
            serverUrl = prefs[Keys.SERVER_URL] ?: DEFAULT_INFINITYFREE_URL,
            networkMode = prefs[Keys.NETWORK_MODE] ?: "",
            isDarkTheme = prefs[Keys.IS_DARK_THEME] ?: true,
            activeUserId = prefs[Keys.ACTIVE_USER_ID] ?: "",
            appVersion = prefs[Keys.APP_VERSION] ?: "5.0",
            qualityMode = (prefs[Keys.QUALITY_MODE] ?: "Auto").let { if (it.equals("Fast Mode", ignoreCase = true)) "Auto" else it },
            aspectMode = prefs[Keys.ASPECT_MODE] ?: "FIT",
            adminPassword = prefs[Keys.ADMIN_PASSWORD] ?: "na0314",
            welcomeShown = prefs[Keys.WELCOME_SHOWN] ?: false
        )
    }

    suspend fun setServerUrl(url: String) {
        context.dataStore.edit { it[Keys.SERVER_URL] = url.trim().trimEnd('/') }
    }

    suspend fun setNetworkMode(network: String) {
        context.dataStore.edit { it[Keys.NETWORK_MODE] = network }
    }

    suspend fun setDarkTheme(dark: Boolean) {
        context.dataStore.edit { it[Keys.IS_DARK_THEME] = dark }
    }

    suspend fun setActiveUserId(userId: String) {
        context.dataStore.edit { it[Keys.ACTIVE_USER_ID] = userId }
    }

    suspend fun setAppVersion(version: String) {
        context.dataStore.edit { it[Keys.APP_VERSION] = version }
    }

    suspend fun setQualityMode(quality: String) {
        context.dataStore.edit { it[Keys.QUALITY_MODE] = quality }
    }

    suspend fun setAspectMode(mode: String) {
        context.dataStore.edit { it[Keys.ASPECT_MODE] = mode }
    }

    suspend fun setAdminPassword(pass: String) {
        context.dataStore.edit { it[Keys.ADMIN_PASSWORD] = pass }
    }

    suspend fun setWelcomeShown(shown: Boolean) {
        context.dataStore.edit { it[Keys.WELCOME_SHOWN] = shown }
    }
}
