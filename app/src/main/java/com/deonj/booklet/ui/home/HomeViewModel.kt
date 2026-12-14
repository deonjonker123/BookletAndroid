package com.deonj.booklet.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deonj.booklet.data.db.CurrentlyReadingItem
import com.deonj.booklet.data.db.DashboardStats
import com.deonj.booklet.data.db.dao.BookDao
import com.deonj.booklet.data.db.dao.ReadingDao
import com.deonj.booklet.ui.book.DnfForm
import com.deonj.booklet.ui.book.ReadForm
import com.deonj.booklet.ui.format.resolveRange
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    bookDao: BookDao,
    private val readingDao: ReadingDao,
) : ViewModel() {

    val stats: StateFlow<DashboardStats?> = bookDao.observeDashboardStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val reading: StateFlow<List<CurrentlyReadingItem>?> = readingDao.observeCurrentlyReading()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    fun dismissError() {
        _error.value = null
    }

    fun updateProgress(bookId: Long, page: Int) {
        launchAction { readingDao.updateProgress(bookId, page) }
    }

    fun removeFromTracker(bookId: Long) {
        launchAction { readingDao.removeFromTracker(bookId) }
    }

    fun complete(bookId: Long, form: ReadForm) {
        launchAction {
            val tracker = readingDao.getTracker(bookId)
            val (start, end) = resolveRange(form.startDate, tracker?.startDate, form.endDate, null, Instant.now())
            readingDao.completeBook(bookId, form.rating, form.review, start, end)
        }
    }

    fun abandon(bookId: Long, form: DnfForm) {
        launchAction {
            val tracker = readingDao.getTracker(bookId)
            val (start, end) = resolveRange(form.startDate, tracker?.startDate, form.endDate, null, Instant.now())
            readingDao.abandonBook(bookId, form.page, form.reason, start, end)
        }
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