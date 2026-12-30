package com.dvicentem.gymtracker.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dvicentem.gymtracker.data.db.GymDatabase
import com.dvicentem.gymtracker.data.db.entity.SessionSetLogEntity
import com.dvicentem.gymtracker.data.db.entity.WorkoutSessionEntity
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** What the phone does with a session received from the watch, against a real SQLite database. */
@RunWith(RobolectricTestRunner::class)
class SyncedSessionTest {

    private lateinit var database: GymDatabase
    private lateinit var routines: RoutineRepository
    private lateinit var sessions: SessionRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, GymDatabase::class.java).build()
        routines = RoutineRepository(database.routineDao())
        sessions = SessionRepository(database.sessionDao())
    }

    @After
    fun tearDown() = database.close()

    private fun session(routineId: Long?) = WorkoutSessionEntity(
        id = "session-1", routineId = routineId, routineNameSnapshot = "Legs",
        startedAt = 0L, finishedAt = 100L, originDevice = "watch"
    )

    private val setLogs = listOf(1, 2).map { setNumber ->
        SessionSetLogEntity(
            sessionId = "session-1", exerciseId = 10L, exerciseNameSnapshot = "Squat", setNumber = setNumber,
            actualWeightKg = 100.0, actualReps = 10, completedAt = setNumber.toLong()
        )
    }

    @Test
    fun `a session of a deleted routine is saved with its name and sets`() = runBlocking {
        val routineId = routines.saveRoutine(routineId = null, name = "Legs", exercises = emptyList())
        routines.deleteRoutine(routineId)

        sessions.applySyncedSession(session(routineId), setLogs)

        val saved = sessions.getSessionWithSetLogs("session-1")!!
        assertNull(saved.session.routineId)
        assertEquals("Legs", saved.session.routineNameSnapshot)
        assertEquals(setLogs, saved.setLogs)
    }

    @Test
    fun `a session of an existing routine stays linked to it`() = runBlocking {
        val routineId = routines.saveRoutine(routineId = null, name = "Legs", exercises = emptyList())

        sessions.applySyncedSession(session(routineId), setLogs)

        assertEquals(routineId, sessions.getSessionWithSetLogs("session-1")!!.session.routineId)
    }

    @Test
    fun `finishing a session twice keeps its first finish time`() = runBlocking {
        sessions.applySyncedSession(session(routineId = null), setLogs) // Finished at 100.

        sessions.finishSession("session-1")

        assertEquals(listOf(100L), sessions.getFinishedSessions().map { it.session.finishedAt })
    }

    @Test
    fun `an open session is observed again when a set is recorded`() = runBlocking {
        sessions.startSession("session-2", routineId = null, routineName = "Legs", originDevice = "watch")
        val hasNoSets = CompletableDeferred<Unit>()
        val hasOneSet = async {
            sessions.observeOpenSessions().first {
                hasNoSets.complete(Unit)
                it.single().setLogs.size == 1
            }
        }
        hasNoSets.await()

        sessions.recordSet("session-2", 10L, "Squat", setNumber = 1, actualWeightKg = 100.0, actualReps = 10)

        withTimeout(5_000) { hasOneSet.await() }
        Unit
    }

    @Test
    fun `receiving the same session twice keeps one copy of each set`() = runBlocking {
        val routineId = routines.saveRoutine(routineId = null, name = "Legs", exercises = emptyList())

        sessions.applySyncedSession(session(routineId), setLogs)
        sessions.applySyncedSession(session(routineId), setLogs)

        assertEquals(setLogs, sessions.getSessionWithSetLogs("session-1")!!.setLogs)
    }
}
