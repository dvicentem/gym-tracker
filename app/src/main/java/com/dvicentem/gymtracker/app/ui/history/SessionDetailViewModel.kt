package com.dvicentem.gymtracker.app.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dvicentem.gymtracker.data.db.entity.WorkoutSessionEntity
import com.dvicentem.gymtracker.data.repository.SessionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface SessionDetailUiState {
    data object Loading : SessionDetailUiState
    data object NotFound : SessionDetailUiState
    data class Loaded(
        val session: WorkoutSessionEntity,
        val exercises: List<ExerciseSetLogs>
    ) : SessionDetailUiState
}

class SessionDetailViewModel(
    sessionId: String,
    sessionRepository: SessionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<SessionDetailUiState>(SessionDetailUiState.Loading)
    val uiState: StateFlow<SessionDetailUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val result = sessionRepository.getSessionWithSetLogs(sessionId)
            _uiState.value = if (result == null) {
                SessionDetailUiState.NotFound
            } else {
                SessionDetailUiState.Loaded(
                    session = result.session,
                    exercises = groupSetLogsByExercise(result.setLogs)
                )
            }
        }
    }
}
