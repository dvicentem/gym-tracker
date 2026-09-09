package com.dvicentem.gymtracker.data.db.dto

data class RoutineExerciseDetail(
    val routineExerciseId: Long,
    val exerciseId: Long,
    val exerciseName: String,
    val orderIndex: Int,
    val targetWeightKg: Double,
    val targetReps: Int,
    val targetSets: Int
)

data class RoutineWithExercises(
    val routineId: Long,
    val routineName: String,
    val exercises: List<RoutineExerciseDetail>
)
