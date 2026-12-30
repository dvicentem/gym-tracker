package com.dvicentem.gymtracker.wear.ui.summary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dvicentem.gymtracker.data.repository.SessionRepository
import com.dvicentem.gymtracker.sync.SessionSyncSender
import com.dvicentem.gymtracker.wear.sync.toSyncDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class WorkoutSummaryViewModel(
    private val sessionId: String,
    private val sessionRepository: SessionRepository,
    private val sessionSyncSender: SessionSyncSender
) : ViewModel() {

    private val _routineName = MutableStateFlow("")
    val routineName: StateFlow<String> = _routineName.asStateFlow()

    init {
        viewModelScope.launch {
            _routineName.value =
                sessionRepository.getSessionWithSetLogs(sessionId)?.session?.routineNameSnapshot.orEmpty()
        }
    }

    fun finishAndSend(onDone: () -> Unit) {
        viewModelScope.launch {
            val result = sessionRepository.finishSession(sessionId)
            if (result != null) {
                sessionSyncSender.sendSessionResult(result.toSyncDto())
            }
            onDone()
        }
    }
}
