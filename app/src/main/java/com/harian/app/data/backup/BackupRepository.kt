package com.harian.app.data.backup

import com.harian.app.data.local.AppDatabase
import com.harian.app.data.local.entity.ActivityEntity
import com.harian.app.data.local.entity.ActivityCategory
import com.harian.app.data.local.entity.ActivityPriority
import com.harian.app.data.local.entity.AlarmEntity
import com.harian.app.data.local.entity.FavoriteEntity
import com.harian.app.data.local.entity.NoteCategory
import com.harian.app.data.local.entity.NoteEntity
import com.harian.app.data.local.entity.PlaylistEntity
import com.harian.app.data.local.entity.PlaylistSongEntity
import com.harian.app.data.local.entity.PrayerSettingsEntity
import com.harian.app.data.local.entity.RepeatType
import com.harian.app.data.local.entity.SavingGoalEntity
import com.harian.app.data.local.entity.TransactionEntity
import com.harian.app.data.local.entity.TransactionType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Serializable data class AlarmDto(
    val hour: Int, val minute: Int, val label: String = "", val enabled: Boolean = true,
    val repeatDays: List<Int> = emptyList(), val ringtoneUri: String? = null, val snoozeMinutes: Int = 5
)

@Serializable data class ActivityDto(
    val title: String, val description: String = "", val dateEpochDay: Long, val startMinute: Int,
    val endMinute: Int, val category: String = "LAINNYA", val priority: String = "SEDANG",
    val done: Boolean = false, val reminderMinutesBefore: Int = 15, val repeatType: String = "TIDAK"
)

@Serializable data class TransactionDto(
    val type: String, val amount: Long, val category: String, val dateEpochDay: Long, val description: String = ""
)

@Serializable data class SavingGoalDto(
    val name: String, val target: Long, val current: Long = 0, val deadlineEpochDay: Long? = null
)

@Serializable data class NoteDto(
    val title: String = "", val content: String = "", val category: String = "LAINNYA",
    val pinned: Boolean = false, val createdAt: Long, val updatedAt: Long
)

@Serializable data class PlaylistDto(val name: String, val createdAt: Long, val songs: List<String> = emptyList())

@Serializable data class PrayerDto(
    val method: Int = 20, val city: String = "Cirebon", val country: String = "Indonesia",
    val latitude: Double? = null, val longitude: Double? = null,
    val notificationsEnabled: Boolean = true, val adzanEnabled: Boolean = false,
    val volume: Float = 1f, val silentMode: Boolean = false,
    val azanSoundUri: String? = null, val azanDurationSeconds: Int = 120
)

@Serializable data class BackupPayload(
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val alarms: List<AlarmDto> = emptyList(),
    val activities: List<ActivityDto> = emptyList(),
    val transactions: List<TransactionDto> = emptyList(),
    val goals: List<SavingGoalDto> = emptyList(),
    val notes: List<NoteDto> = emptyList(),
    val playlists: List<PlaylistDto> = emptyList(),
    val favorites: List<String> = emptyList(),
    val prayer: PrayerDto = PrayerDto()
)

@Singleton
class BackupRepository @Inject constructor(private val db: AppDatabase) {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }

    suspend fun export(): String = withContext(Dispatchers.IO) {
        val payload = BackupPayload(
            alarms = db.alarmDao().enabledAlarms().map {
                AlarmDto(it.hour, it.minute, it.label, it.enabled, it.repeatDays, it.ringtoneUri, it.snoozeMinutes)
            },
            activities = db.activityDao().getUpcomingOnce(0).map {
                ActivityDto(
                    it.title, it.description, it.dateEpochDay, it.startMinute, it.endMinute,
                    it.category.name, it.priority.name, it.done, it.reminderMinutesBefore, it.repeatType.name
                )
            },
            transactions = db.financeDao().allOnce().map {
                TransactionDto(it.type.name, it.amount, it.category, it.dateEpochDay, it.description)
            },
            goals = db.financeDao().goalsOnce().map { SavingGoalDto(it.name, it.target, it.current, it.deadlineEpochDay) },
            notes = db.noteDao().allOnce().map {
                NoteDto(it.title, it.content, it.category.name, it.pinned, it.createdAt, it.updatedAt)
            },
            playlists = db.musicDao().playlistsOnce().map { p ->
                PlaylistDto(p.name, p.createdAt, db.musicDao().playlistSongsOnce().filter { it.playlistId == p.id }.map { it.songId })
            },
            favorites = db.musicDao().favoritesOnce().map { it.songId },
            prayer = db.prayerDao().getSettings()?.let {
                PrayerDto(
                    it.method, it.city, it.country, it.latitude, it.longitude,
                    it.notificationsEnabled, it.adzanEnabled, it.volume, it.silentMode,
                    it.azanSoundUri, it.azanDurationSeconds
                )
            } ?: PrayerDto()
        )
        json.encodeToString(BackupPayload.serializer(), payload)
    }

    suspend fun restore(raw: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val payload = json.decodeFromString(BackupPayload.serializer(), raw)
            payload.alarms.forEach { a ->
                db.alarmDao().insert(
                    AlarmEntity(hour = a.hour, minute = a.minute, label = a.label, enabled = a.enabled,
                        repeatDays = a.repeatDays, ringtoneUri = a.ringtoneUri, snoozeMinutes = a.snoozeMinutes)
                )
            }
            payload.activities.forEach { a ->
                db.activityDao().insert(
                    ActivityEntity(
                        title = a.title, description = a.description, dateEpochDay = a.dateEpochDay,
                        startMinute = a.startMinute, endMinute = a.endMinute,
                        category = runCatching { ActivityCategory.valueOf(a.category) }.getOrDefault(ActivityCategory.LAINNYA),
                        priority = runCatching { ActivityPriority.valueOf(a.priority) }.getOrDefault(ActivityPriority.SEDANG),
                        done = a.done, reminderMinutesBefore = a.reminderMinutesBefore,
                        repeatType = runCatching { RepeatType.valueOf(a.repeatType) }.getOrDefault(RepeatType.TIDAK)
                    )
                )
            }
            payload.transactions.forEach { t ->
                db.financeDao().insert(
                    TransactionEntity(
                        type = runCatching { TransactionType.valueOf(t.type) }.getOrDefault(TransactionType.PENGELUARAN),
                        amount = t.amount, category = t.category, dateEpochDay = t.dateEpochDay, description = t.description
                    )
                )
            }
            payload.goals.forEach { g ->
                db.financeDao().insertGoal(
                    SavingGoalEntity(name = g.name, target = g.target, current = g.current, deadlineEpochDay = g.deadlineEpochDay)
                )
            }
            payload.notes.forEach { n ->
                db.noteDao().insert(
                    NoteEntity(
                        title = n.title, content = n.content,
                        category = runCatching { NoteCategory.valueOf(n.category) }.getOrDefault(NoteCategory.LAINNYA),
                        pinned = n.pinned, createdAt = n.createdAt, updatedAt = n.updatedAt
                    )
                )
            }
            payload.playlists.forEach { p ->
                val id = db.musicDao().insertPlaylist(PlaylistEntity(name = p.name, createdAt = p.createdAt))
                p.songs.forEach { song -> db.musicDao().addSong(PlaylistSongEntity(id, song)) }
            }
            payload.favorites.forEach { db.musicDao().addFavorite(FavoriteEntity(it, System.currentTimeMillis())) }
            db.prayerDao().saveSettings(
                PrayerSettingsEntity(
                    method = payload.prayer.method, city = payload.prayer.city, country = payload.prayer.country,
                    latitude = payload.prayer.latitude, longitude = payload.prayer.longitude,
                    notificationsEnabled = payload.prayer.notificationsEnabled, adzanEnabled = payload.prayer.adzanEnabled,
                    volume = payload.prayer.volume, silentMode = payload.prayer.silentMode,
                    azanSoundUri = payload.prayer.azanSoundUri,
                    azanDurationSeconds = payload.prayer.azanDurationSeconds
                )
            )
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun wipeAll(): Unit = withContext(Dispatchers.IO) {
        db.activityDao().deleteAll()
        db.noteDao().deleteAll()
        db.financeDao().goalsOnce().forEach { db.financeDao().deleteGoal(it.id) }
        db.financeDao().allOnce().forEach { db.financeDao().deleteById(it.id) }
        db.alarmDao().enabledAlarms().forEach { db.alarmDao().deleteById(it.id) }
        db.musicDao().playlistsOnce().forEach { db.musicDao().deletePlaylist(it.id) }
    }
}
