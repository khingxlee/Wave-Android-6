package com.wave.player.dsp

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Minimal in-place radix-2 FFT.
 *
 * The phase vocoder needs a forward and inverse transform, and pulling in a
 * full DSP dependency for that would hide the interesting part. This is the
 * whole algorithm: bit-reversal permutation, then log2(n) butterfly passes.
 */
class Fft(val size: Int) {

    init {
        require(size >= 2 && ((size and (size - 1)) == 0)) { "FFT size must be a power of two" }
    }

    fun forward(real: DoubleArray, imag: DoubleArray) {
        require(real.size == size && imag.size == size) { "buffers must match FFT size" }
        bitReverse(real, imag)

        var len = 2
        while (len <= size) {
            val angle = -2.0 * PI / len
            val wReal = cos(angle)
            val wImag = sin(angle)
            var start = 0
            while (start < size) {
                var curReal = 1.0
                var curImag = 0.0
                val half = len / 2
                for (j in 0 until half) {
                    val aReal = real[start + j]
                    val aImag = imag[start + j]
                    val bReal = real[start + j + half]
                    val bImag = imag[start + j + half]

                    val tReal = bReal * curReal - bImag * curImag
                    val tImag = bReal * curImag + bImag * curReal

                    real[start + j] = aReal + tReal
                    imag[start + j] = aImag + tImag
                    real[start + j + half] = aReal - tReal
                    imag[start + j + half] = aImag - tImag

                    val nextReal = curReal * wReal - curImag * wImag
                    curImag = curReal * wImag + curImag * wReal
                    curReal = nextReal
                }
                start += len
            }
            len *= 2
        }
    }

    fun inverse(real: DoubleArray, imag: DoubleArray) {
        require(real.size == size && imag.size == size) { "buffers must match FFT size" }
        for (i in 0 until size) imag[i] = -imag[i]
        forward(real, imag)
        val scale = 1.0 / size
        for (i in 0 until size) {
            real[i] *= scale
            imag[i] = -imag[i] * scale
        }
    }

    private fun bitReverse(real: DoubleArray, imag: DoubleArray) {
        var j = 0
        for (i in 1 until size) {
            var bit = size shr 1
            while ((j and bit) != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j or bit
            if (i < j) {
                val tr = real[i]
                real[i] = real[j]
                real[j] = tr
                val ti = imag[i]
                imag[i] = imag[j]
                imag[j] = ti
            }
        }
    }
}
