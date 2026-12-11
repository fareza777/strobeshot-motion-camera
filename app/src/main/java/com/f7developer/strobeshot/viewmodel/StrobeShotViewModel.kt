package com.f7developer.strobeshot.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.os.SystemClock
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.f7developer.strobeshot.capture.FrameAnalyzer
import com.f7developer.strobeshot.data.PreferencesRepository
import com.f7developer.strobeshot.engine.EngineConfig
import com.f7developer.strobeshot.engine.EngineFadeEffect
import com.f7developer.strobeshot.engine.MotionEngine
import com.f7developer.strobeshot.engine.MotionEngineFactory
import com.f7developer.strobeshot.ui.state.CapturePhase
import com.f7developer.strobeshot.ui.state.StrobeShotUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

/** Camera capture, frame ownership, and stroboscopic processing state. */
class StrobeShotViewModel @JvmOverloads constructor(
    application: Application,
    private val engine: MotionEngine = MotionEngineFactory.create(),
) : AndroidViewModel(application) {

    private val prefsRepo = PreferencesRepository(application)

    private val _uiState = MutableStateFlow(loadCameraState())
    val uiState: StateFlow<StrobeShotUiState> = _uiState.asStateFlow()

    private val _previewBitmap = MutableStateFlow<Bitmap?>(null)
    val previewBitmap: StateFlow<Bitmap?> = _previewBitmap.asStateFlow()

    private val _rawFrames = MutableStateFlow<List<Bitmap>>(emptyList())
    val rawFrames: StateFlow<List<Bitmap>> = _rawFrames.asStateFlow()

    private val _selectedFrameIndex = MutableStateFlow(0)
    val selectedFrameIndex: StateFlow<Int> = _selectedFrameIndex.asStateFlow()

    val frameAnalyzer = FrameAnalyzer()

    /** Called exactly once for every successfully composited sequence. */
    var onSequenceCompleted: ((manualControlsUsed: Boolean) -> Unit)? = null

    private val captureLock = Any()
    private val capturedFrames = mutableListOf<Bitmap>()
    private var captureJob: Job? = null
    private var reprocessJob: Job? = null
    private val reprocessMutex = Mutex()
    private val reprocessGeneration = AtomicLong(0L)
    private val processingStarted = AtomicBoolean(false)

    fun setTimer(seconds: Int) {
        val value = seconds.coerceIn(1, 60)
        prefsRepo.timerSeconds = value
        _uiState.update { it.copy(timerSeconds = value) }
    }

    fun setCaptureCount(count: Int) {
        val value = count.coerceIn(2, 30)
        prefsRepo.captureCount = value
        _uiState.update { it.copy(captureCount = value) }
    }

    fun setShutterSpeed(shutterSpeedNs: Long) {
        prefsRepo.shutterSpeedNs = shutterSpeedNs
        _uiState.update { it.copy(shutterSpeedNs = shutterSpeedNs) }
    }

    fun setIsoValue(iso: Int) {
        prefsRepo.isoValue = iso
        _uiState.update { it.copy(isoValue = iso) }
    }

    fun setBrightnessBoost(boost: Float) {
        val value = boost.coerceIn(1f, 4f)
        prefsRepo.brightnessBoost = value
        _uiState.update { it.copy(brightnessBoost = value) }
    }

    fun setMotionSensitivity(value: Int) {
        val bounded = value.coerceIn(10, 120)
        prefsRepo.motionSensitivity = bounded
        _uiState.update { it.copy(motionSensitivity = bounded) }
        reprocessCompositeDebounced()
    }

    fun setFadeEffect(effect: EngineFadeEffect) {
        prefsRepo.fadeEffectName = effect.name
        _uiState.update { it.copy(fadeEffect = effect) }
        reprocessCompositeDebounced()
    }

    fun toggleFlash() = updateToggle(prefsRepo.isFlashEnabled, { prefsRepo.isFlashEnabled = it }) { state, value -> state.copy(isFlashEnabled = value) }
    fun toggleFocusLock() = updateToggle(prefsRepo.isFocusLocked, { prefsRepo.isFocusLocked = it }) { state, value -> state.copy(isFocusLocked = value) }
    fun toggleGrid() = updateToggle(prefsRepo.isGridEnabled, { prefsRepo.isGridEnabled = it }) { state, value -> state.copy(isGridEnabled = value) }
    fun toggleAwbLock() = updateToggle(prefsRepo.isAwbLocked, { prefsRepo.isAwbLocked = it }) { state, value -> state.copy(isAwbLocked = value) }
    fun toggleSensorMode() = updateToggle(prefsRepo.isHighFpsVideoMode, { prefsRepo.isHighFpsVideoMode = it }) { state, value -> state.copy(isHighFpsVideoMode = value) }
    fun toggleFrontCamera() = updateToggle(prefsRepo.isFrontCamera, { prefsRepo.isFrontCamera = it }) { state, value -> state.copy(isFrontCamera = value) }

    private inline fun updateToggle(
        current: Boolean,
        persist: (Boolean) -> Unit,
        crossinline copy: (StrobeShotUiState, Boolean) -> StrobeShotUiState,
    ) {
        val next = !current
        persist(next)
        _uiState.update { copy(it, next) }
    }

    fun setZoomRatio(zoom: Float) {
        _uiState.update { it.copy(zoomRatio = zoom.coerceIn(1.0f, 20.0f)) }
    }

    fun setCameraReady(ready: Boolean) {
        _uiState.update { it.copy(isCameraReady = ready) }
    }

    fun selectRawFrame(index: Int) {
        if (index in 0 until _rawFrames.value.size) _selectedFrameIndex.value = index
    }

    fun onCaptureToggle() {
        when (_uiState.value.phase) {
            CapturePhase.Idle -> startCapture()
            CapturePhase.Recording -> stopCapture()
            else -> Unit
        }
    }

    private fun startCapture() {
        if (!_uiState.value.isCameraReady) return
        clearRawFrames()
        processingStarted.set(false)

        val state = _uiState.value
        val targetCount = state.captureCount.coerceIn(2, 30)
        val totalDurationMs = state.timerSeconds.coerceIn(1, 60) * 1000L
        val intervalMs = (totalDurationMs / (targetCount - 1)).coerceIn(20L, 2_000L)

        _uiState.update { it.copy(phase = CapturePhase.Recording, framesCaptured = 0, errorMessage = null) }

        captureJob = viewModelScope.launch(Dispatchers.Default) {
            frameAnalyzer.resetSamplingClock()
            frameAnalyzer.minimumFrameIntervalMs.set(intervalMs)
            drainChannel()
            frameAnalyzer.isStreaming.set(true)

            val endTimeMs = SystemClock.elapsedRealtime() + totalDurationMs + 650L
            while (isActive && SystemClock.elapsedRealtime() < endTimeMs) {
                val frame = withTimeoutOrNull(240L) {
                    frameAnalyzer.frameChannel.receive()
                } ?: continue

                val accepted = synchronized(captureLock) {
                    if (capturedFrames.size < targetCount) {
                        capturedFrames.add(frame)
                        true
                    } else false
                }
                if (!accepted) frame.recycle()

                val count = synchronized(captureLock) { capturedFrames.size }
                _uiState.update { it.copy(framesCaptured = count) }
                if (count >= targetCount) break
            }

            frameAnalyzer.isStreaming.set(false)
            frameAnalyzer.minimumFrameIntervalMs.set(0L)
            drainChannel()

            val count = synchronized(captureLock) { capturedFrames.size }
            if (count >= 2) {
                finishCapture()
            } else {
                clearRawFrames()
                Log.w(
                    "StrobeShotCapture",
                    "Capture starved: accepted=$count analyzer=${frameAnalyzer.streamingFrameCount.get()} " +
                        "converted=${frameAnalyzer.convertedFrameCount.get()} conversionErrors=${frameAnalyzer.conversionFailureCount.get()}",
                )
                _uiState.update {
                    it.copy(
                        phase = CapturePhase.Idle,
                        framesCaptured = 0,
                        errorMessage = "Not enough motion frames were delivered by the camera.",
                    )
                }
            }
        }
    }

    private fun stopCapture() {
        captureJob?.cancel()
        captureJob = null
        frameAnalyzer.isStreaming.set(false)
        frameAnalyzer.minimumFrameIntervalMs.set(0L)
        drainChannel()

        val count = synchronized(captureLock) { capturedFrames.size }
        if (count >= 2) {
            finishCapture()
        } else {
            clearRawFrames()
            _uiState.update { it.copy(phase = CapturePhase.Idle, framesCaptured = 0) }
        }
    }

    private fun finishCapture() {
        if (!processingStarted.compareAndSet(false, true)) return
        _uiState.update { it.copy(phase = CapturePhase.Processing) }

        viewModelScope.launch(Dispatchers.Default) {
            try {
                val framesForResult = synchronized(captureLock) {
                    val frames = capturedFrames.toList()
                    capturedFrames.clear()
                    frames
                }
                if (framesForResult.size < 2) throw IllegalStateException("Capture produced fewer than two frames.")

                _rawFrames.value = framesForResult
                _selectedFrameIndex.value = 0

                val compositeResult = engine.process(
                    frames = framesForResult,
                    config = currentEngineConfig(),
                )

                _previewBitmap.value?.recycle()
                _previewBitmap.value = compositeResult
                _uiState.update { it.copy(phase = CapturePhase.Done, isReprocessing = false) }

                val manual = _uiState.value.shutterSpeedNs > 0L || _uiState.value.isoValue > 0
                onSequenceCompleted?.invoke(manual)
            } catch (e: Exception) {
                clearRawFrames()
                _uiState.update {
                    it.copy(
                        phase = CapturePhase.Idle,
                        framesCaptured = 0,
                        isReprocessing = false,
                        errorMessage = e.message ?: "Unable to composite this motion sequence.",
                    )
                }
            }
        }
    }

    fun reprocessCompositeDebounced() {
        scheduleReprocess(delayMs = 140L)
    }

    fun reprocessCompositeNow() {
        scheduleReprocess(delayMs = 0L)
    }

    private fun scheduleReprocess(delayMs: Long) {
        if (_uiState.value.phase != CapturePhase.Done || _rawFrames.value.size < 2) return
        val generation = reprocessGeneration.incrementAndGet()
        reprocessJob?.cancel()
        reprocessJob = viewModelScope.launch(Dispatchers.Default) {
            if (delayMs > 0L) delay(delayMs)
            reprocessMutex.withLock {
                if (generation != reprocessGeneration.get()) return@withLock
                val frames = _rawFrames.value
                if (frames.size < 2) return@withLock

                _uiState.update { it.copy(isReprocessing = true) }
                runCatching {
                    engine.process(frames, currentEngineConfig())
                }.onSuccess { bitmap ->
                    if (generation == reprocessGeneration.get() && _uiState.value.phase == CapturePhase.Done) {
                        _previewBitmap.value?.recycle()
                        _previewBitmap.value = bitmap
                        _uiState.update { it.copy(isReprocessing = false, errorMessage = null) }
                    } else {
                        bitmap.recycle()
                    }
                }.onFailure { error ->
                    if (generation == reprocessGeneration.get()) {
                        _uiState.update {
                            it.copy(
                                isReprocessing = false,
                                errorMessage = error.message ?: "Unable to reprocess this sequence.",
                            )
                        }
                    }
                }
            }
        }
    }

    private fun currentEngineConfig(): EngineConfig {
        val state = _uiState.value
        return EngineConfig(
            threshold = state.motionSensitivity,
            fadeEffect = state.fadeEffect,
            brightnessBoost = state.brightnessBoost,
        )
    }

    private fun drainChannel() {
        while (true) {
            val stale: Bitmap = frameAnalyzer.frameChannel.tryReceive().getOrNull() ?: break
            stale.recycle()
        }
    }

    private fun clearRawFrames() {
        _rawFrames.value.forEach { if (!it.isRecycled) it.recycle() }
        _rawFrames.value = emptyList()
        _selectedFrameIndex.value = 0
        synchronized(captureLock) {
            capturedFrames.forEach { if (!it.isRecycled) it.recycle() }
            capturedFrames.clear()
        }
    }

    fun resetCapture() {
        captureJob?.cancel()
        captureJob = null
        reprocessGeneration.incrementAndGet()
        reprocessJob?.cancel()
        frameAnalyzer.isStreaming.set(false)
        frameAnalyzer.minimumFrameIntervalMs.set(0L)
        drainChannel()
        _previewBitmap.value?.recycle()
        _previewBitmap.value = null
        clearRawFrames()
        val cameraReady = _uiState.value.isCameraReady
        _uiState.value = loadCameraState().copy(isCameraReady = cameraReady)
    }

    private fun loadCameraState(): StrobeShotUiState {
        val fade = runCatching { EngineFadeEffect.valueOf(prefsRepo.fadeEffectName) }
            .getOrDefault(EngineFadeEffect.FADE_OUT)
        return StrobeShotUiState(
            timerSeconds = prefsRepo.timerSeconds,
            captureCount = prefsRepo.captureCount,
            shutterSpeedNs = prefsRepo.shutterSpeedNs,
            isoValue = prefsRepo.isoValue,
            brightnessBoost = prefsRepo.brightnessBoost,
            isFlashEnabled = prefsRepo.isFlashEnabled,
            isFocusLocked = prefsRepo.isFocusLocked,
            isGridEnabled = prefsRepo.isGridEnabled,
            isAwbLocked = prefsRepo.isAwbLocked,
            isHighFpsVideoMode = prefsRepo.isHighFpsVideoMode,
            isFrontCamera = prefsRepo.isFrontCamera,
            motionSensitivity = prefsRepo.motionSensitivity,
            fadeEffect = fade,
        )
    }

    override fun onCleared() {
        captureJob?.cancel()
        reprocessJob?.cancel()
        frameAnalyzer.isStreaming.set(false)
        drainChannel()
        frameAnalyzer.shutdown()
        _previewBitmap.value?.recycle()
        _previewBitmap.value = null
        clearRawFrames()
        super.onCleared()
    }
}
