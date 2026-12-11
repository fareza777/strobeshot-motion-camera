package com.f7developer.strobeshot.ui.screens

import android.app.Activity
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Photo
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.f7developer.strobeshot.data.SavedCreation
import com.f7developer.strobeshot.engine.EngineFadeEffect
import com.f7developer.strobeshot.monetization.SystemActions
import com.f7developer.strobeshot.ui.state.StrobeShotUiState
import com.f7developer.strobeshot.viewmodel.AppViewModel
import com.f7developer.strobeshot.viewmodel.StrobeShotViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Composable
fun ResultScreen(
    viewModel: StrobeShotViewModel,
    appViewModel: AppViewModel,
    state: StrobeShotUiState,
    compositeBitmap: Bitmap?,
    rawFrames: List<Bitmap>,
    selectedIndex: Int,
    onRetake: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val scope = rememberCoroutineScope()
    val busyOperation by appViewModel.busyOperation.collectAsStateWithLifecycle()
    val saveMutex = remember { Mutex() }
    var savedCreation by remember(compositeBitmap) { mutableStateOf<SavedCreation?>(null) }

    suspend fun ensureSaved(): SavedCreation? = saveMutex.withLock {
        savedCreation?.let { return@withLock it }
        val bitmap = compositeBitmap ?: return@withLock null
        val creation = appViewModel.saveComposite(bitmap, rawFrames.size)
        savedCreation = creation
        if (creation != null && activity != null) appViewModel.maybeShowInterstitial(activity)
        creation
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF07060C)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        "Sequence complete",
                        color = Color.White,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        "${rawFrames.size} aligned frames • ${state.timerSeconds}s burst",
                        color = Color(0xFFA9B3C2),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                IconButton(
                    onClick = onRetake,
                    enabled = busyOperation == null,
                    modifier = Modifier.background(Color(0x22FFFFFF), CircleShape),
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Retake", tint = Color.White)
                }
            }

            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color(0xFF111622),
                tonalElevation = 6.dp,
                shadowElevation = 16.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    if (compositeBitmap != null) {
                        Image(
                            bitmap = compositeBitmap.asImageBitmap(),
                            contentDescription = "Stroboscopic composite",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(compositeBitmap.width.toFloat() / compositeBitmap.height.toFloat())
                                .clip(RoundedCornerShape(28.dp)),
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp),
                            contentAlignment = Alignment.Center,
                        ) { CircularProgressIndicator() }
                    }
                    if (state.isReprocessing || busyOperation != null) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(Color.Black.copy(alpha = 0.42f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = Color(0xFF2ED3FF))
                                Text(
                                    busyOperation ?: "Reprocessing composite",
                                    color = Color.White,
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.padding(top = 10.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (rawFrames.isNotEmpty()) {
                Text(
                    "Flipbook frames",
                    color = Color.White,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    itemsIndexed(rawFrames) { index, frame ->
                        val selected = index == selectedIndex
                        Image(
                            bitmap = frame.asImageBitmap(),
                            contentDescription = "Frame ${index + 1}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 82.dp, height = 62.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) Color(0xFF2ED3FF) else Color(0xFF384155),
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .clickable { viewModel.selectRawFrame(index) },
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color(0xFF121826),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Composite tuning",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EngineFadeEffect.entries.forEach { effect ->
                            FilterChip(
                                selected = state.fadeEffect == effect,
                                onClick = { viewModel.setFadeEffect(effect) },
                                label = {
                                    Text(
                                        when (effect) {
                                            EngineFadeEffect.UNIFORM -> "Uniform"
                                            EngineFadeEffect.FADE_OUT -> "Fade out"
                                            EngineFadeEffect.FADE_IN -> "Fade in"
                                        }
                                    )
                                },
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Motion sensitivity",
                            color = Color(0xFFA9B3C2),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Text(
                            state.motionSensitivity.toString(),
                            color = Color(0xFF2ED3FF),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    Slider(
                        value = state.motionSensitivity / 120f,
                        onValueChange = { viewModel.setMotionSensitivity((it * 120f).toInt().coerceIn(10, 120)) },
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = {
                            scope.launch { ensureSaved() }
                        },
                        enabled = busyOperation == null,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(7.dp))
                        Text(if (savedCreation == null) "Save PNG" else "Saved")
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val creation = ensureSaved() ?: return@launch
                                val file = appViewModel.creationRepository.compositeFile(creation)
                                val uri = appViewModel.creationRepository.shareUri(file)
                                SystemActions.shareFile(context, uri, "image/png", "Share stroboscopic photo")
                                appViewModel.recordShare()
                            }
                        },
                        enabled = busyOperation == null,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null)
                        Spacer(modifier = Modifier.width(7.dp))
                        Text("Share")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(9.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val creation = ensureSaved()
                                appViewModel.exportGif(rawFrames, creation?.id)
                                if (activity != null) appViewModel.maybeShowInterstitial(activity)
                            }
                        },
                        enabled = busyOperation == null && rawFrames.size >= 2,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.Photo, contentDescription = null)
                        Spacer(modifier = Modifier.width(7.dp))
                        Text("GIF")
                    }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val creation = ensureSaved()
                                appViewModel.exportMp4(rawFrames, creation?.id)
                                if (activity != null) appViewModel.maybeShowInterstitial(activity)
                            }
                        },
                        enabled = busyOperation == null && rawFrames.size >= 2,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(Icons.Default.Movie, contentDescription = null)
                        Spacer(modifier = Modifier.width(7.dp))
                        Text("MP4")
                    }
                }
                TextButtonLike(
                    text = "Capture another sequence",
                    onClick = onRetake,
                    enabled = busyOperation == null,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun TextButtonLike(text: String, onClick: () -> Unit, enabled: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0x332ED3FF), Color(0x33F5A524)),
                )
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 13.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Color.White, style = MaterialTheme.typography.labelLarge)
    }
}
