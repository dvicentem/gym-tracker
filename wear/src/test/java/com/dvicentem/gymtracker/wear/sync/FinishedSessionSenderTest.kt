package com.dvicentem.gymtracker.wear.sync

import com.dvicentem.gymtracker.data.repository.SessionRepository
import com.dvicentem.gymtracker.sync.SessionResultSyncDto
import com.dvicentem.gymtracker.wear.ui.activeworkout.FakeSessionDao
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class FinishedSessionSenderTest {

    private val repository = SessionRepository(FakeSessionDao())
    private val sent = mutableListOf<SessionResultSyncDto>()
    private val sender = FinishedSessionSender(repository) { sent += it }

    private suspend fun startWithOneSet(sessionId: String) {
        repository.startSession(sessionId, routineId = 1L, routineName = "Legs", originDevice = "watch")
        repository.recordSet(sessionId, exerciseId = 10L, exerciseNameSnapshot = "Squat", setNumber = 1, actualWeightKg = 100.0, actualReps = 5)
    }

    @Test
    fun `finished sessions are sent again until the phone confirms them`() = runBlocking {
        startWithOneSet("s1")
        sender.finishAndSend("s1")

        sender.resendUnconfirmed()
        repository.deleteSession("s1") // What the watch does with the phone's confirmation.
        sender.resendUnconfirmed()

        assertEquals(listOf("s1", "s1"), sent.map { it.sessionId })
        assertEquals(listOf(1, 1), sent.map { it.setLogs.size })
        assertEquals(1, sent.map { it.finishedAtEpochMillis }.toSet().size)
    }

    @Test
    fun `a session in progress is not sent`() = runBlocking {
        startWithOneSet("s1")

        sender.resendUnconfirmed()

        assertEquals(emptyList<SessionResultSyncDto>(), sent)
    }
}
