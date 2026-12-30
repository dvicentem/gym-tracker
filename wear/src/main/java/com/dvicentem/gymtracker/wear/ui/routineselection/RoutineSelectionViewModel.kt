package com.dvicentem.gymtracker.wear.ui.routineselection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dvicentem.gymtracker.data.db.entity.RoutineEntity
import com.dvicentem.gymtracker.data.repository.RoutineRepository
import com.dvicentem.gymtracker.data.repository.SessionRepository
import com.dvicentem.gymtracker.data.repository.SessionWithSetLogs
import com.dvicentem.gymtracker.wear.sync.FinishedSessionSender
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface RoutineSelectionUiState {
    data object Loading : RoutineSelectionUiState
    data class Routines(val routines: List<RoutineEntity>) : RoutineSelectionUiState

    /** A workout was left halfway: the user decides what to do with it before starting another one. */
    data class Interrupted(val session: SessionWithSetLogs) : RoutineSelectionUiState
}

class RoutineSelectionViewModel(
    routineRepository: RoutineRepository,
    sessionRepository: SessionRepository,
    private val finishedSessionSender: FinishedSessionSender
) : ViewModel() {

    val uiState: StateFlow<RoutineSelectionUiState> = combine(
        routineRepository.observeAll(),
        sessionRepository.observeOpenSessions()
    ) { routines, openSessions ->
        openSessions.firstOrNull { it.setLogs.isNotEmpty() }
            ?.let { RoutineSelectionUiState.Interrupted(it) }
            ?: RoutineSelectionUiState.Routines(routines)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RoutineSelectionUiState.Loading)

    fun finishInterrupted(session: SessionWithSetLogs) {
        viewModelScope.launch {
            withContext(NonCancellable) { finishedSessionSender.finishInterrupted(session) }
        }
    }
}
