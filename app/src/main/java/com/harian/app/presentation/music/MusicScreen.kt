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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.RepeatOne
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.common.Player
import coil.compose.AsyncImage
import com.harian.app.data.music.AudioTrack
import com.harian.app.data.music.OnlineTrack
import com.harian.app.ui.components.EmptyState
import com.harian.app.ui.components.HarianCard
import com.harian.app.ui.components.SectionHeader

@Composable
fun MusicScreen(viewModel: MusicViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsState()
    var tab by remember { mutableStateOf(0) }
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

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
        Spacer(Modifier.height(10.dp))
        SectionHeader(
            title = "Musik",
            subtitle = if (state.online) "Perangkat & online (Audius)" else "Mode offline"
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 8.dp)) {
            FilterChip(selected = tab == 0, onClick = { tab = 0 }, label = { Text("Perangkat") })
            FilterChip(selected = tab == 1, onClick = { tab = 1 }, label = { Text("Online") })
            Spacer(Modifier.weight(1f))
            IconButton(onClick = {
                if (tab == 0) permissionLauncher.launch(audioPermission) else viewModel.loadOnline()
            }) {
                Icon(Icons.Filled.Refresh, contentDescription = "Muat ulang")
            }
        }

        if (tab == 0) {
            OutlinedTextField(
                value = state.query,
                onValueChange = viewModel::setQuery,
                label = { Text("Cari lagu, artis, album") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                singleLine = true
            )
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                Icon(Icons.Filled.MusicNote, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Volume", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 6.dp))
                Slider(value = state.volume, onValueChange = viewModel::setVolume, modifier = Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { permissionLauncher.launch(audioPermission) }) { Text("Pindai musik") }
                OutlinedButton(onClick = { createPlaylist = true }) { Text("Playlist baru") }
            }
            if (state.scanning) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Memindai perangkat…", style = MaterialTheme.typography.bodySmall)
                }
            }

            LazyColumn(modifier = Modifier.weight(1f).padding(top = 4.dp)) {
                if (state.playlists.isNotEmpty()) {
                    item { SectionHeader("Playlist") }
                    items(state.playlists) { playlist ->
                        HarianCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp), modifier = Modifier.padding(vertical = 4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(playlist.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                TextButton(onClick = { viewModel.playPlaylist(playlist.id) }) { Text("Putar") }
                                TextButton(onClick = { viewModel.deletePlaylist(playlist) }) { Text("Hapus") }
                            }
                        }
                    }
                }
                if (state.filtered.isNotEmpty()) {
                    item { SectionHeader("${state.filtered.size} lagu di perangkat") }
                }
                items(state.filtered, key = { it.id }) { track ->
                    LocalTrackRow(
                        track = track,
                        isCurrent = state.currentTrack?.id == track.id,
                        isFavorite = track.id in state.favorites,
                        onPlay = { viewModel.playTrack(track) },
                        onFavorite = { viewModel.toggleFavorite(track) },
                        onAddToPlaylist = { playlistTarget = track }
                    )
                }
                if (state.filtered.isEmpty() && !state.scanning) {
                    item {
                        EmptyState(
                            title = "Belum ada lagu",
                            message = "Beri izin akses audio lalu tekan Pindai musik. Aplikasi hanya membaca file audio lokal.",
                            icon = Icons.Filled.MusicNote
                        )
                    }
                }
                item { Spacer(Modifier.height(8.dp)) }
            }
        } else {
            OutlinedTextField(
                value = state.onlineQuery,
                onValueChange = viewModel::setOnlineQuery,
                label = { Text("Cari lagu di Audius") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                singleLine = true,
                trailingIcon = {
                    TextButton(onClick = { viewModel.loadOnline() }) { Text("Cari") }
                }
            )
            Text(
                "Streaming legal dari Audius (artis mengunggah sendiri). Butuh koneksi internet.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 6.dp)
            )
            if (state.onlineLoading) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(8.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Memuat dari Audius…", style = MaterialTheme.typography.bodySmall)
                }
            }
            state.onlineError?.let { error ->
                HarianCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CloudOff, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(10.dp))
                        Text(error, style = MaterialTheme.typography.bodySmall)
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { viewModel.loadOnline() }) { Text("Coba lagi") }
                }
            }
            LazyColumn(modifier = Modifier.weight(1f)) {
                if (state.onlineTracks.isNotEmpty() && state.onlineQuery.isBlank()) {
                    item { SectionHeader("Trending di Audius") }
                }
                items(state.onlineTracks, key = { it.id }) { track ->
                    OnlineTrackRow(
                        track = track,
                        isCurrent = state.currentOnlineId == track.id,
                        isFavorite = "online:${track.id}" in state.favorites,
                        onPlay = { viewModel.playOnline(track) },
                        onFavorite = { viewModel.toggleFavoriteOnline(track) }
                    )
                }
                item { Spacer(Modifier.height(8.dp)) }
            }
        }

        if (state.nowTitle.isNotEmpty()) {
            NowPlayingBar(
                state = state,
                onToggle = viewModel::togglePlayPause,
                onNext = viewModel::next,
                onPrev = viewModel::previous,
                onSeek = viewModel::seekTo,
                onShuffle = viewModel::toggleShuffle,
                onRepeat = viewModel::cycleRepeat
            )
            Spacer(Modifier.height(8.dp))
        }
    }

    if (createPlaylist) {
        AlertDialog(
            onDismissRequest = { createPlaylist = false },
            title = { Text("Playlist baru") },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("Nama playlist") },
                    shape = RoundedCornerShape(14.dp)
                )
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.createPlaylist(newName)
                    newName = ""
                    createPlaylist = false
                }) { Text("Buat") }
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
                        state.playlists.forEach { playlist ->
                            Text(
                                playlist.name,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.addToPlaylist(playlist.id, track)
                                        playlistTarget = null
                                    }
                                    .padding(vertical = 12.dp),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { playlistTarget = null }) { Text("Tutup") } }
        )
    }

    state.message?.let { message ->
        AlertDialog(
            onDismissRequest = viewModel::clearMessage,
            confirmButton = { TextButton(onClick = viewModel::clearMessage) { Text("OK") } },
            text = { Text(message) }
        )
    }
}

@Composable
private fun ArtworkBox(artworkUrl: String?, size: Int, fallbackIcon: Boolean = true) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(RoundedCornerShape((size / 4).dp))
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (artworkUrl != null) {
            AsyncImage(
                model = artworkUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        if (artworkUrl == null && fallbackIcon) {
            Icon(Icons.Filled.MusicNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun LocalTrackRow(
    track: AudioTrack,
    isCurrent: Boolean,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onFavorite: () -> Unit,
    onAddToPlaylist: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onPlay)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArtworkBox(artworkUrl = null, size = 44)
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
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onFavorite) {
            Icon(
                if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = "Favorit",
                tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
        IconButton(onClick = onAddToPlaylist) {
            Icon(Icons.Filled.PlaylistAdd, contentDescription = "Tambah ke playlist", modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun OnlineTrackRow(
    track: OnlineTrack,
    isCurrent: Boolean,
    isFavorite: Boolean,
    onPlay: () -> Unit,
    onFavorite: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onPlay)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArtworkBox(artworkUrl = track.artworkUrl, size = 48)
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
                track.artist,
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onFavorite) {
            Icon(
                if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                contentDescription = "Favorit",
                tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun NowPlayingBar(
    state: MusicUiState,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeek: (Long) -> Unit,
    onShuffle: () -> Unit,
    onRepeat: () -> Unit
) {
    HarianCard(contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ArtworkBox(artworkUrl = state.nowArtwork, size = 46)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(state.nowTitle, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    state.nowArtist.ifBlank { "Memutar" },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onPrev) { Icon(Icons.Filled.SkipPrevious, contentDescription = "Sebelumnya", modifier = Modifier.size(22.dp)) }
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable(onClick = onToggle),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (state.isPlaying) "Jeda" else "Putar",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
            IconButton(onClick = onNext) { Icon(Icons.Filled.SkipNext, contentDescription = "Berikutnya", modifier = Modifier.size(22.dp)) }
        }
        val duration = if (state.durationMs > 0) state.durationMs else 1L
        Slider(
            value = state.positionMs.toFloat().coerceIn(0f, duration.toFloat()),
            onValueChange = { onSeek(it.toLong()) },
            valueRange = 0f..duration.toFloat().coerceAtLeast(1f),
            modifier = Modifier.fillMaxWidth()
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(formatMs(state.positionMs), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row {
                IconButton(onClick = onShuffle) {
                    Icon(
                        Icons.Filled.Shuffle, contentDescription = "Acak", modifier = Modifier.size(18.dp),
                        tint = if (state.shuffle) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onRepeat) {
                    Icon(
                        if (state.repeatMode == Player.REPEAT_MODE_ONE) Icons.Filled.RepeatOne else Icons.Filled.Repeat,
                        contentDescription = "Ulangi", modifier = Modifier.size(18.dp),
                        tint = if (state.repeatMode != Player.REPEAT_MODE_OFF) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(formatMs(duration), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 12.dp))
            }
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSeconds = ms / 1000
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}
