package com.deonj.booklet.ui.stats

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deonj.booklet.data.db.MonthCount
import com.deonj.booklet.data.db.NameCount
import com.deonj.booklet.data.db.RatingCount
import com.deonj.booklet.data.db.YearSummary
import com.deonj.booklet.data.db.dao.ReadingDao
import com.deonj.booklet.data.db.dao.StatsDao
import com.deonj.booklet.ui.format.today
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class StatsState(
    val summary: YearSummary,
    val months: List<MonthCount>,
    val authors: List<NameCount>,
    val genres: List<NameCount>,
    val ratings: List<RatingCount>,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class StatsViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    statsDao: StatsDao,
    readingDao: ReadingDao,
) : ViewModel() {

    val selectedYear: StateFlow<Int> = savedStateHandle.getStateFlow(YEAR_KEY, today().year)

    val years: StateFlow<List<Int>> = readingDao.observeCompletionYears()
        .map { (it + today().year).distinct().sortedDescending() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), listOf(today().year))

    val state: StateFlow<StatsState?> = selectedYear
        .flatMapLatest { selected ->
            val year = selected.takeIf { it != ALL_TIME }
            combine(
                statsDao.observeSummary(year),
                if (year == null) flowOf(emptyList()) else statsDao.observeMonthly(year),
                statsDao.observeTopAuthors(year),
                statsDao.observeTopGenres(year),
                statsDao.observeRatings(year),
            ) { summary, months, authors, genres, ratings ->
                StatsState(summary, months, authors, genres, ratings)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun selectYear(value: Int) {
        savedStateHandle[YEAR_KEY] = value
    }

    companion object {
        const val ALL_TIME = 0
        private const val YEAR_KEY = "stats_year"
    }
}