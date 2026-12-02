package com.wave.player

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.wave.player.audio.PcmDecoder
import com.wave.player.data.Playlist
import com.wave.player.data.PlaylistStore
import com.wave.player.data.SettingsStore
import com.wave.player.data.Track
import com.wave.player.dsp.PitchShifter
import com.wave.player.dsp.StretchMethod
import com.wave.player.dsp.WavWriter
import com.wave.player.player.PlaybackController
import com.wave.player.player.PlayerUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** Library scan status. */
sealed interface LibraryState {
    data object Idle : LibraryState
    data object Scanning : LibraryState
    data class Ready(val tracks: List<Track>) : LibraryState
    data class Failed(val message: String) : LibraryState
}

/** Result of one export run. */
data class ExportUiState(
    val running: Boolean = false,
    val progress: Float = 0f,
    val stage: String = "",
    val message: String? = null,
    val outputPath: String? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val playlistStore = PlaylistStore(application)
    private val settings = SettingsStore(application)
    private val playback = PlaybackController(application)

    val playerState: StateFlow<PlayerUiState> = playback.state

    private val _library = MutableStateFlow<LibraryState>(LibraryState.Idle)
    val library: StateFlow<LibraryState> = _library.asStateFlow()

    private val _playlists = MutableStateFlow(playlistStore.load())
    val playlists: StateFlow<List<Playlist>> = _playlists.asStateFlow()

    private val _stretchMethod = MutableStateFlow(settings.stretchMethod)
    val stretchMethod: StateFlow<StretchMethod> = _stretchMethod.asStateFlow()

    private val _export = MutableStateFlow(ExportUiState())
    val export: StateFlow<ExportUiState> = _export.asStateFlow()

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    init {
        playback.connect()
        playback.setSpeed(settings.speed)
        playback.setPitchSemitones(settings.pitchSemitones)
        startPositionTicker()
    }

    // ---- library -----------------------------------------------------------

    fun scanLibrary() {
        if (_library.value is LibraryState.Scanning) return
        viewModelScope.launch {
            _library.value = LibraryState.Scanning
            val result = runCatching { com.wave.player.data.MusicLibrary.scan(getApplication()) }
            _library.value = result.fold(
                onSuccess = { LibraryState.Ready(it) },
                onFailure = { LibraryState.Failed(it.message ?: "Could not read the music library") }
            )
        }
    }

    fun onQueryChange(value: String) {
        _query.value = value
    }

    fun visibleTracks(): List<Track> {
        val all = (_library.value as? LibraryState.Ready)?.tracks ?: return emptyList()
        val needle = _query.value.trim()
        if (needle.isEmpty()) return all
        return all.filter { track ->
            track.title.contains(needle, ignoreCase = true) ||
                track.artist.contains(needle, ignoreCase = true) ||
                track.album.contains(needle, ignoreCase = true)
        }
    }

    // ---- playback ----------------------------------------------------------

    fun playTrack(track: Track) {
        val queue = visibleTracks().ifEmpty { listOf(track) }
        val index = queue.indexOfFirst { it.uri == track.uri }.coerceAtLeast(0)
        playback.play(queue, index)
    }

    fun playPlaylist(playlist: Playlist) {
        val all = (_library.value as? LibraryState.Ready)?.tracks ?: emptyList()
        val queue = playlist.trackUris.mapNotNull { uri -> all.firstOrNull { it.uri == uri } }
        if (queue.isEmpty()) return
        playback.play(queue, 0)
    }

    fun togglePlayPause() = playback.togglePlayPause()
    fun next() = playback.next()
    fun previous() = playback.previous()
    fun seekTo(positionMs: Long) = playback.seekTo(positionMs)

    fun setSpeed(speed: Float) {
        val clamped = speed.coerceIn(MIN_SPEED, MAX_SPEED)
        playback.setSpeed(clamped)
        settings.speed = clamped
    }

    fun setPitchSemitones(semitones: Float) {
        val clamped = semitones.coerceIn(MIN_SEMITONES, MAX_SEMITONES)
        playback.setPitchSemitones(clamped)
        settings.pitchSemitones = clamped
    }

    fun resetSpeedAndPitch() {
        playback.resetSpeedAndPitch()
        settings.speed = 1f
        settings.pitchSemitones = 0f
    }

    /** Sets loop A on the first call, then B, then clears. */
    fun markLoopPoint() {
        val current = playback.state.value
        val position = current.positionMs
        when {
            current.loopStartMs == null -> playback.setLoop(position, position + 2_000L)
            current.loopEndMs == null -> playback.setLoop(current.loopStartMs, position)
            else -> {
                playback.clearLoop()
                playback.setLoop(current.loopStartMs, position)
            }
        }
    }

    fun clearLoop() = playback.clearLoop()

    fun setStretchMethod(method: StretchMethod) {
        _stretchMethod.value = method
        settings.stretchMethod = method
    }

    // ---- playlists ---------------------------------------------------------

    fun createPlaylist(name: String): Boolean {
        if (name.isBlank()) return false
        val playlist = playlistStore.create(name)
        val updated = _playlists.value + playlist
        _playlists.value = updated
        playlistStore.save(updated)
        return true
    }

    fun deletePlaylist(id: String) {
        val updated = _playlists.value.filterNot { it.id == id }
        _playlists.value = updated
        playlistStore.save(updated)
    }

    fun addToPlaylist(id: String, track: Track) {
        val updated = _playlists.value.map { playlist ->
            if (playlist.id == id && track.uri !in playlist.trackUris) {
                playlist.copy(trackUris = playlist.trackUris + track.uri)
            } else {
                playlist
            }
        }
        _playlists.value = updated
        playlistStore.save(updated)
    }

    fun removeFromPlaylist(id: String, trackUri: String) {
        val updated = _playlists.value.map { playlist ->
            if (playlist.id == id) {
                playlist.copy(trackUris = playlist.trackUris - trackUri)
            } else {
                playlist
            }
        }
        _playlists.value = updated
        playlistStore.save(updated)
    }

    // ---- export ------------------------------------------------------------

    fun exportCurrent(method: StretchMethod = _stretchMethod.value) {
        val state = playback.state.value
        val track = state.currentTrack ?: return
        if (_export.value.running) return

        viewModelScope.launch {
            _export.value = ExportUiState(running = true, progress = 0f, stage = "Reading audio")
            try {
                val decoded = withContext(Dispatchers.IO) {
                    PcmDecoder.decode(getApplication(), Uri.parse(track.uri))
                }
                _export.value = _export.value.copy(progress = 0.2f, stage = "Changing pitch and speed")

                val speed = state.speed.toDouble()
                val semitones = state.pitchSemitones.toDouble()
                val processed = withContext(Dispatchers.Default) {
                    PitchShifter.apply(decoded.samples, speed, semitones, method)
                }
                _export.value = _export.value.copy(progress = 0.85f, stage = "Writing WAV")

                val file = withContext(Dispatchers.IO) {
                    val dir = File(getApplication<Application>().getExternalFilesDir(null), "exports")
                    if (!dir.exists()) dir.mkdirs()
                    val safeName = track.title.replace(Regex("[^A-Za-z0-9 _-]"), "_").take(60)
                    val target = File(dir, "$safeName.wav")
                    WavWriter.write(target, processed, decoded.sampleRate, channels = 1)
                    target
                }

                _export.value = ExportUiState(
                    running = false,
                    progress = 1f,
                    stage = "Done",
                    message = "Saved ${file.name}",
                    outputPath = file.absolutePath
                )
            } catch (error: Throwable) {
                _export.value = ExportUiState(
                    running = false,
                    progress = 0f,
                    message = error.message ?: "Export failed"
                )
            }
        }
    }

    fun dismissExportMessage() {
        _export.value = _export.value.copy(message = null)
    }

    // ---- housekeeping ------------------------------------------------------

    private fun startPositionTicker() {
        viewModelScope.launch {
            while (isActive) {
                playback.syncPosition()
                playback.enforceLoop(playback.state.value.positionMs)
                delay(250L)
            }
        }
    }

    override fun onCleared() {
        playback.release()
        super.onCleared()
    }

    companion object {
        const val MIN_SPEED = 0.25f
        const val MAX_SPEED = 4f
        const val MIN_SEMITONES = -24f
        const val MAX_SEMITONES = 24f
    }
}
