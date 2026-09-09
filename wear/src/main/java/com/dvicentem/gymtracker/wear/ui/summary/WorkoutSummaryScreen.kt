package com.dvicentem.gymtracker.wear.ui.summary

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.wear.compose.material.Chip
import androidx.wear.compose.material.ChipDefaults
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import com.dvicentem.gymtracker.wear.GymTrackerWearApplication
import com.dvicentem.gymtracker.wear.di.ViewModelFactory

@Composable
fun WorkoutSummaryScreen(routineName: String, sessionId: String, onFinish: () -> Unit) {
    val app = LocalContext.current.applicationContext as GymTrackerWearApplication
    val viewModel: WorkoutSummaryViewModel = viewModel(
        factory = ViewModelFactory {
            WorkoutSummaryViewModel(sessionId, app.sessionRepository, app.sessionSyncSender)
        }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)
    ) {
        Text(
            text = "¡Entrenamiento completado!",
            style = MaterialTheme.typography.title3,
            textAlign = TextAlign.Center
        )
        Text(text = routineName, style = MaterialTheme.typography.body1, textAlign = TextAlign.Center)
        Chip(
            onClick = { viewModel.finishAndSend(onFinish) },
            label = { Text("Finalizar") },
            colors = ChipDefaults.primaryChipColors()
        )
    }
}
