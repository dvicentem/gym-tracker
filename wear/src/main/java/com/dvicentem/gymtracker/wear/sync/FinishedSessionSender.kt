package com.dvicentem.gymtracker.wear.sync

import com.dvicentem.gymtracker.data.repository.SessionRepository
import com.dvicentem.gymtracker.sync.SessionResultSyncDto

/** Finishes sessions and gets them to the phone, however many attempts that takes. */
class FinishedSessionSender(
    private val sessionRepository: SessionRepository,
    private val send: suspend (SessionResultSyncDto) -> Unit
) {

    suspend fun finishAndSend(sessionId: String) {
        sessionRepository.finishSession(sessionId)?.let { send(it.toSyncDto()) }
    }

    /**
     * The phone's confirmation deletes a session from the watch, so any finished session that is still
     * here hasn't been confirmed. Sending it again is harmless if the phone already had it.
     */
    suspend fun resendUnconfirmed() {
        sessionRepository.getFinishedSessions().forEach { send(it.toSyncDto()) }
    }
}
