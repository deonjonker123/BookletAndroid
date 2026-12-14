package com.deonj.booklet.ui.tbr

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.deonj.booklet.data.db.TbrBookItem
import com.deonj.booklet.data.db.TbrListEntity
import com.deonj.booklet.data.db.TbrPickerItem
import com.deonj.booklet.data.db.dao.ReadingDao
import com.deonj.booklet.data.db.dao.TbrDao
import com.deonj.booklet.ui.navigation.TbrListRoute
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
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

sealed interface TbrListState {
    data object Loading : TbrListState
    data object Missing : TbrListState
    data class Loaded(val list: TbrListEntity, val books: List<TbrBookItem>) : TbrListState
}

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class TbrListViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val tbrDao: TbrDao,
    private val readingDao: ReadingDao,
) : ViewModel() {

    val listId: Long = savedStateHandle.toRoute<TbrListRoute>().listId

    val state: StateFlow<TbrListState> =
        combine(tbrDao.observeList(listId), tbrDao.observeListBooks(listId)) { list, books ->
            if (list == null) TbrListState.Missing else TbrListState.Loaded(list, books)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), TbrListState.Loading)

    private val pickerQuery = MutableStateFlow("")
    val pickerSearch: StateFlow<String> = pickerQuery.asStateFlow()

    val pickerResults: StateFlow<List<TbrPickerItem>> = pickerQuery.debounce(250)
        .map { it.trim().ifBlank { null } }
        .flatMapLatest { tbrDao.observePickerBooks(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onPickerSearchChange(text: String) {
        pickerQuery.value = text
    }

    fun addBook(bookId: Long) {
        viewModelScope.launch { tbrDao.addBook(listId, bookId, Instant.now()) }
    }

    fun removeBook(bookId: Long) {
        viewModelScope.launch { tbrDao.removeBook(listId, bookId) }
    }

    fun reorder(orderedBookIds: List<Long>) {
        viewModelScope.launch { tbrDao.reorder(listId, orderedBookIds) }
    }

    fun startReading(bookId: Long) {
        viewModelScope.launch { readingDao.startReading(bookId, Instant.now()) }
    }

    fun updateList(list: TbrListEntity, name: String, description: String) {
        viewModelScope.launch {
            tbrDao.updateList(list.copy(name = name, description = description.ifBlank { null }))
        }
    }

    fun deleteList() {
        viewModelScope.launch { tbrDao.deleteList(listId) }
    }
}