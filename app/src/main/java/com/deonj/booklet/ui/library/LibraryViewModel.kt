package com.deonj.booklet.ui.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deonj.booklet.data.db.BookEntity
import com.deonj.booklet.data.db.LibrarySort
import com.deonj.booklet.data.db.TbrListEntity
import com.deonj.booklet.data.db.TbrListWithCount
import com.deonj.booklet.data.db.dao.BookDao
import com.deonj.booklet.data.db.dao.ReadingDao
import com.deonj.booklet.data.db.dao.TbrDao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class LibraryViewModel @Inject constructor(
    private val bookDao: BookDao,
    private val readingDao: ReadingDao,
    private val tbrDao: TbrDao,
) : ViewModel() {

    private val query = MutableStateFlow("")
    private val sort = MutableStateFlow(LibrarySort.DATE_ADDED)

    val searchText: StateFlow<String> = query.asStateFlow()
    val sortOrder: StateFlow<LibrarySort> = sort.asStateFlow()

    val books: StateFlow<List<BookEntity>?> = combine(query.debounce(250), sort) { q, s -> q to s }
        .flatMapLatest { (q, s) -> bookDao.observeLibrary(q, s) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val tbrLists: StateFlow<List<TbrListWithCount>> = tbrDao.observeLists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onSearchChange(text: String) {
        query.value = text
    }

    fun onSortChange(value: LibrarySort) {
        sort.value = value
    }

    fun startReading(bookId: Long) {
        viewModelScope.launch { readingDao.startReading(bookId, Instant.now()) }
    }

    fun delete(bookId: Long) {
        viewModelScope.launch { bookDao.delete(bookId) }
    }

    fun addToTbr(listId: Long, bookId: Long) {
        viewModelScope.launch { tbrDao.addBook(listId, bookId, Instant.now()) }
    }

    fun createListAndAdd(name: String, bookId: Long) {
        viewModelScope.launch {
            val now = Instant.now()
            val listId = tbrDao.insertList(TbrListEntity(name = name.trim(), dateCreated = now))
            tbrDao.addBook(listId, bookId, now)
        }
    }
}