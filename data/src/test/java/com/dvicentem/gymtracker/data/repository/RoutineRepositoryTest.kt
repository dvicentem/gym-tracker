package com.dvicentem.gymtracker.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dvicentem.gymtracker.data.db.GymDatabase
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Runs against a real SQLite database: these bugs come from foreign key actions, which fake DAOs don't have. */
@RunWith(RobolectricTestRunner::class)
class RoutineRepositoryTest {

    private lateinit var database: GymDatabase
    private lateinit var exercises: ExerciseRepository
    private lateinit var routines: RoutineRepository
    private lateinit var sessions: SessionRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, GymDatabase::class.java).build()
        exercises = ExerciseRepository(database.exerciseDao())
        routines = RoutineRepository(database.routineDao())
        sessions = SessionRepository(database.sessionDao())
    }

    @After
    fun tearDown() = database.close()

    private fun input(exerciseId: Long) =
        RoutineExerciseInput(exerciseId, targetWeightKg = 60.0, targetReps = 10, targetSets = 3)

    private suspend fun exerciseNames(routineId: Long) =
        routines.getRoutineWithExercisesOnce(routineId)!!.exercises.map { it.exerciseName }

    @Test
    fun `syncing a routine keeps its shared exercises in the other routines`() = runBlocking {
        exercises.upsertSyncedExercise(id = 10L, name = "Squat")
        routines.upsertSyncedRoutine(routineId = 1L, name = "Legs", exercises = listOf(input(10L)))

        exercises.upsertSyncedExercise(id = 10L, name = "Squat")
        routines.upsertSyncedRoutine(routineId = 2L, name = "Full body", exercises = listOf(input(10L)))

        assertEquals(listOf("Squat"), exerciseNames(1L))
        assertEquals(listOf("Squat"), exerciseNames(2L))
    }

    @Test
    fun `syncing a renamed exercise updates its name in every routine`() = runBlocking {
        exercises.upsertSyncedExercise(id = 10L, name = "Squat")
        routines.upsertSyncedRoutine(routineId = 1L, name = "Legs", exercises = listOf(input(10L)))

        exercises.upsertSyncedExercise(id = 10L, name = "Back squat")

        assertEquals(listOf("Back squat"), exerciseNames(1L))
    }

    @Test
    fun `saving a routine again keeps its past sessions linked to it`() = runBlocking {
        val exerciseId = exercises.createExercise("Squat", notes = null)
        val routineId = routines.saveRoutine(routineId = null, name = "Legs", exercises = listOf(input(exerciseId)))
        sessions.startSession("session-1", routineId, routineName = "Legs", originDevice = "watch")

        routines.saveRoutine(routineId, name = "Leg day", exercises = listOf(input(exerciseId)))

        assertEquals(routineId, sessions.getSessionWithSetLogs("session-1")!!.session.routineId)
    }

    @Test
    fun `saving an existing routine returns its id and replaces its exercises`() = runBlocking {
        val squat = exercises.createExercise("Squat", notes = null)
        val lunge = exercises.createExercise("Lunge", notes = null)
        val routineId = routines.saveRoutine(routineId = null, name = "Legs", exercises = listOf(input(squat)))

        val savedId = routines.saveRoutine(routineId, name = "Leg day", exercises = listOf(input(lunge)))

        assertEquals(routineId, savedId)
        assertEquals("Leg day", routines.getRoutineWithExercisesOnce(routineId)!!.routineName)
        assertEquals(listOf("Lunge"), exerciseNames(routineId))
    }
}
