package com.dvicentem.gymtracker.data.db.entity

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class SessionSetLogEntityTest {

    @Test
    fun `same session, exercise and set number produce the same id regardless of other fields`() {
        val first = SessionSetLogEntity(
            sessionId = "session-1", exerciseId = 10L, exerciseNameSnapshot = "Squat",
            setNumber = 1, actualWeightKg = 100.0, actualReps = 10, completedAt = 111L
        )
        val second = SessionSetLogEntity(
            sessionId = "session-1", exerciseId = 10L, exerciseNameSnapshot = "Squat",
            setNumber = 1, actualWeightKg = 90.0, actualReps = 8, completedAt = 222L
        )

        assertEquals(first.id, second.id)
    }

    @Test
    fun `different set numbers produce different ids`() {
        val setOne = SessionSetLogEntity(
            sessionId = "session-1", exerciseId = 10L, exerciseNameSnapshot = "Squat",
            setNumber = 1, actualWeightKg = 100.0, actualReps = 10, completedAt = 111L
        )
        val setTwo = SessionSetLogEntity(
            sessionId = "session-1", exerciseId = 10L, exerciseNameSnapshot = "Squat",
            setNumber = 2, actualWeightKg = 100.0, actualReps = 10, completedAt = 222L
        )

        assertNotEquals(setOne.id, setTwo.id)
    }

    @Test
    fun `different exercises within the same session and set number produce different ids`() {
        val squat = SessionSetLogEntity(
            sessionId = "session-1", exerciseId = 10L, exerciseNameSnapshot = "Squat",
            setNumber = 1, actualWeightKg = 100.0, actualReps = 10, completedAt = 111L
        )
        val bench = SessionSetLogEntity(
            sessionId = "session-1", exerciseId = 20L, exerciseNameSnapshot = "Bench Press",
            setNumber = 1, actualWeightKg = 60.0, actualReps = 8, completedAt = 222L
        )

        assertNotEquals(squat.id, bench.id)
    }
}
