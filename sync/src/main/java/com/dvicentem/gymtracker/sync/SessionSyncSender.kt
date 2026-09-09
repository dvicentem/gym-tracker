package com.dvicentem.gymtracker.sync

import android.content.Context
import android.util.Log
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.tasks.await

private const val TAG = "SessionSyncSender"

class SessionSyncSender(context: Context) {
    private val messageClient = Wearable.getMessageClient(context.applicationContext)
    private val nodeClient = Wearable.getNodeClient(context.applicationContext)
    private val dataClient = Wearable.getDataClient(context.applicationContext)

    suspend fun sendSessionResult(result: SessionResultSyncDto) {
        val payload = SyncCodec.encodeSessionResult(result)

        runCatching {
            val nodes = nodeClient.connectedNodes.await()
            for (node in nodes) {
                messageClient.sendMessage(node.id, SyncPaths.SESSION_COMPLETE, payload).await()
            }
        }.onFailure { Log.w(TAG, "No se pudo enviar la sesión por mensaje", it) }

        runCatching {
            val request = PutDataRequest.create(SyncPaths.sessionResultPath(result.sessionId)).apply {
                data = payload
            }
            dataClient.putDataItem(request).await()
        }.onFailure { Log.w(TAG, "No se pudo guardar el respaldo de la sesión", it) }
    }
}
