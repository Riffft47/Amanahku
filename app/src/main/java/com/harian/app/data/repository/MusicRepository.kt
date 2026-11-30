package com.harian.app.data.repository

import com.harian.app.data.local.dao.MusicDao
import com.harian.app.data.local.entity.FavoriteEntity
import com.harian.app.data.local.entity.PlaylistEntity
import com.harian.app.data.local.entity.PlaylistSongEntity
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MusicRepository @Inject constructor(private val dao: MusicDao) {
    fun observePlaylists(): Flow<List<PlaylistEntity>> = dao.observePlaylists()
    suspend fun playlistsOnce(): List<PlaylistEntity> = dao.playlistsOnce()
    suspend fun insertPlaylist(playlist: PlaylistEntity): Long = dao.insertPlaylist(playlist)
    suspend fun deletePlaylist(id: Long) = dao.deletePlaylist(id)
    fun observeSongs(playlistId: Long): Flow<List<PlaylistSongEntity>> = dao.observeSongs(playlistId)
    suspend fun playlistSongsOnce(): List<PlaylistSongEntity> = dao.playlistSongsOnce()
    suspend fun addSong(entry: PlaylistSongEntity) = dao.addSong(entry)
    suspend fun removeSong(playlistId: Long, songId: String) = dao.removeSong(playlistId, songId)
    fun observeFavorites(): Flow<List<FavoriteEntity>> = dao.observeFavorites()
    suspend fun favoritesOnce(): List<FavoriteEntity> = dao.favoritesOnce()
    suspend fun addFavorite(entry: FavoriteEntity) = dao.addFavorite(entry)
    suspend fun removeFavorite(songId: String) = dao.removeFavorite(songId)
}
