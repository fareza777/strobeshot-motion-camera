package com.f7developer.strobeshot.export

import android.graphics.Bitmap
import java.io.BufferedOutputStream
import java.io.File
import java.io.OutputStream
import kotlin.math.roundToInt

/** Deterministic animated GIF exporter using a fixed 256-color RGB palette and compact LZW encoding. */
object GifSequenceEncoder {

    fun encode(
        frames: List<Bitmap>,
        outputFile: File,
        fps: Int = 12,
        maxWidth: Int = 480,
    ) {
        require(frames.isNotEmpty()) { "At least one frame is required." }
        val prepared = prepareFrames(frames, maxWidth)
        try {
            outputFile.parentFile?.mkdirs()
            BufferedOutputStream(outputFile.outputStream()).use { output ->
                writeGif(prepared, output, fps.coerceIn(4, 24))
            }
        } finally {
            prepared.forEach { bitmap ->
                if (!bitmap.isRecycled) bitmap.recycle()
            }
        }
    }

    private fun prepareFrames(frames: List<Bitmap>, maxWidth: Int): List<Bitmap> {
        val first = frames.first()
        val scale = if (first.width > maxWidth) maxWidth.toFloat() / first.width else 1f
        var width = (first.width * scale).roundToInt().coerceAtLeast(2)
        var height = (first.height * scale).roundToInt().coerceAtLeast(2)
        if (width % 2 != 0) width--
        if (height % 2 != 0) height--
        return frames.map { frame ->
            if (frame.width == width && frame.height == height) {
                frame.copy(Bitmap.Config.ARGB_8888, false)
            } else {
                Bitmap.createScaledBitmap(frame, width, height, true)
            }
        }
    }

    private fun writeGif(frames: List<Bitmap>, output: OutputStream, fps: Int) {
        val width = frames.first().width
        val height = frames.first().height
        output.write("GIF89a".toByteArray(Charsets.US_ASCII))
        writeShort(output, width)
        writeShort(output, height)
        output.write(0xF7) // Global 256-color table, 8-bit color resolution.
        output.write(0)
        output.write(0)
        writePalette(output)
        writeNetscapeLoop(output)

        val delayCentiseconds = (100 / fps).coerceAtLeast(4)
        frames.forEach { frame ->
            output.write(0x21)
            output.write(0xF9)
            output.write(4)
            output.write(4) // Restore-to-background disposal, no transparency.
            writeShort(output, delayCentiseconds)
            output.write(0)
            output.write(0)

            output.write(0x2C)
            writeShort(output, 0)
            writeShort(output, 0)
            writeShort(output, width)
            writeShort(output, height)
            output.write(0)

            val indices = quantize(frame)
            output.write(8) // LZW minimum code size for a 256-color table.
            val compressed = LzwCompressor.compress(indices)
            writeSubBlocks(output, compressed)
            output.write(0)
        }
        output.write(0x3B)
    }

    private fun writePalette(output: OutputStream) {
        for (index in 0 until 256) {
            val r = ((index shr 5) and 0x07) * 255 / 7
            val g = ((index shr 2) and 0x07) * 255 / 7
            val b = (index and 0x03) * 255 / 3
            output.write(r)
            output.write(g)
            output.write(b)
        }
    }

    private fun writeNetscapeLoop(output: OutputStream) {
        output.write(0x21)
        output.write(0xFF)
        output.write(11)
        output.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
        output.write(3)
        output.write(1)
        writeShort(output, 0)
        output.write(0)
    }

    private fun quantize(bitmap: Bitmap): IntArray {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val out = IntArray(pixels.size)
        for (i in pixels.indices) {
            val p = pixels[i]
            val r = (p ushr 16) and 0xFF
            val g = (p ushr 8) and 0xFF
            val b = p and 0xFF
            val ri = (r * 7 / 255).coerceIn(0, 7)
            val gi = (g * 7 / 255).coerceIn(0, 7)
            val bi = (b * 3 / 255).coerceIn(0, 3)
            out[i] = (ri shl 5) or (gi shl 2) or bi
        }
        return out
    }

    private fun writeSubBlocks(output: OutputStream, bytes: ByteArray) {
        var offset = 0
        while (offset < bytes.size) {
            val count = minOf(255, bytes.size - offset)
            output.write(count)
            output.write(bytes, offset, count)
            offset += count
        }
    }

    private fun writeShort(output: OutputStream, value: Int) {
        output.write(value and 0xFF)
        output.write((value ushr 8) and 0xFF)
    }

    /** Memory-efficient GIF LZW compressor keyed by packed(prefixCode, colorIndex) integer pairs. */
    private object LzwCompressor {
        private const val MIN_CODE_SIZE = 8
        private const val CLEAR_CODE = 1 shl MIN_CODE_SIZE
        private const val END_CODE = CLEAR_CODE + 1
        private const val MAX_TABLE_SIZE = 1 shl 12

        fun compress(indices: IntArray): ByteArray {
            require(indices.isNotEmpty())
            val bits = BitWriter()
            var table = HashMap<Int, Int>(8192)
            var nextCode = END_CODE + 1
            var codeSize = MIN_CODE_SIZE + 1
            bits.write(CLEAR_CODE, codeSize)

            var prefix = indices[0]
            for (i in 1 until indices.size) {
                val pixel = indices[i]
                val key = (prefix shl 8) or pixel
                val existing = table[key]
                if (existing != null) {
                    prefix = existing
                } else {
                    bits.write(prefix, codeSize)
                    if (nextCode < MAX_TABLE_SIZE) {
                        table[key] = nextCode
                        if (nextCode == (1 shl codeSize)) codeSize++
                        nextCode++
                    } else {
                        bits.write(CLEAR_CODE, codeSize)
                        table = HashMap(8192)
                        nextCode = END_CODE + 1
                        codeSize = MIN_CODE_SIZE + 1
                    }
                    prefix = pixel
                }
            }
            bits.write(prefix, codeSize)
            bits.write(END_CODE, codeSize)
            return bits.toByteArray()
        }
    }

    private class BitWriter {
        private val bytes = ArrayList<Byte>(4096)
        private var accumulator = 0
        private var bitCount = 0

        fun write(code: Int, width: Int) {
            accumulator = accumulator or (code shl bitCount)
            bitCount += width
            while (bitCount >= 8) {
                bytes.add((accumulator and 0xFF).toByte())
                accumulator = accumulator ushr 8
                bitCount -= 8
            }
        }

        fun toByteArray(): ByteArray {
            if (bitCount > 0) bytes.add((accumulator and 0xFF).toByte())
            return bytes.toByteArray()
        }
    }
}
