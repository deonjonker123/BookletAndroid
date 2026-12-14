package com.deonj.booklet.ui.tbr

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import com.deonj.booklet.data.db.TbrListWithCount
import com.deonj.booklet.ui.components.BookletButton
import com.deonj.booklet.ui.components.BookletDivider
import com.deonj.booklet.ui.components.BookletSheet
import com.deonj.booklet.ui.components.BookletTextField
import com.deonj.booklet.ui.components.ButtonStyle
import com.deonj.booklet.ui.components.Fa
import com.deonj.booklet.ui.components.SectionLabel
import com.deonj.booklet.ui.theme.BookletColors
import com.deonj.booklet.ui.theme.BookletType

@Composable
fun TbrListFormSheet(
    title: String,
    initialName: String,
    initialDescription: String,
    confirmText: String,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initialName) }
    var description by rememberSaveable { mutableStateOf(initialDescription) }
    BookletSheet(title = title, onDismiss = onDismiss) {
        BookletTextField(
            value = name,
            onValueChange = { name = it },
            label = "Name",
            modifier = Modifier.fillMaxWidth(),
        )
        BookletTextField(
            value = description,
            onValueChange = { description = it },
            label = "Description",
            singleLine = false,
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            BookletButton(
                text = confirmText,
                onClick = { onSave(name.trim(), description.trim()) },
                style = ButtonStyle.Primary,
                icon = Fa.FloppyO,
                enabled = name.isNotBlank(),
            )
        }
    }
}

@Composable
fun TbrPickerSheet(
    bookTitle: String,
    lists: List<TbrListWithCount>,
    currentListId: Long?,
    onPick: (Long) -> Unit,
    onCreate: (String) -> Unit,
    onRemove: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    var newName by rememberSaveable { mutableStateOf("") }
    BookletSheet(title = "Add to TBR", onDismiss = onDismiss) {
        Text(text = bookTitle, style = BookletType.CardTitle)
        if (lists.isNotEmpty()) {
            Column {
                SectionLabel(text = "Your lists", modifier = Modifier.padding(bottom = 8.dp))
                BookletDivider()
                lists.forEach { item ->
                    TbrListOption(
                        item = item,
                        current = item.list.id == currentListId,
                        onClick = { onPick(item.list.id) },
                    )
                }
            }
        }
        if (onRemove != null) {
            BookletButton(text = "Remove from TBR", onClick = onRemove, style = ButtonStyle.Danger, icon = Fa.TrashO)
        }
        BookletTextField(
            value = newName,
            onValueChange = { newName = it },
            label = "New list",
            placeholder = "List name",
            modifier = Modifier.fillMaxWidth(),
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            BookletButton(
                text = "Create & Add",
                onClick = { onCreate(newName.trim()) },
                style = ButtonStyle.Primary,
                icon = Fa.Plus,
                enabled = newName.isNotBlank(),
            )
        }
    }
}

@Composable
private fun TbrListOption(item: TbrListWithCount, current: Boolean, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (pressed) BookletColors.BgPanelAlt else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, enabled = !current, onClick = onClick),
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
                color = if (current) BookletColors.Accent else BookletColors.TextPrimary,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (current) "CURRENT" else "${item.bookCount} BOOKS",
                style = BookletType.FieldLabel,
                color = if (current) BookletColors.Accent else BookletColors.TextMuted,
            )
        }
        BookletDivider()
    }
}