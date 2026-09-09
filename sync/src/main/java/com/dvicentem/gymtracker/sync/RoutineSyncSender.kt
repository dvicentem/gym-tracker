package com.dvicentem.gymtracker.sync

import android.content.Context
import android.net.Uri
import android.util.Log
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import kotlinx.coroutines.tasks.await

private const val TAG = "RoutineSyncSender"

class RoutineSyncSender(context: Context) {
    private val dataClient = Wearable.getDataClient(context.applicationContext)

    suspend fun pushRoutine(routine: RoutineSyncDto) {
        runCatching {
            val request = PutDataRequest.create(SyncPaths.routinePath(routine.routineId)).apply {
                data = SyncCodec.encodeRoutine(routine)
            }
            dataClient.putDataItem(request).await()
        }.onFailure { Log.w(TAG, "No se pudo enviar la rutina al reloj", it) }
    }

    suspend fun removeRoutine(routineId: Long) {
        runCatching {
            val uri = Uri.Builder()
                .scheme(PutDataRequest.WEAR_URI_SCHEME)
                .path(SyncPaths.routinePath(routineId))
                .build()
            dataClient.deleteDataItems(uri).await()
        }.onFailure { Log.w(TAG, "No se pudo eliminar la rutina en el reloj", it) }
    }
}
