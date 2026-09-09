package com.dvicentem.gymtracker.data.repository

import com.dvicentem.gymtracker.data.db.dao.RoutineDao
import com.dvicentem.gymtracker.data.db.dto.RoutineExerciseDetail
import com.dvicentem.gymtracker.data.db.dto.RoutineWithExercises
import com.dvicentem.gymtracker.data.db.entity.RoutineEntity
import com.dvicentem.gymtracker.data.db.entity.RoutineExerciseEntity
import kotlinx.coroutines.flow.Flow

data class RoutineExerciseInput(
    val exerciseId: Long,
    val targetWeightKg: Double,
    val targetReps: Int,
    val targetSets: Int
)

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
