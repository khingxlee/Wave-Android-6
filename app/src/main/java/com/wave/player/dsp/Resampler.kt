package com.wave.player.dsp

import kotlin.math.max
import kotlin.math.min

/**
 * Linear-interpolation resampler.
 *
 * Resampling is the primitive behind both effects: change the rate and you
 * change pitch and duration together. Every pitch shift in this app is a
 * resample plus a compensating time stretch.
 */
object Resampler {

    /**
     * @param ratio output length / input length. 2.0 doubles the length and
     *              halves the pitch; 0.5 halves the length and raises the pitch
     *              by an octave.
     */
    fun resample(input: FloatArray, ratio: Double): FloatArray {
        require(ratio > 0.0) { "ratio must be positive" }
        if (input.isEmpty()) return FloatArray(0)
        if (ratio == 1.0) return input.copyOf()

        val outLength = max(1, (input.size * ratio).toInt())
        val output = FloatArray(outLength)
        val step = 1.0 / ratio
        var position = 0.0

        for (i in 0 until outLength) {
            val index = position.toInt()
            val frac = position - index
            val a = input[min(index, input.size - 1)]
            val b = input[min(index + 1, input.size - 1)]
            output[i] = (a + (b - a) * frac).toFloat()
            position += step
        }
        return output
    }
}
