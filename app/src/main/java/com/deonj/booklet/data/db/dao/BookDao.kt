package com.deonj.booklet.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.deonj.booklet.data.db.BOOK_SEARCH_SQL
import com.deonj.booklet.data.db.BOOK_STATUS_SQL
import com.deonj.booklet.data.db.BookEntity
import com.deonj.booklet.data.db.BookWithStatus
import com.deonj.booklet.data.db.DashboardStats
import com.deonj.booklet.data.db.LIBRARY_ONLY_SQL
import com.deonj.booklet.data.db.LibrarySort
import kotlinx.coroutines.flow.Flow

@Dao
interface BookDao {

    @Insert
    suspend fun insert(book: BookEntity): Long

    @Update
    suspend fun update(book: BookEntity)

    @Query("DELETE FROM books WHERE id = :bookId")
    suspend fun delete(bookId: Long): Int

    @Query("SELECT * FROM books WHERE id = :bookId")
    suspend fun getById(bookId: Long): BookEntity?

    @Query(
        "SELECT b.*, " + BOOK_STATUS_SQL + " AS status, " +
                "(SELECT COUNT(*) FROM completed_books c WHERE c.book_id = b.id) AS times_read, " +
                "(SELECT c.rating FROM completed_books c WHERE c.book_id = b.id " +
                "ORDER BY c.completion_date DESC LIMIT 1) AS latest_rating " +
                "FROM books b WHERE b.id = :bookId"
    )
    fun observeDetails(bookId: Long): Flow<BookWithStatus?>

    @Query(
        "SELECT b.* FROM books b WHERE " + LIBRARY_ONLY_SQL + " AND " + BOOK_SEARCH_SQL + " " +
                "ORDER BY " +
                "CASE WHEN :sort = 'TITLE' THEN b.title END COLLATE NOCASE ASC, " +
                "CASE WHEN :sort = 'AUTHOR' THEN b.author END COLLATE NOCASE ASC, " +
                "CASE WHEN :sort = 'PAGES' THEN b.page_count END DESC, " +
                "b.date_added DESC"
    )
    fun observeLibraryRaw(query: String?, sort: String): Flow<List<BookEntity>>

    fun observeLibrary(query: String?, sort: LibrarySort): Flow<List<BookEntity>> =
        observeLibraryRaw(query?.trim()?.ifBlank { null }, sort.name)

    @Query(
        "SELECT " +
                "(SELECT COUNT(*) FROM books) AS total, " +
                "(SELECT COUNT(*) FROM books b WHERE " + LIBRARY_ONLY_SQL + ") AS unread, " +
                "(SELECT COUNT(DISTINCT book_id) FROM completed_books) AS completed, " +
                "(SELECT COUNT(*) FROM abandoned_books) AS abandoned, " +
                "(SELECT COUNT(*) FROM reading_tracker) AS reading"
    )
    fun observeDashboardStats(): Flow<DashboardStats>

    @Query("SELECT * FROM books WHERE isbn = :isbn LIMIT 1")
    suspend fun findByIsbn(isbn: String): BookEntity?

    @Query("SELECT * FROM books WHERE goodreads_id = :goodreadsId LIMIT 1")
    suspend fun findByGoodreadsId(goodreadsId: String): BookEntity?

    @Query("SELECT * FROM books WHERE hardcover_id = :hardcoverId LIMIT 1")
    suspend fun findByHardcoverId(hardcoverId: String): BookEntity?

    @Query("SELECT * FROM books WHERE title = :title COLLATE NOCASE AND author = :author COLLATE NOCASE LIMIT 1")
    suspend fun findByTitleAndAuthor(title: String, author: String): BookEntity?

    @Query(
        "SELECT DISTINCT b.genre FROM books b WHERE " + LIBRARY_ONLY_SQL + " " +
                "AND b.genre IS NOT NULL AND b.genre != '' ORDER BY b.genre COLLATE NOCASE"
    )
    fun observeUnreadGenres(): Flow<List<String>>

    @Query(
        "SELECT DISTINCT b.author FROM books b WHERE " + LIBRARY_ONLY_SQL + " " +
                "AND b.author != '' ORDER BY b.author COLLATE NOCASE"
    )
    fun observeUnreadAuthors(): Flow<List<String>>

    @Query("SELECT b.* FROM books b JOIN completed_books c ON c.book_id = b.id ORDER BY c.completion_date DESC LIMIT 1")
    fun observeLastCompletedBook(): Flow<BookEntity?>

    @Query("SELECT b.* FROM books b JOIN completed_books c ON c.book_id = b.id ORDER BY c.completion_date DESC LIMIT 1")
    suspend fun getLastCompletedBook(): BookEntity?

    @Query(
        "SELECT b.* FROM books b WHERE " + LIBRARY_ONLY_SQL + " " +
                "AND (:excludeAuthor IS NULL OR LOWER(b.author) != LOWER(:excludeAuthor)) " +
                "AND (:excludeGenre IS NULL OR b.genre IS NULL OR LOWER(b.genre) != LOWER(:excludeGenre)) " +
                "AND (:maxPages IS NULL OR b.page_count < :maxPages) " +
                "AND (:genre IS NULL OR LOWER(b.genre) = LOWER(:genre)) " +
                "AND (:author IS NULL OR LOWER(b.author) = LOWER(:author)) " +
                "AND (:skipId IS NULL OR b.id != :skipId) " +
                "ORDER BY RANDOM() LIMIT 1"
    )
    suspend fun pickRandom(
        excludeAuthor: String?,
        excludeGenre: String?,
        maxPages: Int?,
        genre: String?,
        author: String?,
        skipId: Long?,
    ): BookEntity?
}