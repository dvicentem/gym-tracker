package com.dvicentem.gymtracker.sync

import kotlinx.serialization.Serializable

@Serializable
data class SetLogSyncDto(
    val exerciseId: Long,
    val exerciseName: String,
    val setNumber: Int,
    val weightKg: Double,
    val reps: Int,
    val completedAtEpochMillis: Long,
    // Null when the watch runs an app version that didn't send it.
    val exerciseIndex: Int? = null
)

@Serializable
data class SessionResultSyncDto(
    val sessionId: String,
    val routineId: Long?,
    val routineName: String,
    val startedAtEpochMillis: Long,
    val finishedAtEpochMillis: Long,
    val setLogs: List<SetLogSyncDto>,
    // Makes every send different: the Data Layer doesn't notify a DataItem written again with the same
    // bytes, so a retry of a session that the phone received but couldn't save would go unnoticed.
    val sentAtEpochMillis: Long = 0
)
