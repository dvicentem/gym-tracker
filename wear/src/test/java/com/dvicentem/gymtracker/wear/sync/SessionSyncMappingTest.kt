package com.dvicentem.gymtracker.wear.sync

import com.dvicentem.gymtracker.data.db.entity.SessionSetLogEntity
import com.dvicentem.gymtracker.data.db.entity.WorkoutSessionEntity
import com.dvicentem.gymtracker.data.repository.SessionWithSetLogs
import com.dvicentem.gymtracker.sync.SyncCodec
import org.junit.Assert.assertEquals
import org.junit.Test

class SessionSyncMappingTest {

    @Test
    fun `the position of each exercise is sent to the phone`() {
        val session = WorkoutSessionEntity(
            id = "s1", routineId = 1L, routineNameSnapshot = "Legs",
            startedAt = 0L, finishedAt = 100L, originDevice = "watch"
        )
        val setLogs = listOf(0, 1).map { index ->
            SessionSetLogEntity(
                sessionId = "s1", exerciseId = 10L, exerciseNameSnapshot = "Squat", setNumber = 1,
                actualWeightKg = 100.0, actualReps = 5, completedAt = 50L, exerciseIndex = index
            )
        }

        val sent = SyncCodec.encodeSessionResult(SessionWithSetLogs(session, setLogs).toSyncDto())

        assertEquals(listOf(0, 1), SyncCodec.decodeSessionResult(sent).setLogs.map { it.exerciseIndex })
    }
}
