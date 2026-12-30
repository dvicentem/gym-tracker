package com.dvicentem.gymtracker.wear.ui.summary

import androidx.compose.foundation.layout.Arrangement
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
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text
import com.dvicentem.gymtracker.wear.GymTrackerWearApplication
import com.dvicentem.gymtracker.wear.di.ViewModelFactory
import com.dvicentem.gymtracker.wear.ui.components.AppChip

@Composable
fun WorkoutSummaryScreen(sessionId: String, onFinish: () -> Unit) {
    val app = LocalContext.current.applicationContext as GymTrackerWearApplication
    val viewModel: WorkoutSummaryViewModel = viewModel(
        factory = ViewModelFactory {
            WorkoutSummaryViewModel(sessionId, app.sessionRepository, app.sessionSyncSender)
        }
    )
    val routineName by viewModel.routineName.collectAsState()

    ScalingLazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "¡Entrenamiento completado!",
                style = MaterialTheme.typography.title3,
                textAlign = TextAlign.Center
            )
        }
        item { Text(text = routineName, style = MaterialTheme.typography.body1, textAlign = TextAlign.Center) }
        item {
            Text(
                text = "Guardado en el reloj. Se enviará al teléfono automáticamente en cuanto haya conexión.",
                style = MaterialTheme.typography.caption2,
                textAlign = TextAlign.Center
            )
        }
        item {
            AppChip(text = "Finalizar", onClick = { viewModel.finishAndSend(onFinish) })
        }
    }
}
