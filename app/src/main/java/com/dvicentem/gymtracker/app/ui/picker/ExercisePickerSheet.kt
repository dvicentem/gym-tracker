package com.dvicentem.gymtracker.app.ui.picker

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dvicentem.gymtracker.app.GymTrackerApplication
import com.dvicentem.gymtracker.app.di.ViewModelFactory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExercisePickerSheet(
    onDismiss: () -> Unit,
    onExercisePicked: (id: Long, name: String) -> Unit
) {
    val app = LocalContext.current.applicationContext as GymTrackerApplication
    val viewModel: ExercisePickerViewModel = viewModel(
        factory = ViewModelFactory { ExercisePickerViewModel(app.exerciseRepository) }
    )
    var query by remember { mutableStateOf("") }
    val results by viewModel.results.collectAsState()

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("Añadir ejercicio")
            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    viewModel.updateQuery(it)
                },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Buscar o crear ejercicio") }
            )

            if (query.isNotBlank() && results.none { it.name.equals(query.trim(), ignoreCase = true) }) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Button(onClick = {
                        viewModel.createExercise(query) { id, name ->
                            onExercisePicked(id, name)
                        }
                    }) {
                        Text("Crear \"${query.trim()}\"")
                    }
                }
            }

            LazyColumn {
                items(results, key = { it.id }) { exercise ->
                    ListItem(
                        headlineContent = { Text(exercise.name) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onExercisePicked(exercise.id, exercise.name) }
                    )
                }
            }
        }
    }
}
