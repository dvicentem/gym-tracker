package com.dvicentem.gymtracker.sync

import kotlinx.serialization.Serializable

@Serializable
data class RoutineExerciseSyncDto(
    val exerciseId: Long,
    val exerciseName: String,
    val orderIndex: Int,
    val targetWeightKg: Double,
    val targetReps: Int,
    val targetSets: Int
)

@Serializable
data class RoutineSyncDto(
    val routineId: Long,
    val name: String,
    val exercises: List<RoutineExerciseSyncDto>
)
