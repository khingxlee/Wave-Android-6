package com.wave.player.dsp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

class WavWriterTest {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun `writes a valid header and the expected number of samples`() {
        val file = File(temporaryFolder.root, "test.wav")
        val samples = FloatArray(100) { 0.5f }

        WavWriter.write(file, samples, sampleRate = 44_100, channels = 1)

        assertEquals(44L + 200L, file.length())

        val bytes = file.readBytes()
        assertEquals("RIFF", String(bytes, 0, 4, Charsets.US_ASCII))
        assertEquals("WAVE", String(bytes, 8, 4, Charsets.US_ASCII))
        assertEquals("fmt ", String(bytes, 12, 4, Charsets.US_ASCII))
        assertEquals("data", String(bytes, 36, 4, Charsets.US_ASCII))

        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        assertEquals(36 + 200, buffer.getInt(4))
        assertEquals(1, buffer.getShort(20).toInt())
        assertEquals(1, buffer.getShort(22).toInt())
        assertEquals(44_100, buffer.getInt(24))
        assertEquals(16, buffer.getShort(34).toInt())
        assertEquals(200, buffer.getInt(40))
    }

    @Test
    fun `clamps out of range samples instead of wrapping`() {
        val file = File(temporaryFolder.root, "clamped.wav")
        WavWriter.write(file, floatArrayOf(2f, -2f), sampleRate = 8_000, channels = 1)

        val bytes = file.readBytes()
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val first = buffer.getShort(44).toInt()
        val second = buffer.getShort(46).toInt()

        assertEquals(32767, first)
        assertEquals(-32767, second)
    }

    @Test
    fun `sixteen bit mono file is readable back at the right size`() {
        val file = File(temporaryFolder.root, "roundtrip.wav")
        val samples = FloatArray(1_000) { i -> if (i % 2 == 0) 0.25f else -0.25f }
        WavWriter.write(file, samples, sampleRate = 22_050, channels = 1)

        assertTrue(file.length() > 44L)
        assertEquals(44L + samples.size * 2L, file.length())
    }
}
