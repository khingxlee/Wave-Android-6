package com.wave.player.dsp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PitchShifterTest {

    private fun dc(size: Int, level: Float = 0.3f) = FloatArray(size) { level }

    @Test
    fun `an octave up keeps the duration`() {
        val input = dc(8_192)
        val output = PitchShifter.shiftSemitones(input, 12.0, StretchMethod.TIME_DOMAIN)
        val drift = Math.abs(output.size - input.size).toDouble() / input.size
        assertTrue("length drifted by $drift", drift < 0.02)
    }

    @Test
    fun `an octave down keeps the duration`() {
        val input = dc(8_192)
        val output = PitchShifter.shiftSemitones(input, -12.0, StretchMethod.SPECTRAL)
        val drift = Math.abs(output.size - input.size).toDouble() / input.size
        assertTrue("length drifted by $drift", drift < 0.02)
    }

    @Test
    fun `zero semitones is a pass-through`() {
        val input = dc(1_024)
        val output = PitchShifter.shiftSemitones(input, 0.0, StretchMethod.TIME_DOMAIN)
        assertTrue(input.contentEquals(output))
    }

    @Test
    fun `speed two halves the duration with no pitch change requested`() {
        val input = dc(16_384)
        val output = PitchShifter.apply(input, speed = 2.0, semitones = 0.0, StretchMethod.TIME_DOMAIN)
        assertEquals(8_192, output.size)
    }

    @Test
    fun `speed half doubles the duration`() {
        val input = dc(8_192)
        val output = PitchShifter.apply(input, speed = 0.5, semitones = 0.0, StretchMethod.TIME_DOMAIN)
        assertEquals(16_384, output.size)
    }

    @Test
    fun `speed and pitch together keep the level stable in the middle`() {
        val input = dc(16_384, 0.4f)
        val output = PitchShifter.apply(input, speed = 1.5, semitones = 3.0, StretchMethod.TIME_DOMAIN)
        val mid = output.size / 2
        var sum = 0.0
        for (i in mid until mid + 512) sum += output[i]
        val mean = sum / 512
        assertEquals(0.4, mean, 0.08)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `speed must be positive`() {
        PitchShifter.apply(dc(1_024), speed = 0.0, semitones = 0.0, StretchMethod.TIME_DOMAIN)
    }
}
