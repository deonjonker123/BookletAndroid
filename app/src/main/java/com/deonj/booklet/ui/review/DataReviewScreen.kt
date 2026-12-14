package com.deonj.booklet.ui.review

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deonj.booklet.ui.components.BookRow
import com.deonj.booklet.ui.components.BookletButton
import com.deonj.booklet.ui.components.BookletDivider
import com.deonj.booklet.ui.components.ButtonStyle
import com.deonj.booklet.ui.components.EmptyState
import com.deonj.booklet.ui.components.Fa
import com.deonj.booklet.ui.components.ScreenHeader
import com.deonj.booklet.ui.components.SectionLabel
import com.deonj.booklet.ui.format.formatInstantDate
import com.deonj.booklet.ui.theme.BookletColors
import com.deonj.booklet.ui.theme.BookletType

@Composable
fun DataReviewScreen(
    onBack: () -> Unit,
    onOpenBook: (Long) -> Unit,
    viewModel: DataReviewViewModel = hiltViewModel(),
) {
    val completed by viewModel.completed.collectAsStateWithLifecycle()
    val abandoned by viewModel.abandoned.collectAsStateWithLifecycle()
    val reads = completed
    val dnfs = abandoned

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = "Data Review", onBack = onBack)
        when {
            reads == null || dnfs == null -> Unit
            reads.isEmpty() && dnfs.isEmpty() -> EmptyState(
                message = "No date problems. Everything checks out.",
                modifier = Modifier.padding(16.dp),
            )
            else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                item {
                    Text(
                        text = "These entries start after they finish. Swap Dates flips the two dates; Edit opens the book to fix them by hand.",
                        style = BookletType.Secondary,
                        modifier = Modifier.padding(16.dp),
                    )
                }
                if (reads.isNotEmpty()) {
                    item {
                        SectionLabel(
                            text = "Completed (${reads.size})",
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                        )
                        BookletDivider()
                    }
                    items(reads, key = { "read-${it.readId}" }) { item ->
                        ProblemRow(
                            book = item.book,
                            startLabel = "Started ${formatInstantDate(item.startDate)}",
                            endLabel = "Finished ${formatInstantDate(item.completionDate)}",
                            onSwap = { viewModel.swapRead(item.readId) },
                            onEdit = { onOpenBook(item.book.id) },
                        )
                    }
                }
                if (dnfs.isNotEmpty()) {
                    item {
                        SectionLabel(
                            text = "Abandoned (${dnfs.size})",
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                        )
                        BookletDivider()
                    }
                    items(dnfs, key = { "dnf-${it.dnfId}" }) { item ->
                        ProblemRow(
                            book = item.book,
                            startLabel = "Started ${formatInstantDate(item.startDate)}",
                            endLabel = "Abandoned ${formatInstantDate(item.abandonmentDate)}",
                            onSwap = { viewModel.swapDnf(item.book.id) },
                            onEdit = { onOpenBook(item.book.id) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProblemRow(
    book: com.deonj.booklet.data.db.BookEntity,
    startLabel: String,
    endLabel: String,
    onSwap: () -> Unit,
    onEdit: () -> Unit,
) {
    BookRow(
        book = book,
        onClick = onEdit,
        details = {
            Text(text = startLabel, style = BookletType.Small, color = BookletColors.Negative)
            Text(text = endLabel, style = BookletType.Small)
            Row(
                modifier = Modifier.padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                BookletButton(text = "Swap Dates", onClick = onSwap, style = ButtonStyle.Primary, icon = Fa.Repeat)
                BookletButton(text = "Edit", onClick = onEdit, icon = Fa.PencilSquare)
            }
        },
    )
}