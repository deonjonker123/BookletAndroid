package com.deonj.booklet.data.legacy

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.net.Uri
import androidx.room.withTransaction
import com.deonj.booklet.data.db.AbandonedEntity
import com.deonj.booklet.data.db.BookEntity
import com.deonj.booklet.data.db.BookletDatabase
import com.deonj.booklet.data.db.CompletedReadEntity
import com.deonj.booklet.data.db.TbrListBookEntity
import com.deonj.booklet.data.db.TbrListEntity
import com.deonj.booklet.data.db.TrackerEntity
import com.deonj.booklet.data.db.dao.ImportDao
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

class ImportException(message: String) : Exception(message)

data class ImportResult(
    val books: Int,
    val completedReads: Int,
    val abandoned: Int,
    val currentlyReading: Int,
    val tbrLists: Int,
    val tbrListBooks: Int,
    val sessionsSkipped: Int,
    val datesWithGuessedTime: Int,
    val datesToReview: Int,
)

@Singleton
class LegacyImporter @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: BookletDatabase,
    private val importDao: ImportDao,
) {

    private class Snapshot(
        val books: List<BookEntity>,
        val tracker: List<TrackerEntity>,
        val completed: List<CompletedReadEntity>,
        val abandoned: List<AbandonedEntity>,
        val tbrLists: List<TbrListEntity>,
        val tbrListBooks: List<TbrListBookEntity>,
        val sessionsSkipped: Int,
        val datesWithGuessedTime: Int,
    )

    suspend fun import(source: Uri, replaceExisting: Boolean): ImportResult = withContext(Dispatchers.IO) {
        if (!replaceExisting && importDao.countBooks() > 0) {
            throw ImportException("Booklet already has books. Tick \"Replace existing data\" to import over them.")
        }

        val copy = File(context.cacheDir, "legacy-import.db")
        try {
            val input = context.contentResolver.openInputStream(source)
                ?: throw ImportException("Couldn't open the selected file.")
            input.use { stream -> copy.outputStream().use { stream.copyTo(it) } }

            val snapshot = try {
                SQLiteDatabase.openDatabase(copy.path, null, SQLiteDatabase.OPEN_READONLY).use(::readSnapshot)
            } catch (e: SQLiteException) {
                throw ImportException("That file isn't a readable SQLite database (${e.message}).")
            }
            write(snapshot)
        } finally {
            copy.delete()
        }
    }

    private fun readSnapshot(legacy: SQLiteDatabase): Snapshot {
        val tables = legacy.readRows("SELECT name FROM sqlite_master WHERE type = 'table'") { it.getString(0) }.toSet()
        val missing = REQUIRED_TABLES - tables
        if (missing.isNotEmpty()) {
            throw ImportException("Not a PYBooklet database, missing: ${missing.joinToString()}")
        }

        var guessed = 0

        val books = legacy.readRows("SELECT * FROM books ORDER BY id") { c ->
            val id = c.requireLong("id", "books")
            BookEntity(
                id = id,
                coverUrl = c.stringOrNull("cover_url"),
                title = c.requireString("title", "books #$id"),
                series = c.stringOrNull("series"),
                seriesNumber = c.doubleOrNull("series_number"),
                author = c.requireString("author", "books #$id"),
                pageCount = c.intOrNull("page_count") ?: 0,
                synopsis = c.stringOrNull("synopsis"),
                genre = c.stringOrNull("genre"),
                dateAdded = DateNormalizer.parse(c.stringOrNull("date_added"), "books #$id") ?: Instant.now(),
                isbn = c.stringOrNull("isbn")?.ifBlank { null },
            )
        }

        val tracker = legacy.readRows("SELECT * FROM reading_tracker ORDER BY id") { c ->
            val id = c.requireLong("id", "reading_tracker")
            TrackerEntity(
                id = id,
                bookId = c.requireLong("book_id", "reading_tracker #$id"),
                currentPage = c.intOrNull("current_page") ?: 0,
                startDate = DateNormalizer.parse(c.stringOrNull("start_date"), "reading_tracker #$id")
                    ?: throw ImportException("reading_tracker #$id has no start date"),
            )
        }

        val completed = legacy.readRows("SELECT * FROM completed_books ORDER BY id") { c ->
            val id = c.requireLong("id", "completed_books")
            val where = "completed_books #$id"
            val dates = DateNormalizer.parseRange(c.stringOrNull("start_date"), c.stringOrNull("completion_date"), where)
            if (dates.timeGuessed) guessed++
            CompletedReadEntity(
                id = id,
                bookId = c.requireLong("book_id", where),
                rating = c.intOrNull("rating")?.takeIf { it in 1..5 },
                review = c.stringOrNull("review")?.ifBlank { null },
                startDate = dates.start,
                completionDate = dates.end ?: throw ImportException("$where has no completion date"),
            )
        }

        val abandoned = legacy.readRows("SELECT * FROM abandoned_books ORDER BY id") { c ->
            val id = c.requireLong("id", "abandoned_books")
            val where = "abandoned_books #$id"
            val dates = DateNormalizer.parseRange(c.stringOrNull("start_date"), c.stringOrNull("abandonment_date"), where)
            if (dates.timeGuessed) guessed++
            AbandonedEntity(
                id = id,
                bookId = c.requireLong("book_id", where),
                pageAtAbandonment = c.intOrNull("page_at_abandonment"),
                reason = c.stringOrNull("reason")?.ifBlank { null },
                startDate = dates.start,
                abandonmentDate = dates.end ?: throw ImportException("$where has no DNF date"),
            )
        }

        val tbrLists = legacy.readRows("SELECT * FROM tbr_lists ORDER BY id") { c ->
            val id = c.requireLong("id", "tbr_lists")
            TbrListEntity(
                id = id,
                name = c.requireString("name", "tbr_lists #$id"),
                description = c.stringOrNull("description")?.ifBlank { null },
                dateCreated = DateNormalizer.parse(c.stringOrNull("date_created"), "tbr_lists #$id") ?: Instant.now(),
            )
        }

        val tbrListBooks = legacy.readRows("SELECT * FROM tbr_list_books ORDER BY list_id, position, id") { c ->
            val id = c.requireLong("id", "tbr_list_books")
            TbrListBookEntity(
                id = id,
                listId = c.requireLong("list_id", "tbr_list_books #$id"),
                bookId = c.requireLong("book_id", "tbr_list_books #$id"),
                dateAdded = DateNormalizer.parse(c.stringOrNull("date_added"), "tbr_list_books #$id") ?: Instant.now(),
                position = 0,
            )
        }.groupBy { it.listId }
            .flatMap { (_, entries) -> entries.mapIndexed { index, entry -> entry.copy(position = index) } }

        val sessions = if ("reading_sessions" in tables) {
            legacy.readRows("SELECT COUNT(*) FROM reading_sessions") { it.getInt(0) }.first()
        } else 0

        return Snapshot(books, tracker, completed, abandoned, tbrLists, tbrListBooks, sessions, guessed)
    }

    private suspend fun write(s: Snapshot): ImportResult = database.withTransaction {
        importDao.clearTbrListBooks()
        importDao.clearTbrLists()
        importDao.clearTracker()
        importDao.clearCompleted()
        importDao.clearAbandoned()
        importDao.clearBooks()

        importDao.insertBooks(s.books)
        importDao.insertTbrLists(s.tbrLists)
        importDao.insertTracker(s.tracker)
        importDao.insertCompleted(s.completed)
        importDao.insertAbandoned(s.abandoned)
        importDao.insertTbrListBooks(s.tbrListBooks)

        verify("books", s.books.size, importDao.countBooks())
        verify("reading_tracker", s.tracker.size, importDao.countTracker())
        verify("completed_books", s.completed.size, importDao.countCompleted())
        verify("abandoned_books", s.abandoned.size, importDao.countAbandoned())
        verify("tbr_lists", s.tbrLists.size, importDao.countTbrLists())
        verify("tbr_list_books", s.tbrListBooks.size, importDao.countTbrListBooks())

        ImportResult(
            books = s.books.size,
            completedReads = s.completed.size,
            abandoned = s.abandoned.size,
            currentlyReading = s.tracker.size,
            tbrLists = s.tbrLists.size,
            tbrListBooks = s.tbrListBooks.size,
            sessionsSkipped = s.sessionsSkipped,
            datesWithGuessedTime = s.datesWithGuessedTime,
            datesToReview = importDao.countCompletedDateProblems() + importDao.countAbandonedDateProblems(),
        )
    }

    private fun verify(table: String, expected: Int, actual: Int) {
        if (expected != actual) throw ImportException("$table: expected $expected rows, found $actual. Nothing was imported.")
    }

    private companion object {
        val REQUIRED_TABLES = setOf(
            "books", "reading_tracker", "completed_books", "abandoned_books", "tbr_lists", "tbr_list_books",
        )
    }
}

private inline fun <T> SQLiteDatabase.readRows(sql: String, map: (Cursor) -> T): List<T> =
    rawQuery(sql, null).use { c -> buildList { while (c.moveToNext()) add(map(c)) } }

private fun Cursor.index(name: String): Int? = getColumnIndex(name).takeIf { it >= 0 && !isNull(it) }

private fun Cursor.stringOrNull(name: String): String? = index(name)?.let(::getString)
private fun Cursor.intOrNull(name: String): Int? = index(name)?.let(::getInt)
private fun Cursor.longOrNull(name: String): Long? = index(name)?.let(::getLong)
private fun Cursor.doubleOrNull(name: String): Double? = index(name)?.let(::getDouble)

private fun Cursor.requireLong(name: String, where: String): Long =
    longOrNull(name) ?: throw ImportException("$where is missing $name")

private fun Cursor.requireString(name: String, where: String): String =
    stringOrNull(name) ?: throw ImportException("$where is missing $name")