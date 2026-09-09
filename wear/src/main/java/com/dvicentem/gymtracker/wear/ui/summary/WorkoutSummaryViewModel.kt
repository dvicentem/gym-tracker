package com.dvicentem.gymtracker.wear.ui.summary

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dvicentem.gymtracker.data.repository.SessionRepository
import com.dvicentem.gymtracker.sync.SessionResultSyncDto
import com.dvicentem.gymtracker.sync.SessionSyncSender
import com.dvicentem.gymtracker.sync.SetLogSyncDto
import kotlinx.coroutines.launch

class WorkoutSummaryViewModel(
    private val sessionId: String,
    private val sessionRepository: SessionRepository,
    private val sessionSyncSender: SessionSyncSender
) : ViewModel() {

    fun finishAndSend(onDone: () -> Unit) {
        viewModelScope.launch {
            val result = sessionRepository.finishSession(sessionId)
            if (result != null) {
                sessionSyncSender.sendSessionResult(
                    SessionResultSyncDto(
                        sessionId = result.session.id,
                        routineId = result.session.routineId,
                        routineName = result.session.routineNameSnapshot,
                        startedAtEpochMillis = result.session.startedAt,
                        finishedAtEpochMillis = result.session.finishedAt ?: System.currentTimeMillis(),
                        setLogs = result.setLogs.map {
                            SetLogSyncDto(
                                exerciseId = it.exerciseId,
                                exerciseName = it.exerciseNameSnapshot,
                                setNumber = it.setNumber,
                                weightKg = it.actualWeightKg,
                                reps = it.actualReps,
                                completedAtEpochMillis = it.completedAt
                            )
                        }
                    )
                )
            }
            onDone()
        }
    }
}
