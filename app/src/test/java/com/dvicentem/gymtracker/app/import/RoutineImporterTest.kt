package com.dvicentem.gymtracker.app.import

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dvicentem.gymtracker.data.db.GymDatabase
import com.dvicentem.gymtracker.data.repository.ExerciseRepository
import com.dvicentem.gymtracker.data.repository.RoutineRepository
import com.dvicentem.gymtracker.sync.RoutineExerciseSyncDto
import com.dvicentem.gymtracker.sync.RoutineSyncDto
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class) // The real one opens the app's database and the Data Layer.
class RoutineImporterTest {

    private lateinit var database: GymDatabase
    private lateinit var importer: RoutineImporter
    private val sent = mutableListOf<RoutineSyncDto>()

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext<Application>(),
            GymDatabase::class.java
        ).build()
        importer = RoutineImporter(RoutineRepository(database.routineDao())) { sent += it }
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun `every imported routine is sent with the ids and names stored on the phone`() = runBlocking {
        val squatId = ExerciseRepository(database.exerciseDao()).createExercise("Sentadilla", notes = null)
        val csv = """
            rutina;ejercicio;series;reps;peso
            Pierna;SENTADILLA;5;5;142,5
            Pierna;Prensa;3;12;200
            Tirón;Dominadas;3;8;0
        """.trimIndent()

        val ids = importer.import(parseRoutineImport(csv).routines)

        assertEquals(ids, sent.map { it.routineId })
        assertEquals(listOf("Pierna", "Tirón"), sent.map { it.name })
        assertEquals(RoutineExerciseSyncDto(squatId, "Sentadilla", 0, 142.5, 5, 5), sent[0].exercises[0])
        assertEquals(listOf("Sentadilla" to 0, "Prensa" to 1), sent[0].exercises.map { it.exerciseName to it.orderIndex })
    }

    @Test
    fun `nothing is sent when the routines can't be saved`() = runBlocking {
        database.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER reject BEFORE INSERT ON routines BEGIN SELECT RAISE(ABORT, 'rejected'); END"
        )

        val result = runCatching {
            importer.import(listOf(ImportedRoutine("Pierna", listOf(ImportedExercise("Prensa", 200.0, 12, 3)))))
        }

        assertTrue(result.isFailure)
        assertEquals(emptyList<RoutineSyncDto>(), sent)
    }
}
