package com.f7developer.strobeshot.ui.state

import com.f7developer.strobeshot.engine.EngineFadeEffect
import java.util.Locale
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.roundToInt

/** Continuous camera parameter mappings for logarithmic pro-control sliders. */
object CameraParameterUtils {
    private const val MIN_EXPOSURE_NS = 125_000L
    private const val MAX_EXPOSURE_NS = 33_333_333L
    private const val MIN_ISO = 50
    private const val MAX_ISO = 102400

    fun shutterProgressToNs(progress: Float): Long {
        if (progress <= 0.02f) return 0L
        val p = ((progress - 0.02f) / 0.98f).coerceIn(0f, 1f)
        val logMin = ln(MIN_EXPOSURE_NS.toDouble())
        val logMax = ln(MAX_EXPOSURE_NS.toDouble())
        return exp(logMax - p * (logMax - logMin)).toLong()
    }

    fun shutterNsToProgress(exposureNs: Long): Float {
        if (exposureNs <= 0L) return 0f
        val logMin = ln(MIN_EXPOSURE_NS.toDouble())
        val logMax = ln(MAX_EXPOSURE_NS.toDouble())
        val logVal = ln(exposureNs.toDouble().coerceIn(MIN_EXPOSURE_NS.toDouble(), MAX_EXPOSURE_NS.toDouble()))
        val p = ((logMax - logVal) / (logMax - logMin)).toFloat().coerceIn(0f, 1f)
        return 0.02f + p * 0.98f
    }

    fun getShutterLabel(exposureNs: Long): String {
        if (exposureNs <= 0L) return "Auto"
        return "1/${(1_000_000_000L / exposureNs).toInt()}s"
    }

    fun isoProgressToActualIso(progress: Float): Int {
        if (progress <= 0.02f) return 0
        val p = ((progress - 0.02f) / 0.98f).coerceIn(0f, 1f)
        val logMin = ln(MIN_ISO.toDouble())
        val logMax = ln(MAX_ISO.toDouble())
        return exp(logMin + p * (logMax - logMin)).roundToInt()
    }

    fun isoValueToProgress(iso: Int): Float {
        if (iso <= 0) return 0f
        val logMin = ln(MIN_ISO.toDouble())
        val logMax = ln(MAX_ISO.toDouble())
        val logVal = ln(iso.toDouble().coerceIn(MIN_ISO.toDouble(), MAX_ISO.toDouble()))
        val p = ((logVal - logMin) / (logMax - logMin)).toFloat().coerceIn(0f, 1f)
        return 0.02f + p * 0.98f
    }

    fun getIsoLabel(iso: Int): String {
        if (iso <= 0) return "Auto"
        return if (iso >= 1000) "${iso / 1000}k ISO" else "ISO $iso"
    }

    fun getBrightnessLabel(boost: Float): String {
        return String.format(Locale.US, "%.1fx", boost.coerceIn(1.0f, 4.0f))
    }
}

data class StrobeShotUiState(
    val timerSeconds: Int = 2,
    val captureCount: Int = 15,
    val shutterSpeedNs: Long = 2_000_000L,
    val isoValue: Int = 0,
    val brightnessBoost: Float = 1.0f,
    val isFlashEnabled: Boolean = false,
    val isFocusLocked: Boolean = false,
    val isGridEnabled: Boolean = true,
    val isAwbLocked: Boolean = false,
    val isHighFpsVideoMode: Boolean = true,
    val isFrontCamera: Boolean = false,
    val zoomRatio: Float = 1.0f,
    val motionSensitivity: Int = 45,
    val fadeEffect: EngineFadeEffect = EngineFadeEffect.FADE_OUT,
    val framesCaptured: Int = 0,
    val isCameraReady: Boolean = false,
    val phase: CapturePhase = CapturePhase.Idle,
    val isReprocessing: Boolean = false,
    val errorMessage: String? = null,
)

enum class CapturePhase {
    Idle,
    Recording,
    Processing,
    Done,
}
