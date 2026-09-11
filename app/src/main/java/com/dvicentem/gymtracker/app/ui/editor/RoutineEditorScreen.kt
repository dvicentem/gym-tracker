package com.dvicentem.gymtracker.app.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dvicentem.gymtracker.app.GymTrackerApplication
import com.dvicentem.gymtracker.app.di.ViewModelFactory
import com.dvicentem.gymtracker.app.ui.picker.ExercisePickerSheet

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutineEditorScreen(
    routineId: Long?,
    onSaved: () -> Unit,
    onBack: () -> Unit
) {
    val app = LocalContext.current.applicationContext as GymTrackerApplication
    val viewModel: RoutineEditorViewModel = viewModel(
        factory = ViewModelFactory { RoutineEditorViewModel(routineId, app.routineRepository, app.routineSyncSender) }
    )
    var showPicker by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (routineId == null) "Nueva rutina" else "Editar rutina") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.save { onSaved() } }) {
                        Icon(Icons.Default.Check, contentDescription = "Guardar")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showPicker = true }) {
                Icon(Icons.Default.Add, contentDescription = "Añadir ejercicio")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = viewModel.name,
                onValueChange = viewModel::updateName,
                label = { Text("Nombre de la rutina") },
                modifier = Modifier.fillMaxWidth()
            )

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 80.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(viewModel.exercises, key = { it.localId }) { draft ->
                    ExerciseRow(
                        draft = draft,
                        onChange = { weight, reps, sets ->
                            viewModel.updateExercise(draft.localId, weight, reps, sets)
                        },
                        onMoveUp = { viewModel.moveExercise(draft.localId, -1) },
                        onMoveDown = { viewModel.moveExercise(draft.localId, 1) },
                        onRemove = { viewModel.removeExercise(draft.localId) }
                    )
                }
            }
        }
    }

    if (showPicker) {
        ExercisePickerSheet(
            onDismiss = { showPicker = false },
            onExercisePicked = { id, name ->
                viewModel.addExercise(id, name)
                showPicker = false
            }
        )
    }
}

@Composable
private fun ExerciseRow(
    draft: RoutineExerciseDraft,
    onChange: (weightKg: Double, reps: Int, sets: Int) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onRemove: () -> Unit
) {
    var weightText by remember(draft.localId) { mutableStateOf(draft.weightKg.toString()) }
    var repsText by remember(draft.localId) { mutableStateOf(draft.reps.toString()) }
    var setsText by remember(draft.localId) { mutableStateOf(draft.sets.toString()) }

    fun pushChange() {
        onChange(
            weightText.toDoubleOrNull() ?: draft.weightKg,
            repsText.toIntOrNull() ?: draft.reps,
            setsText.toIntOrNull() ?: draft.sets
        )
    }

    // Numeric fields are constrained to the range [0, 99].
    fun sanitizeIntegerInput(raw: String): String = raw.filter { it.isDigit() }.take(2)

    fun sanitizeDecimalInput(raw: String): String {
        val sb = StringBuilder()
        var dotSeen = false
        var integerDigits = 0
        var decimalsAfterDot = 0
        for (c in raw) {
            when {
                c.isDigit() && !dotSeen && integerDigits < 2 -> {
                    sb.append(c)
                    integerDigits++
                }
                c.isDigit() && dotSeen && decimalsAfterDot < 1 -> {
                    val integerPart = sb.toString().substringBefore('.').ifEmpty { "0" }.toInt()
                    if (integerPart < 99) {
                        sb.append(c)
                        decimalsAfterDot++
                    }
                }
                (c == '.' || c == ',') && !dotSeen && sb.toString().ifEmpty { "0" }.toInt() < 99 -> {
                    sb.append('.')
                    dotSeen = true
                }
                else -> {}
            }
        }
        return sb.toString()
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(draft.exerciseName, style = MaterialTheme.typography.titleMedium)
                Row {
                    IconButton(onClick = onMoveUp) {
                        Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Subir")
                    }
                    IconButton(onClick = onMoveDown) {
                        Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Bajar")
                    }
                    IconButton(onClick = onRemove) {
                        Icon(Icons.Default.Delete, contentDescription = "Quitar")
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = sanitizeDecimalInput(it); pushChange() },
                    label = { Text("Peso (kg)") },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.width(110.dp)
                )
                OutlinedTextField(
                    value = repsText,
                    onValueChange = { repsText = sanitizeIntegerInput(it); pushChange() },
                    label = { Text("Reps") },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(90.dp)
                )
                OutlinedTextField(
                    value = setsText,
                    onValueChange = { setsText = sanitizeIntegerInput(it); pushChange() },
                    label = { Text("Series") },
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(90.dp)
                )
            }
        }
    }
}
