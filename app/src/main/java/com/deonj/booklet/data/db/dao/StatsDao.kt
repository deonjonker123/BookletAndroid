package com.deonj.booklet.data.db.dao

import androidx.room.Dao
import androidx.room.Query
import com.deonj.booklet.data.db.BOOK_STATUS_SQL
import com.deonj.booklet.data.db.BookWithStatus
import com.deonj.booklet.data.db.LOCAL_COMPLETION_YEAR_SQL
import com.deonj.booklet.data.db.MonthCount
import com.deonj.booklet.data.db.NameCount
import com.deonj.booklet.data.db.RatingCount
import com.deonj.booklet.data.db.YearSummary
import kotlinx.coroutines.flow.Flow

private const val COMPLETED_YEAR_FILTER = "(:year IS NULL OR " + LOCAL_COMPLETION_YEAR_SQL + " = :year)"

private const val ABANDONED_YEAR_FILTER =
    "(:year IS NULL OR CAST(strftime('%Y', a.abandonment_date, '+2 hours') AS INTEGER) = :year)"

@Dao
interface StatsDao {

    @Query(
        "SELECT " +
                "(SELECT COUNT(*) FROM completed_books c WHERE " + COMPLETED_YEAR_FILTER + ") AS completed, " +
                "(SELECT COALESCE(SUM(b.page_count), 0) FROM completed_books c JOIN books b ON b.id = c.book_id " +
                "WHERE " + COMPLETED_YEAR_FILTER + ") AS pages, " +
                "(SELECT COUNT(*) FROM abandoned_books a WHERE " + ABANDONED_YEAR_FILTER + ") AS abandoned, " +
                "(SELECT AVG(julianday(date(c.completion_date, '+2 hours')) - julianday(date(c.start_date, '+2 hours'))) " +
                "FROM completed_books c WHERE c.start_date IS NOT NULL AND " + COMPLETED_YEAR_FILTER + ") AS avg_days"
    )
    fun observeSummary(year: Int?): Flow<YearSummary>

    @Query(
        "SELECT CAST(strftime('%m', c.completion_date, '+2 hours') AS INTEGER) AS month, " +
                "COUNT(*) AS books, COALESCE(SUM(b.page_count), 0) AS pages " +
                "FROM completed_books c JOIN books b ON b.id = c.book_id " +
                "WHERE " + LOCAL_COMPLETION_YEAR_SQL + " = :year " +
                "GROUP BY month ORDER BY month"
    )
    fun observeMonthly(year: Int): Flow<List<MonthCount>>

    @Query(
        "SELECT b.author AS name, COUNT(*) AS count " +
                "FROM completed_books c JOIN books b ON b.id = c.book_id " +
                "WHERE " + COMPLETED_YEAR_FILTER + " " +
                "GROUP BY b.author ORDER BY count DESC, b.author COLLATE NOCASE LIMIT 10"
    )
    fun observeTopAuthors(year: Int?): Flow<List<NameCount>>

    @Query(
        "SELECT b.genre AS name, COUNT(*) AS count " +
                "FROM completed_books c JOIN books b ON b.id = c.book_id " +
                "WHERE b.genre IS NOT NULL AND b.genre != '' AND " + COMPLETED_YEAR_FILTER + " " +
                "GROUP BY b.genre ORDER BY count DESC, b.genre COLLATE NOCASE LIMIT 10"
    )
    fun observeTopGenres(year: Int?): Flow<List<NameCount>>

    @Query(
        "SELECT c.rating AS rating, COUNT(*) AS count FROM completed_books c " +
                "WHERE c.rating IS NOT NULL AND " + COMPLETED_YEAR_FILTER + " " +
                "GROUP BY c.rating ORDER BY c.rating DESC"
    )
    fun observeRatings(year: Int?): Flow<List<RatingCount>>

    @Query(
        "SELECT b.*, " + BOOK_STATUS_SQL + " AS status, " +
                "(SELECT COUNT(*) FROM completed_books c WHERE c.book_id = b.id) AS times_read, " +
                "(SELECT c.rating FROM completed_books c WHERE c.book_id = b.id " +
                "ORDER BY c.completion_date DESC LIMIT 1) AS latest_rating " +
                "FROM books b WHERE " +
                "((:kind = 'AUTHOR' AND b.author = :name COLLATE NOCASE) " +
                "OR (:kind = 'SERIES' AND b.series = :name COLLATE NOCASE) " +
                "OR (:kind = 'GENRE' AND b.genre = :name COLLATE NOCASE)) " +
                "AND (:year IS NULL OR EXISTS (SELECT 1 FROM completed_books c WHERE c.book_id = b.id AND " +
                COMPLETED_YEAR_FILTER + "))"
    )
    fun observeGroupBooks(kind: String, name: String, year: Int?): Flow<List<BookWithStatus>>
}