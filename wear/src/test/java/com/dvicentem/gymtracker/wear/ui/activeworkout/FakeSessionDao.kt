package com.dvicentem.gymtracker.wear.ui.activeworkout

import com.dvicentem.gymtracker.data.db.dao.SessionDao
import com.dvicentem.gymtracker.data.db.entity.SessionSetLogEntity
import com.dvicentem.gymtracker.data.db.entity.WorkoutSessionEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** Indexes set logs by id, imitating Room's OnConflictStrategy.REPLACE. */
class FakeSessionDao : SessionDao {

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
        setLogs.values.removeAll { it.sessionId == sessionId }
    }
}
