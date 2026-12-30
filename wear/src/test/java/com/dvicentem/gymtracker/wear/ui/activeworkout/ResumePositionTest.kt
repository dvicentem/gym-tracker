package com.dvicentem.gymtracker.wear.ui.activeworkout

import com.dvicentem.gymtracker.data.db.dto.RoutineExerciseDetail
import com.dvicentem.gymtracker.data.db.entity.SessionSetLogEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class ResumePositionTest {

    private fun exercise(id: Long, sets: Int = 2) = RoutineExerciseDetail(
        routineExerciseId = id, exerciseId = id, exerciseName = "Exercise $id", orderIndex = 0,
        targetWeightKg = id.toDouble(), targetReps = 10, targetSets = sets
    )

    private fun setLog(exerciseId: Long, exerciseIndex: Int?, setNumber: Int, completedAt: Long = 0L) =
        SessionSetLogEntity(
            sessionId = "s1", exerciseId = exerciseId, exerciseNameSnapshot = "", setNumber = setNumber,
            actualWeightKg = 50.0, actualReps = 5, completedAt = completedAt, exerciseIndex = exerciseIndex
        )

    private val routine = listOf(exercise(1L), exercise(2L), exercise(1L))
    private val startOfSecond = ResumePosition(exerciseIndex = 1, setIndex = 0, weightKg = 2.0, reps = 10)

    @Test
    fun `without sets it starts from the beginning`() {
        assertEquals(ResumePosition(0, 0, 1.0, 10), resumePosition(routine, emptyList()))
    }

    @Test
    fun `between sets it keeps the weight and reps of the last one`() {
        assertEquals(ResumePosition(0, 1, 50.0, 5), resumePosition(routine, listOf(setLog(1L, 0, 1))))
    }

    @Test
    fun `after the last set of an exercise it moves to the next one`() {
        assertEquals(startOfSecond, resumePosition(routine, listOf(setLog(1L, 0, 1), setLog(1L, 0, 2))))
    }

    @Test
    fun `a repeated exercise continues in its own repetition`() {
        assertEquals(2, resumePosition(routine, listOf(setLog(1L, 2, 1))).exerciseIndex)
    }

    @Test
    fun `the most recent set decides, even after going back`() {
        val setLogs = listOf(setLog(2L, 1, 1, completedAt = 1L), setLog(1L, 0, 2, completedAt = 2L))

        assertEquals(startOfSecond, resumePosition(routine, setLogs))
    }

    @Test
    fun `after the last set of the routine it is completed`() {
        assertEquals(ResumePosition(2, 1, 50.0, 5, isCompleted = true), resumePosition(routine, listOf(setLog(1L, 2, 2))))
    }

    @Test
    fun `sets recorded by version 1_0_0 have no exercise position`() {
        assertEquals(ResumePosition(1, 1, 50.0, 5), resumePosition(routine, listOf(setLog(2L, null, 1))))
    }

    @Test
    fun `an exercise moved within the routine is found`() {
        assertEquals(ResumePosition(1, 1, 50.0, 5), resumePosition(routine, listOf(setLog(2L, 0, 1))))
    }

    @Test
    fun `an exercise removed from the routine continues at the same place`() {
        assertEquals(startOfSecond, resumePosition(routine, listOf(setLog(9L, 1, 1))))
        assertEquals(2, resumePosition(routine, listOf(setLog(9L, 7, 1))).exerciseIndex)
    }
}
