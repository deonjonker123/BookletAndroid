package com.deonj.booklet.data.db

import androidx.room.TypeConverter
import java.time.Instant
import java.time.temporal.ChronoUnit

class Converters {
    @TypeConverter
    fun fromInstant(value: Instant?): String? = value?.truncatedTo(ChronoUnit.SECONDS)?.toString()

    @TypeConverter
    fun toInstant(value: String?): Instant? = value?.let(Instant::parse)
}