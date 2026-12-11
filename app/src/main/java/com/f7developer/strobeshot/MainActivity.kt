package com.f7developer.strobeshot

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.f7developer.strobeshot.ui.StrobeShotApp
import com.f7developer.strobeshot.ui.theme.StrobeShotTheme
import com.f7developer.strobeshot.viewmodel.AppViewModel
import com.f7developer.strobeshot.viewmodel.StrobeShotViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            val appViewModel: AppViewModel = viewModel()
            val cameraViewModel: StrobeShotViewModel = viewModel()
            val themeMode by appViewModel.themeMode.collectAsStateWithLifecycle()

            StrobeShotTheme(themeMode = themeMode) {
                StrobeShotApp(
                    appViewModel = appViewModel,
                    cameraViewModel = cameraViewModel,
                )
            }
        }
    }

}
