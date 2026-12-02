package com.wave.player.data

import android.content.Context
import com.wave.player.dsp.StretchMethod

/** User preferences. Values are read once at startup and written on change. */
class SettingsStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("wave.settings", Context.MODE_PRIVATE)

    var stretchMethod: StretchMethod
        get() = when (prefs.getString(KEY_METHOD, null)) {
            StretchMethod.SPECTRAL.name -> StretchMethod.SPECTRAL
            else -> StretchMethod.TIME_DOMAIN
        }
        set(value) = prefs.edit().putString(KEY_METHOD, value.name).apply()

    /** Last speed, so reopening the app restores the practice session. */
    var speed: Float
        get() = prefs.getFloat(KEY_SPEED, 1f)
        set(value) = prefs.edit().putFloat(KEY_SPEED, value).apply()

    /** Last pitch offset in semitones. */
    var pitchSemitones: Float
        get() = prefs.getFloat(KEY_PITCH, 0f)
        set(value) = prefs.edit().putFloat(KEY_PITCH, value).apply()

    var followSystemTheme: Boolean
        get() = prefs.getBoolean(KEY_THEME_SYSTEM, true)
        set(value) = prefs.edit().putBoolean(KEY_THEME_SYSTEM, value).apply()

    private companion object {
        const val KEY_METHOD = "stretch_method"
        const val KEY_SPEED = "speed"
        const val KEY_PITCH = "pitch"
        const val KEY_THEME_SYSTEM = "theme_system"
    }
}
