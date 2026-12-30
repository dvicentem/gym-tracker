package com.dvicentem.gymtracker.wear.sync

import com.dvicentem.gymtracker.data.repository.SessionWithSetLogs
import com.dvicentem.gymtracker.sync.SessionResultSyncDto
import com.dvicentem.gymtracker.sync.SetLogSyncDto

internal fun SessionWithSetLogs.toSyncDto() = SessionResultSyncDto(
    sessionId = session.id,
    routineId = session.routineId,
    routineName = session.routineNameSnapshot,
    startedAtEpochMillis = session.startedAt,
    finishedAtEpochMillis = session.finishedAt ?: System.currentTimeMillis(),
    setLogs = setLogs.map {
        SetLogSyncDto(
            exerciseId = it.exerciseId,
            exerciseName = it.exerciseNameSnapshot,
            setNumber = it.setNumber,
            weightKg = it.actualWeightKg,
            reps = it.actualReps,
            completedAtEpochMillis = it.completedAt,
            exerciseIndex = it.exerciseIndex
        )
    },
    sentAtEpochMillis = System.currentTimeMillis()
)
