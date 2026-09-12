package com.dvicentem.gymtracker.wear.sync

import android.util.Log
import com.dvicentem.gymtracker.sync.SyncPaths
import com.dvicentem.gymtracker.wear.GymTrackerWearApplication
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.Wearable
import com.google.android.gms.wearable.WearableListenerService
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await

private const val TAG = "SessionAckListener"

class SessionAckListenerService : WearableListenerService() {

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        val app = applicationContext as GymTrackerWearApplication

        for (event in dataEvents) {
            if (event.type != DataEvent.TYPE_CHANGED) continue
            val path = event.dataItem.uri.path ?: continue
            val sessionId = SyncPaths.sessionIdFromAckPath(path) ?: continue
            val uri = event.dataItem.uri

            runBlocking {
                app.sessionRepository.deleteSession(sessionId)
                runCatching {
                    Wearable.getDataClient(applicationContext).deleteDataItems(uri).await()
                }.onFailure { Log.w(TAG, "No se pudo borrar la confirmación ya procesada", it) }
            }
        }
    }
}
