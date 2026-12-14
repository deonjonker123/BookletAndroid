package com.deonj.booklet.ui.group

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deonj.booklet.ui.components.BookRow
import com.deonj.booklet.ui.components.BookletButton
import com.deonj.booklet.ui.components.BookletDivider
import com.deonj.booklet.ui.components.EmptyState
import com.deonj.booklet.ui.components.RatingStars
import com.deonj.booklet.ui.components.ScreenHeader
import com.deonj.booklet.ui.components.SectionLabel
import com.deonj.booklet.ui.components.SortDropdown
import com.deonj.booklet.ui.components.StatusBadge
import com.deonj.booklet.ui.format.formatSeriesNumber
import com.deonj.booklet.ui.navigation.GroupKind
import com.deonj.booklet.ui.theme.BookletColors
import com.deonj.booklet.ui.theme.BookletType

@Composable
fun GroupScreen(
    onBack: () -> Unit,
    onOpenBook: (Long) -> Unit,
    viewModel: GroupViewModel = hiltViewModel(),
) {
    val books by viewModel.books.collectAsStateWithLifecycle()
    val sort by viewModel.sort.collectAsStateWithLifecycle()
    val year by viewModel.year.collectAsStateWithLifecycle()
    val sortOptions = remember(viewModel.sortOptions) { viewModel.sortOptions.map { it to it.label } }
    val isSeries = viewModel.kind == GroupKind.SERIES

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = viewModel.name, onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SectionLabel(text = viewModel.kind.label)
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                books?.let { list ->
                    Text(
                        text = "${list.size} BOOKS · ${list.count { it.timesRead > 0 }} READ",
                        style = BookletType.FieldLabel,
                    )
                }
                Spacer(Modifier.weight(1f))
                SortDropdown(options = sortOptions, selected = sort, onSelect = viewModel::onSortChange)
            }
            year?.let { selectedYear ->
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "COMPLETED IN $selectedYear",
                        style = BookletType.FieldLabel,
                        color = BookletColors.Accent,
                    )
                    Spacer(Modifier.weight(1f))
                    BookletButton(text = "Show All", onClick = viewModel::showAll)
                }
            }
        }
        val list = books
        when {
            list == null -> Unit
            list.isEmpty() -> EmptyState(message = "No books here.", modifier = Modifier.padding(16.dp))
            else -> {
                BookletDivider()
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(list, key = { it.book.id }) { item ->
                        val number = item.book.seriesNumber
                        BookRow(
                            book = item.book,
                            onClick = { onOpenBook(item.book.id) },
                            leading = {
                                if (isSeries) {
                                    Text(
                                        text = number?.let { "#${formatSeriesNumber(it)}" } ?: "-",
                                        style = BookletType.StatNumber.copy(fontSize = 14.sp),
                                        color = BookletColors.Accent,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.width(36.dp),
                                    )
                                }
                            },
                            details = {
                                Row(
                                    modifier = Modifier.padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    StatusBadge(status = item.status)
                                    item.latestRating?.let { RatingStars(rating = it, size = 11.sp) }
                                }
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