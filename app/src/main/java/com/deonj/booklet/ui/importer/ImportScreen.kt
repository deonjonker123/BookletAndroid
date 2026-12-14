package com.deonj.booklet.ui.importer

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.deonj.booklet.ui.components.BookletButton
import com.deonj.booklet.ui.components.BookletCheckbox
import com.deonj.booklet.ui.components.ButtonStyle
import com.deonj.booklet.ui.components.ConfirmDialog
import com.deonj.booklet.ui.components.DetailRow
import com.deonj.booklet.ui.components.Fa
import com.deonj.booklet.ui.components.Panel
import com.deonj.booklet.ui.components.SectionLabel
import com.deonj.booklet.ui.theme.BookletColors
import com.deonj.booklet.ui.theme.BookletType

@Composable
fun ImportScreen(
    modifier: Modifier = Modifier,
    viewModel: ImportViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var replaceExisting by rememberSaveable { mutableStateOf(false) }
    var confirmImport by rememberSaveable { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.import(uri, replaceExisting)
    }

    Panel(modifier = modifier) {
        SectionLabel(text = "Import PYBooklet data")
        Text(
            text = "Copies books, completed reads, DNFs, the tracker and TBR lists from a pybooklet.db file.",
            style = BookletType.Secondary,
        )
        BookletCheckbox(
            checked = replaceExisting,
            onCheckedChange = { replaceExisting = it },
            label = "Replace existing data",
        )
        BookletButton(
            text = "Choose pybooklet.db",
            onClick = { confirmImport = true },
            style = if (replaceExisting) ButtonStyle.Danger else ButtonStyle.Primary,
            icon = Fa.Upload,
            enabled = state !is ImportUiState.Running,
        )
        when (val s = state) {
            ImportUiState.Idle -> Unit
            ImportUiState.Running -> CircularProgressIndicator(
                color = BookletColors.Accent,
                trackColor = BookletColors.Border,
                strokeWidth = 2.dp,
                modifier = Modifier.size(22.dp),
            )
            is ImportUiState.Failed -> Text(text = s.message, style = BookletType.Secondary, color = BookletColors.Negative)
            is ImportUiState.Done -> Column {
                DetailRow(label = "Books", value = "${s.result.books}")
                DetailRow(label = "Completed", value = "${s.result.completedReads}")
                DetailRow(label = "Abandoned", value = "${s.result.abandoned}")
                DetailRow(label = "Reading", value = "${s.result.currentlyReading}")
                DetailRow(label = "TBR lists", value = "${s.result.tbrLists} (${s.result.tbrListBooks} books)")
                DetailRow(label = "Sessions", value = "${s.result.sessionsSkipped} skipped")
                DetailRow(label = "Noon dates", value = "${s.result.datesWithGuessedTime}")
                DetailRow(label = "To review", value = "${s.result.datesToReview}")
            }
        }
    }

    if (confirmImport) {
        ConfirmDialog(
            title = if (replaceExisting) "Replace Everything" else "Import Data",
            message = if (replaceExisting) {
                "This wipes every book, read, DNF and TBR list in Booklet and replaces them with the PYBooklet file. Make a backup first if you're not sure. Continue?"
            } else {
                "This adds the PYBooklet data on top of what's already in Booklet. Books you already have may show up twice. Continue?"
            },
            confirmText = if (replaceExisting) "Wipe & Import" else "Choose File",
            confirmStyle = if (replaceExisting) ButtonStyle.Danger else ButtonStyle.Primary,
            onConfirm = {
                confirmImport = false
                picker.launch(arrayOf("*/*"))
            },
            onDismiss = { confirmImport = false },
        )
    }
}