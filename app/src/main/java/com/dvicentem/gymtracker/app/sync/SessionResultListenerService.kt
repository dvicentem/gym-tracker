package com.dvicentem.gymtracker.app.sync

import com.dvicentem.gymtracker.app.GymTrackerApplication
import com.dvicentem.gymtracker.data.db.entity.SessionSetLogEntity
import com.dvicentem.gymtracker.data.db.entity.WorkoutSessionEntity
import com.dvicentem.gymtracker.sync.SessionResultSyncDto
import com.dvicentem.gymtracker.sync.SyncCodec
import com.dvicentem.gymtracker.sync.SyncPaths
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.runBlocking

class SessionResultListenerService : WearableListenerService() {

    override fun onMessageReceived(messageEvent: MessageEvent) {
        if (messageEvent.path != SyncPaths.SESSION_COMPLETE) return
        applySession(SyncCodec.decodeSessionResult(messageEvent.data))
    }

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        for (event in dataEvents) {
            val path = event.dataItem.uri.path ?: continue
            if (!path.startsWith(SyncPaths.SESSION_RESULT_PREFIX)) continue
            if (event.type != DataEvent.TYPE_CHANGED) continue
            val dto = SyncCodec.decodeSessionResult(event.dataItem.data ?: continue)
            applySession(dto)
        }
    }

    private fun applySession(dto: SessionResultSyncDto) {
        val app = applicationContext as GymTrackerApplication
        runBlocking {
            app.sessionRepository.applySyncedSession(
                session = WorkoutSessionEntity(
                    id = dto.sessionId,
                    routineId = dto.routineId,
                    routineNameSnapshot = dto.routineName,
                    startedAt = dto.startedAtEpochMillis,
                    finishedAt = dto.finishedAtEpochMillis,
                    originDevice = "watch"
                ),
                setLogs = dto.setLogs.map {
                    SessionSetLogEntity(
                        sessionId = dto.sessionId,
                        exerciseId = it.exerciseId,
                        exerciseNameSnapshot = it.exerciseName,
                        setNumber = it.setNumber,
                        actualWeightKg = it.weightKg,
                        actualReps = it.reps,
                        completedAt = it.completedAtEpochMillis
                    )
                }
            )
        }
    }
}
