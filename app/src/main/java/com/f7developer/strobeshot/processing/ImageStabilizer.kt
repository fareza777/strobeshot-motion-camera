package com.f7developer.strobeshot.processing

import kotlin.math.abs

/**
 * Pixel-to-pixel Frame Stabilization & Handheld Alignment Engine.
 *
 * Computes optimal (dx, dy) translation vectors to lock background pixels
 * perfectly in place across frames, cancelling out camera hand shake & micro-jitter.
 */
object ImageStabilizer {

    data class Offset(val dx: Int, val dy: Int)

    /**
     * Finds the integer translation that best aligns [currPixels] to [basePixels].
     *
     * The scoring window is inset by the searchable radius, so every candidate is
     * evaluated over exactly the same valid pixels. This avoids the common block-matching
     * failure mode where large translations win merely because they clip fewer pixels.
     * Luminance striding keeps the search fast without the aliasing artefacts of a
     * sparse coarse grid.
     */
    fun findAlignmentOffset(
        basePixels: IntArray,
        currPixels: IntArray,
        width: Int,
        height: Int,
        maxSearchRadius: Int = 16,
    ): Offset {
        if (width <= 0 || height <= 0 || basePixels.size < width * height || currPixels.size < width * height) {
            return Offset(0, 0)
        }

        val totalPixels = width * height
        val baseLuma = ByteArray(totalPixels)
        val currLuma = ByteArray(totalPixels)
        for (i in 0 until totalPixels) {
            baseLuma[i] = luma(basePixels[i])
            currLuma[i] = luma(currPixels[i])
        }

        // Keep a central background window while preserving enough valid pixels to score.
        val maxHorizontalRadius = (((width * 3 / 4) - 8) / 2).coerceAtLeast(0)
        val maxVerticalRadius = (((height * 3 / 4) - 8) / 2).coerceAtLeast(0)
        val searchRadius = minOf(maxSearchRadius, maxHorizontalRadius, maxVerticalRadius).coerceAtLeast(0)
        if (searchRadius == 0) return Offset(0, 0)

        val startY = height / 8 + searchRadius
        val endY = height * 7 / 8 - searchRadius
        val startX = width / 8 + searchRadius
        val endX = width * 7 / 8 - searchRadius
        if (endX <= startX || endY <= startY) return Offset(0, 0)

        val longestSide = maxOf(width, height)
        val shortestSide = minOf(width, height)
        val sampleStep = when {
            shortestSide < 128 -> 1
            longestSide < 768 -> 2
            longestSide < 1280 -> 4
            else -> 8
        }

        fun differenceAt(dx: Int, dy: Int, cutoff: Long): Long {
            var sumDiff = 0L
            for (y in startY until endY step sampleStep) {
                val baseRow = y * width
                val currRow = (y + dy) * width

                for (x in startX until endX step sampleStep) {
                    sumDiff += abs((currLuma[currRow + x + dx].toInt() and 0xFF) - (baseLuma[baseRow + x].toInt() and 0xFF))
                }
                if (sumDiff >= cutoff) return sumDiff
            }
            return sumDiff
        }

        var bestDx = 0
        var bestDy = 0
        var minDiff = differenceAt(0, 0, Long.MAX_VALUE)

        for (dy in -searchRadius..searchRadius) {
            for (dx in -searchRadius..searchRadius) {
                if (dx == 0 && dy == 0) continue
                val sumDiff = differenceAt(dx, dy, minDiff)
                if (sumDiff < minDiff) {
                    minDiff = sumDiff
                    bestDx = dx
                    bestDy = dy
                }
            }
        }

        return Offset(bestDx, bestDy)
    }

    private fun luma(pixel: Int): Byte {
        val r = (pixel shr 16) and 0xFF
        val g = (pixel shr 8) and 0xFF
        val b = pixel and 0xFF
        return ((299 * r + 587 * g + 114 * b) / 1000).toByte()
    }

    /**
     * Shifts [inputPixels] by (dx, dy) into [outputPixels], aligning it to base frame coordinates.
     */
    fun alignBuffer(
        inputPixels: IntArray,
        outputPixels: IntArray,
        width: Int,
        height: Int,
        dx: Int,
        dy: Int,
    ) {
        if (dx == 0 && dy == 0) {
            System.arraycopy(inputPixels, 0, outputPixels, 0, inputPixels.size)
            return
        }

        for (y in 0 until height) {
            val srcY = y + dy
            val destRow = y * width

            if (srcY in 0 until height) {
                val srcRow = srcY * width
                for (x in 0 until width) {
                    val srcX = x + dx
                    if (srcX in 0 until width) {
                        outputPixels[destRow + x] = inputPixels[srcRow + srcX]
                    } else {
                        outputPixels[destRow + x] = inputPixels[destRow + x]
                    }
                }
            } else {
                val copySrcRow = y.coerceIn(0, height - 1) * width
                System.arraycopy(inputPixels, copySrcRow, outputPixels, destRow, width)
            }
        }
    }
}
