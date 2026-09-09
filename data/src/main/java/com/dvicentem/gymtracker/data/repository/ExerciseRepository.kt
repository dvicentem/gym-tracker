package com.dvicentem.gymtracker.data.repository

import com.dvicentem.gymtracker.data.db.dao.ExerciseDao
import com.dvicentem.gymtracker.data.db.entity.ExerciseEntity
import kotlinx.coroutines.flow.Flow

class ExerciseRepository(private val exerciseDao: ExerciseDao) {

    fun observeAll(): Flow<List<ExerciseEntity>> = exerciseDao.observeAll()

    fun search(query: String): Flow<List<ExerciseEntity>> = exerciseDao.search(query)

    suspend fun createExercise(name: String, notes: String?): Long =
        exerciseDao.insert(ExerciseEntity(name = name, notes = notes))

    suspend fun upsertSyncedExercise(id: Long, name: String) =
        exerciseDao.upsert(ExerciseEntity(id = id, name = name))
}
