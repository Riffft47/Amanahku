package com.harian.app.presentation.music

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.common.Player
import com.harian.app.data.music.AudioTrack
import com.harian.app.ui.components.HarianCard
import com.harian.app.ui.components.SectionTitle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MusicScreen(viewModel: MusicViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    var createPlaylist by remember { mutableStateOf(false) }
    var playlistTarget by remember { mutableStateOf<AudioTrack?>(null) }
    var newName by remember { mutableStateOf("") }

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) viewModel.scan() }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Musik", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
            Text(
                if (state.online) "Online" else "Offline",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Text(
            "Putar file audio lokal dari perangkatmu. Streaming online memerlukan API resmi penyedia — tidak tersedia, jadi aplikasi tidak memutar sumber ilegal.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = state.query,
            onValueChange = viewModel::setQuery,
            label = { Text("Cari lagu, artis, album") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { permissionLauncher.launch(audioPermission) }) { Text("Pindai musik") }
            Button(onClick = { createPlaylist = true }) { Text("Playlist baru") }
        }
        Spacer(Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Volume", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(64.dp))
            Slider(value = state.volume, onValueChange = viewModel::setVolume, modifier = Modifier.weight(1f))
        }
        if (state.scanning) {
            Text("Memindai…", style = MaterialTheme.typography.bodyMedium)
        } else if (state.tracks.isEmpty()) {
            HarianCard {
                Text("Belum ada lagu ditemukan. Berikan izin akses audio lalu tekan Pindai musik.", style = MaterialTheme.typography.bodyMedium)
            }
        }

        LazyColumn(modifier = Modifier.weight(1f)) {
            if (state.playlists.isNotEmpty()) {
                item { SectionTitle("Playlist") }
                items(state.playlists) { playlist ->
                    HarianCard(modifier = Modifier.padding(vertical = 4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(playlist.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                            TextButton(onClick = { viewModel.playPlaylist(playlist.id) }) { Text("Putar") }
                            TextButton(onClick = { viewModel.deletePlaylist(playlist) }) { Text("Hapus") }
                        }
                    }
                }
            }
            item { SectionTitle("Lagu (${state.filtered.size})") }
            items(state.filtered, key = { it.id }) { track ->
                TrackRow(
                    track = track,
                    isCurrent = state.currentTrack?.id == track.id,
                    isFavorite = track.id in state.favorites,
                    onPlay = { viewModel.playTrack(track) },
                    onFavorite = { viewModel.toggleFavorite(track) },
                    onAddToPlaylist = { playlistTarget = track }
                )
            }
        }

        state.currentTrack?.let { track ->
            Spacer(Modifier.height(8.dp))
            NowPlayingBar(
                track = track,
                state = state,
                onToggle = viewModel::togglePlayPause,
                onNext = viewModel::next,
                onPrev = viewModel::previous,
                onSeek = viewModel::seekTo,
                onShuffle = viewModel::toggleShuffle,
                onRepeat = viewModel::cycleRepeat
            )
        }
    }

    if (createPlaylist) {
        AlertDialog(
            onDismissRequest = { createPlaylist = false },
            title = { Text("Playlist baru") },
            text = { OutlinedTextField(value = newName, onValueChange = { newName = it }, label = { Text("Nama playlist") }) },
            confirmButton = {
                Button(onClick = { viewModel.createPlaylist(newName); newName = ""; createPlaylist = false }) { Text("Buat") }
            },
            dismissButton = { TextButton(onClick = { createPlaylist = false }) { Text("Batal") } }
        )
    }

    playlistTarget?.let { track ->
        AlertDialog(
            onDismissRequest = { playlistTarget = null },
            title = { Text("Tambah ke playlist") },
            text = {
                Column {
                    if (state.playlists.isEmpty()) {
                        Text("Belum ada playlist. Buat playlist terlebih dahulu.")
                    } else {
                        state.playlists.forEach { p ->
                            Text(
                                p.name,
                                modifier = Modifier.fillMaxWidth().clickable {
                                    viewModel.addToPlaylist(p.id, track)
                                    playlistTarget = null
                                }.padding(vertical = 12.dp),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { playlistTarget = null }) { Text("Tutup") } }
        )
    }

    state.message?.let { msg ->
        AlertDialog(
            onDismissRequest = viewModel::clearMessage,
            confirmButton = { TextButton(onClick = viewModel::clearMessage) { Text("OK") } },
            text = { Text(msg) }
        )
    }
}

@Composable
private fun TrackRow(
    track: AudioTrack,
    isCurrent: Boolean,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onPlay)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(44.dp).clip(RoundedCornerShape(12.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                track.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            Text(
                "${track.artist} · ${track.album}",
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onFavorite) {
            Icon(
                if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = "Favorit",
                tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onAddToPlaylist) {
            Icon(Icons.Filled.PlaylistAdd, contentDescription = "Tambah ke playlist")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NowPlayingBar(
    track: AudioTrack,
    state: MusicUiState,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeek: (Long) -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier.fillMaxWidth().background(
                Brush.verticalGradient(
                    listOf(MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), MaterialTheme.colorScheme.surfaceVariant)
                )
            )
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(track.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(track.artist, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                val duration = if (state.durationMs > 0) state.durationMs else track.durationMs
                Slider(
                    value = state.positionMs.toFloat().coerceIn(0f, duration.toFloat().coerceAtLeast(1f)),
                    onValueChange = { onSeek(it.toLong()) },
                    valueRange = 0f..duration.toFloat().coerceAtLeast(1f)
                )
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    Text(formatMs(state.positionMs), style = MaterialTheme.typography.labelSmall)
                    Text(formatMs(duration), style = MaterialTheme.typography.labelSmall)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onShuffle) {
                        Icon(
                            Icons.Filled.Shuffle, contentDescription = "Shuffle",
                            tint = if (state.shuffle) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onPrev) { Icon(Icons.Filled.SkipPrevious, contentDescription = "Sebelumnya") }
                    IconButton(onClick = onToggle) {
                        Icon(
                            if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = if (state.isPlaying) "Jeda" else "Putar",
                            modifier = Modifier.size(40.dp)
                        )
                    }
                    IconButton(onClick = onNext) { Icon(Icons.Filled.SkipNext, contentDescription = "Berikutnya") }
                    IconButton(onClick = onRepeat) {
                        Icon(
                            if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                            contentDescription = "Ulangi",
                            tint = if (state.repeatMode != Player.REPEAT_MODE_OFF) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSeconds = ms / 1000
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}
