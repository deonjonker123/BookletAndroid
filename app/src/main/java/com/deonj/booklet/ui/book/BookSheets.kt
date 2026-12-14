package com.deonj.booklet.ui.book

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.deonj.booklet.data.db.BookEntity
import com.deonj.booklet.ui.components.BookletButton
import com.deonj.booklet.ui.components.BookletSheet
import com.deonj.booklet.ui.components.BookletTextField
import com.deonj.booklet.ui.components.ButtonStyle
import com.deonj.booklet.ui.components.DateField
import com.deonj.booklet.ui.components.Fa
import com.deonj.booklet.ui.components.StarPicker
import com.deonj.booklet.ui.format.formatSeriesNumber
import com.deonj.booklet.ui.theme.BookletColors
import com.deonj.booklet.ui.theme.BookletType
import java.time.LocalDate

data class ReadForm(
    val rating: Int?,
    val review: String,
    val startDate: LocalDate?,
    val endDate: LocalDate,
)

data class DnfForm(
    val page: Int?,
    val reason: String,
    val startDate: LocalDate?,
    val endDate: LocalDate,
)

@Composable
fun EditBookSheet(book: BookEntity, onSave: (BookEntity) -> Unit, onDismiss: () -> Unit) {
    var title by rememberSaveable { mutableStateOf(book.title) }
    var author by rememberSaveable { mutableStateOf(book.author) }
    var series by rememberSaveable { mutableStateOf(book.series.orEmpty()) }
    var seriesNumber by rememberSaveable { mutableStateOf(book.seriesNumber?.let(::formatSeriesNumber).orEmpty()) }
    var genre by rememberSaveable { mutableStateOf(book.genre.orEmpty()) }
    var pages by rememberSaveable { mutableStateOf(book.pageCount.toString()) }
    var isbn by rememberSaveable { mutableStateOf(book.isbn.orEmpty()) }
    var coverUrl by rememberSaveable { mutableStateOf(book.coverUrl.orEmpty()) }
    var synopsis by rememberSaveable { mutableStateOf(book.synopsis.orEmpty()) }

    val pagesValue = pages.trim().toIntOrNull()
    val seriesNumberValue = seriesNumber.trim().replace(',', '.').toDoubleOrNull()
    val seriesNumberValid = seriesNumber.isBlank() || seriesNumberValue != null
    val valid = title.isNotBlank() && author.isNotBlank() && pagesValue != null && pagesValue > 0 && seriesNumberValid

    BookletSheet(title = "Edit Book", onDismiss = onDismiss) {
        BookletTextField(value = title, onValueChange = { title = it }, label = "Title", modifier = Modifier.fillMaxWidth())
        BookletTextField(value = author, onValueChange = { author = it }, label = "Author", modifier = Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BookletTextField(
                value = series,
                onValueChange = { series = it },
                label = "Series",
                modifier = Modifier.weight(2f),
            )
            BookletTextField(
                value = seriesNumber,
                onValueChange = { seriesNumber = it },
                label = "Number",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            BookletTextField(
                value = genre,
                onValueChange = { genre = it },
                label = "Genre",
                modifier = Modifier.weight(2f),
            )
            BookletTextField(
                value = pages,
                onValueChange = { pages = it },
                label = "Pages",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
        }
        BookletTextField(
            value = isbn,
            onValueChange = { isbn = it },
            label = "ISBN",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        BookletTextField(
            value = coverUrl,
            onValueChange = { coverUrl = it },
            label = "Cover URL",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            modifier = Modifier.fillMaxWidth(),
        )
        BookletTextField(
            value = synopsis,
            onValueChange = { synopsis = it },
            label = "Synopsis",
            singleLine = false,
            minLines = 5,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            BookletButton(
                text = "Save",
                style = ButtonStyle.Primary,
                icon = Fa.FloppyO,
                enabled = valid,
                onClick = {
                    onSave(
                        book.copy(
                            title = title.trim(),
                            author = author.trim(),
                            series = series.trim().ifBlank { null },
                            seriesNumber = if (series.isBlank()) null else seriesNumberValue,
                            genre = genre.trim().ifBlank { null },
                            pageCount = pagesValue ?: book.pageCount,
                            isbn = isbn.trim().ifBlank { null },
                            coverUrl = coverUrl.trim().ifBlank { null },
                            synopsis = synopsis.trim().ifBlank { null },
                        )
                    )
                },
            )
        }
    }
}

@Composable
fun ReadFormSheet(
    title: String,
    initial: ReadForm,
    confirmText: String,
    onSave: (ReadForm) -> Unit,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var rating by rememberSaveable { mutableStateOf(initial.rating) }
    var review by rememberSaveable { mutableStateOf(initial.review) }
    var startDate by rememberSaveable { mutableStateOf(initial.startDate) }
    var endDate by rememberSaveable { mutableStateOf(initial.endDate) }

    val start = startDate
    val datesValid = start == null || !start.isAfter(endDate)

    BookletSheet(title = title, onDismiss = onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(text = "RATING", style = BookletType.FieldLabel)
            StarPicker(rating = rating, onRatingChange = { rating = it })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DateField(
                label = "Started",
                date = startDate,
                onDateChange = { startDate = it },
                allowClear = true,
                modifier = Modifier.weight(1f),
            )
            DateField(
                label = "Finished",
                date = endDate,
                onDateChange = { if (it != null) endDate = it },
                modifier = Modifier.weight(1f),
            )
        }
        if (!datesValid) {
            Text(text = "Start date is after the finish date.", style = BookletType.Secondary, color = BookletColors.Negative)
        }
        BookletTextField(
            value = review,
            onValueChange = { review = it },
            label = "Review",
            singleLine = false,
            minLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
        SheetActions(
            confirmText = confirmText,
            confirmStyle = ButtonStyle.Primary,
            confirmIcon = Fa.Check,
            enabled = datesValid,
            onConfirm = { onSave(ReadForm(rating, review, startDate, endDate)) },
            onDelete = onDelete,
        )
    }
}

@Composable
fun DnfFormSheet(
    title: String,
    initial: DnfForm,
    pageCount: Int,
    confirmText: String,
    confirmStyle: ButtonStyle,
    onSave: (DnfForm) -> Unit,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)? = null,
) {
    var page by rememberSaveable { mutableStateOf(initial.page?.toString().orEmpty()) }
    var reason by rememberSaveable { mutableStateOf(initial.reason) }
    var startDate by rememberSaveable { mutableStateOf(initial.startDate) }
    var endDate by rememberSaveable { mutableStateOf(initial.endDate) }

    val pageValue = page.trim().toIntOrNull()
    val pageValid = page.isBlank() || (pageValue != null && pageValue in 0..pageCount)
    val start = startDate
    val datesValid = start == null || !start.isAfter(endDate)

    BookletSheet(title = title, onDismiss = onDismiss) {
        BookletTextField(
            value = page,
            onValueChange = { page = it },
            label = "Page reached (of $pageCount)",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth(),
        )
        if (!pageValid) {
            Text(text = "Page must be between 0 and $pageCount.", style = BookletType.Secondary, color = BookletColors.Negative)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            DateField(
                label = "Started",
                date = startDate,
                onDateChange = { startDate = it },
                allowClear = true,
                modifier = Modifier.weight(1f),
            )
            DateField(
                label = "Abandoned",
                date = endDate,
                onDateChange = { if (it != null) endDate = it },
                modifier = Modifier.weight(1f),
            )
        }
        if (!datesValid) {
            Text(text = "Start date is after the DNF date.", style = BookletType.Secondary, color = BookletColors.Negative)
        }
        BookletTextField(
            value = reason,
            onValueChange = { reason = it },
            label = "Reason",
            singleLine = false,
            minLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )
        SheetActions(
            confirmText = confirmText,
            confirmStyle = confirmStyle,
            confirmIcon = Fa.Times,
            enabled = pageValid && datesValid,
            onConfirm = { onSave(DnfForm(if (page.isBlank()) null else pageValue, reason, startDate, endDate)) },
            onDelete = onDelete,
        )
    }
}

@Composable
private fun SheetActions(
    confirmText: String,
    confirmStyle: ButtonStyle,
    confirmIcon: Fa,
    enabled: Boolean,
    onConfirm: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (onDelete != null) ArmedDeleteButton(onDelete = onDelete)
        Spacer(Modifier.weight(1f))
        BookletButton(
            text = confirmText,
            onClick = onConfirm,
            style = confirmStyle,
            icon = confirmIcon,
            enabled = enabled,
        )
    }
}

@Composable
private fun ArmedDeleteButton(onDelete: () -> Unit) {
    var armed by remember { mutableStateOf(false) }
    BookletButton(
        text = if (armed) "Confirm Delete" else "Delete",
        onClick = { if (armed) onDelete() else armed = true },
        style = ButtonStyle.Danger,
        icon = Fa.TrashO,
    )
}