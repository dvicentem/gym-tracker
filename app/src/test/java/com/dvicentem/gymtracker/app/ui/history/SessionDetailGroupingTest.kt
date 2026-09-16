package com.dvicentem.gymtracker.app.ui.history

import com.dvicentem.gymtracker.data.db.entity.SessionSetLogEntity
import org.junit.Assert.assertEquals
import org.junit.Test

class SessionDetailGroupingTest {

    private fun setLog(
        exerciseId: Long,
        exerciseName: String,
        setNumber: Int,
        completedAt: Long
    ) = SessionSetLogEntity(
        sessionId = "session-1",
        exerciseId = exerciseId,
        exerciseNameSnapshot = exerciseName,
        setNumber = setNumber,
        actualWeightKg = 20.0,
        actualReps = 10,
        completedAt = completedAt
    )

    @Test
    fun `groups set logs by exercise preserving order of first appearance`() {
        val setLogs = listOf(
            setLog(exerciseId = 1L, exerciseName = "Press banca", setNumber = 1, completedAt = 1L),
            setLog(exerciseId = 2L, exerciseName = "Sentadilla", setNumber = 1, completedAt = 2L),
            setLog(exerciseId = 1L, exerciseName = "Press banca", setNumber = 2, completedAt = 3L)
        )

        val result = groupSetLogsByExercise(setLogs)

        assertEquals(listOf(1L, 2L), result.map { it.exerciseId })
        assertEquals("Press banca", result[0].exerciseName)
        assertEquals(listOf(1, 2), result[0].sets.map { it.setNumber })
        assertEquals("Sentadilla", result[1].exerciseName)
        assertEquals(listOf(1), result[1].sets.map { it.setNumber })
    }

    @Test
    fun `sorts each exercise's sets by set number regardless of input order`() {
        val setLogs = listOf(
            setLog(exerciseId = 1L, exerciseName = "Press banca", setNumber = 3, completedAt = 1L),
            setLog(exerciseId = 1L, exerciseName = "Press banca", setNumber = 1, completedAt = 2L),
            setLog(exerciseId = 1L, exerciseName = "Press banca", setNumber = 2, completedAt = 3L)
        )

        val result = groupSetLogsByExercise(setLogs)

        assertEquals(listOf(1, 2, 3), result.single().sets.map { it.setNumber })
    }

    @Test
    fun `returns empty list for no set logs`() {
        assertEquals(emptyList<ExerciseSetLogs>(), groupSetLogsByExercise(emptyList()))
    }
}
