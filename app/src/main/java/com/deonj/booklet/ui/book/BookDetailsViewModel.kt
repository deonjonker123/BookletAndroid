package com.deonj.booklet.ui.book

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.deonj.booklet.data.db.AbandonedEntity
import com.deonj.booklet.data.db.BookEntity
import com.deonj.booklet.data.db.BookWithStatus
import com.deonj.booklet.data.db.CompletedReadEntity
import com.deonj.booklet.data.db.TbrListEntity
import com.deonj.booklet.data.db.TbrListWithCount
import com.deonj.booklet.data.db.TrackerEntity
import com.deonj.booklet.data.db.dao.BookDao
import com.deonj.booklet.data.db.dao.ReadingDao
import com.deonj.booklet.data.db.dao.TbrDao
import com.deonj.booklet.ui.format.resolveRange
import com.deonj.booklet.ui.navigation.BookRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

sealed interface BookDetailsState {
    data object Loading : BookDetailsState
    data object Missing : BookDetailsState
    data class Loaded(
        val details: BookWithStatus,
        val reads: List<CompletedReadEntity>,
        val dnf: AbandonedEntity?,
        val tracker: TrackerEntity?,
        val tbrList: TbrListEntity?,
    ) : BookDetailsState
}

@HiltViewModel
class BookDetailsViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val bookDao: BookDao,
    private val readingDao: ReadingDao,
    private val tbrDao: TbrDao,
) : ViewModel() {

    private val bookId: Long = savedStateHandle.toRoute<BookRoute>().bookId

    val state: StateFlow<BookDetailsState> = combine(
        bookDao.observeDetails(bookId),
        readingDao.observeCompletedReadEntities(bookId),
        readingDao.observeAbandonedEntry(bookId),
        readingDao.observeTracker(bookId),
        tbrDao.observeListForBook(bookId),
    ) { details, reads, dnf, tracker, tbrList ->
        if (details == null) BookDetailsState.Missing
        else BookDetailsState.Loaded(details, reads, dnf, tracker, tbrList)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), BookDetailsState.Loading)

    val tbrLists: StateFlow<List<TbrListWithCount>> = tbrDao.observeLists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun dismissError() {
        _error.value = null
    }

    fun updateBook(book: BookEntity) {
        launchAction { bookDao.update(book) }
    }

    fun deleteBook() {
        launchAction { bookDao.delete(bookId) }
    }

    fun startReading() {
        launchAction { readingDao.startReading(bookId, Instant.now()) }
    }

    fun complete(form: ReadForm) {
        launchAction {
            val tracker = readingDao.getTracker(bookId)
            val (start, end) = resolveRange(form.startDate, tracker?.startDate, form.endDate, null, Instant.now())
            readingDao.completeBook(bookId, form.rating, form.review, start, end)
        }
    }

    fun abandon(form: DnfForm) {
        launchAction {
            val tracker = readingDao.getTracker(bookId)
            val (start, end) = resolveRange(form.startDate, tracker?.startDate, form.endDate, null, Instant.now())
            readingDao.abandonBook(bookId, form.page, form.reason, start, end)
        }
    }

    fun updateRead(read: CompletedReadEntity, form: ReadForm) {
        launchAction {
            require(form.rating == null || form.rating in 1..5) { "Rating must be between 1 and 5" }
            val (start, end) = resolveRange(form.startDate, read.startDate, form.endDate, read.completionDate, Instant.now())
            readingDao.updateCompletedRead(
                read.copy(
                    rating = form.rating,
                    review = form.review.trim().ifBlank { null },
                    startDate = start,
                    completionDate = end,
                )
            )
        }
    }

    fun deleteRead(readId: Long) {
        launchAction { readingDao.deleteCompletedRead(readId) }
    }

    fun updateDnf(dnf: AbandonedEntity, form: DnfForm) {
        launchAction {
            val (start, end) = resolveRange(form.startDate, dnf.startDate, form.endDate, dnf.abandonmentDate, Instant.now())
            readingDao.updateAbandoned(
                dnf.copy(
                    pageAtAbandonment = form.page,
                    reason = form.reason.trim().ifBlank { null },
                    startDate = start,
                    abandonmentDate = end,
                )
            )
        }
    }

    fun deleteDnf() {
        launchAction { readingDao.removeFromAbandoned(bookId) }
    }

    fun addToTbr(listId: Long) {
        launchAction { tbrDao.addBook(listId, bookId, Instant.now()) }
    }

    fun createListAndAdd(name: String) {
        launchAction { tbrDao.createListAndAdd(name, null, bookId, Instant.now()) }
    }

    fun removeFromTbr(listId: Long) {
        launchAction { tbrDao.removeBook(listId, bookId) }
    }

    private fun launchAction(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _error.value = e.message ?: "Something went wrong"
            }
        }
    }
}