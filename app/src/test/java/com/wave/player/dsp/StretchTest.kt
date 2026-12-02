package com.wave.player.dsp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class StretchTest {

    private fun dc(size: Int, level: Float = 0.5f) = FloatArray(size) { level }

    private fun middleMean(samples: FloatArray, from: Double = 0.2, to: Double = 0.8): Double {
        val start = (samples.size * from).toInt()
        val end = (samples.size * to).toInt()
        var sum = 0.0
        for (i in start until end) sum += samples[i]
        return sum / (end - start)
    }

    @Test
    fun `wsola produces the requested output length`() {
        val input = dc(8_192)
        val output = Wsola.stretch(input, 2.0)
        assertEquals(16_384, output.size)
    }

    @Test
    fun `wsola keeps the level of a steady signal`() {
        val output = Wsola.stretch(dc(8_192, 0.5f), 1.5)
        assertEquals(0.5, middleMean(output), 0.05)
    }

    @Test
    fun `wsola shortens when the ratio is below one`() {
        val output = Wsola.stretch(dc(8_192), 0.5)
        assertEquals(4_096, output.size)
    }

    @Test
    fun `phase vocoder produces the requested output length`() {
        val output = PhaseVocoder.stretch(dc(8_192), 2.0)
        assertEquals(16_384, output.size)
    }

    @Test
    fun `phase vocoder keeps a steady signal reasonably intact`() {
        val output = PhaseVocoder.stretch(dc(8_192, 0.5f), 1.5)
        assertEquals(0.5, middleMean(output), 0.15)
    }

    @Test
    fun `both stretchers leave an identity ratio alone`() {
        val input = dc(4_096)
        assertTrue(Wsola.stretch(input, 1.0).contentEquals(input))
        assertTrue(PhaseVocoder.stretch(input, 1.0).contentEquals(input))
    }

    @Test
    fun `stretching a short buffer does not crash`() {
        val tiny = FloatArray(64) { 0.1f }
        assertTrue(Wsola.stretch(tiny, 2.0).isNotEmpty())
        assertTrue(PhaseVocoder.stretch(tiny, 2.0).isNotEmpty())
    }

    @Test
    fun `wsola output contains no silence hole in the middle`() {
        val output = Wsola.stretch(dc(8_192, 0.4f), 2.0)
        val mid = output.size / 2
        for (i in mid until mid + 256) {
            assertTrue("sample $i is silent", abs(output[i]) > 0.2f)
        }
    }
}
