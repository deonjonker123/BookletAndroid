package com.deonj.booklet.ui.tbr

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deonj.booklet.data.db.TbrListEntity
import com.deonj.booklet.data.db.dao.TbrDao
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import javax.inject.Inject

data class TbrListSummary(
    val list: TbrListEntity,
    val bookCount: Int,
    val covers: List<String?>,
)

@HiltViewModel
class TbrViewModel @Inject constructor(
    private val tbrDao: TbrDao,
) : ViewModel() {

    val lists: StateFlow<List<TbrListSummary>?> =
        combine(tbrDao.observeLists(), tbrDao.observeListCovers()) { lists, covers ->
            val byList = covers.groupBy({ it.listId }, { it.coverUrl })
            lists.map { TbrListSummary(it.list, it.bookCount, byList[it.list.id].orEmpty()) }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun createList(name: String, description: String) {
        viewModelScope.launch {
            tbrDao.insertList(
                TbrListEntity(
                    name = name,
                    description = description.ifBlank { null },
                    dateCreated = Instant.now(),
                )
            )
        }
    }
}