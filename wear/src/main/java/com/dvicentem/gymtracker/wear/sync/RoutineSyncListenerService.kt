package com.dvicentem.gymtracker.wear.sync

import com.dvicentem.gymtracker.data.repository.RoutineExerciseInput
import com.dvicentem.gymtracker.sync.SyncCodec
import com.dvicentem.gymtracker.sync.SyncPaths
import com.dvicentem.gymtracker.wear.GymTrackerWearApplication
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.runBlocking

class RoutineSyncListenerService : WearableListenerService() {

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        val app = applicationContext as GymTrackerWearApplication

        runBlocking {
            for (event in dataEvents) {
                val path = event.dataItem.uri.path ?: continue
                val routineId = SyncPaths.routineIdFromPath(path) ?: continue

                when (event.type) {
                    DataEvent.TYPE_CHANGED -> {
                        val dto = SyncCodec.decodeRoutine(event.dataItem.data ?: continue)
                        dto.exercises.forEach { exercise ->
                            app.exerciseRepository.upsertSyncedExercise(
                                id = exercise.exerciseId,
                                name = exercise.exerciseName
                            )
                        }
                        app.routineRepository.upsertSyncedRoutine(
                            routineId = dto.routineId,
                            name = dto.name,
                            exercises = dto.exercises.map {
                                RoutineExerciseInput(
                                    exerciseId = it.exerciseId,
                                    targetWeightKg = it.targetWeightKg,
                                    targetReps = it.targetReps,
                                    targetSets = it.targetSets
                                )
                            }
                        )
                    }
                    DataEvent.TYPE_DELETED -> {
                        app.routineRepository.deleteRoutine(routineId)
                    }
                }
            }
        }
    }
}
