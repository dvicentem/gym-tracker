package com.dvicentem.gymtracker.wear.ui.activeworkout

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.foundation.lazy.AutoCenteringParams
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.rememberScalingLazyListState
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import com.dvicentem.gymtracker.data.db.dto.RoutineWithExercises
import com.dvicentem.gymtracker.data.repository.SessionWithSetLogs
import com.dvicentem.gymtracker.wear.GymTrackerWearApplication
import com.dvicentem.gymtracker.wear.di.ViewModelFactory
import com.dvicentem.gymtracker.wear.ui.components.AppChip
import com.dvicentem.gymtracker.wear.ui.components.AppCompactChip
import com.dvicentem.gymtracker.wear.ui.components.AppStepperButton

@Composable
fun ActiveWorkoutScreen(
    routine: RoutineWithExercises,
    sessionId: String,
    startedSession: SessionWithSetLogs?,
    onFinished: () -> Unit
) {
    if (routine.exercises.isEmpty()) {
        EmptyExercisesMessage()
        return
    }

    val app = LocalContext.current.applicationContext as GymTrackerWearApplication
    val viewModel: ActiveWorkoutViewModel = viewModel(
        factory = ViewModelFactory { ActiveWorkoutViewModel(routine, app.sessionRepository, sessionId, startedSession) }
    )
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(uiState.isFinished) {
        if (uiState.isFinished) onFinished()
    }

    if (uiState.isFinished) return

    val listState = rememberScalingLazyListState(initialCenterItemIndex = 2)
    LaunchedEffect(uiState.exerciseIndex, uiState.setIndex) {
        listState.animateScrollToItem(0)
    }

    ScalingLazyColumn(
        modifier = Modifier.fillMaxSize(),
        state = listState,
        autoCentering = AutoCenteringParams(itemIndex = 2),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item { Text(text = "Ejercicio ${uiState.exerciseIndex + 1}/${uiState.exerciseCount}", style = MaterialTheme.typography.caption2) }
        item { Text(text = uiState.exerciseName, style = MaterialTheme.typography.title3, textAlign = TextAlign.Center) }
        item { Text(text = "Serie ${uiState.setIndex + 1}/${uiState.setCount}", style = MaterialTheme.typography.caption1) }
        item {
            StepperRow(
                label = "Peso",
                value = "${uiState.currentWeightKg} kg",
                onDecrease = { viewModel.adjustWeight(increment = false) },
                onIncrease = { viewModel.adjustWeight(increment = true) }
            )
        }
        item {
            StepperRow(
                label = "Reps",
                value = "${uiState.currentReps}",
                onDecrease = { viewModel.adjustReps(-1) },
                onIncrease = { viewModel.adjustReps(1) }
            )
        }
        item {
            AppChip(text = "Serie completada", onClick = { viewModel.completeSet() })
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppCompactChip(text = "Anterior", onClick = { viewModel.previousExercise() })
                AppCompactChip(text = "Saltar", onClick = { viewModel.skipExercise() })
            }
        }
    }
}

@Composable
private fun EmptyExercisesMessage() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = "Esta rutina no tiene ejercicios.", textAlign = TextAlign.Center)
    }
}

@Composable
private fun StepperRow(
    label: String,
    value: String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        AppStepperButton(text = "-", onClick = onDecrease)
        Text(text = "$label: $value", style = MaterialTheme.typography.caption1)
        AppStepperButton(text = "+", onClick = onIncrease)
    }
}
