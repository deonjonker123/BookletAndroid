package com.deonj.booklet.ui.library

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deonj.booklet.data.db.BookEntity
import com.deonj.booklet.data.db.LibrarySort
import com.deonj.booklet.data.db.TbrListWithCount
import com.deonj.booklet.ui.components.BookRow
import com.deonj.booklet.ui.components.BookletButton
import com.deonj.booklet.ui.components.BookletDivider
import com.deonj.booklet.ui.components.BookletIconButton
import com.deonj.booklet.ui.components.BookletMenu
import com.deonj.booklet.ui.components.BookletMenuItem
import com.deonj.booklet.ui.components.BookletSheet
import com.deonj.booklet.ui.components.BookletTextField
import com.deonj.booklet.ui.components.ButtonStyle
import com.deonj.booklet.ui.components.ConfirmDialog
import com.deonj.booklet.ui.components.EmptyState
import com.deonj.booklet.ui.components.Fa
import com.deonj.booklet.ui.components.ScreenHeader
import com.deonj.booklet.ui.components.SectionLabel
import com.deonj.booklet.ui.components.SortDropdown
import com.deonj.booklet.ui.theme.BookletColors
import com.deonj.booklet.ui.theme.BookletType

private val SortOptions = listOf(
    LibrarySort.DATE_ADDED to "Date Added",
    LibrarySort.TITLE to "Title",
    LibrarySort.AUTHOR to "Author",
    LibrarySort.PAGES to "Page Count",
)

@Composable
fun LibraryScreen(
    onOpenBook: (Long) -> Unit,
    onAddBook: () -> Unit,
    onRandom: () -> Unit,
    onSettings: () -> Unit,
    viewModel: LibraryViewModel = hiltViewModel(),
) {
    val books by viewModel.books.collectAsStateWithLifecycle()
    val search by viewModel.searchText.collectAsStateWithLifecycle()
    val sort by viewModel.sortOrder.collectAsStateWithLifecycle()
    val tbrLists by viewModel.tbrLists.collectAsStateWithLifecycle()

    var readTarget by remember { mutableStateOf<BookEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<BookEntity?>(null) }
    var tbrTarget by remember { mutableStateOf<BookEntity?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = "Library") {
            BookletIconButton(icon = Fa.Random, onClick = onRandom, contentDescription = "Random book")
            BookletIconButton(icon = Fa.Cog, onClick = onSettings, contentDescription = "Settings")
            BookletButton(text = "Add Book", onClick = onAddBook, style = ButtonStyle.Primary, icon = Fa.Plus)
        }
        LibraryControls(
            search = search,
            onSearchChange = viewModel::onSearchChange,
            sort = sort,
            onSortChange = viewModel::onSortChange,
            count = books?.size,
        )
        val list = books
        when {
            list == null -> Unit
            list.isEmpty() -> EmptyState(
                message = if (search.isBlank()) "No unread books" else "No books match \"$search\"",
                modifier = Modifier.padding(16.dp),
            )
            else -> {
                BookletDivider()
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(list, key = { it.id }) { book ->
                        BookRow(
                            book = book,
                            onClick = { onOpenBook(book.id) },
                            trailing = {
                                BookActionsMenu(
                                    onRead = { readTarget = book },
                                    onAddToTbr = { tbrTarget = book },
                                    onDelete = { deleteTarget = book },
                                )
                            },
                        )
                    }
                }
            }
        }
    }

    readTarget?.let { book ->
        ConfirmDialog(
            title = "Start Reading",
            message = "Start reading ${book.title}?",
            confirmText = "Read",
            onConfirm = {
                viewModel.startReading(book.id)
                readTarget = null
            },
            onDismiss = { readTarget = null },
        )
    }

    deleteTarget?.let { book ->
        ConfirmDialog(
            title = "Delete Book",
            message = "Delete ${book.title} permanently?",
            confirmText = "Delete",
            confirmStyle = ButtonStyle.Danger,
            onConfirm = {
                viewModel.delete(book.id)
                deleteTarget = null
            },
            onDismiss = { deleteTarget = null },
        )
    }

    tbrTarget?.let { book ->
        AddToTbrSheet(
            book = book,
            lists = tbrLists,
            onPick = { listId ->
                viewModel.addToTbr(listId, book.id)
                tbrTarget = null
            },
            onCreate = { name ->
                viewModel.createListAndAdd(name, book.id)
                tbrTarget = null
            },
            onDismiss = { tbrTarget = null },
        )
    }
}

@Composable
private fun LibraryControls(
    search: String,
    onSearchChange: (String) -> Unit,
    sort: LibrarySort,
    onSortChange: (LibrarySort) -> Unit,
    count: Int?,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        BookletTextField(
            value = search,
            onValueChange = onSearchChange,
            placeholder = "Search books...",
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "SORT BY:", style = BookletType.FieldLabel)
            SortDropdown(options = SortOptions, selected = sort, onSelect = onSortChange)
            Spacer(Modifier.weight(1f))
            if (count != null) Text(text = "$count BOOKS", style = BookletType.FieldLabel)
        }
    }
}

@Composable
private fun BookActionsMenu(
    onRead: () -> Unit,
    onAddToTbr: () -> Unit,
    onDelete: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        BookletIconButton(icon = Fa.EllipsisV, onClick = { expanded = true }, contentDescription = "Actions")
        BookletMenu(expanded = expanded, onDismiss = { expanded = false }) {
            BookletMenuItem(
                text = "Read",
                icon = Fa.Book,
                onClick = {
                    expanded = false
                    onRead()
                },
            )
            BookletMenuItem(
                text = "Add to TBR",
                icon = Fa.Bookmark,
                onClick = {
                    expanded = false
                    onAddToTbr()
                },
            )
            BookletMenuItem(
                text = "Delete",
                icon = Fa.TrashO,
                color = BookletColors.Negative,
                onClick = {
                    expanded = false
                    onDelete()
                },
            )
        }
    }
}

@Composable
private fun AddToTbrSheet(
    book: BookEntity,
    lists: List<TbrListWithCount>,
    onPick: (Long) -> Unit,
    onCreate: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var newName by rememberSaveable { mutableStateOf("") }
    BookletSheet(title = "Add to TBR", onDismiss = onDismiss) {
        Text(text = book.title, style = BookletType.CardTitle)
        if (lists.isNotEmpty()) {
            Column {
                SectionLabel(text = "Your lists", modifier = Modifier.padding(bottom = 8.dp))
                BookletDivider()
                lists.forEach { item ->
                    TbrListOption(item = item, onClick = { onPick(item.list.id) })
                }
            }
        }
        BookletTextField(
            value = newName,
            onValueChange = { newName = it },
            label = "New list",
            placeholder = "List name",
            modifier = Modifier.fillMaxWidth(),
        )
        BookletButton(
            text = "Create & Add",
            onClick = { onCreate(newName) },
            style = ButtonStyle.Primary,
            icon = Fa.Plus,
            enabled = newName.isNotBlank(),
        )
    }
}

@Composable
private fun TbrListOption(item: TbrListWithCount, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (pressed) BookletColors.BgPanelAlt else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = item.list.name,
                style = BookletType.BookTitle,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(text = "${item.bookCount} BOOKS", style = BookletType.FieldLabel)
        }
        BookletDivider()
    }
}