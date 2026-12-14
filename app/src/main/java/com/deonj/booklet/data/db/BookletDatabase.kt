package com.deonj.booklet.data.db

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.deonj.booklet.data.db.dao.BookDao
import com.deonj.booklet.data.db.dao.ImportDao
import com.deonj.booklet.data.db.dao.ReadingDao
import com.deonj.booklet.data.db.dao.StatsDao
import com.deonj.booklet.data.db.dao.TbrDao

@Database(
    entities = [
        BookEntity::class,
        TrackerEntity::class,
        CompletedReadEntity::class,
        AbandonedEntity::class,
        TbrListEntity::class,
        TbrListBookEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
@TypeConverters(Converters::class)
abstract class BookletDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao
    abstract fun readingDao(): ReadingDao
    abstract fun tbrDao(): TbrDao
    abstract fun importDao(): ImportDao
    abstract fun statsDao(): StatsDao
}