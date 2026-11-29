package com.example

import android.app.PictureInPictureParams
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.MarkoKingTheme
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.TvViewModel

object Routes {
    const val HOME = "home"
    const val ADMIN = "admin"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as MarkoKingApplication

        setContent {
            val tvViewModel: TvViewModel = viewModel(factory = TvViewModel.Factory(app.repository))
            val adminViewModel: AdminViewModel = viewModel(factory = AdminViewModel.Factory(app.repository))
            val tvState by tvViewModel.uiState.collectAsStateWithLifecycle()
            val adminState by adminViewModel.uiState.collectAsStateWithLifecycle()

            val navController = rememberNavController()

            MarkoKingTheme(
                darkTheme = tvState.settings.isDarkTheme,
                networkMode = tvState.settings.networkMode.ifBlank { "jazz_tv" }
            ) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME
                    ) {
                        composable(Routes.HOME) {
                            HomeScreen(
                                uiState = tvState,
                                viewModel = tvViewModel,
                                cookieJar = app.infinityFreeClient.cookieJar,
                                onOpenAdminPanel = { navController.navigate(Routes.ADMIN) },
                                onEnterPip = { enterPipIfSupported() }
                            )
                        }
                        composable(Routes.ADMIN) {
                            AdminScreen(
                                uiState = adminState,
                                viewModel = adminViewModel,
                                cookieJar = app.infinityFreeClient.cookieJar,
                                onBackToTv = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }

    private fun enterPipIfSupported() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            runCatching { enterPictureInPictureMode(params) }
        }
    }
}
