package com.deonj.booklet.ui.tbr

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deonj.booklet.ui.components.BookletButton
import com.deonj.booklet.ui.components.BookletDivider
import com.deonj.booklet.ui.components.BookletIconButton
import com.deonj.booklet.ui.components.ButtonStyle
import com.deonj.booklet.ui.components.CoverImage
import com.deonj.booklet.ui.components.EmptyState
import com.deonj.booklet.ui.components.Fa
import com.deonj.booklet.ui.components.ScreenHeader
import com.deonj.booklet.ui.format.formatInstantDate
import com.deonj.booklet.ui.theme.BookletColors
import com.deonj.booklet.ui.theme.BookletType

@Composable
fun TbrScreen(
    onOpenList: (Long) -> Unit,
    onSettings: () -> Unit,
    viewModel: TbrViewModel = hiltViewModel(),
) {
    val lists by viewModel.lists.collectAsStateWithLifecycle()
    var creating by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(title = "TBR") {
            BookletIconButton(icon = Fa.Cog, onClick = onSettings, contentDescription = "Settings")
            BookletButton(text = "New List", onClick = { creating = true }, style = ButtonStyle.Primary, icon = Fa.Plus)
        }
        val items = lists
        when {
            items == null -> Unit
            items.isEmpty() -> EmptyState(message = "No TBR lists yet", modifier = Modifier.padding(16.dp)) {
                BookletButton(text = "Create List", onClick = { creating = true }, style = ButtonStyle.Primary)
            }
            else -> LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(items, key = { it.list.id }) { summary ->
                    TbrListRow(summary = summary, onClick = { onOpenList(summary.list.id) })
                }
            }
        }
    }

    if (creating) {
        TbrListFormSheet(
            title = "New List",
            initialName = "",
            initialDescription = "",
            confirmText = "Create",
            onSave = { name, description ->
                viewModel.createList(name, description)
                creating = false
            },
            onDismiss = { creating = false },
        )
    }
}

@Composable
private fun TbrListRow(summary: TbrListSummary, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (pressed) BookletColors.BgPanel else Color.Transparent)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = summary.list.name,
                    style = BookletType.CardTitle,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                summary.list.description?.let {
                    Text(text = it, style = BookletType.Secondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Text(
                    text = "${summary.bookCount} BOOKS · CREATED ${formatInstantDate(summary.list.dateCreated)}",
                    style = BookletType.FieldLabel,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                summary.covers.forEach { CoverImage(url = it, width = 28.dp, height = 42.dp) }
            }
        }
        BookletDivider()
    }
}