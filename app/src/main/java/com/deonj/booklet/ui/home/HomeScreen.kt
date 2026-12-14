package com.deonj.booklet.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deonj.booklet.data.db.CurrentlyReadingItem
import com.deonj.booklet.data.db.DashboardStats
import com.deonj.booklet.ui.book.DnfForm
import com.deonj.booklet.ui.book.DnfFormSheet
import com.deonj.booklet.ui.book.ReadForm
import com.deonj.booklet.ui.book.ReadFormSheet
import com.deonj.booklet.ui.components.BookletButton
import com.deonj.booklet.ui.components.BookletDialog
import com.deonj.booklet.ui.components.BookletIconButton
import com.deonj.booklet.ui.components.BookletTextField
import com.deonj.booklet.ui.components.ButtonStyle
import com.deonj.booklet.ui.components.ConfirmDialog
import com.deonj.booklet.ui.components.CoverImage
import com.deonj.booklet.ui.components.EmptyState
import com.deonj.booklet.ui.components.Fa
import com.deonj.booklet.ui.components.Panel
import com.deonj.booklet.ui.components.ProgressLine
import com.deonj.booklet.ui.components.ScreenHeader
import com.deonj.booklet.ui.components.SectionLabel
import com.deonj.booklet.ui.format.localDate
import com.deonj.booklet.ui.format.seriesLabel
import com.deonj.booklet.ui.format.today
import com.deonj.booklet.ui.theme.BookletColors
import com.deonj.booklet.ui.theme.BookletType

private sealed interface HomeSheet {
    data class Complete(val item: CurrentlyReadingItem) : HomeSheet
    data class Abandon(val item: CurrentlyReadingItem) : HomeSheet
    data class Remove(val item: CurrentlyReadingItem) : HomeSheet
}

@Composable
fun HomeScreen(
    onOpenBook: (Long) -> Unit,
    onLibrary: () -> Unit,
    onCompleted: () -> Unit,
    onAbandoned: () -> Unit,
    onSettings: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val stats by viewModel.stats.collectAsStateWithLifecycle()
    val reading by viewModel.reading.collectAsStateWithLifecycle()
    val error by viewModel.error.collectAsStateWithLifecycle()
    var sheet by remember { mutableStateOf<HomeSheet?>(null) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = "Dashboard") {
            BookletIconButton(icon = Fa.Cog, onClick = onSettings, contentDescription = "Settings")
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            stats?.let {
                StatsGrid(stats = it, onLibrary = onLibrary, onCompleted = onCompleted, onAbandoned = onAbandoned)
            }
            reading?.let { items ->
                Panel(modifier = Modifier.fillMaxWidth(), spacing = 16.dp) {
                    SectionLabel(text = "Currently Reading (${items.size})")
                    if (items.isEmpty()) {
                        EmptyState(message = "No books currently being tracked") {
                            BookletButton(text = "Browse Library", onClick = onLibrary, style = ButtonStyle.Primary)
                        }
                    } else {
                        items.forEach { item ->
                            key(item.book.id) {
                                ReadingCard(
                                    item = item,
                                    onOpen = { onOpenBook(item.book.id) },
                                    onUpdate = { page -> viewModel.updateProgress(item.book.id, page) },
                                    onComplete = { sheet = HomeSheet.Complete(item) },
                                    onAbandon = { sheet = HomeSheet.Abandon(item) },
                                    onRemove = { sheet = HomeSheet.Remove(item) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    when (val current = sheet) {
        null -> Unit
        is HomeSheet.Complete -> ReadFormSheet(
            title = "Complete Book",
            initial = ReadForm(
                rating = null,
                review = "",
                startDate = current.item.startDate.localDate(),
                endDate = today(),
            ),
            confirmText = "Complete",
            onSave = {
                viewModel.complete(current.item.book.id, it)
                sheet = null
            },
            onDismiss = { sheet = null },
        )
        is HomeSheet.Abandon -> DnfFormSheet(
            title = "Abandon Book",
            initial = DnfForm(
                page = current.item.currentPage,
                reason = "",
                startDate = current.item.startDate.localDate(),
                endDate = today(),
            ),
            pageCount = current.item.book.pageCount,
            confirmText = "Abandon",
            confirmStyle = ButtonStyle.Danger,
            onSave = {
                viewModel.abandon(current.item.book.id, it)
                sheet = null
            },
            onDismiss = { sheet = null },
        )
        is HomeSheet.Remove -> ConfirmDialog(
            title = "Stop Reading",
            message = "Remove ${current.item.book.title} from the tracker? Progress is lost. Earlier reads and any DNF are kept.",
            confirmText = "Remove",
            confirmStyle = ButtonStyle.Danger,
            onConfirm = {
                viewModel.removeFromTracker(current.item.book.id)
                sheet = null
            },
            onDismiss = { sheet = null },
        )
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

@Composable
private fun StatsGrid(
    stats: DashboardStats,
    onLibrary: () -> Unit,
    onCompleted: () -> Unit,
    onAbandoned: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BookletColors.Border)
            .padding(1.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            StatTile(
                value = "${stats.total} Total Books",
                caption = "In the collection",
                onClick = onLibrary,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            StatTile(
                value = "${stats.unread} Unread Books",
                caption = "Get to it!",
                onClick = onLibrary,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            StatTile(
                value = "${stats.completed} Completed Books",
                caption = "More! Need more! Hurry!",
                onClick = onCompleted,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
            StatTile(
                value = "${stats.abandoned} Abandoned Books",
                caption = "Because they sucked!",
                onClick = onAbandoned,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun StatTile(value: String, caption: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Column(
        modifier = modifier
            .background(if (pressed) BookletColors.BgPanelAlt else BookletColors.BgPanel)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = value,
            style = BookletType.StatNumber.copy(fontSize = 16.sp, lineHeight = 21.sp),
            color = if (pressed) BookletColors.Accent else BookletColors.TextPrimary,
        )
        Text(text = caption, style = BookletType.Small)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReadingCard(
    item: CurrentlyReadingItem,
    onOpen: () -> Unit,
    onUpdate: (Int) -> Unit,
    onComplete: () -> Unit,
    onAbandon: () -> Unit,
    onRemove: () -> Unit,
) {
    val book = item.book
    val focusManager = LocalFocusManager.current
    var pageText by remember(item.currentPage) { mutableStateOf(item.currentPage.toString()) }
    val pageValue = pageText.trim().toIntOrNull()
    val canUpdate = pageValue != null && pageValue in 0..book.pageCount && pageValue != item.currentPage
    val percent = if (book.pageCount > 0) item.currentPage * 100 / book.pageCount else 0

    val submit = {
        if (canUpdate && pageValue != null) {
            onUpdate(pageValue)
            focusManager.clearFocus()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(BookletColors.Bg)
            .border(1.dp, BookletColors.Border)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            CoverImage(
                url = book.coverUrl,
                width = 84.dp,
                height = 126.dp,
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onOpen,
                ),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = book.title,
                    style = BookletType.CardTitle,
                    modifier = Modifier.clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onOpen,
                    ),
                )
                Text(text = "by ${book.author}", style = BookletType.Secondary)
                seriesLabel(book.series, book.seriesNumber)?.let {
                    Text(text = it.uppercase(), style = BookletType.Series, color = BookletColors.Accent)
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            ProgressLine(fraction = item.currentPage.toFloat() / book.pageCount.coerceAtLeast(1))
            Text(text = "${item.currentPage} / ${book.pageCount} pages ($percent%)", style = BookletType.Small)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BookletTextField(
                value = pageText,
                onValueChange = { pageText = it },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                modifier = Modifier.width(90.dp),
            )
            Text(text = "/ ${book.pageCount} pages", style = BookletType.Small)
            Spacer(Modifier.weight(1f))
            BookletButton(text = "Update", onClick = submit, enabled = canUpdate)
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BookletButton(text = "Complete", onClick = onComplete, style = ButtonStyle.Success, icon = Fa.Check)
            BookletButton(text = "Abandon", onClick = onAbandon, style = ButtonStyle.Danger, icon = Fa.Times)
            BookletButton(text = "Remove", onClick = onRemove, icon = Fa.TrashO)
            BookletButton(text = "Details", onClick = onOpen)
        }
    }
}