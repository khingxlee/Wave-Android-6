package com.wave.player.dsp

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.round
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Phase vocoder time stretching.
 *
 * The signal is cut into overlapping frames and transformed. Each bin's phase is
 * advanced by the amount a steady sinusoid at that bin would have advanced, plus
 * the deviation the actual signal showed. Resynthesising from magnitude and the
 * accumulated phase gives a new duration at the original frequencies.
 *
 * Better than WSOLA on full mixes, at the cost of some "phasiness" and softened
 * transients unless extra transient handling is added.
 */
object PhaseVocoder {

    fun stretch(
        input: FloatArray,
        ratio: Double,
        frameSize: Int = 2048,
        hopOut: Int = 512
    ): FloatArray {
        require(ratio > 0.0) { "ratio must be positive" }
        if (input.isEmpty()) return FloatArray(0)
        if (input.size <= frameSize) return input.copyOf()
        if (ratio == 1.0) return input.copyOf()

        val fft = Fft(frameSize)
        val hopIn = max(1, (hopOut / ratio).roundToInt())
        val target = max(frameSize, (input.size * ratio).toInt())
        val maxStart = input.size - frameSize

        val output = FloatArray(target)
        val weight = FloatArray(target)
        val window = DoubleArray(frameSize) { i ->
            0.5 - 0.5 * cos(2.0 * PI * i / (frameSize - 1))
        }

        val real = DoubleArray(frameSize)
        val imag = DoubleArray(frameSize)
        val lastPhase = DoubleArray(frameSize / 2 + 1)
        val sumPhase = DoubleArray(frameSize / 2 + 1)
        val expected = DoubleArray(frameSize / 2 + 1) { k ->
            2.0 * PI * k * hopIn / frameSize
        }

        var frameIndex = 0
        var firstFrame = true

        while (true) {
            val outPos = frameIndex * hopOut
            if (outPos + frameSize > target) break

            val inPos = min(frameIndex * hopIn, maxStart)

            for (i in 0 until frameSize) {
                real[i] = input[inPos + i] * window[i]
                imag[i] = 0.0
            }
            fft.forward(real, imag)

            for (k in 0..frameSize / 2) {
                val re = real[k]
                val im = imag[k]
                val magnitude = hypot(re, im)
                val phase = atan2(im, re)

                if (firstFrame) {
                    sumPhase[k] = phase
                } else {
                    var delta = phase - lastPhase[k] - expected[k]
                    delta -= 2.0 * PI * round(delta / (2.0 * PI))
                    sumPhase[k] += (expected[k] + delta) * hopOut / hopIn
                }
                lastPhase[k] = phase

                real[k] = magnitude * cos(sumPhase[k])
                imag[k] = magnitude * sin(sumPhase[k])

                if (k in 1 until frameSize / 2) {
                    real[frameSize - k] = real[k]
                    imag[frameSize - k] = -imag[k]
                }
            }

            fft.inverse(real, imag)

            for (i in 0 until frameSize) {
                output[outPos + i] += (real[i] * window[i]).toFloat()
                weight[outPos + i] += (window[i] * window[i]).toFloat()
            }

            firstFrame = false
            frameIndex++
        }

        for (i in output.indices) {
            if (weight[i] > 1e-6f) output[i] /= weight[i]
        }
        return output
    }
}
