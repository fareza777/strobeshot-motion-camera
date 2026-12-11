package com.f7developer.strobeshot.processing

import org.junit.Assert.assertEquals
import org.junit.Test

class ImageStabilizerTest {

    @Test
    fun findAlignmentOffset_shiftedPattern_recoversTranslation() {
        val width = 48
        val height = 48
        val shiftX = 4
        val shiftY = 2
        val base = IntArray(width * height) { index ->
            val x = index % width
            val y = index / width
            0xFF000000.toInt() or ((x * 37 + y * 19 + (x * y) % 23) and 0xFF)
        }
        val shifted = IntArray(width * height)
        for (y in 0 until height - shiftY) {
            for (x in 0 until width - shiftX) {
                shifted[(y + shiftY) * width + (x + shiftX)] = base[y * width + x]
            }
        }

        val offset = ImageStabilizer.findAlignmentOffset(
            basePixels = base,
            currPixels = shifted,
            width = width,
            height = height,
            maxSearchRadius = 8,
        )

        assertEquals(shiftX, offset.dx)
        assertEquals(shiftY, offset.dy)
    }

    @Test
    fun findAlignmentOffset_oddShiftedPattern_recoversSubCoarseTranslation() {
        val width = 48
        val height = 48
        val shiftX = 5
        val shiftY = 3
        val base = IntArray(width * height) { index ->
            val x = index % width
            val y = index / width
            0xFF000000.toInt() or ((x * 37 + y * 19 + (x * y) % 23) and 0xFF)
        }
        val shifted = IntArray(width * height)
        for (y in 0 until height - shiftY) {
            for (x in 0 until width - shiftX) {
                shifted[(y + shiftY) * width + (x + shiftX)] = base[y * width + x]
            }
        }

        val offset = ImageStabilizer.findAlignmentOffset(
            basePixels = base,
            currPixels = shifted,
            width = width,
            height = height,
            maxSearchRadius = 8,
        )

        assertEquals(shiftX, offset.dx)
        assertEquals(shiftY, offset.dy)
    }

    @Test
    fun findAlignmentOffset_featurelessFrame_prefersZeroTranslation() {
        val width = 48
        val height = 48
        val flat = IntArray(width * height) { 0xFF202020.toInt() }

        val offset = ImageStabilizer.findAlignmentOffset(
            basePixels = flat,
            currPixels = flat,
            width = width,
            height = height,
            maxSearchRadius = 8,
        )

        assertEquals(0, offset.dx)
        assertEquals(0, offset.dy)
    }

    @Test
    fun alignBuffer_zeroOffset_copiesInputExactly() {
        val input = intArrayOf(1, 2, 3, 4)
        val output = IntArray(4)

        ImageStabilizer.alignBuffer(input, output, width = 2, height = 2, dx = 0, dy = 0)

        assertEquals(input.toList(), output.toList())
    }
}
