package com.dvicentem.gymtracker.app.ui.history

import com.dvicentem.gymtracker.data.db.entity.SessionSetLogEntity

data class ExerciseSetLogs(
    /** Unique within a session, unlike [exerciseId]: a routine can repeat an exercise. */
    val key: String,
    val exerciseId: Long,
    val exerciseName: String,
    val sets: List<SessionSetLogEntity>
)

/**
 * Groups a session's set logs by exercise and position in the routine, preserving the order in which each exercise was first
 * performed (relies on [setLogs] arriving ordered by completedAt, and on [groupBy] preserving
 * insertion order of its keys), and sorts each exercise's own sets by set number.
 */
internal fun groupSetLogsByExercise(setLogs: List<SessionSetLogEntity>): List<ExerciseSetLogs> =
    setLogs
        .groupBy { it.exerciseIndex to it.exerciseId }
        .map { (group, sets) ->
            val (exerciseIndex, exerciseId) = group
            ExerciseSetLogs(
                key = "$exerciseIndex:$exerciseId",
                exerciseId = exerciseId,
                exerciseName = sets.first().exerciseNameSnapshot,
                sets = sets.sortedBy { it.setNumber }
            )
        }
