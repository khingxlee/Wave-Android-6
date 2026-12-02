package com.wave.player.dsp

import kotlin.math.pow

/** Which stretching algorithm the user picked in Settings. */
enum class StretchMethod { TIME_DOMAIN, SPECTRAL }

/**
 * Pitch and speed, built out of two primitives.
 *
 * Pitch shift: stretch the audio by 1/ratio, then resample by ratio. The
 * resample changes the pitch and puts the duration back where it started.
 *
 * Speed change: stretch only. Duration changes, pitch does not.
 */
object PitchShifter {

    fun stretch(input: FloatArray, ratio: Double, method: StretchMethod): FloatArray =
        when (method) {
            StretchMethod.TIME_DOMAIN -> Wsola.stretch(input, ratio)
            StretchMethod.SPECTRAL -> PhaseVocoder.stretch(input, ratio)
        }

    fun shiftSemitones(
        input: FloatArray,
        semitones: Double,
        method: StretchMethod
    ): FloatArray {
        if (input.isEmpty() || semitones == 0.0) return input.copyOf()
        val ratio = 2.0.pow(semitones / 12.0)
        val stretched = stretch(input, 1.0 / ratio, method)
        return Resampler.resample(stretched, ratio)
    }

    /**
     * Applies both controls the way the export screen asks for them.
     *
     * @param speed 1.0 is unchanged, 2.0 is double speed.
     * @param semitones positive shifts up.
     */
    fun apply(
        input: FloatArray,
        speed: Double,
        semitones: Double,
        method: StretchMethod
    ): FloatArray {
        require(speed > 0.0) { "speed must be positive" }
        if (input.isEmpty()) return input.copyOf()
        val pitched = shiftSemitones(input, semitones, method)
        if (speed == 1.0) return pitched
        return stretch(pitched, 1.0 / speed, method)
    }
}
