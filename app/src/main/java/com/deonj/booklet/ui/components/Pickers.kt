package com.deonj.booklet.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerColors
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.deonj.booklet.ui.format.formatDate
import com.deonj.booklet.ui.format.pickerMillisToDate
import com.deonj.booklet.ui.format.toPickerMillis
import com.deonj.booklet.ui.format.today
import com.deonj.booklet.ui.theme.BookletColors
import com.deonj.booklet.ui.theme.BookletType
import java.time.LocalDate

@Composable
fun StarPicker(rating: Int?, onRatingChange: (Int?) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        (1..5).forEach { value ->
            val filled = rating != null && value <= rating
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                    ) { onRatingChange(if (rating == value) null else value) }
                    .semantics { contentDescription = "$value stars" },
                contentAlignment = Alignment.Center,
            ) {
                FaIcon(
                    icon = if (filled) Fa.Star else Fa.StarO,
                    size = 22.sp,
                    color = if (filled) BookletColors.Accent else BookletColors.TextMuted,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(
    label: String,
    date: LocalDate?,
    onDateChange: (LocalDate?) -> Unit,
    modifier: Modifier = Modifier,
    allowClear: Boolean = false,
) {
    var open by remember { mutableStateOf(false) }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = label.uppercase(), style = BookletType.FieldLabel)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(BookletColors.BgInput)
                .border(1.dp, if (open) BookletColors.AccentDim else BookletColors.Border)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                ) { open = true }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (date != null) formatDate(date) else "Not set",
                style = BookletType.Input,
                color = if (date == null) BookletColors.TextMuted else BookletColors.TextPrimary,
                modifier = Modifier.weight(1f),
            )
            FaIcon(Fa.Calendar, size = 13.sp)
        }
    }
    if (open) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = (date ?: today()).toPickerMillis())
        val colors = bookletDatePickerColors()
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                BookletButton(
                    text = "OK",
                    style = ButtonStyle.Primary,
                    onClick = {
                        pickerState.selectedDateMillis?.let { onDateChange(pickerMillisToDate(it)) }
                        open = false
                    },
                    modifier = Modifier.padding(end = 12.dp, bottom = 12.dp),
                )
            },
            dismissButton = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(end = 8.dp, bottom = 12.dp),
                ) {
                    if (allowClear) {
                        BookletButton(
                            text = "Clear",
                            onClick = {
                                onDateChange(null)
                                open = false
                            },
                        )
                    }
                    BookletButton(text = "Cancel", onClick = { open = false })
                }
            },
            shape = RectangleShape,
            tonalElevation = 0.dp,
            colors = colors,
        ) {
            DatePicker(state = pickerState, colors = colors, showModeToggle = false)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun bookletDatePickerColors(): DatePickerColors = DatePickerDefaults.colors(
    containerColor = BookletColors.BgPanel,
    titleContentColor = BookletColors.Accent,
    headlineContentColor = BookletColors.TextPrimary,
    weekdayContentColor = BookletColors.TextMuted,
    subheadContentColor = BookletColors.TextSecondary,
    navigationContentColor = BookletColors.TextSecondary,
    yearContentColor = BookletColors.TextSecondary,
    currentYearContentColor = BookletColors.Accent,
    selectedYearContentColor = BookletColors.TextInverse,
    selectedYearContainerColor = BookletColors.Accent,
    dayContentColor = BookletColors.TextPrimary,
    selectedDayContentColor = BookletColors.TextInverse,
    selectedDayContainerColor = BookletColors.Accent,
    todayContentColor = BookletColors.Accent,
    todayDateBorderColor = BookletColors.Accent,
    dividerColor = BookletColors.Border,
)