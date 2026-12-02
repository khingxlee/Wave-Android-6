package com.wave.player.dsp

import java.io.BufferedOutputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileOutputStream

/**
 * 16-bit PCM WAV writer, little-endian.
 *
 * WAV is the first export format because it needs no encoder: what the DSP
 * produces is what lands in the file, which makes comparisons honest.
 */
object WavWriter {

    fun write(file: File, samples: FloatArray, sampleRate: Int, channels: Int) {
        require(sampleRate > 0) { "sampleRate must be positive" }
        require(channels > 0) { "channels must be positive" }

        val dataSize = samples.size * 2
        DataOutputStream(BufferedOutputStream(FileOutputStream(file))).use { out ->
            out.writeBytes("RIFF")
            out.writeIntLe(36 + dataSize)
            out.writeBytes("WAVE")

            out.writeBytes("fmt ")
            out.writeIntLe(16)
            out.writeShortLe(1)
            out.writeShortLe(channels)
            out.writeIntLe(sampleRate)
            out.writeIntLe(sampleRate * channels * 2)
            out.writeShortLe(channels * 2)
            out.writeShortLe(16)

            out.writeBytes("data")
            out.writeIntLe(dataSize)

            for (sample in samples) {
                val clamped = sample.coerceIn(-1f, 1f)
                val value = (clamped * 32767f).toInt()
                out.writeByte(value and 0xFF)
                out.writeByte((value shr 8) and 0xFF)
            }
        }
    }

    private fun DataOutputStream.writeIntLe(value: Int) {
        writeByte(value and 0xFF)
        writeByte((value shr 8) and 0xFF)
        writeByte((value shr 16) and 0xFF)
        writeByte((value shr 24) and 0xFF)
    }

    private fun DataOutputStream.writeShortLe(value: Int) {
        writeByte(value and 0xFF)
        writeByte((value shr 8) and 0xFF)
    }
}
