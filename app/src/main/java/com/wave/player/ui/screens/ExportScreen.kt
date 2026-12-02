package com.wave.player.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wave.player.ExportUiState
import com.wave.player.dsp.StretchMethod
import com.wave.player.ui.components.ThinProgress
import com.wave.player.util.formatSemitones
import com.wave.player.util.formatSpeed

/**
 * Export: renders the current speed/pitch choice to a WAV file.
 *
 * WAV first, on purpose. It isolates the DSP from any encoder, so if the result
 * sounds wrong we know it is the algorithm and not the codec.
 */
@Composable
fun ExportScreen(
    title: String?,
    speed: Float,
    pitchSemitones: Float,
    method: StretchMethod,
    state: ExportUiState,
    onMethodChange: (StretchMethod) -> Unit,
    onExport: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "Export", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "Render this speed and pitch to a file",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            TextButton(onClick = onBack) { Text("Back") }
        }

        Spacer(Modifier.height(24.dp))

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = title ?: "Nothing selected",
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Speed ${formatSpeed(speed)}  ·  Pitch ${formatSemitones(pitchSemitones)} st  ·  Mono WAV",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        Text("Engine", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        MethodRow(
            title = "WSOLA (time domain)",
            selected = method == StretchMethod.TIME_DOMAIN,
            onSelect = { onMethodChange(StretchMethod.TIME_DOMAIN) }
        )
        MethodRow(
            title = "Phase vocoder (spectral)",
            selected = method == StretchMethod.SPECTRAL,
            onSelect = { onMethodChange(StretchMethod.SPECTRAL) }
        )

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = onExport,
            enabled = !state.running && title != null,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (state.running) "Working…" else "Export WAV")
        }

        if (state.running || state.progress > 0f) {
            Spacer(Modifier.height(16.dp))
            ThinProgress(progress = state.progress)
            Spacer(Modifier.height(8.dp))
            Text(
                text = state.stage,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        state.message?.let { message ->
            Spacer(Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    state.outputPath?.let { path ->
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = path,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(
            text = "Files are written to this app's own folder, so no storage permission is needed. " +
                "Export runs on a background thread and keeps the screen usable.",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun MethodRow(title: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onSelect)
            .padding(vertical = 4.dp)
    ) {
        RadioButton(selected = selected, onClick = onSelect)
        Text(text = title, style = MaterialTheme.typography.bodyLarge)
    }
}
