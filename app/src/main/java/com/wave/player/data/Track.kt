package com.wave.player.data

import android.net.Uri

/**
 * One audio file as the app sees it.
 *
 * [uri] is the only handle we keep: MediaStore ids can change between scans,
 * and content URIs survive rescans, so everything else is display metadata.
 */
data class Track(
    val uri: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val trackNumber: Int = 0
) {
    val id: String get() = uri

    companion object {
        fun fromRow(
            uri: Uri,
            title: String?,
            artist: String?,
            album: String?,
            durationMs: Long,
            trackNumber: Int
        ): Track = Track(
            uri = uri.toString(),
            title = title?.takeIf { it.isNotBlank() } ?: "Untitled",
            artist = artist?.takeIf { it.isNotBlank() } ?: "Unknown artist",
            album = album?.takeIf { it.isNotBlank() } ?: "Unknown album",
            durationMs = durationMs.coerceAtLeast(0L),
            trackNumber = trackNumber
        )
    }
}

/** A named list of track URIs. Order is the play order. */
data class Playlist(
    val id: String,
    val name: String,
    val trackUris: List<String>
) {
    val size: Int get() = trackUris.size
}
