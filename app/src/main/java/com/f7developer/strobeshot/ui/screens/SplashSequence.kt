package com.f7developer.strobeshot.ui.screens

import android.net.Uri
import android.widget.VideoView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.f7developer.strobeshot.R
import com.f7developer.strobeshot.ui.components.StrobeLogoMark
import com.f7developer.strobeshot.ui.theme.StrobeNight
import kotlinx.coroutines.delay

/** Two-stage startup identity: StrobeShot product splash followed by the official silent F7 ident. */
@Composable
fun SplashSequence(onComplete: () -> Unit) {
    var stage by remember { mutableIntStateOf(0) }
    when (stage) {
        0 -> ProductSplash(onFinished = { stage = 1 })
        else -> F7VideoSplash(onFinished = onComplete)
    }
}

@Composable
private fun ProductSplash(onFinished: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "splash")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing)),
        label = "rotation",
    )

    LaunchedEffect(Unit) {
        delay(1150)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StrobeNight),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            StrobeLogoMark(diameter = 128.dp, rotationDegrees = rotation)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "STROBESHOT",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 5.sp,
                )
                Text(
                    text = "MOTION CAMERA",
                    color = Color(0xFF9FB1C8),
                    style = MaterialTheme.typography.labelLarge,
                    letterSpacing = 4.sp,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 5.dp),
                )
            }
        }
    }
}

@Composable
private fun F7VideoSplash(onFinished: () -> Unit) {
    var finished by remember { mutableStateOf(false) }
    val finishOnce = {
        if (!finished) {
            finished = true
            onFinished()
        }
    }

    LaunchedEffect(Unit) {
        delay(5000)
        finishOnce()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StrobeNight)
            .clickable(onClick = finishOnce),
    ) {
        AndroidView(
            factory = { context ->
                VideoView(context).apply {
                    setVideoURI(Uri.parse("android.resource://${context.packageName}/${R.raw.f7_splash}"))
                    setOnPreparedListener { player ->
                        player.setVolume(0f, 0f)
                        player.isLooping = false
                        start()
                    }
                    setOnCompletionListener { finishOnce() }
                    setOnErrorListener { _, _, _ ->
                        finishOnce()
                        true
                    }
                }
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}
