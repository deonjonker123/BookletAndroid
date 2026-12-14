package com.deonj.booklet.ui.group

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.deonj.booklet.data.db.BookWithStatus
import com.deonj.booklet.data.db.dao.StatsDao
import com.deonj.booklet.ui.navigation.GroupKind
import com.deonj.booklet.ui.navigation.GroupRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

enum class GroupSort(val label: String) {
    SERIES_NUMBER("Series #"),
    DATE_ADDED("Date added"),
    TITLE("Title"),
    SERIES("Series"),
    PAGES("Pages"),
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class GroupViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    statsDao: StatsDao,
) : ViewModel() {

    private val route = savedStateHandle.toRoute<GroupRoute>()

    val kind: GroupKind = route.kind
    val name: String = route.name

    val sortOptions: List<GroupSort> =
        if (kind == GroupKind.SERIES) {
            listOf(GroupSort.SERIES_NUMBER, GroupSort.TITLE, GroupSort.PAGES, GroupSort.DATE_ADDED)
        } else {
            listOf(GroupSort.DATE_ADDED, GroupSort.TITLE, GroupSort.SERIES, GroupSort.PAGES)
        }

    private val sortFlow = MutableStateFlow(sortOptions.first())
    val sort: StateFlow<GroupSort> = sortFlow.asStateFlow()

    private val yearFlow = MutableStateFlow(route.year)
    val year: StateFlow<Int?> = yearFlow.asStateFlow()

    val books: StateFlow<List<BookWithStatus>?> =
        combine(
            yearFlow.flatMapLatest { statsDao.observeGroupBooks(kind.name, name, it) },
            sortFlow,
        ) { list, sort -> sorted(list, sort) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun onSortChange(value: GroupSort) {
        sortFlow.value = value
    }

    fun showAll() {
        yearFlow.value = null
    }

    private fun sorted(list: List<BookWithStatus>, sort: GroupSort): List<BookWithStatus> = when (sort) {
        GroupSort.SERIES_NUMBER -> list.sortedWith(
            compareBy<BookWithStatus> { it.book.seriesNumber ?: Double.MAX_VALUE }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.book.title }
        )
        GroupSort.TITLE -> list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.book.title })
        GroupSort.SERIES -> list.sortedWith(
            compareBy<BookWithStatus> { it.book.series.isNullOrBlank() }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.book.series.orEmpty() }
                .thenBy { it.book.seriesNumber ?: Double.MAX_VALUE }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.book.title }
        )
        GroupSort.PAGES -> list.sortedByDescending { it.book.pageCount }
        GroupSort.DATE_ADDED -> list.sortedByDescending { it.book.dateAdded }
    }
}