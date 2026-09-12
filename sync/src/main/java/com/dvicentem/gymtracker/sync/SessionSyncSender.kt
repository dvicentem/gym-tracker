package com.dvicentem.gymtracker.sync

import android.content.Context
import android.util.Log
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.tasks.await

private const val TAG = "SessionSyncSender"

class SessionSyncSender(context: Context) {
    private val dataClient = Wearable.getDataClient(context.applicationContext)

    suspend fun sendSessionResult(result: SessionResultSyncDto) {
        runCatching {
            val request = PutDataRequest.create(SyncPaths.sessionResultPath(result.sessionId)).apply {
                data = SyncCodec.encodeSessionResult(result)
            }
            dataClient.putDataItem(request).await()
        }.onFailure { Log.w(TAG, "No se pudo guardar la sesión para sincronizar con el teléfono", it) }
    }
}
