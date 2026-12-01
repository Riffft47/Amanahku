package com.harian.app.presentation.music

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.harian.app.data.local.entity.FavoriteEntity
import com.harian.app.data.local.entity.PlaylistEntity
import com.harian.app.data.local.entity.PlaylistSongEntity
import com.harian.app.data.music.AudioTrack
import com.harian.app.data.music.AudiusApi
import com.harian.app.data.music.MediaStoreScanner
import com.harian.app.data.music.OnlineTrack
import com.harian.app.data.repository.MusicRepository
import com.harian.app.services.PlaybackService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MusicUiState(
    val tracks: List<AudioTrack> = emptyList(),
    val filtered: List<AudioTrack> = emptyList(),
    val query: String = "",
    val scanning: Boolean = false,
    val permissionDenied: Boolean = false,
    val currentTrack: AudioTrack? = null,
    val currentOnlineId: String? = null,
    val nowTitle: String = "",
    val nowArtist: String = "",
    val nowArtwork: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val shuffle: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val online: Boolean = false,
    val favorites: Set<String> = emptySet(),
    val playlists: List<PlaylistEntity> = emptyList(),
    val onlineTracks: List<OnlineTrack> = emptyList(),
    val onlineLoading: Boolean = false,
    val onlineError: String? = null,
    val onlineQuery: String = "",
    val volume: Float = 1f,
    val message: String? = null
)

@HiltViewModel
class MusicViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repo: MusicRepository,
    private val player: ExoPlayer
) : ViewModel() {

    private val _state = MutableStateFlow(MusicUiState())
    val state: StateFlow<MusicUiState> = _state

    init {
        repo.observeFavorites().onEach { favs ->
            _state.value = _state.value.copy(favorites = favs.map { it.songId }.toSet())
        }.launchIn(viewModelScope)
        repo.observePlaylists().onEach { lists ->
            _state.value = _state.value.copy(playlists = lists)
        }.launchIn(viewModelScope)

        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                _state.value = _state.value.copy(isPlaying = isPlaying)
            }

            override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
                val metadata = mediaItem?.mediaMetadata
                val mediaId = mediaItem?.mediaId
                _state.value = _state.value.copy(
                    nowTitle = metadata?.title?.toString() ?: "",
                    nowArtist = metadata?.artist?.toString() ?: "",
                    nowArtwork = metadata?.artworkUri?.toString(),
                    currentOnlineId = mediaId?.takeIf { it.startsWith("online:") }?.removePrefix("online:"),
                    durationMs = player.duration.coerceAtLeast(0)
                )
            }
        })

        viewModelScope.launch {
            while (true) {
                delay(500)
                if (_state.value.nowTitle.isNotEmpty()) {
                    _state.value = _state.value.copy(
                        positionMs = player.currentPosition.coerceAtLeast(0),
                        durationMs = player.duration.coerceAtLeast(
                            _state.value.currentTrack?.durationMs ?: 0L
                        )
                    )
                }
                val online = isOnline()
                if (online != _state.value.online) {
                    _state.value = _state.value.copy(online = online)
                }
            }
        }
        scan()
        loadOnline()
    }

    private fun isOnline(): Boolean = try {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    } catch (_: Exception) {
        false
    }

    // ---------- Musik lokal ----------

    fun scan() {
        viewModelScope.launch {
            _state.value = _state.value.copy(scanning = true)
            val tracks = MediaStoreScanner.scan(context)
            _state.value = _state.value.copy(
                tracks = tracks,
                filtered = filter(tracks, _state.value.query),
                scanning = false,
                permissionDenied = tracks.isEmpty()
            )
        }
    }

    private fun filter(tracks: List<AudioTrack>, query: String): List<AudioTrack> {
        if (query.isBlank()) return tracks
        val q = query.lowercase()
        return tracks.filter {
            it.title.lowercase().contains(q) || it.artist.lowercase().contains(q) || it.album.lowercase().contains(q)
        }
    }

    fun setQuery(query: String) {
        _state.value = _state.value.copy(query = query, filtered = filter(_state.value.tracks, query))
    }

    private fun ensureService() {
        try {
            context.startService(Intent(context, PlaybackService::class.java))
        } catch (_: Exception) {
            // Pembatasan background start; playback tetap berjalan di proses ini.
        }
    }

    private fun localMediaItem(track: AudioTrack): MediaItem =
        MediaItem.Builder()
            .setUri(track.uri)
            .setMediaId(track.id)
            .setMediaMetadata(
                MediaMetadata.Builder()
                    .setTitle(track.title)
                    .setArtist(track.artist)
                    .setAlbumTitle(track.album)
                    .build()
            )
            .build()

    fun playTrack(track: AudioTrack) {
        val queue = _state.value.filtered.ifEmpty { _state.value.tracks }
        if (queue.isEmpty()) return
        ensureService()
        player.stop()
        player.clearMediaItems()
        queue.forEach { player.addMediaItem(localMediaItem(it)) }
        val index = queue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        player.prepare()
        player.seekTo(index, 0)
        player.playWhenReady = true
        _state.value = _state.value.copy(
            currentTrack = track,
            currentOnlineId = null,
            nowTitle = track.title,
            nowArtist = track.artist,
            nowArtwork = null,
            durationMs = track.durationMs
        )
    }

    // ---------- Musik online (Audius) ----------

    fun loadOnline() {
        viewModelScope.launch {
            _state.value = _state.value.copy(onlineLoading = true, onlineError = null)
            val result = if (_state.value.onlineQuery.isBlank()) {
                AudiusApi.trending()
            } else {
                AudiusApi.search(_state.value.onlineQuery)
            }
            result.fold(
                onSuccess = { tracks ->
                    _state.value = _state.value.copy(onlineTracks = tracks, onlineLoading = false)
                },
                onFailure = { error ->
                    _state.value = _state.value.copy(
                        onlineLoading = false,
                        onlineError = error.message ?: "Gagal memuat musik online."
                    )
                }
            )
        }
    }

    fun setOnlineQuery(query: String) {
        _state.value = _state.value.copy(onlineQuery = query)
    }

    fun playOnline(track: OnlineTrack) {
        val queue = _state.value.onlineTracks.ifEmpty { listOf(track) }
        ensureService()
        player.stop()
        player.clearMediaItems()
        queue.forEach { t ->
            player.addMediaItem(
                MediaItem.Builder()
                    .setUri(t.streamUrl)
                    .setMediaId("online:${t.id}")
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(t.title)
                            .setArtist(t.artist)
                            .setArtworkUri(t.artworkUrl?.let { android.net.Uri.parse(it) })
                            .build()
                    )
                    .build()
            )
        }
        val index = queue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        player.prepare()
        player.seekTo(index, 0)
        player.playWhenReady = true
        _state.value = _state.value.copy(
            currentTrack = null,
            currentOnlineId = track.id,
            nowTitle = track.title,
            nowArtist = track.artist,
            nowArtwork = track.artworkUrl,
            durationMs = track.durationMs
        )
    }

    // ---------- Kontrol pemutar ----------

    fun togglePlayPause() {
        if (player.isPlaying) {
            player.pause()
        } else if (player.mediaItemCount == 0) {
            _state.value.filtered.firstOrNull()?.let { playTrack(it) }
                ?: _state.value.onlineTracks.firstOrNull()?.let { playOnline(it) }
        } else {
            ensureService()
            player.play()
        }
    }

    fun next() {
        if (player.hasNextMediaItem()) player.seekToNextMediaItem()
    }

    fun previous() {
        if (player.hasPreviousMediaItem()) player.seekToPreviousMediaItem()
        else player.seekTo(0)
    }

    fun seekTo(ms: Long) {
        player.seekTo(ms)
        _state.value = _state.value.copy(positionMs = ms)
    }

    fun toggleShuffle() {
        val newValue = !_state.value.shuffle
        player.shuffleModeEnabled = newValue
        _state.value = _state.value.copy(shuffle = newValue)
    }

    fun cycleRepeat() {
        val next = when (_state.value.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        player.repeatMode = next
        _state.value = _state.value.copy(repeatMode = next)
    }

    fun setVolume(value: Float) {
        player.volume = value.coerceIn(0f, 1f)
        _state.value = _state.value.copy(volume = player.volume)
    }

    // ---------- Playlist & favorit ----------

    fun toggleFavorite(track: AudioTrack) {
        viewModelScope.launch {
            if (track.id in _state.value.favorites) repo.removeFavorite(track.id)
            else repo.addFavorite(FavoriteEntity(songId = track.id, addedAt = System.currentTimeMillis()))
        }
    }

    fun toggleFavoriteOnline(track: OnlineTrack) {
        viewModelScope.launch {
            val key = "online:${track.id}"
            if (key in _state.value.favorites) repo.removeFavorite(key)
            else repo.addFavorite(FavoriteEntity(songId = key, addedAt = System.currentTimeMillis()))
        }
    }

    fun createPlaylist(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.insertPlaylist(PlaylistEntity(name = name.trim(), createdAt = System.currentTimeMillis()))
            _state.value = _state.value.copy(message = "Playlist dibuat.")
        }
    }

    fun deletePlaylist(playlist: PlaylistEntity) {
        viewModelScope.launch { repo.deletePlaylist(playlist.id) }
    }

    fun addToPlaylist(playlistId: Long, track: AudioTrack) {
        viewModelScope.launch {
            repo.addSong(PlaylistSongEntity(playlistId = playlistId, songId = track.id))
            _state.value = _state.value.copy(message = "Lagu ditambahkan ke playlist.")
        }
    }

    fun playPlaylist(playlistId: Long) {
        viewModelScope.launch {
            val entries = repo.playlistSongsOnce().filter { it.playlistId == playlistId }
            val tracks = entries.mapNotNull { entry -> _state.value.tracks.firstOrNull { it.id == entry.songId } }
            if (tracks.isEmpty()) {
                _state.value = _state.value.copy(message = "Playlist belum berisi lagu dari perangkat ini.")
                return@launch
            }
            ensureService()
            player.stop()
            player.clearMediaItems()
            tracks.forEach { player.addMediaItem(localMediaItem(it)) }
            player.prepare()
            player.seekTo(0, 0)
            player.playWhenReady = true
            _state.value = _state.value.copy(
                currentTrack = tracks.first(),
                nowTitle = tracks.first().title,
                nowArtist = tracks.first().artist,
                nowArtwork = null
            )
        }
    }

    fun clearMessage() {
        _state.value = _state.value.copy(message = null)
    }
}
