package com.wave.player.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Decoded audio, mono float samples in [-1, 1]. */
data class DecodedAudio(
    val samples: FloatArray,
    val sampleRate: Int,
    val channels: Int
) {
    val durationSeconds: Double get() = samples.size.toDouble() / sampleRate
}

/**
 * Decodes any file Android can play into raw mono float samples.
 *
 * This is the bridge between the platform and our own DSP: MediaCodec does the
 * hard part (codec support), we only convert to the sample layout the stretchers
 * expect. Everything is mixed to mono because the practice features care about
 * pitch and tempo, not stereo placement.
 */
object PcmDecoder {

    fun decode(context: Context, uri: Uri): DecodedAudio {
        val extractor = MediaExtractor()
        context.contentResolver.openFileDescriptor(uri, "r")?.use { descriptor ->
            extractor.setDataSource(descriptor.fileDescriptor)
        } ?: error("Cannot open audio file")

        val trackIndex = (0 until extractor.trackCount).firstOrNull { index ->
            extractor.getTrackFormat(index)
                .getString(MediaFormat.KEY_MIME)
                ?.startsWith("audio/") == true
        } ?: error("No audio track in file")

        extractor.selectTrack(trackIndex)
        val format = extractor.getTrackFormat(trackIndex)
        val mime = format.getString(MediaFormat.KEY_MIME) ?: error("Missing MIME type")
        val sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
        val channelCount = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)

        val codec = MediaCodec.createDecoderByType(mime)
        codec.configure(format, null, null, 0)
        codec.start()

        val out = FloatBufferBuilder(estimatedFrames(sampleRate))
        val info = MediaCodec.BufferInfo()
        var sawInputEnd = false
        var sawOutputEnd = false

        while (!sawOutputEnd) {
            if (!sawInputEnd) {
                val inputIndex = codec.dequeueInputBuffer(TIMEOUT_US)
                if (inputIndex >= 0) {
                    val buffer = codec.getInputBuffer(inputIndex) ?: error("No input buffer")
                    val size = extractor.readSampleData(buffer, 0)
                    if (size < 0) {
                        codec.queueInputBuffer(inputIndex, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                        sawInputEnd = true
                    } else {
                        codec.queueInputBuffer(inputIndex, 0, size, extractor.sampleTime, 0)
                        extractor.advance()
                    }
                }
            }

            when (val outputIndex = codec.dequeueOutputBuffer(info, TIMEOUT_US)) {
                MediaCodec.INFO_TRY_AGAIN_LATER -> Unit
                MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> Unit
                else -> if (outputIndex >= 0) {
                    val buffer = codec.getOutputBuffer(outputIndex)
                    if (buffer != null && info.size > 0) {
                        appendPcm(buffer, info, channelCount, out)
                    }
                    codec.releaseOutputBuffer(outputIndex, false)
                    if (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0) {
                        sawOutputEnd = true
                    }
                }
            }
        }

        codec.stop()
        codec.release()
        extractor.release()

        return DecodedAudio(out.toArray(), sampleRate, channelCount)
    }

    private fun appendPcm(
        buffer: ByteBuffer,
        info: MediaCodec.BufferInfo,
        channelCount: Int,
        out: FloatBufferBuilder
    ) {
        buffer.position(info.offset)
        buffer.limit(info.offset + info.size)
        val shorts = buffer.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
        val frames = shorts.remaining() / channelCount.coerceAtLeast(1)
        for (frame in 0 until frames) {
            var sum = 0f
            for (channel in 0 until channelCount) {
                sum += shorts.get() / 32768f
            }
            out.add(sum / channelCount.coerceAtLeast(1))
        }
    }

    private fun estimatedFrames(sampleRate: Int): Int =
        (sampleRate.toLong() * 60L).toInt() // one minute of headroom, grows as needed

    private const val TIMEOUT_US = 10_000L
}

/** Growable float array; ArrayList<Float> would box every sample. */
private class FloatBufferBuilder(initialCapacity: Int) {
    private var data = FloatArray(initialCapacity.coerceAtLeast(1024))
    private var count = 0

    fun add(value: Float) {
        if (count == data.size) data = data.copyOf(data.size * 2)
        data[count++] = value
    }

    fun toArray(): FloatArray = data.copyOf(count)
}
