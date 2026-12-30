package com.dvicentem.gymtracker.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.dvicentem.gymtracker.data.db.dto.RoutineExerciseDetail
import com.dvicentem.gymtracker.data.db.dto.RoutineWithExercises
import com.dvicentem.gymtracker.data.db.entity.ExerciseEntity
import com.dvicentem.gymtracker.data.db.entity.RoutineEntity
import com.dvicentem.gymtracker.data.db.entity.RoutineExerciseEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

@Dao
interface RoutineDao {

    @Query("SELECT * FROM routines ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<RoutineEntity>>

    @Query("SELECT * FROM routines WHERE id = :routineId")
    suspend fun getRoutine(routineId: Long): RoutineEntity?

    @Query(
        """
        SELECT re.id AS routineExerciseId, re.exerciseId AS exerciseId, e.name AS exerciseName,
               re.orderIndex AS orderIndex, re.targetWeightKg AS targetWeightKg,
               re.targetReps AS targetReps, re.targetSets AS targetSets
        FROM routine_exercises re
        INNER JOIN exercises e ON e.id = re.exerciseId
        WHERE re.routineId = :routineId
        ORDER BY re.orderIndex ASC
        """
    )
    fun observeExercisesForRoutine(routineId: Long): Flow<List<RoutineExerciseDetail>>

    // Not @Insert(REPLACE): its implicit delete would set workout_sessions.routineId to null, unlinking
    // past sessions from the routine. Returns -1 when it updates an existing row.
    @Upsert
    suspend fun upsertRoutine(routine: RoutineEntity): Long

    @Query("DELETE FROM routines WHERE id = :routineId")
    suspend fun deleteRoutine(routineId: Long)

    @Query("DELETE FROM routine_exercises WHERE routineId = :routineId")
    suspend fun clearExercisesForRoutine(routineId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutineExercises(exercises: List<RoutineExerciseEntity>)

    @Transaction
    suspend fun saveRoutineWithExercises(routine: RoutineEntity, exercises: List<RoutineExerciseEntity>): Long {
        val insertedId = upsertRoutine(routine)
        val routineId = if (insertedId == -1L) routine.id else insertedId
        clearExercisesForRoutine(routineId)
        insertRoutineExercises(exercises.map { it.copy(routineId = routineId) })
        return routineId
    }

    @Query("SELECT * FROM exercises ORDER BY id ASC")
    suspend fun getExercises(): List<ExerciseEntity>

    @Insert
    suspend fun insertExercise(exercise: ExerciseEntity): Long

    /**
     * Saves new routines whose exercises are known only by name, all of them or none. An exercise is
     * reused when [exerciseKey] gives the same key for its name, and created otherwise. In each
     * [ImportedRoutineRows], exercises go in order and their ids are ignored.
     */
    @Transaction
    suspend fun importRoutines(routines: List<ImportedRoutineRows>, exerciseKey: (String) -> String): List<Long> {
        val exerciseIds = mutableMapOf<String, Long>()
        getExercises().forEach { exerciseIds.getOrPut(exerciseKey(it.name)) { it.id } }
        return routines.map { (routine, exercises) ->
            val rows = exercises.map { (name, row) ->
                val key = exerciseKey(name)
                val exerciseId = exerciseIds[key]
                    ?: insertExercise(ExerciseEntity(name = name)).also { exerciseIds[key] = it }
                row.copy(exerciseId = exerciseId)
            }
            saveRoutineWithExercises(routine, rows)
        }
    }

    suspend fun getRoutineWithExercisesOnce(routineId: Long): RoutineWithExercises? {
        val routine = getRoutine(routineId) ?: return null
        val exercises = observeExercisesForRoutine(routineId).first()
        return RoutineWithExercises(routine.id, routine.name, exercises)
    }
}

/** A routine to import and, in order, the name of each exercise with its target values. */
data class ImportedRoutineRows(
    val routine: RoutineEntity,
    val exercises: List<Pair<String, RoutineExerciseEntity>>
)
