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
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.wave.player.dsp.StretchMethod

@Composable
fun SettingsScreen(
    stretchMethod: StretchMethod,
    trackCount: Int,
    onStretchMethod: (StretchMethod) -> Unit,
    onRescan: () -> Unit,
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
                Text(text = "Settings", style = MaterialTheme.typography.headlineMedium)
                Text(
                    text = "Export quality and library",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Button(onClick = onBack) { Text("Back") }
        }

        Spacer(Modifier.height(24.dp))

        SectionTitle("Stretch engine")
        Text(
            text = "Used when exporting audio. Playback uses the platform's real-time engine so changes are instant.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))

        MethodOption(
            title = "Time domain (WSOLA)",
            body = "Cuts the audio into overlapping frames and lines them up by waveform similarity. Clear and natural on voice and single instruments, and light on the battery.",
            selected = stretchMethod == StretchMethod.TIME_DOMAIN,
            onSelect = { onStretchMethod(StretchMethod.TIME_DOMAIN) }
        )
        Spacer(Modifier.height(8.dp))
        MethodOption(
            title = "Spectral (phase vocoder)",
            body = "Analyses each frame's frequencies and rebuilds the phase. Holds up better on dense mixes, at the cost of a slight shimmer and softer transients.",
            selected = stretchMethod == StretchMethod.SPECTRAL,
            onSelect = { onStretchMethod(StretchMethod.SPECTRAL) }
        )

        Spacer(Modifier.height(24.dp))
        HorizontalDivider()
        Spacer(Modifier.height(24.dp))

        SectionTitle("Library")
        Text(
            text = "$trackCount tracks found on this device.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(12.dp))
        Button(onClick = onRescan, modifier = Modifier.fillMaxWidth()) {
            Text("Rescan music library")
        }

        Spacer(Modifier.height(24.dp))
        HorizontalDivider()
        Spacer(Modifier.height(24.dp))

        SectionTitle("How the sound is changed")
        Text(
            text = "Speed and pitch are separate because they are built from two primitives. " +
                "Changing the playback rate changes both at once, the way a tape machine does. " +
                "To move one without the other, Wave first stretches the audio in time, then " +
                "resamples it: stretching changes duration only, resampling changes pitch and " +
                "duration together, so the two cancel out in whichever direction you did not want.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(24.dp))
        HorizontalDivider()
        Spacer(Modifier.height(24.dp))

        SectionTitle("About")
        Text(
            text = "Wave 0.1.0 — a practice player for speed and pitch. " +
                "Built with Kotlin, Jetpack Compose and Media3. Audio processing is our own: " +
                "WSOLA, a phase vocoder, a linear resampler and a WAV writer.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}

@Composable
private fun MethodOption(
    title: String,
    body: String,
    selected: Boolean,
    onSelect: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, onClick = onSelect)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            RadioButton(selected = selected, onClick = onSelect)
            Column {
                Text(text = title, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
