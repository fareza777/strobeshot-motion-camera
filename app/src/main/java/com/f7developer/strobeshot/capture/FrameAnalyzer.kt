package com.f7developer.strobeshot.capture

import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import kotlinx.coroutines.channels.Channel
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.Semaphore

/**
 * High-throughput CameraX [ImageAnalysis.Analyzer] supporting software Digital Signal Amplification.
 */
class FrameAnalyzer : ImageAnalysis.Analyzer {

    val isStreaming = AtomicBoolean(false)
    val minimumFrameIntervalMs = AtomicLong(0L)

    val frameChannel = Channel<Bitmap>(capacity = 8)

    val streamingFrameCount = AtomicLong(0L)
    val convertedFrameCount = AtomicLong(0L)
    val conversionFailureCount = AtomicLong(0L)

    private val conversionPool = Executors.newFixedThreadPool(2)
    private val conversionPermits = Semaphore(3)
    private val nextAllowedFrameAtNs = AtomicLong(0L)

    override fun analyze(image: ImageProxy) {
        if (!isStreaming.get()) {
            image.close()
            return
        }

        streamingFrameCount.incrementAndGet()
        val intervalMs = minimumFrameIntervalMs.get()
        if (intervalMs > 0L) {
            val now = SystemClock.elapsedRealtimeNanos()
            val nextAllowed = nextAllowedFrameAtNs.get()
            if (now < nextAllowed) {
                image.close()
                return
            }
            nextAllowedFrameAtNs.set(now + intervalMs * 1_000_000L)
        }

        if (!conversionPermits.tryAcquire()) {
            image.close()
            return
        }

        try {
            val snapshot = RawFrameSnapshot.capture(image)
            image.close()

            conversionPool.execute {
                try {
                    val bitmap = snapshot.toBitmap()
                    convertedFrameCount.incrementAndGet()
                    if (!isStreaming.get()) {
                        bitmap.recycle()
                    } else {
                        val sent = frameChannel.trySend(bitmap)
                        if (sent.isFailure) {
                            bitmap.recycle()
                        }
                    }
                } catch (e: Exception) {
                    conversionFailureCount.incrementAndGet()
                    Log.e("FrameAnalyzer", "Async conversion failed: ${e.message}")
                } finally {
                    conversionPermits.release()
                }
            }
        } catch (e: Exception) {
            conversionPermits.release()
            Log.e("FrameAnalyzer", "Snapshot capture failed: ${e.message}")
            image.close()
        }
    }

    fun resetSamplingClock() {
        nextAllowedFrameAtNs.set(0L)
        streamingFrameCount.set(0L)
        convertedFrameCount.set(0L)
        conversionFailureCount.set(0L)
    }

    fun shutdown() {
        conversionPool.shutdown()
    }
}

/**
 * Immutable snapshot of raw YUV_420_888 plane data for color-neutral bitmap conversion.
 */
class RawFrameSnapshot private constructor(
    private val yData: ByteArray,
    private val uData: ByteArray,
    private val vData: ByteArray,
    private val width: Int,
    private val height: Int,
    private val yRowStride: Int,
    private val uRowStride: Int,
    private val vRowStride: Int,
    private val uPixelStride: Int,
    private val vPixelStride: Int,
    private val rotationDegrees: Int,
) {
    companion object {
        fun capture(image: ImageProxy): RawFrameSnapshot {
            val yPlane = image.planes[0]
            val uPlane = image.planes[1]
            val vPlane = image.planes[2]

            val yBuffer = yPlane.buffer.duplicate()
            val uBuffer = uPlane.buffer.duplicate()
            val vBuffer = vPlane.buffer.duplicate()

            val yBytes = ByteArray(yBuffer.remaining())
            val uBytes = ByteArray(uBuffer.remaining())
            val vBytes = ByteArray(vBuffer.remaining())

            yBuffer.get(yBytes)
            uBuffer.get(uBytes)
            vBuffer.get(vBytes)

            return RawFrameSnapshot(
                yData = yBytes,
                uData = uBytes,
                vData = vBytes,
                width = image.width,
                height = image.height,
                yRowStride = yPlane.rowStride,
                uRowStride = uPlane.rowStride,
                vRowStride = vPlane.rowStride,
                uPixelStride = uPlane.pixelStride,
                vPixelStride = vPlane.pixelStride,
                rotationDegrees = image.imageInfo.rotationDegrees,
            )
        }
    }

    fun toBitmap(): Bitmap {
        val argb = IntArray(width * height)
        var idx = 0

        for (y in 0 until height) {
            val yRow = y * yRowStride
            val chromaRow = y shr 1
            val uRow = chromaRow * uRowStride
            val vRow = chromaRow * vRowStride

            for (x in 0 until width) {
                val yVal = yData[yRow + x].toInt() and 0xFF
                val chromaX = x shr 1
                val uIdx = uRow + chromaX * uPixelStride
                val vIdx = vRow + chromaX * vPixelStride

                val uVal = (uData[uIdx].toInt() and 0xFF) - 128
                val vVal = (vData[vIdx].toInt() and 0xFF) - 128

                var r = yVal + ((1436 * vVal) shr 10)
                var g = yVal - ((352 * uVal + 731 * vVal) shr 10)
                var b = yVal + ((1815 * uVal) shr 10)

                if (r < 0) r = 0 else if (r > 255) r = 255
                if (g < 0) g = 0 else if (g > 255) g = 255
                if (b < 0) b = 0 else if (b > 255) b = 255

                argb[idx++] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }

        val raw = Bitmap.createBitmap(argb, width, height, Bitmap.Config.ARGB_8888)

        if (rotationDegrees == 0) return raw

        val matrix = Matrix().apply { postRotate(rotationDegrees.toFloat()) }
        val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (rotated !== raw) raw.recycle()
        return rotated
    }
}
