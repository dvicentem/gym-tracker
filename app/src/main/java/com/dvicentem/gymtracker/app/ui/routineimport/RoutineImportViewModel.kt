package com.dvicentem.gymtracker.app.ui.routineimport

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dvicentem.gymtracker.app.import.ImportedRoutine
import com.dvicentem.gymtracker.app.import.RoutineImporter
import com.dvicentem.gymtracker.app.import.parseRoutineImport
import com.dvicentem.gymtracker.data.repository.RoutineRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "RoutineImport"

data class RoutinePreview(val routine: ImportedRoutine, val nameAlreadyExists: Boolean)

sealed interface RoutineImportUiState {
    data object ChooseFile : RoutineImportUiState
    data object Loading : RoutineImportUiState
    data object UnreadableFile : RoutineImportUiState

    /** Nothing to import; [skippedExerciseNames] tells why when the file did have exercises. */
    data class NoRoutines(val skippedExerciseNames: List<String>) : RoutineImportUiState

    data class Preview(
        val routines: List<RoutinePreview>,
        val skippedExerciseNames: List<String>,
        val isSaving: Boolean = false,
        val saveFailed: Boolean = false
    ) : RoutineImportUiState
}

class RoutineImportViewModel(
    private val routineRepository: RoutineRepository,
    private val routineImporter: RoutineImporter
) : ViewModel() {

    private val _uiState = MutableStateFlow<RoutineImportUiState>(RoutineImportUiState.ChooseFile)
    val uiState: StateFlow<RoutineImportUiState> = _uiState.asStateFlow()

    /** [readText] runs on a background thread and may throw if the file can't be read. */
    fun loadFile(readText: () -> String) {
        _uiState.value = RoutineImportUiState.Loading
        viewModelScope.launch {
            _uiState.value = try {
                val result = withContext(Dispatchers.IO) { parseRoutineImport(readText()) }
                if (result.routines.isEmpty()) {
                    RoutineImportUiState.NoRoutines(result.skippedExerciseNames)
                } else {
                    val existingNames = routineRepository.observeAll().first().map { it.name.trim().lowercase() }.toSet()
                    RoutineImportUiState.Preview(
                        routines = result.routines.map {
                            RoutinePreview(it, nameAlreadyExists = it.name.trim().lowercase() in existingNames)
                        },
                        skippedExerciseNames = result.skippedExerciseNames
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "No se pudo leer el archivo", e)
                RoutineImportUiState.UnreadableFile
            }
        }
    }

    fun confirm(onImported: () -> Unit) {
        val preview = _uiState.value as? RoutineImportUiState.Preview ?: return
        if (preview.isSaving) return
        _uiState.value = preview.copy(isSaving = true, saveFailed = false)
        viewModelScope.launch {
            try {
                routineImporter.import(preview.routines.map { it.routine })
                onImported()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "No se pudieron guardar las rutinas", e)
                _uiState.value = preview.copy(isSaving = false, saveFailed = true)
            }
        }
    }
}
