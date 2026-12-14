package com.deonj.booklet.ui.book

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deonj.booklet.data.db.AbandonedEntity
import com.deonj.booklet.data.db.BookStatus
import com.deonj.booklet.data.db.CompletedReadEntity
import com.deonj.booklet.ui.components.BookletButton
import com.deonj.booklet.ui.components.BookletDialog
import com.deonj.booklet.ui.components.BookletDivider
import com.deonj.booklet.ui.components.ButtonStyle
import com.deonj.booklet.ui.components.ConfirmDialog
import com.deonj.booklet.ui.components.CoverImage
import com.deonj.booklet.ui.components.DetailRow
import com.deonj.booklet.ui.components.Fa
import com.deonj.booklet.ui.components.Panel
import com.deonj.booklet.ui.components.RatingStars
import com.deonj.booklet.ui.components.ScreenHeader
import com.deonj.booklet.ui.components.SectionLabel
import com.deonj.booklet.ui.components.StatusBadge
import com.deonj.booklet.ui.format.daysBetween
import com.deonj.booklet.ui.format.formatDays
import com.deonj.booklet.ui.format.formatInstantDate
import com.deonj.booklet.ui.format.localDate
import com.deonj.booklet.ui.format.seriesLabel
import com.deonj.booklet.ui.format.today
import com.deonj.booklet.ui.tbr.TbrPickerSheet
import com.deonj.booklet.ui.theme.BookletColors
import com.deonj.booklet.ui.theme.BookletType

private sealed interface BookSheet {
    data object EditBook : BookSheet
    data object Complete : BookSheet
    data object Abandon : BookSheet
    data object Tbr : BookSheet
    data class EditRead(val read: CompletedReadEntity) : BookSheet
    data class EditDnf(val dnf: AbandonedEntity) : BookSheet
}

@Composable
fun BookDetailsScreen(
    onBack: () -> Unit,
    onAuthor: (String) -> Unit,
    onSeries: (String) -> Unit,
    onGenre: (String) -> Unit,
    viewModel: BookDetailsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    var sheet by remember { mutableStateOf<BookSheet?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(state) {
        if (state is BookDetailsState.Missing) onBack()
    }

    val loaded = state as? BookDetailsState.Loaded

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = "Book", onBack = onBack)
        if (loaded != null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                BookOverview(
                    state = loaded,
                    onAuthor = onAuthor,
                    onSeries = onSeries,
                    onGenre = onGenre,
                    onEdit = { sheet = BookSheet.EditBook },
                    onRead = viewModel::startReading,
                    onComplete = { sheet = BookSheet.Complete },
                    onAbandon = { sheet = BookSheet.Abandon },
                    onTbr = { sheet = BookSheet.Tbr },
                    onDelete = { confirmDelete = true },
                )
                if (loaded.reads.isNotEmpty()) {
                    ReadsPanel(reads = loaded.reads, onEdit = { sheet = BookSheet.EditRead(it) })
                }
                loaded.dnf?.let { dnf ->
                    DnfPanel(dnf = dnf, pageCount = loaded.details.book.pageCount, onEdit = { sheet = BookSheet.EditDnf(dnf) })
                }
            }
        }
    }

    if (loaded != null) {
        val book = loaded.details.book
        when (val current = sheet) {
            null -> Unit
            BookSheet.EditBook -> EditBookSheet(
                book = book,
                onSave = {
                    viewModel.updateBook(it)
                    sheet = null
                },
                onDismiss = { sheet = null },
            )
            BookSheet.Complete -> ReadFormSheet(
                title = "Complete Book",
                initial = ReadForm(
                    rating = null,
                    review = "",
                    startDate = loaded.tracker?.startDate?.localDate(),
                    endDate = today(),
                ),
                confirmText = "Complete",
                onSave = {
                    viewModel.complete(it)
                    sheet = null
                },
                onDismiss = { sheet = null },
            )
            BookSheet.Abandon -> DnfFormSheet(
                title = "Abandon Book",
                initial = DnfForm(
                    page = loaded.tracker?.currentPage,
                    reason = "",
                    startDate = loaded.tracker?.startDate?.localDate(),
                    endDate = today(),
                ),
                pageCount = book.pageCount,
                confirmText = "Abandon",
                confirmStyle = ButtonStyle.Danger,
                onSave = {
                    viewModel.abandon(it)
                    sheet = null
                },
                onDismiss = { sheet = null },
            )
            BookSheet.Tbr -> {
                val lists by viewModel.tbrLists.collectAsStateWithLifecycle()
                val currentList = loaded.tbrList
                TbrPickerSheet(
                    bookTitle = book.title,
                    lists = lists,
                    currentListId = currentList?.id,
                    onPick = {
                        viewModel.addToTbr(it)
                        sheet = null
                    },
                    onCreate = {
                        viewModel.createListAndAdd(it)
                        sheet = null
                    },
                    onRemove = currentList?.let { list ->
                        {
                            viewModel.removeFromTbr(list.id)
                            sheet = null
                        }
                    },
                    onDismiss = { sheet = null },
                )
            }
            is BookSheet.EditRead -> ReadFormSheet(
                title = "Edit Read",
                initial = ReadForm(
                    rating = current.read.rating,
                    review = current.read.review.orEmpty(),
                    startDate = current.read.startDate?.localDate(),
                    endDate = current.read.completionDate.localDate(),
                ),
                confirmText = "Save",
                onSave = {
                    viewModel.updateRead(current.read, it)
                    sheet = null
                },
                onDismiss = { sheet = null },
                onDelete = {
                    viewModel.deleteRead(current.read.id)
                    sheet = null
                },
            )
            is BookSheet.EditDnf -> DnfFormSheet(
                title = "Edit DNF",
                initial = DnfForm(
                    page = current.dnf.pageAtAbandonment,
                    reason = current.dnf.reason.orEmpty(),
                    startDate = current.dnf.startDate?.localDate(),
                    endDate = current.dnf.abandonmentDate.localDate(),
                ),
                pageCount = book.pageCount,
                confirmText = "Save",
                confirmStyle = ButtonStyle.Primary,
                onSave = {
                    viewModel.updateDnf(current.dnf, it)
                    sheet = null
                },
                onDismiss = { sheet = null },
                onDelete = {
                    viewModel.deleteDnf()
                    sheet = null
                },
            )
        }

        if (confirmDelete) {
            ConfirmDialog(
                title = "Delete Book",
                message = "Delete ${book.title} permanently? Its reads and DNF are deleted with it.",
                confirmText = "Delete",
                confirmStyle = ButtonStyle.Danger,
                onConfirm = {
                    confirmDelete = false
                    viewModel.deleteBook()
                },
                onDismiss = { confirmDelete = false },
            )
        }
    }

    error?.let { message ->
        BookletDialog(
            title = "Couldn't save",
            onDismiss = viewModel::dismissError,
            actions = { BookletButton(text = "OK", onClick = viewModel::dismissError, style = ButtonStyle.Primary) },
        ) {
            Text(text = message, style = BookletType.Body, color = BookletColors.TextSecondary)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BookOverview(
    state: BookDetailsState.Loaded,
    onAuthor: (String) -> Unit,
    onSeries: (String) -> Unit,
    onGenre: (String) -> Unit,
    onEdit: () -> Unit,
    onRead: () -> Unit,
    onComplete: () -> Unit,
    onAbandon: () -> Unit,
    onTbr: () -> Unit,
    onDelete: () -> Unit,
) {
    val details = state.details
    val book = details.book
    Panel(modifier = Modifier.fillMaxWidth(), spacing = 16.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            CoverImage(url = book.coverUrl, width = 104.dp, height = 156.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = book.title,
                    style = BookletType.DisplayTitle.copy(fontSize = 26.sp, lineHeight = 30.sp),
                )
                Text(text = "by ${book.author}", style = BookletType.Secondary)
            }
        }

        Column {
            BookletDivider()
            DetailRow(label = "Author") { LinkValue(text = book.author, onClick = { onAuthor(book.author) }) }
            val series = book.series
            val label = seriesLabel(series, book.seriesNumber)
            if (series != null && label != null) {
                DetailRow(label = "Series") { LinkValue(text = label, onClick = { onSeries(series) }) }
            }
            val genre = book.genre?.takeIf { it.isNotBlank() }
            if (genre != null) {
                DetailRow(label = "Genre") { LinkValue(text = genre, onClick = { onGenre(genre) }) }
            }
            DetailRow(label = "Pages", value = "${book.pageCount}")
            book.isbn?.let { DetailRow(label = "ISBN", value = it) }
            DetailRow(label = "Status") { StatusBadge(status = details.status) }
            DetailRow(label = "TBR") {
                LinkValue(text = state.tbrList?.name ?: "Not on a list", onClick = onTbr)
            }
            DetailRow(label = "Added", value = formatInstantDate(book.dateAdded))
            if (details.timesRead > 0) DetailRow(label = "Times Read", value = "${details.timesRead}")
            details.latestRating?.let { rating ->
                DetailRow(label = "Rating") { RatingStars(rating = rating, size = 13.sp) }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (details.status) {
                BookStatus.LIBRARY -> {
                    BookletButton(text = "Edit", onClick = onEdit, style = ButtonStyle.Success, icon = Fa.PencilSquare)
                    BookletButton(text = "Read", onClick = onRead, style = ButtonStyle.Primary, icon = Fa.Book)
                    BookletButton(text = "TBR", onClick = onTbr, icon = Fa.Bookmark)
                    BookletButton(text = "Delete", onClick = onDelete, style = ButtonStyle.Danger, icon = Fa.TrashO)
                }
                BookStatus.READING -> {
                    BookletButton(text = "Complete", onClick = onComplete, style = ButtonStyle.Primary, icon = Fa.Check)
                    BookletButton(text = "Abandon", onClick = onAbandon, style = ButtonStyle.Danger, icon = Fa.Times)
                    BookletButton(text = "Edit", onClick = onEdit, style = ButtonStyle.Success, icon = Fa.PencilSquare)
                    BookletButton(text = "TBR", onClick = onTbr, icon = Fa.Bookmark)
                    BookletButton(text = "Delete", onClick = onDelete, style = ButtonStyle.Danger, icon = Fa.TrashO)
                }
                BookStatus.COMPLETED, BookStatus.ABANDONED -> {
                    BookletButton(text = "Edit", onClick = onEdit, style = ButtonStyle.Success, icon = Fa.PencilSquare)
                    BookletButton(text = "Read Again", onClick = onRead, style = ButtonStyle.Primary, icon = Fa.Book)
                    BookletButton(text = "TBR", onClick = onTbr, icon = Fa.Bookmark)
                    BookletButton(text = "Delete", onClick = onDelete, style = ButtonStyle.Danger, icon = Fa.TrashO)
                }
            }
        }

        book.synopsis?.takeIf { it.isNotBlank() }?.let { synopsis ->
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(text = "Synopsis", style = BookletType.Heading)
                Text(text = synopsis, style = BookletType.Body, color = BookletColors.TextSecondary)
            }
        }
    }
}

@Composable
private fun LinkValue(text: String, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Text(
        text = text,
        style = BookletType.Input,
        color = if (pressed) BookletColors.Accent else BookletColors.TextPrimary,
        modifier = Modifier.clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
    )
}

@Composable
private fun ReadsPanel(reads: List<CompletedReadEntity>, onEdit: (CompletedReadEntity) -> Unit) {
    Panel(modifier = Modifier.fillMaxWidth(), spacing = 0.dp) {
        SectionLabel(text = "Reads (${reads.size})", modifier = Modifier.padding(bottom = 12.dp))
        BookletDivider()
        reads.forEach { read ->
            PressableEntry(onClick = { onEdit(read) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${formatInstantDate(read.startDate)}  →  ${formatInstantDate(read.completionDate)}",
                        style = BookletType.Input,
                        modifier = Modifier.weight(1f),
                    )
                    read.rating?.let { RatingStars(rating = it) }
                }
                Text(text = formatDays(daysBetween(read.startDate, read.completionDate)), style = BookletType.Small)
                read.review?.let {
                    Text(text = it, style = BookletType.Secondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun DnfPanel(dnf: AbandonedEntity, pageCount: Int, onEdit: () -> Unit) {
    Panel(modifier = Modifier.fillMaxWidth(), spacing = 0.dp) {
        SectionLabel(text = "Abandoned", modifier = Modifier.padding(bottom = 12.dp))
        BookletDivider()
        PressableEntry(onClick = onEdit) {
            Text(
                text = "${formatInstantDate(dnf.startDate)}  →  ${formatInstantDate(dnf.abandonmentDate)}",
                style = BookletType.Input,
            )
            Text(
                text = dnf.pageAtAbandonment?.let { "Page $it of $pageCount" } ?: "Page not recorded",
                style = BookletType.Small,
            )
            dnf.reason?.let {
                Text(text = it, style = BookletType.Secondary, maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun PressableEntry(onClick: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (pressed) BookletColors.BgPanelAlt else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            content = content,
        )
        BookletDivider()
    }
}