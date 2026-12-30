package com.dvicentem.gymtracker.wear.ui.activeworkout

import com.dvicentem.gymtracker.data.db.dto.RoutineExerciseDetail
import com.dvicentem.gymtracker.data.db.entity.SessionSetLogEntity

internal data class ResumePosition(
    val exerciseIndex: Int,
    val setIndex: Int,
    val weightKg: Double,
    val reps: Int,
    /** The last set of the routine is already done. */
    val isCompleted: Boolean = false
)

/**
 * Where to continue after the most recent of [setLogs], or the start of the routine if there are none.
 * The routine may have been edited on the phone since those sets were recorded.
 */
internal fun resumePosition(
    exercises: List<RoutineExerciseDetail>,
    setLogs: List<SessionSetLogEntity>
): ResumePosition {
    val last = setLogs.maxWithOrNull(
        compareBy({ it.completedAt }, { it.exerciseIndex ?: 0 }, { it.setNumber })
    ) ?: return startOf(exercises, 0)

    val index = last.exerciseIndex?.takeIf { exercises.getOrNull(it)?.exerciseId == last.exerciseId }
        ?: exercises.indexOfFirst { it.exerciseId == last.exerciseId }
    return when {
        // The exercise is no longer in the routine: continue at the same place.
        index == -1 -> startOf(exercises, (last.exerciseIndex ?: 0).coerceAtMost(exercises.lastIndex))
        last.setNumber < exercises[index].targetSets ->
            ResumePosition(index, last.setNumber, last.actualWeightKg, last.actualReps)
        index < exercises.lastIndex -> startOf(exercises, index + 1)
        else -> ResumePosition(
            index, exercises[index].targetSets - 1, last.actualWeightKg, last.actualReps, isCompleted = true
        )
    }
}

private fun startOf(exercises: List<RoutineExerciseDetail>, index: Int) =
    ResumePosition(index, setIndex = 0, exercises[index].targetWeightKg, exercises[index].targetReps)
