package com.deonj.booklet.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.deonj.booklet.data.db.ABANDONED_SELECT
import com.deonj.booklet.data.db.AbandonedEntity
import com.deonj.booklet.data.db.AbandonedItem
import com.deonj.booklet.data.db.BOOK_SEARCH_SQL
import com.deonj.booklet.data.db.COMPLETED_SELECT
import com.deonj.booklet.data.db.CompletedReadEntity
import com.deonj.booklet.data.db.CompletedReadItem
import com.deonj.booklet.data.db.CurrentlyReadingItem
import com.deonj.booklet.data.db.LOCAL_COMPLETION_YEAR_SQL
import com.deonj.booklet.data.db.TrackerEntity
import kotlinx.coroutines.flow.Flow
import java.time.Instant

@Dao
abstract class ReadingDao {

    @Query(
        "SELECT b.*, t.current_page AS current_page, t.start_date AS reading_start_date " +
                "FROM reading_tracker t JOIN books b ON b.id = t.book_id ORDER BY t.start_date DESC"
    )
    abstract fun observeCurrentlyReading(): Flow<List<CurrentlyReadingItem>>

    @Query("SELECT * FROM reading_tracker WHERE book_id = :bookId")
    abstract suspend fun getTracker(bookId: Long): TrackerEntity?

    @Query("SELECT * FROM reading_tracker WHERE book_id = :bookId")
    abstract fun observeTracker(bookId: Long): Flow<TrackerEntity?>

    @Insert
    abstract suspend fun insertTracker(entry: TrackerEntity): Long

    @Query("UPDATE reading_tracker SET current_page = :page WHERE book_id = :bookId")
    abstract suspend fun updateProgress(bookId: Long, page: Int): Int

    @Query("DELETE FROM reading_tracker WHERE book_id = :bookId")
    abstract suspend fun removeFromTracker(bookId: Long): Int

    @Query(
        COMPLETED_SELECT + " WHERE " + BOOK_SEARCH_SQL +
                " AND c.id = (SELECT c3.id FROM completed_books c3 WHERE c3.book_id = c.book_id" +
                " AND (:year IS NULL OR CAST(strftime('%Y', c3.completion_date, '+2 hours') AS INTEGER) = :year)" +
                " AND (:rating IS NULL OR c3.rating = :rating)" +
                " ORDER BY c3.completion_date DESC, c3.id DESC LIMIT 1)" +
                " ORDER BY c.completion_date DESC"
    )
    abstract fun observeCompletedReads(query: String?, year: Int?, rating: Int?): Flow<List<CompletedReadItem>>

    @Query("SELECT DISTINCT " + LOCAL_COMPLETION_YEAR_SQL + " AS year FROM completed_books c ORDER BY year DESC")
    abstract fun observeCompletionYears(): Flow<List<Int>>

    @Query(COMPLETED_SELECT + " WHERE c.book_id = :bookId ORDER BY c.completion_date DESC")
    abstract fun observeReadsForBook(bookId: Long): Flow<List<CompletedReadItem>>

    @Query("SELECT * FROM completed_books WHERE book_id = :bookId ORDER BY completion_date DESC")
    abstract fun observeCompletedReadEntities(bookId: Long): Flow<List<CompletedReadEntity>>

    @Query("SELECT * FROM completed_books WHERE id = :readId")
    abstract suspend fun getCompletedRead(readId: Long): CompletedReadEntity?

    @Insert
    abstract suspend fun insertCompletedRead(read: CompletedReadEntity): Long

    @Update
    abstract suspend fun updateCompletedRead(read: CompletedReadEntity)

    @Query("DELETE FROM completed_books WHERE id = :readId")
    abstract suspend fun deleteCompletedRead(readId: Long): Int

    @Query(ABANDONED_SELECT + " WHERE " + BOOK_SEARCH_SQL + " ORDER BY a.abandonment_date DESC")
    abstract fun observeAbandoned(query: String?): Flow<List<AbandonedItem>>

    @Query("SELECT * FROM abandoned_books WHERE book_id = :bookId")
    abstract suspend fun getAbandoned(bookId: Long): AbandonedEntity?

    @Query("SELECT * FROM abandoned_books WHERE book_id = :bookId")
    abstract fun observeAbandonedEntry(bookId: Long): Flow<AbandonedEntity?>

    @Insert
    abstract suspend fun insertAbandoned(entry: AbandonedEntity): Long

    @Update
    abstract suspend fun updateAbandoned(entry: AbandonedEntity)

    @Query("DELETE FROM abandoned_books WHERE book_id = :bookId")
    abstract suspend fun removeFromAbandoned(bookId: Long): Int

    @Query(COMPLETED_SELECT + " WHERE c.start_date IS NOT NULL AND c.start_date > c.completion_date ORDER BY c.completion_date")
    abstract fun observeCompletedDateProblems(): Flow<List<CompletedReadItem>>

    @Query(ABANDONED_SELECT + " WHERE a.start_date IS NOT NULL AND a.start_date > a.abandonment_date ORDER BY a.abandonment_date")
    abstract fun observeAbandonedDateProblems(): Flow<List<AbandonedItem>>

    @Transaction
    open suspend fun startReading(bookId: Long, now: Instant): Boolean {
        if (getTracker(bookId) != null) return false
        insertTracker(TrackerEntity(bookId = bookId, currentPage = 0, startDate = now))
        return true
    }

    @Transaction
    open suspend fun completeBook(
        bookId: Long,
        rating: Int?,
        review: String?,
        startDate: Instant?,
        completionDate: Instant,
    ): Long {
        require(rating == null || rating in 1..5) { "Rating must be between 1 and 5" }
        val start = startDate ?: getTracker(bookId)?.startDate
        require(start == null || !start.isAfter(completionDate)) { "Start date is after the finish date" }

        removeFromTracker(bookId)
        removeFromAbandoned(bookId)
        return insertCompletedRead(
            CompletedReadEntity(
                bookId = bookId,
                rating = rating,
                review = review?.ifBlank { null },
                startDate = start,
                completionDate = completionDate,
            )
        )
    }

    @Transaction
    open suspend fun abandonBook(
        bookId: Long,
        pageAtAbandonment: Int?,
        reason: String?,
        startDate: Instant?,
        abandonmentDate: Instant,
    ): Long {
        val start = startDate ?: getTracker(bookId)?.startDate
        require(start == null || !start.isAfter(abandonmentDate)) { "Start date is after the DNF date" }

        removeFromTracker(bookId)
        removeFromAbandoned(bookId)
        return insertAbandoned(
            AbandonedEntity(
                bookId = bookId,
                pageAtAbandonment = pageAtAbandonment,
                reason = reason?.ifBlank { null },
                startDate = start,
                abandonmentDate = abandonmentDate,
            )
        )
    }
}