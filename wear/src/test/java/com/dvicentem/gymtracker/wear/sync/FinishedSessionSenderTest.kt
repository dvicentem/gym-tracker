package com.dvicentem.gymtracker.wear.sync

import com.dvicentem.gymtracker.data.db.entity.WorkoutSessionEntity
import com.dvicentem.gymtracker.data.repository.SessionRepository
import com.dvicentem.gymtracker.sync.SessionResultSyncDto
import com.dvicentem.gymtracker.wear.ui.activeworkout.FakeSessionDao
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

class FinishedSessionSenderTest {

    private val dao = FakeSessionDao()
    private val repository = SessionRepository(dao)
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
    fun `an interrupted session ends with its last set`() = runBlocking {
        startWithOneSet("s1")
        val session = repository.getSessionWithSetLogs("s1")!!

        sender.finishInterrupted(session)

        assertEquals(session.setLogs.single().completedAt, sent.single().finishedAtEpochMillis)
    }

    @Test
    fun `tidying up keeps the latest open session, sends the older ones and deletes the empty ones`() = runBlocking {
        listOf("old", "latest", "empty").forEachIndexed { index, id ->
            dao.upsertSession(
                WorkoutSessionEntity(id, routineId = 1L, routineNameSnapshot = "Legs", startedAt = index.toLong(), originDevice = "watch")
            )
        }
        listOf("old", "latest").forEach {
            repository.recordSet(it, exerciseId = 10L, exerciseNameSnapshot = "Squat", setNumber = 1, actualWeightKg = 100.0, actualReps = 5)
        }

        sender.tidyUpOpenSessions()

        assertEquals(listOf("old"), sent.map { it.sessionId })
        assertEquals(listOf("latest"), repository.observeOpenSessions().first().map { it.session.id })
        assertEquals(null, dao.getSession("empty"))
    }

    @Test
    fun `a session in progress is not sent`() = runBlocking {
        startWithOneSet("s1")

        sender.resendUnconfirmed()

        assertEquals(emptyList<SessionResultSyncDto>(), sent)
    }
}
