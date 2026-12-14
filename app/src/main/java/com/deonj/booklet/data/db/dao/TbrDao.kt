package com.deonj.booklet.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.deonj.booklet.data.db.BOOK_SEARCH_SQL
import com.deonj.booklet.data.db.BOOK_STATUS_SQL
import com.deonj.booklet.data.db.TbrBookItem
import com.deonj.booklet.data.db.TbrCover
import com.deonj.booklet.data.db.TbrListBookEntity
import com.deonj.booklet.data.db.TbrListEntity
import com.deonj.booklet.data.db.TbrListWithCount
import com.deonj.booklet.data.db.TbrPickerItem
import kotlinx.coroutines.flow.Flow
import java.time.Instant

@Dao
abstract class TbrDao {

    @Query(
        "SELECT l.*, COUNT(lb.id) AS book_count FROM tbr_lists l " +
                "LEFT JOIN tbr_list_books lb ON lb.list_id = l.id " +
                "GROUP BY l.id ORDER BY l.date_created DESC"
    )
    abstract fun observeLists(): Flow<List<TbrListWithCount>>

    @Query(
        "SELECT lb.list_id AS list_id, b.cover_url AS cover_url FROM tbr_list_books lb " +
                "JOIN books b ON b.id = lb.book_id WHERE lb.position < 4 ORDER BY lb.list_id, lb.position"
    )
    abstract fun observeListCovers(): Flow<List<TbrCover>>

    @Query("SELECT * FROM tbr_lists WHERE id = :listId")
    abstract fun observeList(listId: Long): Flow<TbrListEntity?>

    @Insert
    abstract suspend fun insertList(list: TbrListEntity): Long

    @Update
    abstract suspend fun updateList(list: TbrListEntity)

    @Query("DELETE FROM tbr_lists WHERE id = :listId")
    abstract suspend fun deleteList(listId: Long): Int

    @Query(
        "SELECT b.*, lb.position AS position, lb.date_added AS list_date_added, " + BOOK_STATUS_SQL + " AS status " +
                "FROM tbr_list_books lb JOIN books b ON b.id = lb.book_id " +
                "WHERE lb.list_id = :listId ORDER BY lb.position"
    )
    abstract fun observeListBooks(listId: Long): Flow<List<TbrBookItem>>

    @Query("SELECT l.* FROM tbr_lists l JOIN tbr_list_books lb ON lb.list_id = l.id WHERE lb.book_id = :bookId")
    abstract suspend fun getListForBook(bookId: Long): TbrListEntity?

    @Query("SELECT l.* FROM tbr_lists l JOIN tbr_list_books lb ON lb.list_id = l.id WHERE lb.book_id = :bookId")
    abstract fun observeListForBook(bookId: Long): Flow<TbrListEntity?>

    @Query(
        "SELECT b.*, lb.list_id AS tbr_list_id, l.name AS tbr_list_name FROM books b " +
                "LEFT JOIN tbr_list_books lb ON lb.book_id = b.id " +
                "LEFT JOIN tbr_lists l ON l.id = lb.list_id " +
                "WHERE " + BOOK_SEARCH_SQL + " ORDER BY b.date_added DESC LIMIT 50"
    )
    abstract fun observePickerBooks(query: String?): Flow<List<TbrPickerItem>>

    @Query("SELECT book_id FROM tbr_list_books WHERE list_id = :listId ORDER BY position")
    abstract suspend fun bookIdsInOrder(listId: Long): List<Long>

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM tbr_list_books WHERE list_id = :listId")
    abstract suspend fun nextPosition(listId: Long): Int

    @Insert
    abstract suspend fun insertListBook(entry: TbrListBookEntity): Long

    @Query("DELETE FROM tbr_list_books WHERE book_id = :bookId")
    abstract suspend fun removeBookFromAnyList(bookId: Long): Int

    @Query("UPDATE tbr_list_books SET position = :position WHERE list_id = :listId AND book_id = :bookId")
    abstract suspend fun setPosition(listId: Long, bookId: Long, position: Int)

    @Transaction
    open suspend fun addBook(listId: Long, bookId: Long, now: Instant) {
        val previous = getListForBook(bookId)
        removeBookFromAnyList(bookId)
        if (previous != null) compact(previous.id)
        insertListBook(
            TbrListBookEntity(listId = listId, bookId = bookId, dateAdded = now, position = nextPosition(listId))
        )
    }

    @Transaction
    open suspend fun createListAndAdd(name: String, description: String?, bookId: Long, now: Instant): Long {
        val listId = insertList(TbrListEntity(name = name, description = description, dateCreated = now))
        addBook(listId, bookId, now)
        return listId
    }

    @Transaction
    open suspend fun removeBook(listId: Long, bookId: Long) {
        removeBookFromAnyList(bookId)
        compact(listId)
    }

    @Transaction
    open suspend fun reorder(listId: Long, orderedBookIds: List<Long>) {
        orderedBookIds.forEachIndexed { index, bookId -> setPosition(listId, bookId, index) }
    }

    @Transaction
    open suspend fun compact(listId: Long) {
        reorder(listId, bookIdsInOrder(listId))
    }
}