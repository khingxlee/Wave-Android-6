package com.wave.player.player

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.wave.player.data.Track
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Transient playback state the UI renders. */
data class PlayerUiState(
    val connected: Boolean = false,
    val currentTrack: Track? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val speed: Float = 1f,
    val pitchSemitones: Float = 0f,
    val loopStartMs: Long? = null,
    val loopEndMs: Long? = null,
    val queue: List<Track> = emptyList()
)

/**
 * Thin wrapper over a MediaController.
 *
 * The UI never touches the player directly: it asks for an intent (play this,
 * seek there, slow down) and observes [state]. That keeps playback rules in one
 * place and means the same rules apply whether the request came from the screen,
 * the notification or a headset button.
 */
class PlaybackController(private val context: Context) {

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private var controller: MediaController? = null
    private var future: ListenableFuture<MediaController>? = null
    private var pendingQueue: List<Track> = emptyList()
    private var pendingIndex: Int = 0
    private var pendingPlay: Boolean = false
    private var pendingSpeed: Float = 1f
    private var pendingPitchSemitones: Float = 0f
    private var pendingLoop: Pair<Long, Long>? = null

    fun connect() {
        if (future != null) return
        val token = SessionToken(
            context,
            ComponentName(context, PlaybackService::class.java)
        )
        val built = MediaController.Builder(context, token).buildAsync()
        future = built
        built.addListener(
            {
                runCatching { built.get() }.onSuccess { mediaController ->
                    controller = mediaController
                    attach(mediaController)
                    _state.value = _state.value.copy(connected = true)
                    applyPending(mediaController)
                }
            },
            ContextCompat.getMainExecutor(context)
        )
    }

    private fun attach(mediaController: MediaController) {
        mediaController.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.value = _state.value.copy(isPlaying = isPlaying)
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    _state.value = _state.value.copy(durationMs = mediaController.duration)
                }
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val track = mediaItem?.toTrack() ?: return
                _state.value = _state.value.copy(
                    currentTrack = track,
                    durationMs = mediaController.duration.coerceAtLeast(track.durationMs)
                )
            }

            override fun onPlaybackParametersChanged(playbackParameters: androidx.media3.common.PlaybackParameters) {
                _state.value = _state.value.copy(
                    speed = playbackParameters.speed,
                    pitchSemitones = semitonesOf(playbackParameters.pitch)
                )
            }
        })
    }

    private fun applyPending(mediaController: MediaController) {
        if (pendingQueue.isNotEmpty()) {
            mediaController.setMediaItems(
                pendingQueue.map { it.toMediaItem() },
                pendingIndex.coerceIn(0, pendingQueue.lastIndex),
                0L
            )
            mediaController.prepare()
            if (pendingPlay) mediaController.play()
            pendingQueue = emptyList()
        }
        mediaController.setPlaybackParameters(
            androidx.media3.common.PlaybackParameters(
                pendingSpeed,
                pitchMultiplier(pendingPitchSemitones)
            )
        )
        pendingLoop?.let { (start, end) ->
            _state.value = _state.value.copy(loopStartMs = start, loopEndMs = end)
        }
    }

    fun play(tracks: List<Track>, index: Int) {
        if (tracks.isEmpty()) return
        _state.value = _state.value.copy(
            queue = tracks,
            currentTrack = tracks.getOrNull(index),
            loopStartMs = null,
            loopEndMs = null
        )
        val mediaController = controller
        if (mediaController == null) {
            pendingQueue = tracks
            pendingIndex = index
            pendingPlay = true
            connect()
            return
        }
        mediaController.setMediaItems(tracks.map { it.toMediaItem() }, index, 0L)
        mediaController.prepare()
        mediaController.play()
    }

    fun togglePlayPause() {
        controller?.let { if (it.isPlaying) it.pause() else it.play() }
    }

    fun next() = controller?.seekToNextMediaItem()
    fun previous() = controller?.seekToPreviousMediaItem()
    fun seekTo(positionMs: Long) = controller?.seekTo(positionMs)

    fun setSpeed(speed: Float) {
        pendingSpeed = speed
        val mediaController = controller ?: return
        mediaController.setPlaybackParameters(
            androidx.media3.common.PlaybackParameters(
                speed,
                pitchMultiplier(pendingPitchSemitones)
            )
        )
        _state.value = _state.value.copy(speed = speed)
    }

    fun setPitchSemitones(semitones: Float) {
        pendingPitchSemitones = semitones
        val mediaController = controller ?: return
        mediaController.setPlaybackParameters(
            androidx.media3.common.PlaybackParameters(
                pendingSpeed,
                pitchMultiplier(semitones)
            )
        )
        _state.value = _state.value.copy(pitchSemitones = semitones)
    }

    fun resetSpeedAndPitch() {
        setSpeed(1f)
        setPitchSemitones(0f)
    }

    fun setLoop(startMs: Long, endMs: Long) {
        val start = minOf(startMs, endMs)
        val end = maxOf(startMs, endMs)
        pendingLoop = start to end
        _state.value = _state.value.copy(loopStartMs = start, loopEndMs = end)
    }

    fun clearLoop() {
        pendingLoop = null
        _state.value = _state.value.copy(loopStartMs = null, loopEndMs = null)
    }

    /** Called from a position ticker: jumps back to A when we pass B. */
    fun enforceLoop(positionMs: Long) {
        val start = _state.value.loopStartMs ?: return
        val end = _state.value.loopEndMs ?: return
        if (positionMs >= end && end > start) {
            controller?.seekTo(start)
            _state.value = _state.value.copy(positionMs = start)
        }
    }

    fun syncPosition() {
        val mediaController = controller ?: return
        _state.value = _state.value.copy(
            positionMs = mediaController.currentPosition.coerceAtLeast(0L),
            durationMs = mediaController.duration.coerceAtLeast(0L)
        )
    }

    fun release() {
        future?.let { MediaController.releaseFuture(it) }
        future = null
        controller = null
        _state.value = _state.value.copy(connected = false)
    }

    private fun Track.toMediaItem(): MediaItem =
        MediaItem.Builder()
            .setUri(uri)
            .setMediaId(uri)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(title)
                    .setArtist(artist)
                    .setAlbumTitle(album)
                    .build()
            )
            .build()

    private fun MediaItem.toTrack(): Track? {
        val metadata = mediaMetadata
        return Track(
            uri = localConfiguration?.uri?.toString() ?: mediaId,
            title = metadata.title?.toString() ?: "Untitled",
            artist = metadata.artist?.toString() ?: "Unknown artist",
            album = metadata.albumTitle?.toString() ?: "Unknown album",
            durationMs = 0L
        )
    }

    companion object {
        /** Pitch is a frequency multiplier: nine semitones up is 2^(9/12). */
        fun pitchMultiplier(semitones: Float): Float =
            Math.pow(2.0, semitones / 12.0).toFloat()

        fun semitonesOf(multiplier: Float): Float =
            (12.0 * Math.log(multiplier.toDouble().coerceAtLeast(0.0001)) / Math.log(2.0)).toFloat()
    }
}
