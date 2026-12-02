package com.wave.player.dsp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class FftTest {

    @Test
    fun `forward then inverse returns the original signal`() {
        val size = 64
        val fft = Fft(size)
        val original = DoubleArray(size) { i ->
            sin(2.0 * PI * 5 * i / size) + 0.4 * sin(2.0 * PI * 11 * i / size)
        }
        val real = original.copyOf()
        val imag = DoubleArray(size)

        fft.forward(real, imag)
        fft.inverse(real, imag)

        for (i in 0 until size) {
            assertEquals("sample $i", original[i], real[i], 1e-9)
            assertEquals("imag $i", 0.0, imag[i], 1e-9)
        }
    }

    @Test
    fun `a constant signal puts all energy in bin zero`() {
        val size = 32
        val fft = Fft(size)
        val real = DoubleArray(size) { 1.0 }
        val imag = DoubleArray(size)

        fft.forward(real, imag)

        assertEquals("DC real", size.toDouble(), real[0], 1e-9)
        assertEquals("DC imag", 0.0, imag[0], 1e-9)
        for (k in 1 until size) {
            assertEquals("bin $k is empty", 0.0, real[k], 1e-9)
            assertEquals("bin $k imag", 0.0, imag[k], 1e-9)
        }
    }

    @Test
    fun `a pure tone peaks at its own bin`() {
        val size = 64
        val bin = 7
        val fft = Fft(size)
        val real = DoubleArray(size) { i -> sin(2.0 * PI * bin * i / size) }
        val imag = DoubleArray(size)

        fft.forward(real, imag)

        val magnitudes = DoubleArray(size) { k -> kotlin.math.hypot(real[k], imag[k]) }
        val peak = magnitudes.indices.maxByOrNull { magnitudes[it] } ?: -1
        assertEquals(bin, peak)
        assertTrue("peak is strong", magnitudes[peak] > size / 4.0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `size must be a power of two`() {
        Fft(100)
    }
}
