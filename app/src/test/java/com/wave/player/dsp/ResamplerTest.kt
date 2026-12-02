package com.wave.player.dsp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class ResamplerTest {

    @Test
    fun `ratio one returns an identical copy`() {
        val input = floatArrayOf(0.1f, -0.2f, 0.3f)
        val output = Resampler.resample(input, 1.0)
        assertEquals(input.size, output.size)
        assertTrue(input.contentEquals(output))
    }

    @Test
    fun `halving the ratio halves the length`() {
        val input = FloatArray(1_000) { 0.5f }
        val output = Resampler.resample(input, 0.5)
        assertEquals(500, output.size)
        assertEquals(0.5, output[250].toDouble(), 1e-6)
    }

    @Test
    fun `doubling the ratio doubles the length and keeps a constant level`() {
        val input = FloatArray(1_000) { 0.25f }
        val output = Resampler.resample(input, 2.0)
        assertEquals(2_000, output.size)
        assertEquals(0.25, output[1_500].toDouble(), 1e-6)
    }

    @Test
    fun `a sine comes back as a sine at the same frequency when the ratio is one`() {
        val input = FloatArray(512) { i -> sin(2.0 * PI * 8 * i / 512.0).toFloat() }
        val output = Resampler.resample(input, 1.0)
        for (i in 0 until input.size) {
            assertEquals(input[i].toDouble(), output[i].toDouble(), 1e-9)
        }
    }

    @Test(expected = IllegalArgumentException::class)
    fun `ratio must be positive`() {
        Resampler.resample(FloatArray(10), 0.0)
    }
}
