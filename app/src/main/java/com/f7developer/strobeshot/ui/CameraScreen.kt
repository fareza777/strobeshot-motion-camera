package com.f7developer.strobeshot.ui

import android.Manifest
import android.content.pm.PackageManager
import android.view.HapticFeedbackConstants
import android.view.SoundEffectConstants
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Grid3x3
import androidx.compose.material.icons.filled.HdrAuto
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.f7developer.strobeshot.ui.components.GridOverlay
import com.f7developer.strobeshot.ui.components.LoadingOverlay
import com.f7developer.strobeshot.monetization.SystemActions
import com.f7developer.strobeshot.ui.components.StrobeLogoMark
import com.f7developer.strobeshot.ui.screens.ResultScreen
import com.f7developer.strobeshot.ui.state.CameraParameterUtils
import com.f7developer.strobeshot.ui.state.CapturePhase
import com.f7developer.strobeshot.ui.state.StrobeShotUiState
import com.f7developer.strobeshot.ui.theme.MotionBlue
import com.f7developer.strobeshot.ui.theme.MotionPanel
import com.f7developer.strobeshot.ui.theme.MotionPanelRing
import com.f7developer.strobeshot.ui.theme.MotionPanelText
import com.f7developer.strobeshot.ui.theme.MotionPanelTextMuted
import com.f7developer.strobeshot.viewmodel.AppViewModel
import com.f7developer.strobeshot.viewmodel.StrobeShotViewModel

@Composable
fun CameraScreen(
    viewModel: StrobeShotViewModel,
    appViewModel: AppViewModel,
    onOpenGallery: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val previewBitmap by viewModel.previewBitmap.collectAsStateWithLifecycle()
    val rawFrames by viewModel.rawFrames.collectAsStateWithLifecycle()
    val selectedFrameIndex by viewModel.selectedFrameIndex.collectAsStateWithLifecycle()

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    if (!hasPermission) {
        CameraPermissionScreen(
            onRequest = { permissionLauncher.launch(Manifest.permission.CAMERA) },
            onOpenSettings = { SystemActions.openAppSettings(context) },
        )
        return
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        CameraPreview(
            analyzer = viewModel.frameAnalyzer,
            shutterSpeedNs = state.shutterSpeedNs,
            isoValue = state.isoValue,
            isFlashEnabled = state.isFlashEnabled,
            isFocusLocked = state.isFocusLocked,
            isAwbLocked = state.isAwbLocked,
            isHighFpsVideoMode = state.isHighFpsVideoMode,
            isFrontCamera = state.isFrontCamera,
            onZoomChanged = viewModel::setZoomRatio,
            onCameraReadyChanged = viewModel::setCameraReady,
        )

        if (state.isGridEnabled) GridOverlay()

        CameraHud(
            viewModel = viewModel,
            appViewModel = appViewModel,
            state = state,
            onOpenGallery = onOpenGallery,
            onOpenAchievements = onOpenAchievements,
            onOpenSettings = onOpenSettings,
        )

        if (state.phase == CapturePhase.Processing) LoadingOverlay()

        if (state.phase == CapturePhase.Done) {
            ResultScreen(
                viewModel = viewModel,
                appViewModel = appViewModel,
                state = state,
                compositeBitmap = previewBitmap,
                rawFrames = rawFrames,
                selectedIndex = selectedFrameIndex,
                onRetake = viewModel::resetCapture,
            )
        }
    }
}

@Composable
private fun CameraHud(
    viewModel: StrobeShotViewModel,
    appViewModel: AppViewModel,
    state: StrobeShotUiState,
    onOpenGallery: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val progress by appViewModel.progress.collectAsStateWithLifecycle()
    val haptics by appViewModel.hapticsEnabled.collectAsStateWithLifecycle()
    val tactileSound by appViewModel.tactileSoundEnabled.collectAsStateWithLifecycle()
    val view = LocalView.current

    fun feedback() {
        if (haptics) view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        if (tactileSound) view.playSoundEffect(SoundEffectConstants.CLICK)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StrobeLogoMark(diameter = 34.dp, rotationDegrees = 24f)
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text("STROBESHOT", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.8.sp)
                    Text("MOTION CAMERA", color = Color(0xFF9FB1C8), fontSize = 8.sp, letterSpacing = 1.7.sp)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                HudAction(Icons.Default.PhotoLibrary, "Library", onOpenGallery)
                HudAction(Icons.Default.EmojiEvents, "Rewards", onOpenAchievements)
                HudAction(Icons.Default.Settings, "Settings", onOpenSettings)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CameraToggle(
                icon = Icons.Default.Bolt,
                text = if (state.isHighFpsVideoMode) "High FPS" else "Photo",
                active = state.isHighFpsVideoMode,
                onClick = { feedback(); viewModel.toggleSensorMode() },
            )
            CameraToggle(
                icon = Icons.Default.Cameraswitch,
                text = if (state.isFrontCamera) "Front" else "Back",
                active = state.isFrontCamera,
                onClick = { feedback(); viewModel.toggleFrontCamera() },
            )
            CameraToggle(
                icon = Icons.Default.Grid3x3,
                text = "Grid",
                active = state.isGridEnabled,
                onClick = { feedback(); viewModel.toggleGrid() },
            )
            CameraToggle(
                icon = Icons.Default.HdrAuto,
                text = if (state.isAwbLocked) "WB lock" else "WB auto",
                active = state.isAwbLocked,
                onClick = { feedback(); viewModel.toggleAwbLock() },
            )
            CameraToggle(
                icon = Icons.Default.CenterFocusStrong,
                text = if (state.isFocusLocked) "AF lock" else "AF auto",
                active = state.isFocusLocked,
                onClick = { feedback(); viewModel.toggleFocusLock() },
            )
            CameraToggle(
                icon = if (state.isFlashEnabled) Icons.Default.FlashOn else Icons.Default.FlashOff,
                text = if (state.isFlashEnabled) "Flash on" else "Flash",
                active = state.isFlashEnabled,
                onClick = { feedback(); viewModel.toggleFlash() },
            )
            CreditPill(credits = progress.credits)
        }

        Spacer(modifier = Modifier.weight(1f))

        state.errorMessage?.let { message ->
            Surface(
                color = Color(0xCC401B1B),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
            ) {
                Text(
                    message,
                    color = Color.White,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        }

        CaptureDeck(
            state = state,
            onCapture = { feedback(); viewModel.onCaptureToggle() },
            onTimer = viewModel::setTimer,
            onFrames = viewModel::setCaptureCount,
            onShutter = viewModel::setShutterSpeed,
            onIso = viewModel::setIsoValue,
            onBrightness = viewModel::setBrightnessBoost,
            modifier = Modifier.navigationBarsPadding(),
        )
    }
}

@Composable
private fun HudAction(icon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = Color(0x55202635),
        shape = CircleShape,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color.White,
            modifier = Modifier.padding(8.dp).size(19.dp),
        )
    }
}

@Composable
private fun CreditPill(credits: Int) {
    Surface(
        color = Color(0x66F5A524),
        shape = RoundedCornerShape(15.dp),
    ) {
        Text(
            "$credits CR",
            color = Color(0xFFFFD984),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
        )
    }
}

@Composable
private fun CameraToggle(
    icon: ImageVector,
    text: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    val background by animateColorAsState(if (active) Color(0x552ED3FF) else Color(0x44202635), tween(180), label = "toggleBg")
    val content by animateColorAsState(if (active) Color(0xFF7BE4FF) else Color(0xFFC6CEDC), tween(180), label = "toggleColor")
    Surface(
        onClick = onClick,
        color = background,
        shape = RoundedCornerShape(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
        ) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(15.dp))
            Text(text, color = content, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun CaptureDeck(
    state: StrobeShotUiState,
    onCapture: () -> Unit,
    onTimer: (Int) -> Unit,
    onFrames: (Int) -> Unit,
    onShutter: (Long) -> Unit,
    onIso: (Int) -> Unit,
    onBrightness: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    var timerDialog by remember { mutableStateOf(false) }
    var frameDialog by remember { mutableStateOf(false) }
    val isIdle = state.phase == CapturePhase.Idle

    Surface(
        color = MotionPanel.copy(alpha = 0.94f),
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        tonalElevation = 8.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(width = 42.dp, height = 4.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MotionPanelRing),
            )
            Spacer(modifier = Modifier.height(9.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ValueChip("${state.timerSeconds}s", "Timer", isIdle) { timerDialog = true }
                CaptureButton(
                    recording = state.phase == CapturePhase.Recording,
                    progress = if (state.captureCount > 0) state.framesCaptured.toFloat() / state.captureCount else 0f,
                    enabled = (isIdle && state.isCameraReady) || state.phase == CapturePhase.Recording,
                    onClick = onCapture,
                )
                ValueChip("${state.captureCount}", "Frames", isIdle) { frameDialog = true }
            }

            Text(
                text = when (state.phase) {
                    CapturePhase.Idle -> if (state.isCameraReady) "Tap the aperture to begin" else "Preparing camera..."
                    CapturePhase.Recording -> "Capturing ${state.framesCaptured}/${state.captureCount}"
                    CapturePhase.Processing -> "Compositing"
                    CapturePhase.Done -> "Complete"
                },
                color = MotionPanelTextMuted,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 4.dp),
            )

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .clickable(enabled = isIdle) { expanded = !expanded }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    tint = MotionBlue,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    if (expanded) "Hide pro optics" else "Pro optics",
                    color = MotionBlue,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                )
            }

            if (expanded) {
                Spacer(modifier = Modifier.height(5.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PresetGroup("Timer", listOf(1, 2, 5), state.timerSeconds, "s", isIdle, onTimer, Modifier.weight(1f)) { timerDialog = true }
                    PresetGroup("Frames", listOf(5, 15, 25), state.captureCount, "", isIdle, onFrames, Modifier.weight(1f)) { frameDialog = true }
                }
                CompactSlider(
                    label = "Shutter",
                    value = CameraParameterUtils.getShutterLabel(state.shutterSpeedNs),
                    progress = CameraParameterUtils.shutterNsToProgress(state.shutterSpeedNs),
                    enabled = isIdle,
                ) { onShutter(CameraParameterUtils.shutterProgressToNs(it)) }
                CompactSlider(
                    label = "ISO",
                    value = CameraParameterUtils.getIsoLabel(state.isoValue),
                    progress = CameraParameterUtils.isoValueToProgress(state.isoValue),
                    enabled = isIdle,
                ) { onIso(CameraParameterUtils.isoProgressToActualIso(it)) }
                CompactSlider(
                    label = "Output gain",
                    value = CameraParameterUtils.getBrightnessLabel(state.brightnessBoost),
                    progress = (state.brightnessBoost - 1f) / 3f,
                    enabled = isIdle,
                ) { onBrightness(1f + it * 3f) }
            }
        }
    }

    if (timerDialog) {
        NumberInputDialog(
            title = "Timer duration",
            initialValue = state.timerSeconds,
            range = 1..60,
            suffix = "seconds",
            onDismiss = { timerDialog = false },
            onConfirm = { onTimer(it); timerDialog = false },
        )
    }
    if (frameDialog) {
        NumberInputDialog(
            title = "Frame count",
            initialValue = state.captureCount,
            range = 2..30,
            suffix = "frames",
            onDismiss = { frameDialog = false },
            onConfirm = { onFrames(it); frameDialog = false },
        )
    }
}

@Composable
private fun ValueChip(value: String, label: String, enabled: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            onClick = onClick,
            enabled = enabled,
            color = Color(0x332ED3FF),
            shape = RoundedCornerShape(16.dp),
        ) {
            Text(
                value,
                color = MotionBlue,
                fontSize = 16.sp,
                fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.padding(horizontal = 15.dp, vertical = 8.dp),
            )
        }
        Text(label, color = MotionPanelTextMuted, fontSize = 9.sp, modifier = Modifier.padding(top = 3.dp))
    }
}

@Composable
private fun PresetGroup(
    label: String,
    values: List<Int>,
    selected: Int,
    suffix: String,
    enabled: Boolean,
    onSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
    onCustom: () -> Unit,
) {
    Column(modifier = modifier) {
        Text(label, color = MotionPanelTextMuted, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 4.dp)) {
            values.forEach { value ->
                val active = value == selected
                Text(
                    "$value$suffix",
                    color = if (active) MotionBlue else MotionPanelText,
                    fontSize = 11.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) Color(0x332ED3FF) else Color(0x22FFFFFF))
                        .clickable(enabled = enabled) { onSelected(value) }
                        .padding(horizontal = 6.dp, vertical = 3.dp),
                )
            }
            Text(
                if (selected !in values) "$selected$suffix" else "Custom",
                color = if (selected !in values) MotionBlue else MotionPanelTextMuted,
                fontSize = 11.sp,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (selected !in values) Color(0x332ED3FF) else Color(0x11FFFFFF))
                    .clickable(enabled = enabled) { onCustom() }
                    .padding(horizontal = 6.dp, vertical = 3.dp),
            )
        }
    }
}

@Composable
private fun CompactSlider(
    label: String,
    value: String,
    progress: Float,
    enabled: Boolean,
    onProgress: (Float) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = MotionPanelTextMuted, fontSize = 9.sp, fontWeight = FontWeight.SemiBold)
            Text(value, color = MotionBlue, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = progress.coerceIn(0f, 1f),
            onValueChange = onProgress,
            enabled = enabled,
            colors = SliderDefaults.colors(
                thumbColor = MotionBlue,
                activeTrackColor = MotionBlue,
                inactiveTrackColor = MotionPanelRing,
            ),
            modifier = Modifier.fillMaxWidth().height(22.dp),
        )
    }
}

@Composable
private fun CaptureButton(
    recording: Boolean,
    progress: Float,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.91f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "captureScale",
    )
    val animatedProgress by animateFloatAsState(progress, tween(160), label = "captureProgress")

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(76.dp)
            .semantics {
                contentDescription = if (recording) "Stop motion capture" else "Start motion capture"
            }
            .clickable(enabled = enabled) {
                pressed = true
                onClick()
                pressed = false
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stroke = 3.dp.toPx()
            val outerRadius = (size.minDimension - stroke) / 2f
            drawCircle(
                brush = Brush.sweepGradient(listOf(Color(0xFF2ED3FF), Color(0xFFF5A524), Color(0xFF2ED3FF))),
                radius = outerRadius,
                alpha = if (recording) 0.9f else 0.42f,
                style = Stroke(width = stroke, cap = StrokeCap.Round),
            )
            if (recording) {
                drawArc(
                    color = Color(0xFFF5A524),
                    startAngle = -90f,
                    sweepAngle = animatedProgress.coerceIn(0f, 1f) * 360f,
                    useCenter = false,
                    style = Stroke(width = stroke * 1.5f, cap = StrokeCap.Round),
                )
            }
            drawCircle(
                color = if (recording) Color(0xFF2ED3FF) else Color(0xFFF4F7FA),
                radius = outerRadius * 0.67f * scale,
            )
            drawCircle(
                color = Color(0xFF121826),
                radius = outerRadius * 0.39f * scale,
            )
            drawCircle(
                color = if (recording) Color(0xFFF5A524) else Color(0xFF2ED3FF),
                radius = outerRadius * 0.12f * scale,
            )
        }
    }
}

@Composable
private fun NumberInputDialog(
    title: String,
    initialValue: Int,
    range: IntRange,
    suffix: String,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit,
) {
    var value by remember { mutableStateOf(initialValue.toString()) }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it.filter(Char::isDigit); error = null },
                    label = { Text("${range.first}–${range.last} $suffix") },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val parsed = value.toIntOrNull()
                if (parsed != null && parsed in range) onConfirm(parsed) else error = "Enter ${range.first}–${range.last}."
            }) { Text("Set") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun CameraPermissionScreen(onRequest: () -> Unit, onOpenSettings: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF07060C))
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 28.dp),
        ) {
            StrobeLogoMark(diameter = 108.dp, rotationDegrees = 20f)
            Spacer(modifier = Modifier.height(22.dp))
            Text(
                "Camera access required",
                color = Color.White,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                "StrobeShot needs direct camera access to capture high-speed motion frames. Frames are processed locally on this device and are never uploaded to a cloud service.",
                color = Color(0xFFB7C1D2),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Justify,
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onRequest) { Text("Allow camera") }
            Spacer(modifier = Modifier.height(10.dp))
            TextButton(onClick = onOpenSettings) { Text("Open system settings") }
        }
    }
}
