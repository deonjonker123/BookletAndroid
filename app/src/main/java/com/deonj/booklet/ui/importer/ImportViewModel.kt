package com.deonj.booklet.ui.importer

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.deonj.booklet.data.legacy.ImportException
import com.deonj.booklet.data.legacy.ImportResult
import com.deonj.booklet.data.legacy.LegacyImporter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface ImportUiState {
    data object Idle : ImportUiState
    data object Running : ImportUiState
    data class Done(val result: ImportResult) : ImportUiState
    data class Failed(val message: String) : ImportUiState
}

@HiltViewModel
class ImportViewModel @Inject constructor(
    private val importer: LegacyImporter,
) : ViewModel() {

    private val _state = MutableStateFlow<ImportUiState>(ImportUiState.Idle)
    val state: StateFlow<ImportUiState> = _state.asStateFlow()

    fun import(uri: Uri, replaceExisting: Boolean) {
        if (_state.value is ImportUiState.Running) return
        _state.value = ImportUiState.Running
        viewModelScope.launch {
            _state.value = try {
                ImportUiState.Done(importer.import(uri, replaceExisting))
            } catch (e: CancellationException) {
                throw e
            } catch (e: ImportException) {
                ImportUiState.Failed(e.message ?: "Import failed")
            } catch (e: Exception) {
                ImportUiState.Failed("${e::class.simpleName}: ${e.message}")
            }
        }
    }
}