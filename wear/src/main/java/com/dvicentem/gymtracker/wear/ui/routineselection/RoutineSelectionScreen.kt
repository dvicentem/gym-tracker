package com.dvicentem.gymtracker.wear.ui.routineselection

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.foundation.lazy.ScalingLazyColumn
import androidx.wear.compose.foundation.lazy.items
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.ListHeader
import androidx.wear.compose.material.Text
import com.dvicentem.gymtracker.data.db.entity.RoutineEntity
import com.dvicentem.gymtracker.data.repository.SessionWithSetLogs
import com.dvicentem.gymtracker.wear.GymTrackerWearApplication
import com.dvicentem.gymtracker.wear.di.ViewModelFactory
import com.dvicentem.gymtracker.wear.ui.components.AppChip

@Composable
fun RoutineSelectionScreen(
    onRoutineClick: (Long) -> Unit,
    onContinueWorkout: (routineId: Long, sessionId: String) -> Unit
) {
    val app = LocalContext.current.applicationContext as GymTrackerWearApplication
    val viewModel: RoutineSelectionViewModel = viewModel(
        factory = ViewModelFactory {
            RoutineSelectionViewModel(app.routineRepository, app.sessionRepository, app.finishedSessionSender)
        }
    )
    val uiState by viewModel.uiState.collectAsState()

    when (val state = uiState) {
        is RoutineSelectionUiState.Loading -> Unit
        is RoutineSelectionUiState.Interrupted -> InterruptedWorkout(
            session = state.session,
            onContinue = { routineId -> onContinueWorkout(routineId, state.session.session.id) },
            onFinish = { viewModel.finishInterrupted(state.session) }
        )
        is RoutineSelectionUiState.Routines ->
            if (state.routines.isEmpty()) EmptyState() else RoutineList(state.routines, onRoutineClick)
    }
}

@Composable
private fun RoutineList(routines: List<RoutineEntity>, onRoutineClick: (Long) -> Unit) {
    ScalingLazyColumn(modifier = Modifier.fillMaxSize()) {
        item { ListHeader { Text("Rutinas") } }
        items(routines, key = { it.id }) { routine ->
            RoutineChip(routine = routine, onClick = { onRoutineClick(routine.id) })
        }
    }
}

@Composable
private fun InterruptedWorkout(
    session: SessionWithSetLogs,
    onContinue: (routineId: Long) -> Unit,
    onFinish: () -> Unit
) {
    // Null if the routine was deleted: there is nothing left to continue, but its sets can be sent.
    val routineId = session.session.routineId
    val setCount = session.setLogs.size

    ScalingLazyColumn(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        item { ListHeader { Text("Entreno a medias") } }
        item { Text(text = session.session.routineNameSnapshot, textAlign = TextAlign.Center) }
        item { Text(if (setCount == 1) "1 serie hecha" else "$setCount series hechas") }
        if (routineId != null) {
            item { AppChip(text = "Continuar", onClick = { onContinue(routineId) }) }
        }
        item {
            AppChip(
                text = "Terminar y enviar",
                onClick = onFinish,
                colors = if (routineId != null) ChipDefaults.secondaryChipColors() else ChipDefaults.primaryChipColors()
            )
        }
    }
}

@Composable
private fun RoutineChip(routine: RoutineEntity, onClick: () -> Unit) {
    AppChip(text = routine.name, onClick = onClick)
}

@Composable
private fun EmptyState() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Aún no ha llegado ninguna rutina del teléfono.",
            textAlign = TextAlign.Center
        )
    }
}
