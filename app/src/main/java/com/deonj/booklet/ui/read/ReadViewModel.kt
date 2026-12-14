package com.deonj.booklet.ui.read

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.deonj.booklet.data.db.AbandonedItem
import com.deonj.booklet.data.db.CompletedReadItem
import com.deonj.booklet.data.db.dao.ReadingDao
import com.deonj.booklet.ui.navigation.ReadRoute
import com.deonj.booklet.ui.navigation.ReadTab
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class ReadViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    readingDao: ReadingDao,
) : ViewModel() {

    val tab: StateFlow<ReadTab> = savedStateHandle.getStateFlow(TAB_KEY, savedStateHandle.toRoute<ReadRoute>().tab)

    private val completedQuery = MutableStateFlow("")
    private val year = MutableStateFlow<Int?>(null)
    private val rating = MutableStateFlow<Int?>(null)
    private val abandonedQuery = MutableStateFlow("")

    val completedSearch: StateFlow<String> = completedQuery.asStateFlow()
    val selectedYear: StateFlow<Int?> = year.asStateFlow()
    val selectedRating: StateFlow<Int?> = rating.asStateFlow()
    val abandonedSearch: StateFlow<String> = abandonedQuery.asStateFlow()

    val years: StateFlow<List<Int>> = readingDao.observeCompletionYears()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val completed: StateFlow<List<CompletedReadItem>?> =
        combine(completedQuery.debounce(250), year, rating) { q, y, r -> Triple(q.trim().ifBlank { null }, y, r) }
            .flatMapLatest { (q, y, r) -> readingDao.observeCompletedReads(q, y, r) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val abandoned: StateFlow<List<AbandonedItem>?> = abandonedQuery.debounce(250)
        .map { it.trim().ifBlank { null } }
        .flatMapLatest { readingDao.observeAbandoned(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun selectTab(value: ReadTab) {
        savedStateHandle[TAB_KEY] = value
    }

    fun onCompletedSearchChange(text: String) {
        completedQuery.value = text
    }

    fun onYearChange(value: Int?) {
        year.value = value
    }

    fun onRatingChange(value: Int?) {
        rating.value = value
    }

    fun onAbandonedSearchChange(text: String) {
        abandonedQuery.value = text
    }

    private companion object {
        const val TAB_KEY = "selected_tab"
    }
}