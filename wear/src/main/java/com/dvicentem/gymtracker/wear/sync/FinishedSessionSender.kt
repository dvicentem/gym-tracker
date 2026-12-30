package com.dvicentem.gymtracker.wear.sync

import com.dvicentem.gymtracker.data.repository.SessionRepository
import com.dvicentem.gymtracker.data.repository.SessionWithSetLogs
import com.dvicentem.gymtracker.sync.SessionResultSyncDto
import kotlinx.coroutines.flow.first

/** Finishes sessions and gets them to the phone, however many attempts that takes. */
class FinishedSessionSender(
    private val sessionRepository: SessionRepository,
    private val send: suspend (SessionResultSyncDto) -> Unit
) {

    suspend fun finishAndSend(sessionId: String) {
        sessionRepository.finishSession(sessionId)?.let { send(it.toSyncDto()) }
    }

    /** Finishes a workout that was left halfway, at the time of its last set, and sends it. */
    suspend fun finishInterrupted(session: SessionWithSetLogs) {
        val finishedAt = session.setLogs.maxOf { it.completedAt }
        sessionRepository.finishSession(session.session.id, finishedAt)?.let { send(it.toSyncDto()) }
    }

    /**
     * Leaves at most one open session, the latest with any set done, for the user to decide what to do
     * with it. Older ones are finished and sent, and those without sets are deleted. Must not run while
     * a workout is on screen, because it would delete one that has no sets yet.
     */
    suspend fun tidyUpOpenSessions() {
        val (withSets, empty) = sessionRepository.observeOpenSessions().first().partition { it.setLogs.isNotEmpty() }
        empty.forEach { sessionRepository.deleteSession(it.session.id) }
        withSets.drop(1).forEach { finishInterrupted(it) }
    }

    /**
     * The phone's confirmation deletes a session from the watch, so any finished session that is still
     * here hasn't been confirmed. Sending it again is harmless if the phone already had it.
     */
    suspend fun resendUnconfirmed() {
        sessionRepository.getFinishedSessions().forEach { send(it.toSyncDto()) }
    }
}
