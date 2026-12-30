package com.dvicentem.gymtracker.app.import

import com.dvicentem.gymtracker.data.db.dto.RoutineWithExercises
import com.dvicentem.gymtracker.data.repository.NewRoutineExerciseInput
import com.dvicentem.gymtracker.data.repository.NewRoutineInput
import com.dvicentem.gymtracker.data.repository.RoutineRepository
import com.dvicentem.gymtracker.sync.RoutineExerciseSyncDto
import com.dvicentem.gymtracker.sync.RoutineSyncDto

/** Saves the routines read by [parseRoutineImport] and then sends each one to the watch. */
class RoutineImporter(
    private val routineRepository: RoutineRepository,
    private val pushRoutine: suspend (RoutineSyncDto) -> Unit
) {

    /** Returns the ids of the new routines. Throws, without sending anything, if they can't be saved. */
    suspend fun import(routines: List<ImportedRoutine>): List<Long> {
        val ids = routineRepository.importRoutines(routines.map { it.toInput() })
        // Read back from the database: the watch needs the exercise ids and names stored on the phone.
        ids.mapNotNull { routineRepository.getRoutineWithExercisesOnce(it) }
            .forEach { pushRoutine(it.toSyncDto()) }
        return ids
    }
}

private fun ImportedRoutine.toInput() = NewRoutineInput(
    name = name,
    exercises = exercises.map {
        NewRoutineExerciseInput(it.name, it.targetWeightKg, it.targetReps, it.targetSets)
    }
)

private fun RoutineWithExercises.toSyncDto() = RoutineSyncDto(
    routineId = routineId,
    name = routineName,
    exercises = exercises.map {
        RoutineExerciseSyncDto(
            exerciseId = it.exerciseId,
            exerciseName = it.exerciseName,
            orderIndex = it.orderIndex,
            targetWeightKg = it.targetWeightKg,
            targetReps = it.targetReps,
            targetSets = it.targetSets
        )
    }
)
