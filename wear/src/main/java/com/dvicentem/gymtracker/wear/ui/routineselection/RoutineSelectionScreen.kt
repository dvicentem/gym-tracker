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
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.ListHeader
import androidx.wear.compose.material.Text
import com.dvicentem.gymtracker.data.db.entity.RoutineEntity
import com.dvicentem.gymtracker.wear.GymTrackerWearApplication
import com.dvicentem.gymtracker.wear.di.ViewModelFactory

@Composable
fun RoutineSelectionScreen(onRoutineClick: (Long) -> Unit) {
    val app = LocalContext.current.applicationContext as GymTrackerWearApplication
    val viewModel: RoutineSelectionViewModel = viewModel(
        factory = ViewModelFactory { RoutineSelectionViewModel(app.routineRepository) }
    )
    val routines by viewModel.routines.collectAsState()

    if (routines.isEmpty()) {
        EmptyState()
        return
    }

    ScalingLazyColumn(modifier = Modifier.fillMaxSize()) {
        item { ListHeader { Text("Rutinas") } }
        items(routines, key = { it.id }) { routine ->
            RoutineChip(routine = routine, onClick = { onRoutineClick(routine.id) })
        }
    }
}

@Composable
private fun RoutineChip(routine: RoutineEntity, onClick: () -> Unit) {
    Chip(
        onClick = onClick,
        label = { Text(routine.name) },
        colors = ChipDefaults.primaryChipColors()
    )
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
