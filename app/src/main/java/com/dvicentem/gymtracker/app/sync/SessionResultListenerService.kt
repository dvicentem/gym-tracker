package com.dvicentem.gymtracker.app.sync

import android.net.Uri
import android.util.Log
import com.dvicentem.gymtracker.app.GymTrackerApplication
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
        app.sessionRepository.applySyncedSession(dto.toSession(), dto.toSetLogs())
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
