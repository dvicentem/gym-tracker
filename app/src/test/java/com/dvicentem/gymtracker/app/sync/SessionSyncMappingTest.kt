package com.dvicentem.gymtracker.app.sync

import com.dvicentem.gymtracker.sync.SyncCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SessionSyncMappingTest {

    private fun sessionJson(vararg setLogs: String) =
        """{"sessionId":"s1","routineId":1,"routineName":"Legs","startedAtEpochMillis":0,
            "finishedAtEpochMillis":100,"setLogs":[${setLogs.joinToString()}]}""".encodeToByteArray()

    private fun setLogJson(extra: String = "") =
        """{"exerciseId":10,"exerciseName":"Squat","setNumber":1,"weightKg":100.0,"reps":5,
            "completedAtEpochMillis":50$extra}"""

    @Test
    fun `repetitions of an exercise become different set logs`() {
        val json = sessionJson(setLogJson(""","exerciseIndex":0"""), setLogJson(""","exerciseIndex":1"""))

        val setLogs = SyncCodec.decodeSessionResult(json).toSetLogs()

        assertEquals(listOf(0, 1), setLogs.map { it.exerciseIndex })
        assertEquals(2, setLogs.map { it.id }.toSet().size)
    }

    @Test
    fun `a session sent by version 1_0_0 of the watch app is still understood`() {
        val setLog = SyncCodec.decodeSessionResult(sessionJson(setLogJson())).toSetLogs().single()

        assertNull(setLog.exerciseIndex)
        assertEquals("s1:10:1", setLog.id)
    }
}
