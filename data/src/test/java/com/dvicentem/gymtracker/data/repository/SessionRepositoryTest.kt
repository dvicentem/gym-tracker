package com.dvicentem.gymtracker.data.repository

import com.dvicentem.gymtracker.data.db.dao.SessionDao
import com.dvicentem.gymtracker.data.db.entity.SessionSetLogEntity
import com.dvicentem.gymtracker.data.db.entity.WorkoutSessionEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test

/** Indexes by id, imitating Room's OnConflictStrategy.REPLACE (unlike :wear's list-based FakeSessionDao). */
private class ReplacingFakeSessionDao : SessionDao {
    private val sessions = mutableMapOf<String, WorkoutSessionEntity>()
    private val setLogs = mutableMapOf<String, SessionSetLogEntity>()

    override fun observeAll(): Flow<List<WorkoutSessionEntity>> = flowOf(sessions.values.toList())

    override suspend fun upsertSession(session: WorkoutSessionEntity) {
        sessions[session.id] = session
    }

    override suspend fun upsertSetLog(setLog: SessionSetLogEntity) {
        setLogs[setLog.id] = setLog
    }

    override suspend fun upsertSetLogs(setLogs: List<SessionSetLogEntity>) {
        setLogs.forEach { this.setLogs[it.id] = it }
    }

    override suspend fun markFinished(sessionId: String, finishedAt: Long) {
        sessions[sessionId]?.let { sessions[sessionId] = it.copy(finishedAt = it.finishedAt ?: finishedAt) }
    }

    override suspend fun getFinishedSessions(): List<WorkoutSessionEntity> =
        sessions.values.filter { it.finishedAt != null }.sortedBy { it.startedAt }

    override fun observeOpenSessions(): Flow<List<WorkoutSessionEntity>> =
        flowOf(sessions.values.filter { it.finishedAt == null }.sortedByDescending { it.startedAt })

    override suspend fun getSession(sessionId: String): WorkoutSessionEntity? = sessions[sessionId]

    override suspend fun getSetLogsForSession(sessionId: String): List<SessionSetLogEntity> =
        setLogs.values.filter { it.sessionId == sessionId }.sortedBy { it.completedAt }

    override suspend fun routineExists(routineId: Long): Boolean = true

    override suspend fun deleteSession(sessionId: String) {
        sessions.remove(sessionId)
        setLogs.entries.removeAll { it.value.sessionId == sessionId }
    }
}

class SessionRepositoryTest {

    @Test
    fun `recording the same set twice does not duplicate it`() = runBlocking {
        val repository = SessionRepository(ReplacingFakeSessionDao())
        repository.startSession("session-1", routineId = 1L, routineName = "Push day", originDevice = "watch")

        repository.recordSet("session-1", exerciseId = 10L, exerciseNameSnapshot = "Squat", setNumber = 1, actualWeightKg = 100.0, actualReps = 10)
        repository.recordSet("session-1", exerciseId = 10L, exerciseNameSnapshot = "Squat", setNumber = 1, actualWeightKg = 100.0, actualReps = 10)

        val logs = repository.finishSession("session-1")!!.setLogs
        assertEquals(1, logs.size)
    }

    @Test
    fun `recording different sets keeps them all`() = runBlocking {
        val repository = SessionRepository(ReplacingFakeSessionDao())
        repository.startSession("session-1", routineId = 1L, routineName = "Push day", originDevice = "watch")

        repository.recordSet("session-1", exerciseId = 10L, exerciseNameSnapshot = "Squat", setNumber = 1, actualWeightKg = 100.0, actualReps = 10)
        repository.recordSet("session-1", exerciseId = 10L, exerciseNameSnapshot = "Squat", setNumber = 2, actualWeightKg = 100.0, actualReps = 10)

        val logs = repository.finishSession("session-1")!!.setLogs
        assertEquals(2, logs.size)
    }

    @Test
    fun `applying a synced session twice does not duplicate its set logs`() = runBlocking {
        val repository = SessionRepository(ReplacingFakeSessionDao())
        val session = WorkoutSessionEntity(
            id = "session-1", routineId = 1L, routineNameSnapshot = "Push day",
            startedAt = 0L, finishedAt = 100L, originDevice = "watch"
        )
        val setLogs = listOf(
            SessionSetLogEntity(sessionId = "session-1", exerciseId = 10L, exerciseNameSnapshot = "Squat", setNumber = 1, actualWeightKg = 100.0, actualReps = 10, completedAt = 50L)
        )

        repository.applySyncedSession(session, setLogs)
        repository.applySyncedSession(session, setLogs) // simulates message + DataItem both arriving, or a Data Layer redelivery

        val logs = repository.finishSession("session-1")!!.setLogs
        assertEquals(1, logs.size)
    }

    @Test
    fun `deleteSession removes the session and its set logs`() = runBlocking {
        val dao = ReplacingFakeSessionDao()
        val repository = SessionRepository(dao)
        repository.startSession("session-1", routineId = 1L, routineName = "Push day", originDevice = "watch")
        repository.recordSet("session-1", exerciseId = 10L, exerciseNameSnapshot = "Squat", setNumber = 1, actualWeightKg = 100.0, actualReps = 10)

        repository.deleteSession("session-1")

        assertEquals(null, dao.getSession("session-1"))
        assertEquals(0, dao.getSetLogsForSession("session-1").size)
    }

    @Test
    fun `deleting a session that does not exist is a no-op`() = runBlocking {
        val repository = SessionRepository(ReplacingFakeSessionDao())

        repository.deleteSession("missing-session")
    }
}
