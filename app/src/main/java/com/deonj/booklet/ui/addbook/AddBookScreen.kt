package com.deonj.booklet.ui.addbook

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deonj.booklet.data.db.MetadataSource
import com.deonj.booklet.data.lookup.SearchHit
import com.deonj.booklet.ui.components.BookletButton
import com.deonj.booklet.ui.components.BookletDialog
import com.deonj.booklet.ui.components.BookletDivider
import com.deonj.booklet.ui.components.BookletTextField
import com.deonj.booklet.ui.components.ButtonStyle
import com.deonj.booklet.ui.components.CoverImage
import com.deonj.booklet.ui.components.Fa
import com.deonj.booklet.ui.components.ScreenHeader
import com.deonj.booklet.ui.components.SectionLabel
import com.deonj.booklet.ui.format.seriesLabel
import com.deonj.booklet.ui.theme.BookletColors
import com.deonj.booklet.ui.theme.BookletType

@Composable
fun AddBookScreen(
    scannedIsbn: String?,
    onScannedHandled: () -> Unit,
    onBack: () -> Unit,
    onScan: () -> Unit,
    onSaved: (Long) -> Unit,
    onOpenBook: (Long) -> Unit,
    viewModel: AddBookViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val draft = state.draft

    LaunchedEffect(scannedIsbn) {
        if (scannedIsbn != null) {
            onScannedHandled()
            viewModel.onScanned(scannedIsbn)
        }
    }

    LaunchedEffect(state.savedBookId) {
        val id = state.savedBookId
        if (id != null) {
            viewModel.onSavedHandled()
            onSaved(id)
        }
    }

    BackHandler(enabled = draft != null) { viewModel.closeDraft() }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = if (draft == null) "Add Book" else "Review Book",
            onBack = { if (draft != null) viewModel.closeDraft() else onBack() },
        )
        if (draft == null) {
            LookupPane(
                state = state,
                onQueryChange = viewModel::onQueryChange,
                onSubmit = viewModel::submit,
                onScan = onScan,
                onManual = viewModel::startManual,
                onPick = viewModel::pick,
            )
        } else {
            ReviewPane(
                draft = draft,
                busy = state.busy,
                message = state.message,
                onChange = viewModel::onDraftChange,
                onTryOther = viewModel::tryOtherSource,
                onSave = { viewModel.save() },
            )
        }
    }

    state.duplicate?.let { existing ->
        BookletDialog(
            title = "Already in your library",
            onDismiss = viewModel::dismissDuplicate,
            actions = {
                BookletButton(
                    text = "Open",
                    onClick = {
                        viewModel.dismissDuplicate()
                        onOpenBook(existing.id)
                    },
                    icon = Fa.Eye,
                )
                BookletButton(
                    text = "Add Anyway",
                    onClick = { viewModel.save(force = true) },
                    style = ButtonStyle.Primary,
                    icon = Fa.Plus,
                )
            },
        ) {
            Text(
                text = "${existing.title} by ${existing.author} is already in your library.",
                style = BookletType.Body,
                color = BookletColors.TextSecondary,
            )
        }
    }
}

@Composable
private fun LookupPane(
    state: AddBookUiState,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onScan: () -> Unit,
    onManual: () -> Unit,
    onPick: (SearchHit) -> Unit,
) {
    LazyColumn(modifier = Modifier.fillMaxSize()) {
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BookletTextField(
                        value = state.query,
                        onValueChange = onQueryChange,
                        placeholder = "ISBN, title or Goodreads URL",
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                        modifier = Modifier.weight(1f),
                    )
                    BookletButton(
                        text = "Search",
                        onClick = onSubmit,
                        style = ButtonStyle.Primary,
                        icon = Fa.Search,
                        enabled = !state.busy && state.query.isNotBlank(),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BookletButton(text = "Scan", onClick = onScan, icon = Fa.Barcode, enabled = !state.busy)
                    BookletButton(text = "Manual", onClick = onManual, icon = Fa.PencilSquare, enabled = !state.busy)
                }
                if (state.busy) BusyIndicator()
                state.message?.let { Text(text = it, style = BookletType.Secondary, color = BookletColors.Negative) }
            }
            if (state.results.isNotEmpty()) {
                SectionLabel(
                    text = "Results (${state.results.size})",
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                )
                BookletDivider()
            }
        }
        items(state.results) { hit ->
            HitRow(hit = hit, enabled = !state.busy, onClick = { onPick(hit) })
        }
    }
}

@Composable
private fun HitRow(hit: SearchHit, enabled: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (pressed) BookletColors.BgPanel else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CoverImage(url = hit.coverUrl, width = 36.dp, height = 54.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(text = hit.title, style = BookletType.BookTitle, maxLines = 2, overflow = TextOverflow.Ellipsis)
                seriesLabel(hit.series, hit.seriesNumber)?.let {
                    Text(text = it.uppercase(), style = BookletType.Series, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                val meta = listOfNotNull(hit.author, hit.year?.toString()).joinToString(" · ")
                if (meta.isNotEmpty()) {
                    Text(text = meta, style = BookletType.Secondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            SourceTag(source = hit.source)
        }
        BookletDivider()
    }
}

@Composable
private fun ReviewPane(
    draft: BookDraft,
    busy: Boolean,
    message: String?,
    onChange: (BookDraft) -> Unit,
    onTryOther: () -> Unit,
    onSave: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            CoverImage(url = draft.coverUrl.ifBlank { null }, width = 84.dp, height = 126.dp)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SourceTag(source = draft.source)
                Text(text = draft.title.ifBlank { "Untitled" }, style = BookletType.CardTitle)
                if (draft.author.isNotBlank()) Text(text = "by ${draft.author}", style = BookletType.Secondary)
            }
        }
        BookletTextField(
            value = draft.title,
            onValueChange = { onChange(draft.copy(title = it)) },
            label = "Title",
            modifier = Modifier.fillMaxWidth(),
        )
        BookletTextField(
            value = draft.author,
            onValueChange = { onChange(draft.copy(author = it)) },
            label = "Author",
            modifier = Modifier.fillMaxWidth(),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BookletTextField(
                value = draft.series,
                onValueChange = { onChange(draft.copy(series = it)) },
                label = "Series",
                modifier = Modifier.weight(2f),
            )
            BookletTextField(
                value = draft.seriesNumber,
                onValueChange = { onChange(draft.copy(seriesNumber = it)) },
                label = "Number",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BookletTextField(
                value = draft.genre,
                onValueChange = { onChange(draft.copy(genre = it)) },
                label = "Genre",
                modifier = Modifier.weight(2f),
            )
            BookletTextField(
                value = draft.pages,
                onValueChange = { onChange(draft.copy(pages = it)) },
                label = "Pages",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
        }
        BookletTextField(
            value = draft.isbn,
            onValueChange = { onChange(draft.copy(isbn = it)) },
            label = "ISBN",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        BookletTextField(
            value = draft.coverUrl,
            onValueChange = { onChange(draft.copy(coverUrl = it)) },
            label = "Cover URL",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth(),
        )
        BookletTextField(
            value = draft.synopsis,
            onValueChange = { onChange(draft.copy(synopsis = it)) },
            label = "Synopsis",
            singleLine = false,
            minLines = 6,
            modifier = Modifier.fillMaxWidth(),
        )
        if (busy) BusyIndicator()
        message?.let { Text(text = it, style = BookletType.Secondary, color = BookletColors.Negative) }
        if (!draft.isValid) {
            Text(text = "Title, author and pages are required.", style = BookletType.Small)
        }
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            if (draft.source != MetadataSource.MANUAL) {
                BookletButton(
                    text = if (draft.source == MetadataSource.GOODREADS) "Try Hardcover" else "Try Goodreads",
                    onClick = onTryOther,
                    style = ButtonStyle.Accent,
                    icon = Fa.Repeat,
                    enabled = !busy,
                )
            }
            Spacer(Modifier.weight(1f))
            BookletButton(
                text = "Save",
                onClick = onSave,
                style = ButtonStyle.Primary,
                icon = Fa.FloppyO,
                enabled = draft.isValid && !busy,
            )
        }
    }
}

@Composable
private fun BusyIndicator() {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator(
            color = BookletColors.Accent,
            trackColor = BookletColors.Border,
            strokeWidth = 2.dp,
            modifier = Modifier.size(18.dp),
        )
        Text(text = "Looking up…", style = BookletType.Secondary)
    }
}

@Composable
private fun SourceTag(source: MetadataSource, modifier: Modifier = Modifier) {
    val (label, color) = when (source) {
        MetadataSource.GOODREADS -> "Goodreads" to BookletColors.Accent
        MetadataSource.HARDCOVER -> "Hardcover" to BookletColors.Positive
        MetadataSource.MANUAL -> "Manual" to BookletColors.TextSecondary
    }
    Text(
        text = label.uppercase(),
        style = BookletType.Badge,
        color = color,
        modifier = modifier
            .border(1.dp, color)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    )
}