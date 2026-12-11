package com.f7developer.strobeshot.ui

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.core.view.WindowCompat
import com.f7developer.strobeshot.data.ThemeMode
import com.f7developer.strobeshot.ui.navigation.AppDestination
import com.f7developer.strobeshot.ui.screens.AboutScreen
import com.f7developer.strobeshot.ui.screens.AchievementsScreen
import com.f7developer.strobeshot.ui.screens.GalleryScreen
import com.f7developer.strobeshot.ui.screens.OnboardingScreen
import com.f7developer.strobeshot.ui.screens.SettingsScreen
import com.f7developer.strobeshot.ui.screens.SplashSequence
import com.f7developer.strobeshot.viewmodel.AppViewModel
import com.f7developer.strobeshot.viewmodel.StrobeShotViewModel

@Composable
fun StrobeShotApp(
    appViewModel: AppViewModel,
    cameraViewModel: StrobeShotViewModel,
) {
    val onboardingComplete by appViewModel.onboardingComplete.collectAsStateWithLifecycle()
    var splashComplete by rememberSaveable { mutableStateOf(false) }
    var destination by rememberSaveable { mutableStateOf(AppDestination.Camera) }
    val snackbarHostState = remember { SnackbarHostState() }
    val themeMode by appViewModel.themeMode.collectAsStateWithLifecycle()
    val systemDark = isSystemInDarkTheme()
    val view = LocalView.current
    val context = LocalContext.current

    LaunchedEffect(destination, themeMode, systemDark, splashComplete, onboardingComplete) {
        val appDark = when (themeMode) {
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
            ThemeMode.SYSTEM -> systemDark
        }
        val darkSurface = !splashComplete || !onboardingComplete || destination == AppDestination.Camera || appDark
        val window = (context as? Activity)?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !darkSurface
            controller.isAppearanceLightNavigationBars = !darkSurface
        }
    }


    BackHandler(enabled = splashComplete && onboardingComplete && destination != AppDestination.Camera) {
        destination = if (destination == AppDestination.About) AppDestination.Settings else AppDestination.Camera
    }

    LaunchedEffect(cameraViewModel, appViewModel) {
        cameraViewModel.onSequenceCompleted = { manualControls ->
            appViewModel.recordCapture(manualControls)
        }
    }

    LaunchedEffect(appViewModel) {
        appViewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding(),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { _ ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
        ) {
            when {
                !splashComplete -> SplashSequence(onComplete = { splashComplete = true })
                !onboardingComplete -> OnboardingScreen(onFinish = appViewModel::completeOnboarding)
                else -> when (destination) {
                    AppDestination.Camera -> CameraScreen(
                        viewModel = cameraViewModel,
                        appViewModel = appViewModel,
                        onOpenGallery = { destination = AppDestination.Gallery },
                        onOpenAchievements = { destination = AppDestination.Achievements },
                        onOpenSettings = { destination = AppDestination.Settings },
                    )
                    AppDestination.Gallery -> GalleryScreen(
                        appViewModel = appViewModel,
                        onBack = { destination = AppDestination.Camera },
                    )
                    AppDestination.Achievements -> AchievementsScreen(
                        appViewModel = appViewModel,
                        onBack = { destination = AppDestination.Camera },
                    )
                    AppDestination.Settings -> SettingsScreen(
                        appViewModel = appViewModel,
                        onBack = { destination = AppDestination.Camera },
                        onOpenAbout = { destination = AppDestination.About },
                    )
                    AppDestination.About -> AboutScreen(
                        appViewModel = appViewModel,
                        onBack = { destination = AppDestination.Settings },
                    )
                }
            }

            if (splashComplete && onboardingComplete) {
                AppBottomNavigation(
                    visible = destination != AppDestination.Camera,
                    current = destination,
                    onSelect = { destination = it },
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
}
