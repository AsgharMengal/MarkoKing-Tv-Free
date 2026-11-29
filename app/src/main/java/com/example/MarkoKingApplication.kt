package com.example

import android.app.Application
import com.example.data.local.AppDatabase
import com.example.data.local.PreferencesManager
import com.example.data.remote.InfinityFreeClient
import com.example.data.remote.IpChecker
import com.example.data.repository.MarkoKingRepository

class MarkoKingApplication : Application() {
    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }
    val preferencesManager: PreferencesManager by lazy { PreferencesManager(this) }
    val infinityFreeClient: InfinityFreeClient by lazy { InfinityFreeClient() }
    val ipChecker: IpChecker by lazy { IpChecker(infinityFreeClient.httpClient) }
    val repository: MarkoKingRepository by lazy {
        MarkoKingRepository(
            db = database,
            prefs = preferencesManager,
            remote = infinityFreeClient,
            ipChecker = ipChecker
        )
    }
}
