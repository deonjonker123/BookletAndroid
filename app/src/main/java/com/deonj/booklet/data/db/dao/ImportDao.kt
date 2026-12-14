package com.deonj.booklet.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.deonj.booklet.data.db.AbandonedEntity
import com.deonj.booklet.data.db.BookEntity
import com.deonj.booklet.data.db.CompletedReadEntity
import com.deonj.booklet.data.db.TbrListBookEntity
import com.deonj.booklet.data.db.TbrListEntity
import com.deonj.booklet.data.db.TrackerEntity

@Dao
interface ImportDao {

    @Query("SELECT COUNT(*) FROM books") suspend fun countBooks(): Int
    @Query("SELECT COUNT(*) FROM reading_tracker") suspend fun countTracker(): Int
    @Query("SELECT COUNT(*) FROM completed_books") suspend fun countCompleted(): Int
    @Query("SELECT COUNT(*) FROM abandoned_books") suspend fun countAbandoned(): Int
    @Query("SELECT COUNT(*) FROM tbr_lists") suspend fun countTbrLists(): Int
    @Query("SELECT COUNT(*) FROM tbr_list_books") suspend fun countTbrListBooks(): Int

    @Query("SELECT COUNT(*) FROM completed_books WHERE start_date IS NOT NULL AND start_date > completion_date")
    suspend fun countCompletedDateProblems(): Int

    @Query("SELECT COUNT(*) FROM abandoned_books WHERE start_date IS NOT NULL AND start_date > abandonment_date")
    suspend fun countAbandonedDateProblems(): Int

    @Query("DELETE FROM tbr_list_books") suspend fun clearTbrListBooks()
    @Query("DELETE FROM tbr_lists") suspend fun clearTbrLists()
    @Query("DELETE FROM reading_tracker") suspend fun clearTracker()
    @Query("DELETE FROM completed_books") suspend fun clearCompleted()
    @Query("DELETE FROM abandoned_books") suspend fun clearAbandoned()
    @Query("DELETE FROM books") suspend fun clearBooks()

    @Insert suspend fun insertBooks(items: List<BookEntity>)
    @Insert suspend fun insertTracker(items: List<TrackerEntity>)
    @Insert suspend fun insertCompleted(items: List<CompletedReadEntity>)
    @Insert suspend fun insertAbandoned(items: List<AbandonedEntity>)
    @Insert suspend fun insertTbrLists(items: List<TbrListEntity>)
    @Insert suspend fun insertTbrListBooks(items: List<TbrListBookEntity>)
}