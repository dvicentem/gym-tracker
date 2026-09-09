package com.dvicentem.gymtracker.sync

import kotlinx.serialization.Serializable

@Serializable
data class SetLogSyncDto(
    val exerciseId: Long,
    val exerciseName: String,
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val completedAtEpochMillis: Long
)

@Serializable
data class SessionResultSyncDto(
    val sessionId: String,
    val routineId: Long?,
    val routineName: String,
    val startedAtEpochMillis: Long,
    val finishedAtEpochMillis: Long,
    val setLogs: List<SetLogSyncDto>
)
