package com.wave.player.util

import java.util.Locale

/** mm:ss, or h:mm:ss once the track passes an hour. */
fun formatTime(millis: Long): String {
    val total = (millis.coerceAtLeast(0L) / 1000L)
    val hours = total / 3600
    val minutes = (total % 3600) / 60
    val seconds = total % 60
    return if (hours > 0) {
        String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
    } else {
        String.format(Locale.US, "%d:%02d", minutes, seconds)
    }
}

/** "1.25×" with as few decimals as honesty allows. */
fun formatSpeed(speed: Float): String {
    val rounded = Math.round(speed * 100f) / 100f
    return when {
        rounded == rounded.toInt().toFloat() -> "${rounded.toInt()}×"
        else -> {
            var text = String.format(Locale.US, "%.2f", rounded)
            while (text.endsWith("0")) text = text.dropLast(1)
            if (text.endsWith(".")) text = text.dropLast(1)
            "${text}×"
        }
    }
}

/** "+3" / "-2" / "0" semitones. */
fun formatSemitones(semitones: Float): String {
    val rounded = Math.round(semitones)
    return when {
        rounded > 0 -> "+$rounded"
        else -> "$rounded"
    }
}
