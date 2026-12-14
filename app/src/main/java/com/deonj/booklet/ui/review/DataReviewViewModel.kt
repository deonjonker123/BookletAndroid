package com.deonj.booklet.ui.review

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deonj.booklet.data.db.AbandonedItem
import com.deonj.booklet.data.db.CompletedReadItem
import com.deonj.booklet.data.db.dao.ReadingDao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DataReviewViewModel @Inject constructor(
    private val readingDao: ReadingDao,
) : ViewModel() {

    val completed: StateFlow<List<CompletedReadItem>?> = readingDao.observeCompletedDateProblems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val abandoned: StateFlow<List<AbandonedItem>?> = readingDao.observeAbandonedDateProblems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun swapRead(readId: Long) {
        viewModelScope.launch {
            val read = readingDao.getCompletedRead(readId) ?: return@launch
            val start = read.startDate ?: return@launch
            readingDao.updateCompletedRead(read.copy(startDate = read.completionDate, completionDate = start))
        }
    }

    fun swapDnf(bookId: Long) {
        viewModelScope.launch {
            val dnf = readingDao.getAbandoned(bookId) ?: return@launch
            val start = dnf.startDate ?: return@launch
            readingDao.updateAbandoned(dnf.copy(startDate = dnf.abandonmentDate, abandonmentDate = start))
        }
    }
}