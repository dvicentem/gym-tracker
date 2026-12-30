package com.dvicentem.gymtracker.wear.ui.summary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dvicentem.gymtracker.data.repository.SessionRepository
import com.dvicentem.gymtracker.wear.sync.FinishedSessionSender
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Reaching the summary finishes the workout and sends it to the phone; there is nothing to confirm. */
class WorkoutSummaryViewModel(
    sessionId: String,
    sessionRepository: SessionRepository,
    finishedSessionSender: FinishedSessionSender
) : ViewModel() {

    private val _routineName = MutableStateFlow("")
    val routineName: StateFlow<String> = _routineName.asStateFlow()

    init {
        viewModelScope.launch {
            _routineName.value =
                sessionRepository.getSessionWithSetLogs(sessionId)?.session?.routineNameSnapshot.orEmpty()
        }
        viewModelScope.launch {
            // Leaving the summary right away must not interrupt it.
            withContext(NonCancellable) { finishedSessionSender.finishAndSend(sessionId) }
        }
    }
}
