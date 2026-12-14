package com.deonj.booklet.ui.random

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deonj.booklet.data.db.BookEntity
import com.deonj.booklet.data.db.TbrListWithCount
import com.deonj.booklet.data.db.dao.BookDao
import com.deonj.booklet.data.db.dao.ReadingDao
import com.deonj.booklet.data.db.dao.TbrDao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

data class RandomUiState(
    val genre: String? = null,
    val author: String? = null,
    val pick: BookEntity? = null,
    val pickListId: Long? = null,
    val busy: Boolean = false,
    val message: String? = null,
)

@HiltViewModel
class RandomViewModel @Inject constructor(
    private val bookDao: BookDao,
    private val readingDao: ReadingDao,
    private val tbrDao: TbrDao,
) : ViewModel() {

    private val _state = MutableStateFlow(RandomUiState())
    val state: StateFlow<RandomUiState> = _state.asStateFlow()

    val genres: StateFlow<List<String>> = bookDao.observeUnreadGenres()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val authors: StateFlow<List<String>> = bookDao.observeUnreadAuthors()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val lastCompleted: StateFlow<BookEntity?> = bookDao.observeLastCompletedBook()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val tbrLists: StateFlow<List<TbrListWithCount>> = tbrDao.observeLists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onGenreChange(value: String?) {
        _state.update { it.copy(genre = value) }
    }

    fun onAuthorChange(value: String?) {
        _state.update { it.copy(author = value) }
    }

    fun pick() {
        val current = _state.value
        viewModelScope.launch {
            _state.update { it.copy(busy = true, message = null) }
            val last = bookDao.getLastCompletedBook()
            val excludeAuthor = if (current.author == null) last?.author else null
            val excludeGenre = if (current.genre == null) last?.genre?.ifBlank { null } else null
            val noFilters = current.genre == null && current.author == null
            val maxPages = if (noFilters && (last?.pageCount ?: 0) > 800) 600 else null
            val book = bookDao.pickRandom(excludeAuthor, excludeGenre, maxPages, current.genre, current.author, current.pick?.id)
                ?: bookDao.pickRandom(excludeAuthor, excludeGenre, maxPages, current.genre, current.author, null)
                ?: bookDao.pickRandom(null, null, null, current.genre, current.author, null)
            val listId = book?.let { tbrDao.getListForBook(it.id)?.id }
            _state.update {
                it.copy(
                    pick = book,
                    pickListId = listId,
                    busy = false,
                    message = if (book == null) "No unread books match those filters." else null,
                )
            }
        }
    }

    fun startReading(bookId: Long) {
        viewModelScope.launch { readingDao.startReading(bookId, Instant.now()) }
    }

    fun addToTbr(listId: Long) {
        val book = _state.value.pick ?: return
        viewModelScope.launch {
            tbrDao.addBook(listId, book.id, Instant.now())
            _state.update { it.copy(pickListId = listId) }
        }
    }

    fun createListAndAdd(name: String) {
        val book = _state.value.pick ?: return
        viewModelScope.launch {
            val listId = tbrDao.createListAndAdd(name, null, book.id, Instant.now())
            _state.update { it.copy(pickListId = listId) }
        }
    }

    fun removeFromTbr(listId: Long) {
        val book = _state.value.pick ?: return
        viewModelScope.launch {
            tbrDao.removeBook(listId, book.id)
            _state.update { it.copy(pickListId = null) }
        }
    }
}