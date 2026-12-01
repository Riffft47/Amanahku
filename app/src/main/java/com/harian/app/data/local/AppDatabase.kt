package com.harian.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.room.TypeConverters
import com.harian.app.data.local.dao.ActivityDao
import com.harian.app.data.local.dao.AlarmDao
import com.harian.app.data.local.dao.FinanceDao
import com.harian.app.data.local.dao.MusicDao
import com.harian.app.data.local.dao.NoteDao
import com.harian.app.data.local.dao.PrayerDao
import com.harian.app.data.local.entity.ActivityEntity
import com.harian.app.data.local.entity.AlarmEntity
import com.harian.app.data.local.entity.FavoriteEntity
import com.harian.app.data.local.entity.NoteEntity
import com.harian.app.data.local.entity.PlaylistEntity
import com.harian.app.data.local.entity.PlaylistSongEntity
import com.harian.app.data.local.entity.PrayerCacheEntity
import com.harian.app.data.local.entity.PrayerSettingsEntity
import com.harian.app.data.local.entity.SavingEntryEntity
import com.harian.app.data.local.entity.SavingGoalEntity
import com.harian.app.data.local.entity.TransactionEntity

@Database(
    entities = [
        AlarmEntity::class,
        ActivityEntity::class,
        TransactionEntity::class,
        SavingGoalEntity::class,
        SavingEntryEntity::class,
        NoteEntity::class,
        PlaylistEntity::class,
        PlaylistSongEntity::class,
        FavoriteEntity::class,
        PrayerSettingsEntity::class,
        PrayerCacheEntity::class
    ],
    version = 2,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao
    abstract fun activityDao(): ActivityDao
    abstract fun financeDao(): FinanceDao
    abstract fun noteDao(): NoteDao
    abstract fun musicDao(): MusicDao
    abstract fun prayerDao(): PrayerDao

    companion object {
        /** v2: menambah pengaturan nada & durasi azan. */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE prayer_settings ADD COLUMN azanSoundUri TEXT")
                db.execSQL("ALTER TABLE prayer_settings ADD COLUMN azanDurationSeconds INTEGER NOT NULL DEFAULT 120")
            }
        }

        @Volatile private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext, AppDatabase::class.java, "harian.db"
                ).addMigrations(MIGRATION_1_2).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
    }
}
