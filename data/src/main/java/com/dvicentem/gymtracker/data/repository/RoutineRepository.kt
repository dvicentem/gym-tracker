package com.dvicentem.gymtracker.data.repository

import com.dvicentem.gymtracker.data.db.dao.ImportedRoutineRows
import com.dvicentem.gymtracker.data.db.dao.RoutineDao
import com.dvicentem.gymtracker.data.db.dto.RoutineExerciseDetail
import com.dvicentem.gymtracker.data.db.dto.RoutineWithExercises
import com.dvicentem.gymtracker.data.db.entity.RoutineEntity
import com.dvicentem.gymtracker.data.db.entity.RoutineExerciseEntity
import kotlinx.coroutines.flow.Flow
import java.text.Normalizer

data class RoutineExerciseInput(
    val exerciseId: Long,
    val targetWeightKg: Double,
    val targetReps: Int,
    val targetSets: Int
)

/** A routine from outside the app: its exercises have a name but no id yet. */
data class NewRoutineInput(val name: String, val exercises: List<NewRoutineExerciseInput>)

data class NewRoutineExerciseInput(
    val exerciseName: String,
    val targetWeightKg: Double,
    val targetReps: Int,
    val targetSets: Int
)

private val DIACRITICS = Regex("\\p{Mn}+")
private val WHITESPACE = Regex("\\s+")

/** Same key for names that differ only in case, accents or spacing ("Press  Militar", "press militar"). */
internal fun exerciseNameKey(name: String): String =
    Normalizer.normalize(name.trim(), Normalizer.Form.NFD)
        .replace(DIACRITICS, "")
        .replace(WHITESPACE, " ")
        .lowercase()

class RoutineRepository(private val routineDao: RoutineDao) {

    fun observeAll(): Flow<List<RoutineEntity>> = routineDao.observeAll()

    fun observeExercisesForRoutine(routineId: Long): Flow<List<RoutineExerciseDetail>> =
        routineDao.observeExercisesForRoutine(routineId)

    suspend fun getRoutineWithExercisesOnce(routineId: Long): RoutineWithExercises? =
        routineDao.getRoutineWithExercisesOnce(routineId)

    suspend fun saveRoutine(
        routineId: Long?,
        name: String,
        exercises: List<RoutineExerciseInput>
    ): Long {
        val existing = routineId?.let { routineDao.getRoutine(it) }
        val routine = RoutineEntity(
            id = routineId ?: 0,
            name = name,
            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        val routineExercises = exercises.mapIndexed { index, input ->
            RoutineExerciseEntity(
                routineId = routineId ?: 0,
                exerciseId = input.exerciseId,
                orderIndex = index,
                targetWeightKg = input.targetWeightKg,
                targetReps = input.targetReps,
                targetSets = input.targetSets
            )
        }
        return routineDao.saveRoutineWithExercises(routine, routineExercises)
    }

    /**
     * Saves the routines as new ones, even if another has the same name, and returns their ids in
     * order. Reuses the exercises that already exist. If anything fails, nothing is saved.
     */
    suspend fun importRoutines(routines: List<NewRoutineInput>): List<Long> {
        val now = System.currentTimeMillis()
        val rows = routines.mapIndexed { index, input ->
            ImportedRoutineRows(
                // The list shows the latest updated first, so this keeps the order they came in.
                routine = RoutineEntity(name = input.name, createdAt = now, updatedAt = now - index),
                exercises = input.exercises.mapIndexed { orderIndex, exercise ->
                    exercise.exerciseName.trim() to RoutineExerciseEntity(
                        routineId = 0,
                        exerciseId = 0,
                        orderIndex = orderIndex,
                        targetWeightKg = exercise.targetWeightKg,
                        targetReps = exercise.targetReps,
                        targetSets = exercise.targetSets
                    )
                }
            )
        }
        return routineDao.importRoutines(rows, ::exerciseNameKey)
    }

    suspend fun deleteRoutine(routineId: Long) = routineDao.deleteRoutine(routineId)

    suspend fun upsertSyncedRoutine(
        routineId: Long,
        name: String,
        exercises: List<RoutineExerciseInput>
    ) {
        val existing = routineDao.getRoutine(routineId)
        val routine = RoutineEntity(
            id = routineId,
            name = name,
            createdAt = existing?.createdAt ?: System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis(),
            syncedAt = System.currentTimeMillis()
        )
        val routineExercises = exercises.mapIndexed { index, input ->
            RoutineExerciseEntity(
                routineId = routineId,
                exerciseId = input.exerciseId,
                orderIndex = index,
                targetWeightKg = input.targetWeightKg,
                targetReps = input.targetReps,
                targetSets = input.targetSets
            )
        }
        routineDao.saveRoutineWithExercises(routine, routineExercises)
    }
}
