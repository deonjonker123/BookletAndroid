package com.deonj.booklet.ui.tbr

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deonj.booklet.data.db.BookStatus
import com.deonj.booklet.data.db.TbrBookItem
import com.deonj.booklet.data.db.TbrPickerItem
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
import com.deonj.booklet.ui.components.CoverImage
import com.deonj.booklet.ui.components.EmptyState
import com.deonj.booklet.ui.components.Fa
import com.deonj.booklet.ui.components.FaIcon
import com.deonj.booklet.ui.components.ScreenHeader
import com.deonj.booklet.ui.components.StatusBadge
import com.deonj.booklet.ui.theme.BookletColors
import com.deonj.booklet.ui.theme.BookletType
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@Composable
fun TbrListScreen(
    onBack: () -> Unit,
    onOpenBook: (Long) -> Unit,
    viewModel: TbrListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var editing by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var picking by remember { mutableStateOf(false) }
    var readTarget by remember { mutableStateOf<TbrBookItem?>(null) }

    LaunchedEffect(state) {
        if (state is TbrListState.Missing) onBack()
    }

    val loaded = state as? TbrListState.Loaded

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = loaded?.list?.name.orEmpty(), onBack = onBack) {
            if (loaded != null) {
                BookletIconButton(icon = Fa.PencilSquare, onClick = { editing = true }, contentDescription = "Edit list")
                BookletIconButton(
                    icon = Fa.TrashO,
                    onClick = { confirmDelete = true },
                    contentDescription = "Delete list",
                    pressedColor = BookletColors.Negative,
                )
            }
        }
        if (loaded != null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                loaded.list.description?.let { Text(text = it, style = BookletType.Secondary) }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(text = "${loaded.books.size} BOOKS", style = BookletType.FieldLabel)
                    Spacer(Modifier.weight(1f))
                    BookletButton(text = "Add Books", onClick = { picking = true }, style = ButtonStyle.Primary, icon = Fa.Plus)
                }
            }
            if (loaded.books.isEmpty()) {
                EmptyState(message = "This list is empty", modifier = Modifier.padding(16.dp))
            } else {
                BookletDivider()
                ReorderableBookList(
                    books = loaded.books,
                    onOpen = onOpenBook,
                    onReorder = viewModel::reorder,
                    onRead = { readTarget = it },
                    onRemove = { viewModel.removeBook(it.book.id) },
                )
            }
        }
    }

    if (loaded != null) {
        if (editing) {
            TbrListFormSheet(
                title = "Edit List",
                initialName = loaded.list.name,
                initialDescription = loaded.list.description.orEmpty(),
                confirmText = "Save",
                onSave = { name, description ->
                    viewModel.updateList(loaded.list, name, description)
                    editing = false
                },
                onDismiss = { editing = false },
            )
        }

        if (confirmDelete) {
            ConfirmDialog(
                title = "Delete List",
                message = "Delete ${loaded.list.name}? The books stay in your library.",
                confirmText = "Delete",
                confirmStyle = ButtonStyle.Danger,
                onConfirm = {
                    confirmDelete = false
                    viewModel.deleteList()
                },
                onDismiss = { confirmDelete = false },
            )
        }

        if (picking) {
            val search by viewModel.pickerSearch.collectAsStateWithLifecycle()
            val results by viewModel.pickerResults.collectAsStateWithLifecycle()
            AddBooksSheet(
                listId = viewModel.listId,
                query = search,
                onQueryChange = viewModel::onPickerSearchChange,
                results = results,
                onAdd = viewModel::addBook,
                onDismiss = { picking = false },
            )
        }
    }

    readTarget?.let { item ->
        ConfirmDialog(
            title = "Start Reading",
            message = "Start reading ${item.book.title}?",
            confirmText = "Read",
            onConfirm = {
                viewModel.startReading(item.book.id)
                readTarget = null
            },
            onDismiss = { readTarget = null },
        )
    }
}

@Composable
private fun ReorderableBookList(
    books: List<TbrBookItem>,
    onOpen: (Long) -> Unit,
    onReorder: (List<Long>) -> Unit,
    onRead: (TbrBookItem) -> Unit,
    onRemove: (TbrBookItem) -> Unit,
) {
    var ordered by remember(books) { mutableStateOf(books) }
    val listState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(listState) { from, to ->
        ordered = ordered.toMutableList().apply { add(to.index, removeAt(from.index)) }
    }

    LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
        itemsIndexed(ordered, key = { _, item -> item.book.id }) { index, item ->
            ReorderableItem(reorderState, key = item.book.id) { isDragging ->
                BookRow(
                    book = item.book,
                    onClick = { onOpen(item.book.id) },
                    modifier = Modifier.background(if (isDragging) BookletColors.BgPanelAlt else BookletColors.Bg),
                    leading = {
                        Text(
                            text = "${index + 1}",
                            style = BookletType.StatNumber.copy(fontSize = 15.sp),
                            color = BookletColors.Accent,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.width(22.dp),
                        )
                    },
                    details = {
                        StatusBadge(status = item.status, modifier = Modifier.padding(top = 4.dp))
                    },
                    trailing = {
                        TbrBookMenu(
                            item = item,
                            onOpen = { onOpen(item.book.id) },
                            onRead = { onRead(item) },
                            onRemove = { onRemove(item) },
                        )
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .draggableHandle(onDragStopped = { onReorder(ordered.map { it.book.id }) }),
                            contentAlignment = Alignment.Center,
                        ) {
                            FaIcon(icon = Fa.Bars, size = 15.sp)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun TbrBookMenu(
    item: TbrBookItem,
    onOpen: () -> Unit,
    onRead: () -> Unit,
    onRemove: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        BookletIconButton(icon = Fa.EllipsisV, onClick = { expanded = true }, contentDescription = "Actions")
        BookletMenu(expanded = expanded, onDismiss = { expanded = false }) {
            BookletMenuItem(
                text = "Open",
                icon = Fa.Eye,
                onClick = {
                    expanded = false
                    onOpen()
                },
            )
            if (item.status != BookStatus.READING) {
                BookletMenuItem(
                    text = "Read",
                    icon = Fa.Book,
                    onClick = {
                        expanded = false
                        onRead()
                    },
                )
            }
            BookletMenuItem(
                text = "Remove from list",
                icon = Fa.Times,
                color = BookletColors.Negative,
                onClick = {
                    expanded = false
                    onRemove()
                },
            )
        }
    }
}

@Composable
private fun AddBooksSheet(
    listId: Long,
    query: String,
    onQueryChange: (String) -> Unit,
    results: List<TbrPickerItem>,
    onAdd: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    BookletSheet(title = "Add Books", onDismiss = onDismiss) {
        BookletTextField(
            value = query,
            onValueChange = onQueryChange,
            placeholder = "Search your books...",
            modifier = Modifier.fillMaxWidth(),
        )
        if (results.isEmpty()) {
            Text(text = "No books found.", style = BookletType.Secondary)
        } else {
            Column {
                BookletDivider()
                results.forEach { item ->
                    PickerRow(item = item, onThisList = item.listId == listId, onAdd = { onAdd(item.book.id) })
                }
            }
        }
    }
}

@Composable
private fun PickerRow(item: TbrPickerItem, onThisList: Boolean, onAdd: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val listName = item.listName
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (pressed) BookletColors.BgPanelAlt else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, enabled = !onThisList, onClick = onAdd),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoverImage(url = item.book.coverUrl, width = 28.dp, height = 42.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.book.title,
                    style = BookletType.BookTitle.copy(fontSize = 15.sp),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(text = item.book.author, style = BookletType.Small)
                when {
                    onThisList -> Text(text = "ON THIS LIST", style = BookletType.FieldLabel)
                    listName != null -> Text(
                        text = "ON ${listName.uppercase()}",
                        style = BookletType.FieldLabel,
                        color = BookletColors.AccentDim,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            FaIcon(
                icon = if (onThisList) Fa.Check else Fa.Plus,
                size = 13.sp,
                color = if (onThisList) BookletColors.Positive else BookletColors.Accent,
            )
        }
        BookletDivider()
    }
}