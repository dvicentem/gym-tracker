package com.dvicentem.gymtracker.wear.ui.activeworkout

import com.dvicentem.gymtracker.data.db.dao.SessionDao
import com.dvicentem.gymtracker.data.db.entity.SessionSetLogEntity
import com.dvicentem.gymtracker.data.db.entity.WorkoutSessionEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class FakeSessionDao : SessionDao {

    private val sessions = mutableMapOf<String, WorkoutSessionEntity>()
    private val setLogs = mutableListOf<SessionSetLogEntity>()

    override fun observeAll(): Flow<List<WorkoutSessionEntity>> = flowOf(sessions.values.toList())

    override suspend fun upsertSession(session: WorkoutSessionEntity) {
        sessions[session.id] = session
    }

    override suspend fun upsertSetLog(setLog: SessionSetLogEntity) {
        setLogs.add(setLog)
    }

    override suspend fun upsertSetLogs(setLogs: List<SessionSetLogEntity>) {
        this.setLogs.addAll(setLogs)
    }

    override suspend fun markFinished(sessionId: String, finishedAt: Long) {
        sessions[sessionId]?.let { sessions[sessionId] = it.copy(finishedAt = finishedAt) }
    }

    override suspend fun getSession(sessionId: String): WorkoutSessionEntity? = sessions[sessionId]

    override suspend fun getSetLogsForSession(sessionId: String): List<SessionSetLogEntity> =
        setLogs.filter { it.sessionId == sessionId }.sortedBy { it.completedAt }

    override suspend fun routineExists(routineId: Long): Boolean = true

    override suspend fun deleteSession(sessionId: String) {
        sessions.remove(sessionId)
        setLogs.removeAll { it.sessionId == sessionId }
    }
}
