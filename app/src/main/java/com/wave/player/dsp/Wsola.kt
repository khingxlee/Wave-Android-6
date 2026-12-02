package com.wave.player.dsp

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * WSOLA — Waveform Similarity Overlap-Add.
 *
 * Time-domain time stretching. Frames are cut at a fixed analysis hop and laid
 * down at a different synthesis hop; before each splice we search a small window
 * for the offset where the waveform lines up best, which is what keeps the joins
 * from clicking or sounding hollow.
 *
 * Cheap enough to run on a phone and very good on voice and single instruments.
 * Dense mixes want the phase vocoder instead.
 */
object Wsola {

    fun stretch(input: FloatArray, ratio: Double): FloatArray {
        require(ratio > 0.0) { "ratio must be positive" }
        if (input.isEmpty()) return FloatArray(0)
        if (input.size <= FRAME) return input.copyOf()
        if (ratio == 1.0) return input.copyOf()

        val hopIn = max(1, (HOP_OUT / ratio).roundToInt())
        val target = max(FRAME, (input.size * ratio).toInt())
        val maxStart = input.size - FRAME

        val output = FloatArray(target)
        val weight = FloatArray(target)
        val window = FloatArray(FRAME) { i ->
            (0.5 - 0.5 * cos(2.0 * PI * i / (FRAME - 1))).toFloat()
        }

        // Frame count comes from the output length, not the input length, so a
        // stretch never loses the tail of the track. Once the read position runs
        // past the end we hold on the final frame instead of stopping early.
        var frameIndex = 0
        while (true) {
            val outPos = frameIndex * HOP_OUT
            if (outPos + FRAME > target) break

            val center = min(frameIndex * hopIn, maxStart)
            var bestStart = center
            var bestScore = Double.NEGATIVE_INFINITY

            var offset = -SEARCH_RADIUS
            while (offset <= SEARCH_RADIUS) {
                val start = (center + offset).coerceIn(0, maxStart)
                var score = 0.0
                for (i in 0 until FRAME) {
                    score += input[start + i] * input[center + i]
                }
                if (score > bestScore) {
                    bestScore = score
                    bestStart = start
                }
                offset += 4
            }

            for (i in 0 until FRAME) {
                output[outPos + i] += input[bestStart + i] * window[i]
                weight[outPos + i] += window[i]
            }

            frameIndex++
        }

        for (i in output.indices) {
            if (weight[i] > 1e-6f) output[i] /= weight[i]
        }
        return output
    }

    private const val FRAME = 1024
    private const val HOP_OUT = 256
    private const val SEARCH_RADIUS = 128
}
