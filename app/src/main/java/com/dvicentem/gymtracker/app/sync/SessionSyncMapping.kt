package com.dvicentem.gymtracker.app.sync

import com.dvicentem.gymtracker.data.db.entity.SessionSetLogEntity
import com.dvicentem.gymtracker.data.db.entity.WorkoutSessionEntity
import com.dvicentem.gymtracker.sync.SessionResultSyncDto

internal fun SessionResultSyncDto.toSession() = WorkoutSessionEntity(
    id = sessionId,
    routineId = routineId,
    routineNameSnapshot = routineName,
    startedAt = startedAtEpochMillis,
    finishedAt = finishedAtEpochMillis,
    originDevice = "watch"
)

internal fun SessionResultSyncDto.toSetLogs() = setLogs.map {
    SessionSetLogEntity(
        sessionId = sessionId,
        exerciseId = it.exerciseId,
        exerciseNameSnapshot = it.exerciseName,
        setNumber = it.setNumber,
        actualWeightKg = it.weightKg,
        actualReps = it.reps,
        completedAt = it.completedAtEpochMillis,
        exerciseIndex = it.exerciseIndex
    )
}
