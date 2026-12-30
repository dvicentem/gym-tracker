package com.dvicentem.gymtracker.app.ui.routineimport

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dvicentem.gymtracker.app.GymTrackerApplication
import com.dvicentem.gymtracker.app.di.ViewModelFactory
import com.dvicentem.gymtracker.app.import.ImportedExercise
import com.dvicentem.gymtracker.app.import.readImportText

private const val CSV_EXAMPLE = """rutina;ejercicio;series;reps;peso
Pierna;Sentadilla;5;5;100
Pierna;Prensa;3;12;180"""

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineImportScreen(onImported: () -> Unit, onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as GymTrackerApplication
    val viewModel: RoutineImportViewModel = viewModel(
        factory = ViewModelFactory { RoutineImportViewModel(app.routineRepository, app.routineImporter) }
    )
    val uiState by viewModel.uiState.collectAsState()
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            viewModel.loadFile {
                checkNotNull(app.contentResolver.openInputStream(uri)) { "No content" }.use { it.readImportText() }
            }
        }
    }
    // Any type: file managers label CSV files in many different ways, and a filter would grey them out.
    val chooseFile = { filePicker.launch(arrayOf("*/*")) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Importar rutinas") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        },
        bottomBar = {
            (uiState as? RoutineImportUiState.Preview)?.let { preview ->
                ConfirmBar(preview, onConfirm = { viewModel.confirm(onImported) }, onChooseFile = chooseFile)
            }
        }
    ) { padding ->
        when (val state = uiState) {
            RoutineImportUiState.ChooseFile -> ChooseFile(padding, message = null, onChooseFile = chooseFile)
            RoutineImportUiState.UnreadableFile ->
                ChooseFile(padding, "No se ha podido leer el archivo. Prueba con otro.", chooseFile)
            is RoutineImportUiState.NoRoutines -> ChooseFile(padding, noRoutinesMessage(state), chooseFile)
            RoutineImportUiState.Loading -> Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            is RoutineImportUiState.Preview -> PreviewList(padding, state)
        }
    }
}

@Composable
private fun ChooseFile(padding: PaddingValues, message: String?, onChooseFile: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(padding)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (message != null) WarningCard(message)
        Text(
            "Elige un archivo CSV o JSON. Antes de guardar nada verás las rutinas que contiene.",
            style = MaterialTheme.typography.bodyLarge
        )
        Text("Ejemplo de CSV:", style = MaterialTheme.typography.titleSmall)
        Card(modifier = Modifier.fillMaxWidth()) {
            Text(
                CSV_EXAMPLE,
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodySmall,
                fontFamily = FontFamily.Monospace
            )
        }
        Button(onClick = onChooseFile, modifier = Modifier.fillMaxWidth()) { Text("Elegir archivo") }
    }
}

@Composable
private fun PreviewList(padding: PaddingValues, preview: RoutineImportUiState.Preview) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (preview.skippedExerciseNames.isNotEmpty()) {
            item { WarningCard(skippedMessage(preview.skippedExerciseNames)) }
        }
        items(preview.routines) { RoutineCard(it) }
    }
}

@Composable
private fun RoutineCard(preview: RoutinePreview) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(preview.routine.name, style = MaterialTheme.typography.titleMedium)
            if (preview.nameAlreadyExists) {
                Text(
                    "Ya tienes una rutina con este nombre. Se creará otra.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
            preview.routine.exercises.forEach {
                Text(describeExercise(it), style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun WarningCard(message: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        )
    ) {
        Text(message, modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun ConfirmBar(
    preview: RoutineImportUiState.Preview,
    onConfirm: () -> Unit,
    onChooseFile: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        if (preview.saveFailed) {
            Text(
                "No se han podido guardar las rutinas. No se ha importado ninguna.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }
        Button(onClick = onConfirm, enabled = !preview.isSaving, modifier = Modifier.fillMaxWidth()) {
            Text(importButtonLabel(preview.routines.size))
        }
        TextButton(onClick = onChooseFile, enabled = !preview.isSaving, modifier = Modifier.fillMaxWidth()) {
            Text("Elegir otro archivo")
        }
    }
}

internal fun importButtonLabel(count: Int) = if (count == 1) "Importar 1 rutina" else "Importar $count rutinas"

internal fun describeExercise(exercise: ImportedExercise): String {
    val weight = exercise.targetWeightKg.toString().removeSuffix(".0")
    return "${exercise.name}: ${exercise.targetSets} × ${exercise.targetReps}, $weight kg"
}

private fun skippedMessage(names: List<String>) =
    "No se importarán estos ejercicios, porque les faltan las series o las repeticiones: ${names.joinToString()}."

private fun noRoutinesMessage(state: RoutineImportUiState.NoRoutines) =
    if (state.skippedExerciseNames.isEmpty()) {
        "No se ha encontrado ninguna rutina en el archivo."
    } else {
        "No hay nada que importar. ${skippedMessage(state.skippedExerciseNames)}"
    }
