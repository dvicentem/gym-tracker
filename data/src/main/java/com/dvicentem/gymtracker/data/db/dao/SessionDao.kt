package com.dvicentem.gymtracker.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.dvicentem.gymtracker.data.db.entity.SessionSetLogEntity
import com.dvicentem.gymtracker.data.db.entity.WorkoutSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {

    @Query("SELECT * FROM workout_sessions ORDER BY startedAt DESC")
    fun observeAll(): Flow<List<WorkoutSessionEntity>>

    @Upsert
    suspend fun upsertSession(session: WorkoutSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSetLog(setLog: SessionSetLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSetLogs(setLogs: List<SessionSetLogEntity>)

    @Query("UPDATE workout_sessions SET finishedAt = :finishedAt WHERE id = :sessionId AND finishedAt IS NULL")
    suspend fun markFinished(sessionId: String, finishedAt: Long)

    @Query("SELECT * FROM workout_sessions WHERE id = :sessionId")
    suspend fun getSession(sessionId: String): WorkoutSessionEntity?

    @Query("SELECT * FROM workout_sessions WHERE finishedAt IS NOT NULL ORDER BY startedAt ASC")
    suspend fun getFinishedSessions(): List<WorkoutSessionEntity>

    /**
     * Sessions that were started but never finished, newest first. The join makes the flow emit again
     * when a set is recorded, not only when a session changes.
     */
    @Query(
        """
        SELECT DISTINCT s.* FROM workout_sessions s
        LEFT JOIN session_set_logs l ON l.sessionId = s.id
        WHERE s.finishedAt IS NULL
        ORDER BY s.startedAt DESC
        """
    )
    fun observeOpenSessions(): Flow<List<WorkoutSessionEntity>>

    @Query("SELECT * FROM session_set_logs WHERE sessionId = :sessionId ORDER BY completedAt ASC")
    suspend fun getSetLogsForSession(sessionId: String): List<SessionSetLogEntity>

    @Query("DELETE FROM workout_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: String)

    @Query("SELECT EXISTS(SELECT 1 FROM routines WHERE id = :routineId)")
    suspend fun routineExists(routineId: Long): Boolean

    /**
     * Saves a session received from the watch. Its routine may have been deleted on the phone in the
     * meantime; the foreign key would then reject the whole session, so it's saved without the link
     * (it keeps the routine's name snapshot), just like SET_NULL does for sessions already saved.
     */
    @Transaction
    suspend fun applySyncedSession(session: WorkoutSessionEntity, setLogs: List<SessionSetLogEntity>) {
        val routineId = session.routineId?.takeIf { routineExists(it) }
        upsertSession(session.copy(routineId = routineId))
        upsertSetLogs(setLogs)
    }
}
