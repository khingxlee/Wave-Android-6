package com.wave.player.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import java.util.Random

/**
 * A waveform strip with a playhead and an optional loop region.
 *
 * The bar heights are derived from the track URI, so the same track always looks
 * the same and the shape reads as audio rather than noise. This is a visual
 * stand-in until real peak data is extracted at import time.
 */
@Composable
fun WaveformStrip(
    seed: String,
    progress: Float,
    loopStart: Float?,
    loopEnd: Float?,
    onSeek: (Float) -> Unit,
    modifier: Modifier = Modifier,
    barCount: Int = 96
) {
    val heights = remember(seed, barCount) {
        val random = Random(seed.hashCode().toLong())
        FloatArray(barCount) {
            val envelope = 0.35f + 0.65f * Math.abs(
                Math.sin((it.toFloat() / barCount) * Math.PI * 2.2)
            ).toFloat()
            (0.18f + 0.82f * random.nextFloat()) * envelope
        }
    }

    val baseColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.30f)
    val playedColor = MaterialTheme.colorScheme.primary
    val loopColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)
    val playheadColor = MaterialTheme.colorScheme.secondary

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(96.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    onSeek((offset.x / size.width).coerceIn(0f, 1f))
                }
            }
    ) {
        if (heights.isEmpty()) return@Canvas

        val gap = size.width / heights.size
        val barWidth = (gap * 0.55f).coerceAtLeast(1.5f)
        val radius = CornerRadius(barWidth / 2f, barWidth / 2f)

        loopStart?.let { start ->
            loopEnd?.let { end ->
                drawRect(
                    color = loopColor,
                    topLeft = Offset(size.width * start, 0f),
                    size = Size(size.width * (end - start), size.height)
                )
            }
        }

        heights.forEachIndexed { index, value ->
            val fraction = (index + 0.5f) / heights.size
            val barHeight = (size.height * value).coerceAtLeast(3.dp.toPx())
            val top = (size.height - barHeight) / 2f
            drawRoundRect(
                color = if (fraction <= progress) playedColor else baseColor,
                topLeft = Offset(index * gap + (gap - barWidth) / 2f, top),
                size = Size(barWidth, barHeight),
                cornerRadius = radius
            )
        }

        val playheadX = (size.width * progress).coerceIn(0f, size.width)
        drawRect(
            color = playheadColor,
            topLeft = Offset(playheadX - 1.5f, 0f),
            size = Size(3f, size.height)
        )
    }
}

/** Small solid progress bar used for export progress. */
@Composable
fun ThinProgress(progress: Float, modifier: Modifier = Modifier) {
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val fillColor = MaterialTheme.colorScheme.primary
    Canvas(modifier = modifier.fillMaxWidth().height(6.dp)) {
        val radius = CornerRadius(size.height / 2f, size.height / 2f)
        drawRoundRect(color = trackColor, size = size, cornerRadius = radius)
        drawRoundRect(
            color = fillColor,
            size = Size(size.width * progress.coerceIn(0f, 1f), size.height),
            cornerRadius = radius
        )
    }
}
