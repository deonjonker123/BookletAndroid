package com.deonj.booklet.ui.read

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deonj.booklet.ui.components.BookRow
import com.deonj.booklet.ui.components.BookletDivider
import com.deonj.booklet.ui.components.BookletIconButton
import com.deonj.booklet.ui.components.BookletTextField
import com.deonj.booklet.ui.components.EmptyState
import com.deonj.booklet.ui.components.Fa
import com.deonj.booklet.ui.components.RatingStars
import com.deonj.booklet.ui.components.ScreenHeader
import com.deonj.booklet.ui.components.SortDropdown
import com.deonj.booklet.ui.format.daysBetween
import com.deonj.booklet.ui.format.formatDays
import com.deonj.booklet.ui.format.formatInstantDate
import com.deonj.booklet.ui.navigation.ReadTab
import com.deonj.booklet.ui.theme.BookletColors
import com.deonj.booklet.ui.theme.BookletType

private val RatingOptions: List<Pair<Int?, String>> =
    listOf<Pair<Int?, String>>(null to "Any rating") + (5 downTo 1).map { it to if (it == 1) "1 star" else "$it stars" }

@Composable
fun ReadScreen(
    onOpenBook: (Long) -> Unit,
    onSettings: () -> Unit,
    viewModel: ReadViewModel = hiltViewModel(),
) {
    val tab by viewModel.tab.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = "Read") {
            BookletIconButton(icon = Fa.Cog, onClick = onSettings, contentDescription = "Settings")
        }
        ReadTabs(selected = tab, onSelect = viewModel::selectTab)
        when (tab) {
            ReadTab.COMPLETED -> CompletedTab(viewModel = viewModel, onOpenBook = onOpenBook)
            ReadTab.ABANDONED -> AbandonedTab(viewModel = viewModel, onOpenBook = onOpenBook)
        }
    }
}

@Composable
private fun ReadTabs(selected: ReadTab, onSelect: (ReadTab) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            ReadTab.entries.forEach { tab ->
                val active = tab == selected
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                        ) { onSelect(tab) },
                ) {
                    Text(
                        text = tab.label.uppercase(),
                        style = BookletType.SectionLabel,
                        color = if (active) BookletColors.Accent else BookletColors.TextSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.dp)
                            .background(if (active) BookletColors.Accent else Color.Transparent),
                    )
                }
            }
        }
        BookletDivider()
    }
}

@Composable
private fun CompletedTab(viewModel: ReadViewModel, onOpenBook: (Long) -> Unit) {
    val items by viewModel.completed.collectAsStateWithLifecycle()
    val search by viewModel.completedSearch.collectAsStateWithLifecycle()
    val year by viewModel.selectedYear.collectAsStateWithLifecycle()
    val rating by viewModel.selectedRating.collectAsStateWithLifecycle()
    val years by viewModel.years.collectAsStateWithLifecycle()
    val yearOptions = remember(years) {
        listOf<Pair<Int?, String>>(null to "All years") + years.map { it to it.toString() }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BookletTextField(
                value = search,
                onValueChange = viewModel::onCompletedSearchChange,
                placeholder = "Search completed books...",
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SortDropdown(options = yearOptions, selected = year, onSelect = viewModel::onYearChange)
                SortDropdown(options = RatingOptions, selected = rating, onSelect = viewModel::onRatingChange)
                Spacer(Modifier.weight(1f))
                items?.let { Text(text = "${it.size} BOOKS", style = BookletType.FieldLabel) }
            }
        }
        val list = items
        when {
            list == null -> Unit
            list.isEmpty() -> EmptyState(message = "No completed books match.", modifier = Modifier.padding(16.dp))
            else -> {
                BookletDivider()
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(list, key = { it.readId }) { item ->
                        BookRow(
                            book = item.book,
                            onClick = { onOpenBook(item.book.id) },
                            details = {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    item.rating?.let { RatingStars(rating = it, size = 11.sp) }
                                    Text(
                                        text = formatDays(daysBetween(item.startDate, item.completionDate)),
                                        style = BookletType.Small,
                                    )
                                }
                                Text(
                                    text = "${formatInstantDate(item.startDate)}  →  ${formatInstantDate(item.completionDate)}",
                                    style = BookletType.Small,
                                )
                            },
                            trailing = {
                                if (item.timesRead > 1) {
                                    Text(
                                        text = "×${item.timesRead}",
                                        style = BookletType.FieldLabel,
                                        color = BookletColors.Accent,
                                        modifier = Modifier.padding(end = 8.dp),
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AbandonedTab(viewModel: ReadViewModel, onOpenBook: (Long) -> Unit) {
    val items by viewModel.abandoned.collectAsStateWithLifecycle()
    val search by viewModel.abandonedSearch.collectAsStateWithLifecycle()

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            BookletTextField(
                value = search,
                onValueChange = viewModel::onAbandonedSearchChange,
                placeholder = "Search abandoned books...",
                modifier = Modifier.fillMaxWidth(),
            )
            items?.let {
                Text(
                    text = "${it.size} BOOKS",
                    style = BookletType.FieldLabel,
                    textAlign = TextAlign.End,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        val list = items
        when {
            list == null -> Unit
            list.isEmpty() -> EmptyState(message = "No abandoned books match.", modifier = Modifier.padding(16.dp))
            else -> {
                BookletDivider()
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(list, key = { it.dnfId }) { item ->
                        BookRow(
                            book = item.book,
                            onClick = { onOpenBook(item.book.id) },
                            details = {
                                Text(
                                    text = item.pageAtAbandonment?.let { "Page $it of ${item.book.pageCount}" } ?: "Page not recorded",
                                    style = BookletType.Small,
                                )
                                Text(
                                    text = "${formatInstantDate(item.startDate)}  →  ${formatInstantDate(item.abandonmentDate)}",
                                    style = BookletType.Small,
                                )
                                item.reason?.let {
                                    Text(
                                        text = it,
                                        style = BookletType.Secondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}