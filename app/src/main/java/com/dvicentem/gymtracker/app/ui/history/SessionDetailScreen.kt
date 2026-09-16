package com.dvicentem.gymtracker.app.ui.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.dvicentem.gymtracker.app.GymTrackerApplication
import com.dvicentem.gymtracker.app.di.ViewModelFactory
import com.dvicentem.gymtracker.data.db.entity.SessionSetLogEntity
import com.dvicentem.gymtracker.data.db.entity.WorkoutSessionEntity

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionDetailScreen(sessionId: String, onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as GymTrackerApplication
    val viewModel: SessionDetailViewModel = viewModel(
        factory = ViewModelFactory { SessionDetailViewModel(sessionId, app.sessionRepository) }
    )
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text((uiState as? SessionDetailUiState.Loaded)?.session?.routineNameSnapshot ?: "")
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        }
    ) { padding ->
        when (val state = uiState) {
            is SessionDetailUiState.Loading -> LoadingState(padding)
            is SessionDetailUiState.NotFound -> MessageState(padding, "No se ha encontrado el entreno.")
            is SessionDetailUiState.Loaded -> SessionDetailContent(padding, state.session, state.exercises)
        }
    }
}

@Composable
private fun LoadingState(padding: PaddingValues) {
    Box(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentAlignment = Alignment.Center
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun MessageState(padding: PaddingValues, message: String) {
    Box(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentAlignment = Alignment.Center
    ) {
        Text(text = message, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
private fun SessionDetailContent(
    padding: PaddingValues,
    session: WorkoutSessionEntity,
    exercises: List<ExerciseSetLogs>
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(padding),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text(text = formatStartedAt(session.startedAt), style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = formatDuration(session.startedAt, session.finishedAt),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        items(exercises, key = { it.exerciseId }) { exercise ->
            ExerciseCard(exercise)
        }
    }
}

@Composable
private fun ExerciseCard(exercise: ExerciseSetLogs) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(text = exercise.exerciseName, style = MaterialTheme.typography.titleMedium)
            exercise.sets.forEach { setLog ->
                SetLogRow(setLog)
            }
        }
    }
}

@Composable
private fun SetLogRow(setLog: SessionSetLogEntity) {
    Text(
        text = "Serie ${setLog.setNumber}: ${setLog.actualWeightKg} kg × ${setLog.actualReps} reps",
        style = MaterialTheme.typography.bodyMedium
    )
}
