package com.deonj.booklet.ui.random

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deonj.booklet.data.db.BookEntity
import com.deonj.booklet.ui.components.BookletButton
import com.deonj.booklet.ui.components.ButtonStyle
import com.deonj.booklet.ui.components.CoverImage
import com.deonj.booklet.ui.components.EmptyState
import com.deonj.booklet.ui.components.Fa
import com.deonj.booklet.ui.components.Panel
import com.deonj.booklet.ui.components.ScreenHeader
import com.deonj.booklet.ui.components.SectionLabel
import com.deonj.booklet.ui.components.SortDropdown
import com.deonj.booklet.ui.format.seriesLabel
import com.deonj.booklet.ui.tbr.TbrPickerSheet
import com.deonj.booklet.ui.theme.BookletColors
import com.deonj.booklet.ui.theme.BookletType

@Composable
fun RandomScreen(
    onBack: () -> Unit,
    onOpenBook: (Long) -> Unit,
    viewModel: RandomViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val genres by viewModel.genres.collectAsStateWithLifecycle()
    val authors by viewModel.authors.collectAsStateWithLifecycle()
    val last by viewModel.lastCompleted.collectAsStateWithLifecycle()
    val lists by viewModel.tbrLists.collectAsStateWithLifecycle()
    var tbrOpen by remember { mutableStateOf(false) }

    val genreOptions = remember(genres) { listOf<Pair<String?, String>>(null to "Any genre") + genres.map { it to it } }
    val authorOptions = remember(authors) { listOf<Pair<String?, String>>(null to "Any author") + authors.map { it to it } }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = "Random Pick", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Panel(modifier = Modifier.fillMaxWidth()) {
                SectionLabel(text = "Filters")
                SortDropdown(options = genreOptions, selected = state.genre, onSelect = viewModel::onGenreChange)
                SortDropdown(options = authorOptions, selected = state.author, onSelect = viewModel::onAuthorChange)
                Text(text = rulesText(state, last), style = BookletType.Small)
                BookletButton(
                    text = if (state.pick == null) "Pick a Book" else "Pick Again",
                    onClick = viewModel::pick,
                    style = ButtonStyle.Primary,
                    icon = Fa.Random,
                    enabled = !state.busy,
                )
            }
            state.message?.let { EmptyState(message = it) }
            state.pick?.let { book ->
                PickCard(
                    book = book,
                    listName = lists.firstOrNull { it.list.id == state.pickListId }?.list?.name,
                    onRead = {
                        viewModel.startReading(book.id)
                        onOpenBook(book.id)
                    },
                    onTbr = { tbrOpen = true },
                    onDetails = { onOpenBook(book.id) },
                )
            }
        }
    }

    val book = state.pick
    if (tbrOpen && book != null) {
        val currentListId = state.pickListId
        TbrPickerSheet(
            bookTitle = book.title,
            lists = lists,
            currentListId = currentListId,
            onPick = {
                viewModel.addToTbr(it)
                tbrOpen = false
            },
            onCreate = {
                viewModel.createListAndAdd(it)
                tbrOpen = false
            },
            onRemove = currentListId?.let { listId ->
                {
                    viewModel.removeFromTbr(listId)
                    tbrOpen = false
                }
            },
            onDismiss = { tbrOpen = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PickCard(
    book: BookEntity,
    listName: String?,
    onRead: () -> Unit,
    onTbr: () -> Unit,
    onDetails: () -> Unit,
) {
    Panel(modifier = Modifier.fillMaxWidth(), spacing = 14.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            CoverImage(url = book.coverUrl, width = 104.dp, height = 156.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = book.title,
                    style = BookletType.DisplayTitle.copy(fontSize = 24.sp, lineHeight = 28.sp),
                )
                Text(text = "by ${book.author}", style = BookletType.Secondary)
                seriesLabel(book.series, book.seriesNumber)?.let {
                    Text(text = it.uppercase(), style = BookletType.Series)
                }
                Text(
                    text = listOfNotNull(book.genre?.takeIf { it.isNotBlank() }, "${book.pageCount} pages").joinToString(" · "),
                    style = BookletType.Small,
                )
                listName?.let {
                    Text(text = "ON ${it.uppercase()}", style = BookletType.FieldLabel, color = BookletColors.AccentDim)
                }
            }
        }
        book.synopsis?.takeIf { it.isNotBlank() }?.let {
            Text(
                text = it,
                style = BookletType.Body,
                color = BookletColors.TextSecondary,
                maxLines = 6,
                overflow = TextOverflow.Ellipsis,
            )
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BookletButton(text = "Read", onClick = onRead, style = ButtonStyle.Primary, icon = Fa.Book)
            BookletButton(text = "TBR", onClick = onTbr, icon = Fa.Bookmark)
            BookletButton(text = "Details", onClick = onDetails, icon = Fa.Eye)
        }
    }
}

private fun rulesText(state: RandomUiState, last: BookEntity?): String {
    if (last == null) return "Picks from your unread books."
    val skipped = listOfNotNull(
        last.author.takeIf { state.author == null },
        last.genre?.takeIf { it.isNotBlank() && state.genre == null },
    )
    return buildString {
        append("Picks from your unread books.")
        if (skipped.isNotEmpty()) {
            append(" Skips ${skipped.joinToString(" and ")}, from ${last.title}, your last finished book.")
        }
        if (state.genre == null && state.author == null && last.pageCount > 800) {
            append(" Under 600 pages, since that one was a long one.")
        }
    }
}