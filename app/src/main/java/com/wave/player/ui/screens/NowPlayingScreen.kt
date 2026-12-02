package com.wave.player.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wave.player.MainViewModel
import com.wave.player.player.PlayerUiState
import com.wave.player.ui.components.WaveformStrip
import com.wave.player.ui.theme.Indigo10
import com.wave.player.ui.theme.Indigo40
import com.wave.player.ui.theme.Indigo80
import com.wave.player.util.formatSemitones
import com.wave.player.util.formatSpeed
import com.wave.player.util.formatTime

/**
 * Now Playing: art, waveform, transport, and the two controls the app exists for.
 *
 * Layout order follows the original: identity first, then the timeline, then
 * transport, then speed and pitch as a matched pair so the eye can compare them.
 */
@Composable
fun NowPlayingScreen(
    state: PlayerUiState,
    onSeek: (Long) -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSpeed: (Float) -> Unit,
    onPitch: (Float) -> Unit,
    onReset: () -> Unit,
    onMarkLoop: () -> Unit,
    onClearLoop: () -> Unit,
    onExport: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = state.currentTrack
    val duration = if (state.durationMs > 0) state.durationMs else track?.durationMs ?: 0L
    val progress = if (duration > 0) {
        (state.positionMs.toFloat() / duration).coerceIn(0f, 1f)
    } else 0f

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Close player")
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = "NOW PLAYING",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onExport) {
                Icon(Icons.Default.FileDownload, contentDescription = "Export audio")
            }
        }

        Spacer(Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.linearGradient(listOf(Indigo40, Indigo10))
                ),
            contentAlignment = Alignment.Center
        ) {
            WaveformStrip(
                seed = track?.uri ?: "wave",
                progress = progress,
                loopStart = null,
                loopEnd = null,
                onSeek = {},
                modifier = Modifier.padding(horizontal = 28.dp).height(120.dp)
            )
        }

        Spacer(Modifier.height(24.dp))

        Text(
            text = track?.title ?: "Nothing playing",
            style = MaterialTheme.typography.headlineMedium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = track?.artist ?: "Choose a track from your library",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )

        Spacer(Modifier.height(20.dp))

        WaveformStrip(
            seed = track?.uri ?: "wave",
            progress = progress,
            loopStart = state.loopStartMs?.let { if (duration > 0) it.toFloat() / duration else null },
            loopEnd = state.loopEndMs?.let { if (duration > 0) it.toFloat() / duration else null },
            onSeek = { fraction -> onSeek((fraction * duration).toLong()) }
        )

        Row(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = formatTime(state.positionMs),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = formatTime(duration),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            IconButton(onClick = onPrevious, modifier = Modifier.size(56.dp)) {
                Icon(
                    Icons.Default.SkipPrevious,
                    contentDescription = "Previous track",
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(Modifier.width(20.dp))
            FilledIconButton(
                onClick = onTogglePlay,
                modifier = Modifier.size(76.dp)
            ) {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (state.isPlaying) "Pause" else "Play",
                    modifier = Modifier.size(40.dp)
                )
            }
            Spacer(Modifier.width(20.dp))
            IconButton(onClick = onNext, modifier = Modifier.size(56.dp)) {
                Icon(
                    Icons.Default.SkipNext,
                    contentDescription = "Next track",
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        ControlBlock(
            label = "Speed",
            value = formatSpeed(state.speed),
            supporting = "Pitch stays the same",
            sliderValue = state.speed,
            range = MainViewModel.MIN_SPEED..MainViewModel.MAX_SPEED,
            steps = 0,
            onChange = onSpeed,
            onStep = { onSpeed(state.speed + 0.05f) },
            onStepBack = { onSpeed(state.speed - 0.05f) }
        )

        Spacer(Modifier.height(8.dp))

        ControlBlock(
            label = "Pitch",
            value = "${formatSemitones(state.pitchSemitones)} st",
            supporting = "Speed stays the same",
            sliderValue = state.pitchSemitones,
            range = MainViewModel.MIN_SEMITONES..MainViewModel.MAX_SEMITONES,
            steps = 47,
            onChange = onPitch,
            onStep = { onPitch(Math.round(state.pitchSemitones) + 1f) },
            onStepBack = { onPitch(Math.round(state.pitchSemitones) - 1f) }
        )

        Spacer(Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onMarkLoop,
                modifier = Modifier.weight(1f)
            ) {
                Text(if (state.loopStartMs == null) "Set loop A" else "Set loop B")
            }
            if (state.loopStartMs != null) {
                OutlinedButton(onClick = onClearLoop, modifier = Modifier.weight(1f)) {
                    Text("Clear loop")
                }
            } else {
                Button(onClick = onReset, modifier = Modifier.weight(1f)) {
                    Text("Reset")
                }
            }
        }

        if (state.loopStartMs != null && state.loopEndMs != null) {
            Spacer(Modifier.height(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Looping ${formatTime(state.loopStartMs)} – ${formatTime(state.loopEndMs)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(10.dp)
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = onReset,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurface
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Back to original speed and pitch")
        }

        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun ControlBlock(
    label: String,
    value: String,
    supporting: String,
    sliderValue: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    onChange: (Float) -> Unit,
    onStep: () -> Unit,
    onStepBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = label, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = sliderValue.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            steps = steps
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onStepBack) { Text("−") }
            OutlinedButton(onClick = onStep) { Text("+") }
            Spacer(Modifier.weight(1f))
        }
    }
}
