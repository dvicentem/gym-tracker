package com.dvicentem.gymtracker.app.sync

import android.net.Uri
import android.util.Log
import com.dvicentem.gymtracker.app.GymTrackerApplication
import com.dvicentem.gymtracker.data.db.entity.SessionSetLogEntity
import com.dvicentem.gymtracker.data.db.entity.WorkoutSessionEntity
import com.dvicentem.gymtracker.sync.SessionResultSyncDto
import com.dvicentem.gymtracker.sync.SyncCodec
import com.dvicentem.gymtracker.sync.SyncPaths
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await

private const val TAG = "SessionResultListener"

class SessionResultListenerService : WearableListenerService() {

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        for (event in dataEvents) {
            val path = event.dataItem.uri.path ?: continue
            if (!path.startsWith(SyncPaths.SESSION_RESULT_PREFIX)) continue
            if (event.type != DataEvent.TYPE_CHANGED) continue
            val dto = SyncCodec.decodeSessionResult(event.dataItem.data ?: continue)
            val uri = event.dataItem.uri

            runBlocking {
                applySession(dto)
                sendAck(dto.sessionId)
                deleteDataItem(uri)
            }
        }
    }

    private suspend fun applySession(dto: SessionResultSyncDto) {
        val app = applicationContext as GymTrackerApplication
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

    private suspend fun sendAck(sessionId: String) {
        runCatching {
            val request = PutDataRequest.create(SyncPaths.sessionAckPath(sessionId)).apply {
                data = ByteArray(0)
            }
            Wearable.getDataClient(applicationContext).putDataItem(request).await()
        }.onFailure { Log.w(TAG, "No se pudo confirmar al reloj que la sesión ya llegó", it) }
    }

    private suspend fun deleteDataItem(uri: Uri) {
        runCatching {
            Wearable.getDataClient(applicationContext).deleteDataItems(uri).await()
        }.onFailure { Log.w(TAG, "No se pudo borrar el respaldo de la sesión ya aplicada", it) }
    }
}
