package com.deonj.booklet.ui.importer

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle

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

    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Import PYBooklet data", style = MaterialTheme.typography.headlineSmall)

        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = replaceExisting, onCheckedChange = { replaceExisting = it })
            Text("Replace existing data")
        }

        Button(
            onClick = { picker.launch(arrayOf("*/*")) },
            enabled = state !is ImportUiState.Running,
        ) {
            Text("Choose pybooklet.db")
        }

        when (val s = state) {
            ImportUiState.Idle -> Unit
            ImportUiState.Running -> CircularProgressIndicator()
            is ImportUiState.Failed -> Text(s.message, color = MaterialTheme.colorScheme.error)
            is ImportUiState.Done -> with(s.result) {
                Text(
                    "Imported:\n" +
                            "• $books books\n" +
                            "• $completedReads completed reads\n" +
                            "• $abandoned DNF\n" +
                            "• $currentlyReading currently reading\n" +
                            "• $tbrLists TBR lists ($tbrListBooks books)\n\n" +
                            "Skipped $sessionsSkipped reading sessions.\n" +
                            "$datesWithGuessedTime rows had no real time of day; set to noon.\n" +
                            "$datesToReview rows have a start date after the finish date."
                )
            }
        }
    }
}