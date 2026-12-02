package com.wave.player.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistPlay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wave.player.LibraryState
import com.wave.player.MainViewModel
import com.wave.player.data.Track
import com.wave.player.ui.screens.AddToPlaylistDialog
import com.wave.player.ui.screens.ExportScreen
import com.wave.player.ui.screens.LibraryScreen
import com.wave.player.ui.screens.NowPlayingScreen
import com.wave.player.ui.screens.PlaylistsScreen
import com.wave.player.ui.screens.SettingsScreen

private enum class Route { Library, Playlists, Settings, Player, Export }

private val Route.showsBottomBar: Boolean
    get() = this == Route.Library || this == Route.Playlists || this == Route.Settings

@Composable
fun WaveApp(viewModel: MainViewModel) {
    val context = LocalContext.current
    val library by viewModel.library.collectAsStateWithLifecycle()
    val player by viewModel.playerState.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val method by viewModel.stretchMethod.collectAsStateWithLifecycle()
    val export by viewModel.export.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()

    var route by rememberSaveable { mutableStateOf(Route.Library) }
    var addingTrack by remember { mutableStateOf<Track?>(null) }

    val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    var granted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { result ->
        granted = result
        if (result) viewModel.scanLibrary()
    }

    LaunchedEffect(granted) {
        if (granted) viewModel.scanLibrary()
    }

    BackHandler(enabled = route == Route.Player || route == Route.Export) {
        route = Route.Library
    }

    val tracks = if (library is LibraryState.Ready) viewModel.visibleTracks() else emptyList()

    Scaffold(
        bottomBar = {
            if (route.showsBottomBar) {
                Column {
                    if (player.currentTrack != null) {
                        MiniPlayer(
                            title = player.currentTrack?.title ?: "",
                            subtitle = player.currentTrack?.artist ?: "",
                            isPlaying = player.isPlaying,
                            onToggle = viewModel::togglePlayPause,
                            onOpen = { route = Route.Player }
                        )
                    }
                    NavigationBar {
                        NavigationBarItem(
                            selected = route == Route.Library,
                            onClick = { route = Route.Library },
                            icon = { Icon(Icons.Default.LibraryMusic, contentDescription = null) },
                            label = { Text("Library") }
                        )
                        NavigationBarItem(
                            selected = route == Route.Playlists,
                            onClick = { route = Route.Playlists },
                            icon = { Icon(Icons.Default.PlaylistPlay, contentDescription = null) },
                            label = { Text("Playlists") }
                        )
                        NavigationBarItem(
                            selected = route == Route.Settings,
                            onClick = { route = Route.Settings },
                            icon = { Icon(Icons.Default.Settings, contentDescription = null) },
                            label = { Text("Settings") }
                        )
                    }
                }
            }
        }
    ) { padding ->
        when (route) {
            Route.Library -> LibraryScreen(
                tracks = tracks,
                query = query,
                scanning = library is LibraryState.Scanning,
                hasPermission = granted,
                errorMessage = (library as? LibraryState.Failed)?.message,
                onQueryChange = viewModel::onQueryChange,
                onPlay = { track ->
                    viewModel.playTrack(track)
                    route = Route.Player
                },
                onAddToPlaylist = { addingTrack = it },
                onRequestPermission = { permissionLauncher.launch(permission) },
                onScan = viewModel::scanLibrary,
                modifier = Modifier.padding(padding)
            )

            Route.Playlists -> PlaylistsScreen(
                playlists = playlists,
                onPlay = { playlist ->
                    viewModel.playPlaylist(playlist)
                    if (playlist.size > 0) route = Route.Player
                },
                onCreate = viewModel::createPlaylist,
                onDelete = viewModel::deletePlaylist,
                modifier = Modifier.padding(padding)
            )

            Route.Settings -> SettingsScreen(
                stretchMethod = method,
                trackCount = if (library is LibraryState.Ready) {
                    (library as LibraryState.Ready).tracks.size
                } else 0,
                onStretchMethod = viewModel::setStretchMethod,
                onRescan = viewModel::scanLibrary,
                onBack = { route = Route.Library },
                modifier = Modifier.padding(padding)
            )

            Route.Player -> NowPlayingScreen(
                state = player,
                onSeek = viewModel::seekTo,
                onTogglePlay = viewModel::togglePlayPause,
                onNext = viewModel::next,
                onPrevious = viewModel::previous,
                onSpeed = viewModel::setSpeed,
                onPitch = viewModel::setPitchSemitones,
                onReset = viewModel::resetSpeedAndPitch,
                onMarkLoop = viewModel::markLoopPoint,
                onClearLoop = viewModel::clearLoop,
                onExport = { route = Route.Export },
                onBack = { route = Route.Library },
                modifier = Modifier.padding(padding)
            )

            Route.Export -> ExportScreen(
                title = player.currentTrack?.title,
                speed = player.speed,
                pitchSemitones = player.pitchSemitones,
                method = method,
                state = export,
                onMethodChange = viewModel::setStretchMethod,
                onExport = { viewModel.exportCurrent(method) },
                onBack = { route = Route.Player },
                modifier = Modifier.padding(padding)
            )
        }
    }

    addingTrack?.let { track ->
        AddToPlaylistDialog(
            trackTitle = track.title,
            playlists = playlists,
            onPick = { playlistId ->
                viewModel.addToPlaylist(playlistId, track)
                addingTrack = null
            },
            onDismiss = { addingTrack = null }
        )
    }
}

@Composable
private fun MiniPlayer(
    title: String,
    subtitle: String,
    isPlaying: Boolean,
    onToggle: () -> Unit,
    onOpen: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.size(36.dp),
                onClick = onOpen
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Default.GraphicEq,
                        contentDescription = "Open player",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onToggle) {
                Icon(
                    imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (isPlaying) "Pause" else "Play"
                )
            }
        }
    }
}
