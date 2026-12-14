package com.deonj.booklet.di

import android.content.Context
import androidx.room.Room
import com.deonj.booklet.data.db.BookletDatabase
import com.deonj.booklet.data.db.dao.BookDao
import com.deonj.booklet.data.db.dao.ImportDao
import com.deonj.booklet.data.db.dao.ReadingDao
import com.deonj.booklet.data.db.dao.StatsDao
import com.deonj.booklet.data.db.dao.TbrDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): BookletDatabase =
        Room.databaseBuilder(context, BookletDatabase::class.java, "booklet.db").build()

    @Provides fun provideBookDao(db: BookletDatabase): BookDao = db.bookDao()
    @Provides fun provideReadingDao(db: BookletDatabase): ReadingDao = db.readingDao()
    @Provides fun provideTbrDao(db: BookletDatabase): TbrDao = db.tbrDao()
    @Provides fun provideImportDao(db: BookletDatabase): ImportDao = db.importDao()
    @Provides fun provideStatsDao(db: BookletDatabase): StatsDao = db.statsDao()
}