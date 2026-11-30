package com.harian.app.data.music

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object MediaStoreScanner {

    /** Membaca file audio lokal dari MediaStore (butuh izin READ_MEDIA_AUDIO / READ_EXTERNAL_STORAGE). */
    suspend fun scan(context: Context): List<AudioTrack> = withContext(Dispatchers.IO) {
        val result = mutableListOf<AudioTrack>()
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.IS_MUSIC
        )
        try {
            context.contentResolver.query(
                MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                projection,
                "${MediaStore.Audio.Media.IS_MUSIC} != 0",
                null,
                "${MediaStore.Audio.Media.TITLE} ASC"
            )?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                    result += AudioTrack(
                        id = id.toString(),
                        title = cursor.getString(titleCol) ?: "Tanpa judul",
                        artist = cursor.getString(artistCol) ?: "Artis tidak dikenal",
                        album = cursor.getString(albumCol) ?: "Album tidak dikenal",
                        durationMs = cursor.getLong(durationCol),
                        uri = uri.toString()
                    )
                }
            }
        } catch (_: SecurityException) {
            // Izin belum diberikan; kembalikan daftar kosong.
        } catch (_: Exception) {
            // MediaStore gagal diakses.
        }
        result
    }
}
