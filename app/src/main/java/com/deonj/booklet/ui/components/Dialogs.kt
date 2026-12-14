package com.deonj.booklet.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogWindowProvider
import com.deonj.booklet.ui.theme.BookletColors
import com.deonj.booklet.ui.theme.BookletType
import kotlinx.coroutines.launch

@Composable
private fun ModalHeader(title: String, onClose: () -> Unit) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SectionLabel(text = title, modifier = Modifier.weight(1f))
            BookletIconButton(icon = Fa.Times, onClick = onClose, contentDescription = "Close")
        }
        BookletDivider()
    }
}

@Composable
private fun AccentTopBorder() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(2.dp)
            .background(BookletColors.Accent),
    )
}

@Composable
fun BookletDialog(
    title: String,
    onDismiss: () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        val window = (LocalView.current.parent as? DialogWindowProvider)?.window
        SideEffect { window?.setDimAmount(0.82f) }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(BookletColors.BgPanel)
                .border(1.dp, BookletColors.BorderLight),
        ) {
            AccentTopBorder()
            ModalHeader(title = title, onClose = onDismiss)
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                content()
                BookletDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    content = actions,
                )
            }
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmStyle: ButtonStyle = ButtonStyle.Primary,
) {
    BookletDialog(
        title = title,
        onDismiss = onDismiss,
        actions = {
            BookletButton(text = "Cancel", onClick = onDismiss)
            BookletButton(text = confirmText, onClick = onConfirm, style = confirmStyle)
        },
    ) {
        Text(text = message, style = BookletType.Body, color = BookletColors.TextSecondary)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookletSheet(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RectangleShape,
        containerColor = BookletColors.BgPanel,
        contentColor = BookletColors.TextPrimary,
        tonalElevation = 0.dp,
        scrimColor = BookletColors.Scrim,
        dragHandle = null,
    ) {
        AccentTopBorder()
        ModalHeader(title = title) {
            scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
    }
}