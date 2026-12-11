package com.f7developer.strobeshot.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.f7developer.strobeshot.ui.components.StrobeLogoMark

private data class OnboardingPage(
    val title: String,
    val body: String,
    val visual: Int,
)

private val pages = listOf(
    OnboardingPage(
        "Freeze motion in layers",
        "Hold the camera steady, start a timed burst, and StrobeShot aligns the background before layering each moving pose into one sharp stroboscopic photograph. Everything runs on-device, with no cloud processing and no account requirement.",
        0,
    ),
    OnboardingPage(
        "Shape light like a pro",
        "Use manual shutter speed, ISO, brightness gain, focus lock, white balance lock, flash, zoom, and a precision grid. Fast shutter settings freeze action, while stabilization reduces handheld jitter across the sequence.",
        1,
    ),
    OnboardingPage(
        "Finish and share instantly",
        "Inspect every frame as a flipbook, tune motion sensitivity and fade style, then save a high-quality PNG or export an animated GIF and MP4 flipbook for sharing. Daily rewards and achievements are deterministic and never random.",
        2,
    ),
)

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    var page by remember { mutableIntStateOf(0) }
    val current = pages[page]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.36f),
                    )
                )
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onFinish) { Text("Skip") }
            }

            Spacer(modifier = Modifier.height(8.dp))

            AnimatedContent(
                targetState = current,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                label = "onboarding",
            ) { item ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    OnboardingVisual(item.visual)
                    Spacer(modifier = Modifier.height(28.dp))
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = item.body,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Justify,
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pages.forEachIndexed { index, _ ->
                    Box(
                        modifier = Modifier
                            .size(if (index == page) 10.dp else 7.dp)
                            .background(
                                if (index == page) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                CircleShape,
                            ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (page > 0) {
                    TextButton(onClick = { page-- }) { Text("Back") }
                } else {
                    Spacer(modifier = Modifier.width(72.dp))
                }
                Button(
                    onClick = {
                        if (page == pages.lastIndex) onFinish() else page++
                    },
                    shape = RoundedCornerShape(18.dp),
                ) {
                    Text(if (page == pages.lastIndex) "Start creating" else "Next")
                }
            }
        }
    }
}

@Composable
private fun OnboardingVisual(type: Int) {
    Surface(
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 12.dp,
        modifier = Modifier.size(width = 250.dp, height = 210.dp),
    ) {
        when (type) {
            0 -> Box(contentAlignment = Alignment.Center) { StrobeLogoMark(diameter = 128.dp, rotationDegrees = 18f) }
            1 -> OpticsVisual()
            else -> SequenceVisual()
        }
    }
}

@Composable
private fun OpticsVisual() {
    Canvas(modifier = Modifier.fillMaxSize().padding(26.dp)) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = Color(0xFF151B27),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(28f, 28f),
            style = Stroke(width = 3.dp.toPx()),
        )
        drawCircle(Color(0xFF2ED3FF), radius = w * 0.11f, center = Offset(w * 0.28f, h * 0.34f))
        drawCircle(Color(0xFF151B27), radius = w * 0.075f, center = Offset(w * 0.28f, h * 0.34f))
        for (i in 0 until 3) {
            val y = h * (0.58f + i * 0.13f)
            drawLine(Color(0xFF8995A8), Offset(w * 0.18f, y), Offset(w * 0.82f, y), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
            drawCircle(if (i == 1) Color(0xFFF5A524) else Color(0xFF2ED3FF), radius = 5.dp.toPx(), center = Offset(w * (0.28f + i * 0.18f), y))
        }
    }
}

@Composable
private fun SequenceVisual() {
    Canvas(modifier = Modifier.fillMaxSize().padding(24.dp)) {
        val w = size.width
        val h = size.height
        for (i in 0 until 4) {
            val left = w * (0.10f + i * 0.09f)
            val top = h * (0.16f + i * 0.055f)
            drawRoundRect(
                color = if (i == 3) Color(0xFF2ED3FF) else Color(0xFF8E9AAD).copy(alpha = 0.55f + i * 0.1f),
                topLeft = Offset(left, top),
                size = androidx.compose.ui.geometry.Size(w * 0.55f, h * 0.54f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(18f, 18f),
                style = Stroke(width = 2.5.dp.toPx()),
            )
        }
        drawLine(Color(0xFFF5A524), Offset(w * 0.18f, h * 0.82f), Offset(w * 0.82f, h * 0.82f), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(Color(0xFFF5A524), radius = 6.dp.toPx(), center = Offset(w * 0.76f, h * 0.82f))
    }
}
