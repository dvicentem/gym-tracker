package com.dvicentem.gymtracker.data.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.dvicentem.gymtracker.data.db.entity.SessionSetLogEntity
import com.dvicentem.gymtracker.data.repository.SessionRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.File

/** Creates databases from the exported schemas, so these tests don't change when the entities do. */
@RunWith(RobolectricTestRunner::class)
class GymDatabaseMigrationTest {

    private val context = ApplicationProvider.getApplicationContext<Context>()

    @Test
    fun `migrating from version 1 keeps routines, sessions and sets`() = runBlocking {
        createDatabase(version = 1) {
            execSQL("INSERT INTO exercises (id, name, createdAt) VALUES (10, 'Squat', 0)")
            execSQL("INSERT INTO routines (id, name, createdAt, updatedAt) VALUES (1, 'Legs', 0, 0)")
            execSQL("INSERT INTO routine_exercises VALUES (1, 1, 10, 0, 100.0, 5, 2)")
            execSQL("INSERT INTO workout_sessions VALUES ('s1', 1, 'Legs', 0, 100, 'watch')")
            execSQL("INSERT INTO session_set_logs VALUES ('s1:10:1', 's1', 10, 'Squat', 1, 100.0, 5, 50)")
            execSQL("INSERT INTO session_set_logs VALUES ('s1:10:2', 's1', 10, 'Squat', 2, 95.0, 4, 60)")
        }

        // Room checks the migrated tables against the entities when it opens the database.
        val database = Room.databaseBuilder(context, GymDatabase::class.java, DATABASE_NAME).build()
        val sessions = SessionRepository(database.sessionDao())

        val routine = database.routineDao().getRoutineWithExercisesOnce(1L)!!
        assertEquals(listOf("Squat"), routine.exercises.map { it.exerciseName })
        assertEquals(1L, sessions.observeAll().first().single().routineId)
        val expected = listOf(
            SessionSetLogEntity("s1", 10L, "Squat", 1, 100.0, 5, 50L, exerciseIndex = null, id = "s1:10:1"),
            SessionSetLogEntity("s1", 10L, "Squat", 2, 95.0, 4, 60L, exerciseIndex = null, id = "s1:10:2")
        )
        val migrated = sessions.getSessionWithSetLogs("s1")!!
        assertEquals(expected, migrated.setLogs)

        // The watch may send a session recorded before the update: it must not duplicate its sets.
        sessions.applySyncedSession(migrated.session, migrated.setLogs)
        assertEquals(expected, sessions.getSessionWithSetLogs("s1")!!.setLogs)
        database.close()
    }

    private fun createDatabase(version: Int, insertData: SQLiteDatabase.() -> Unit) {
        val schema = JSONObject(File("schemas/${GymDatabase::class.java.name}/$version.json").readText())
            .getJSONObject("database")
        val file = context.getDatabasePath(DATABASE_NAME).apply { parentFile!!.mkdirs() }
        SQLiteDatabase.openOrCreateDatabase(file, null).use { db ->
            schema.getJSONArray("entities").objects().forEach { entity ->
                val table = entity.getString("tableName")
                val indices = entity.optJSONArray("indices")?.objects().orEmpty()
                (listOf(entity) + indices).forEach {
                    db.execSQL(it.getString("createSql").replace("\${TABLE_NAME}", table))
                }
            }
            val setupQueries = schema.getJSONArray("setupQueries")
            repeat(setupQueries.length()) { db.execSQL(setupQueries.getString(it)) }
            db.insertData()
            db.version = version
        }
    }

    private fun JSONArray.objects() = List(length()) { getJSONObject(it) }

    private companion object {
        const val DATABASE_NAME = "migration-test.db"
    }
}
