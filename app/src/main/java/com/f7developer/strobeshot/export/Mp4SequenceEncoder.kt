package com.f7developer.strobeshot.export

import android.graphics.Bitmap
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.File
import kotlin.math.roundToInt

/** H.264 MP4 flipbook exporter backed by platform MediaCodec and MediaMuxer. */
object Mp4SequenceEncoder {

    fun encode(
        frames: List<Bitmap>,
        outputFile: File,
        fps: Int = 15,
        maxWidth: Int = 960,
    ) {
        require(frames.size >= 2) { "At least two frames are required." }
        val prepared = prepareFrames(frames, maxWidth)
        var codec: MediaCodec? = null
        var muxer: MediaMuxer? = null
        try {
            outputFile.parentFile?.mkdirs()
            if (outputFile.exists()) outputFile.delete()

            val width = prepared.first().width
            val height = prepared.first().height
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
                setInteger(
                    MediaFormat.KEY_COLOR_FORMAT,
                    MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible,
                )
                setInteger(MediaFormat.KEY_BIT_RATE, (width * height * fps / 6).coerceAtLeast(1_000_000))
                setInteger(MediaFormat.KEY_FRAME_RATE, fps.coerceIn(6, 30))
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
                setInteger(
                    MediaFormat.KEY_BITRATE_MODE,
                    MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR,
                )
            }

            val codecName = findFlexibleAvcEncoder(format)
                ?: throw IllegalStateException("This device does not expose a byte-buffer H.264 encoder.")
            codec = MediaCodec.createByCodecName(codecName).apply {
                configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
                start()
            }
            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            encodeFrames(codec, muxer, prepared, fps.coerceIn(6, 30), width, height)
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { muxer?.stop() }
            runCatching { muxer?.release() }
            prepared.forEach { if (!it.isRecycled) it.recycle() }
        }
    }

    private fun encodeFrames(
        codec: MediaCodec,
        muxer: MediaMuxer,
        frames: List<Bitmap>,
        fps: Int,
        width: Int,
        height: Int,
    ) {
        val bufferInfo = MediaCodec.BufferInfo()
        var muxerStarted = false
        var trackIndex = -1
        var frameIndex = 0
        var inputEnded = false
        var outputEnded = false
        val frameUs = 1_000_000L / fps

        while (!outputEnded) {
            if (!inputEnded) {
                val inputIndex = codec.dequeueInputBuffer(10_000)
                if (inputIndex >= 0) {
                    val presentationTimeUs = frameIndex * frameUs
                    if (frameIndex >= frames.size) {
                        codec.queueInputBuffer(
                            inputIndex,
                            0,
                            0,
                            presentationTimeUs,
                            MediaCodec.BUFFER_FLAG_END_OF_STREAM,
                        )
                        inputEnded = true
                    } else {
                        val image = codec.getInputImage(inputIndex)
                            ?: throw IllegalStateException("Encoder input image is unavailable.")
                        fillImageWithBitmap(image, frames[frameIndex], width, height)
                        codec.queueInputBuffer(inputIndex, 0, width * height * 3 / 2, presentationTimeUs, 0)
                        frameIndex++
                    }
                }
            }

            while (true) {
                val outputIndex = codec.dequeueOutputBuffer(bufferInfo, 10_000)
                when {
                    outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER -> break
                    outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (muxerStarted) throw IllegalStateException("Encoder format changed twice.")
                        trackIndex = muxer.addTrack(codec.outputFormat)
                        muxer.start()
                        muxerStarted = true
                    }
                    outputIndex >= 0 -> {
                        val encoded = codec.getOutputBuffer(outputIndex)
                        if (encoded != null && bufferInfo.size > 0 && muxerStarted) {
                            encoded.position(bufferInfo.offset)
                            encoded.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(trackIndex, encoded, bufferInfo)
                        }
                        codec.releaseOutputBuffer(outputIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputEnded = true
                            break
                        }
                    }
                }
            }
        }
    }

    private fun prepareFrames(frames: List<Bitmap>, maxWidth: Int): List<Bitmap> {
        val first = frames.first()
        val scale = if (first.width > maxWidth) maxWidth.toFloat() / first.width else 1f
        var width = (first.width * scale).roundToInt().coerceAtLeast(2)
        var height = (first.height * scale).roundToInt().coerceAtLeast(2)
        width -= width % 2
        height -= height % 2
        return frames.map { frame ->
            if (frame.width == width && frame.height == height) {
                frame.copy(Bitmap.Config.ARGB_8888, false)
            } else {
                Bitmap.createScaledBitmap(frame, width, height, true)
            }
        }
    }

    private fun findFlexibleAvcEncoder(format: MediaFormat): String? {
        val codecs = MediaCodecList(MediaCodecList.REGULAR_CODECS).codecInfos
        for (info in codecs) {
            if (!info.isEncoder) continue
            val capabilities = runCatching { info.getCapabilitiesForType(MediaFormat.MIMETYPE_VIDEO_AVC) }.getOrNull()
                ?: continue
            if (!capabilities.colorFormats.contains(MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)) continue
            if (capabilities.videoCapabilities?.isSizeSupported(
                    format.getInteger(MediaFormat.KEY_WIDTH),
                    format.getInteger(MediaFormat.KEY_HEIGHT),
                ) != true
            ) continue
            return info.name
        }
        return null
    }

    private fun fillImageWithBitmap(image: android.media.Image, bitmap: Bitmap, width: Int, height: Int) {
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        val yPlane = image.planes[0]
        val uPlane = image.planes[1]
        val vPlane = image.planes[2]
        val yBuffer = yPlane.buffer
        val uBuffer = uPlane.buffer
        val vBuffer = vPlane.buffer

        for (row in 0 until height) {
            val sourceRow = row * width
            val yRow = row * yPlane.rowStride
            for (col in 0 until width) {
                val p = pixels[sourceRow + col]
                val r = (p ushr 16) and 0xFF
                val g = (p ushr 8) and 0xFF
                val b = p and 0xFF
                val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                yBuffer.put(yRow + col * yPlane.pixelStride, y.coerceIn(0, 255).toByte())
            }
        }

        val chromaWidth = width / 2
        val chromaHeight = height / 2
        for (row in 0 until chromaHeight) {
            val uRow = row * uPlane.rowStride
            val vRow = row * vPlane.rowStride
            for (col in 0 until chromaWidth) {
                val x = col * 2
                val y = row * 2
                val p = pixels[y * width + x]
                val r = (p ushr 16) and 0xFF
                val g = (p ushr 8) and 0xFF
                val b = p and 0xFF
                val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                uBuffer.put(uRow + col * uPlane.pixelStride, u.coerceIn(0, 255).toByte())
                vBuffer.put(vRow + col * vPlane.pixelStride, v.coerceIn(0, 255).toByte())
            }
        }
    }
}
