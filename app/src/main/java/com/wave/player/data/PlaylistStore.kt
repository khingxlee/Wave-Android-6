package com.wave.player.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * Playlists, kept in SharedPreferences as JSON.
 *
 * A database would be overkill for a list of URIs, and SharedPreferences keeps
 * the whole feature in one file with no schema migration to worry about yet.
 */
class PlaylistStore(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("wave.playlists", Context.MODE_PRIVATE)

    fun load(): List<Playlist> {
        val raw = prefs.getString(KEY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            (0 until array.length()).mapNotNull { i ->
                val obj = array.optJSONObject(i) ?: return@mapNotNull null
                val id = obj.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val name = obj.optString("name").takeIf { it.isNotBlank() } ?: "Playlist"
                val uris = obj.optJSONArray("tracks")?.let { tracks ->
                    (0 until tracks.length()).map { tracks.optString(it) }
                        .filter { it.isNotBlank() }
                } ?: emptyList()
                Playlist(id = id, name = name, trackUris = uris)
            }
        }.getOrDefault(emptyList())
    }

    fun save(playlists: List<Playlist>) {
        val array = JSONArray()
        playlists.forEach { playlist ->
            array.put(
                JSONObject().apply {
                    put("id", playlist.id)
                    put("name", playlist.name)
                    put("tracks", JSONArray(playlist.trackUris))
                }
            )
        }
        prefs.edit().putString(KEY, array.toString()).apply()
    }

    fun create(name: String): Playlist =
        Playlist(id = UUID.randomUUID().toString(), name = name.trim(), trackUris = emptyList())

    private companion object {
        const val KEY = "items"
    }
}
