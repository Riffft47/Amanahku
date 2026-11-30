package com.harian.app.data.local

import androidx.room.TypeConverter
import com.harian.app.data.local.entity.ActivityCategory
import com.harian.app.data.local.entity.ActivityPriority
import com.harian.app.data.local.entity.NoteCategory
import com.harian.app.data.local.entity.RepeatType
import com.harian.app.data.local.entity.TransactionType

class Converters {
    @TypeConverter fun fromIntList(value: List<Int>): String = value.joinToString(",")
    @TypeConverter fun toIntList(value: String): List<Int> =
        if (value.isBlank()) emptyList() else value.split(",").mapNotNull { it.toIntOrNull() }

    @TypeConverter fun fromCategory(value: ActivityCategory): String = value.name
    @TypeConverter fun toCategory(value: String): ActivityCategory =
        runCatching { ActivityCategory.valueOf(value) }.getOrDefault(ActivityCategory.LAINNYA)

    @TypeConverter fun fromPriority(value: ActivityPriority): String = value.name
    @TypeConverter fun toPriority(value: String): ActivityPriority =
        runCatching { ActivityPriority.valueOf(value) }.getOrDefault(ActivityPriority.SEDANG)

    @TypeConverter fun fromRepeat(value: RepeatType): String = value.name
    @TypeConverter fun toRepeat(value: String): RepeatType =
        runCatching { RepeatType.valueOf(value) }.getOrDefault(RepeatType.TIDAK)

    @TypeConverter fun fromNoteCategory(value: NoteCategory): String = value.name
    @TypeConverter fun toNoteCategory(value: String): NoteCategory =
        runCatching { NoteCategory.valueOf(value) }.getOrDefault(NoteCategory.LAINNYA)

    @TypeConverter fun fromTxType(value: TransactionType): String = value.name
    @TypeConverter fun toTxType(value: String): TransactionType =
        runCatching { TransactionType.valueOf(value) }.getOrDefault(TransactionType.PENGELUARAN)
}
