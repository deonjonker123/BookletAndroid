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
            onClick = { picker.launch(arrayOf("*/*")) },
            style = ButtonStyle.Primary,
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
}