package com.dvicentem.gymtracker.data.repository

import com.dvicentem.gymtracker.data.db.dao.SessionDao
import com.dvicentem.gymtracker.data.db.entity.SessionSetLogEntity
import com.dvicentem.gymtracker.data.db.entity.WorkoutSessionEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class SessionWithSetLogs(
    val session: WorkoutSessionEntity,
    val setLogs: List<SessionSetLogEntity>
)

class SessionRepository(private val sessionDao: SessionDao) {

    fun observeAll(): Flow<List<WorkoutSessionEntity>> = sessionDao.observeAll()

    suspend fun startSession(
        sessionId: String,
        routineId: Long?,
        routineName: String,
        originDevice: String
    ) {
        sessionDao.upsertSession(
            WorkoutSessionEntity(
                id = sessionId,
                routineId = routineId,
                routineNameSnapshot = routineName,
                startedAt = System.currentTimeMillis(),
                originDevice = originDevice
            )
        )
    }

    suspend fun recordSet(
        sessionId: String,
        exerciseId: Long,
        exerciseNameSnapshot: String,
        setNumber: Int,
        actualWeightKg: Double,
        actualReps: Int,
        exerciseIndex: Int? = null
    ) {
        sessionDao.upsertSetLog(
            SessionSetLogEntity(
                sessionId = sessionId,
                exerciseId = exerciseId,
                exerciseNameSnapshot = exerciseNameSnapshot,
                setNumber = setNumber,
                actualWeightKg = actualWeightKg,
                actualReps = actualReps,
                completedAt = System.currentTimeMillis(),
                exerciseIndex = exerciseIndex
            )
        )
    }

    /** Finishing a session again keeps its original finish time. */
    suspend fun finishSession(
        sessionId: String,
        finishedAt: Long = System.currentTimeMillis()
    ): SessionWithSetLogs? {
        sessionDao.markFinished(sessionId, finishedAt)
        val session = sessionDao.getSession(sessionId) ?: return null
        val setLogs = sessionDao.getSetLogsForSession(sessionId)
        return SessionWithSetLogs(session, setLogs)
    }

    suspend fun applySyncedSession(session: WorkoutSessionEntity, setLogs: List<SessionSetLogEntity>) =
        sessionDao.applySyncedSession(session, setLogs)

    suspend fun getSessionWithSetLogs(sessionId: String): SessionWithSetLogs? {
        val session = sessionDao.getSession(sessionId) ?: return null
        val setLogs = sessionDao.getSetLogsForSession(sessionId)
        return SessionWithSetLogs(session, setLogs)
    }

    suspend fun getFinishedSessions(): List<SessionWithSetLogs> =
        sessionDao.getFinishedSessions().map {
            SessionWithSetLogs(it, sessionDao.getSetLogsForSession(it.id))
        }

    /** Started but unfinished sessions, newest first, including those without any set yet. */
    fun observeOpenSessions(): Flow<List<SessionWithSetLogs>> =
        sessionDao.observeOpenSessions().map { sessions ->
            sessions.map { SessionWithSetLogs(it, sessionDao.getSetLogsForSession(it.id)) }
        }

    suspend fun deleteSession(sessionId: String) = sessionDao.deleteSession(sessionId)
}
