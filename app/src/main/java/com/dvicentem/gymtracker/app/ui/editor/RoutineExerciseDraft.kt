package com.dvicentem.gymtracker.app.ui.editor

import java.util.UUID

data class RoutineExerciseDraft(
    val localId: String = UUID.randomUUID().toString(),
    val exerciseId: Long,
    val exerciseName: String,
    val weightKg: Double,
    val reps: Int,
    val sets: Int
)
