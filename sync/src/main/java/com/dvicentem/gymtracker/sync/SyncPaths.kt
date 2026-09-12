package com.dvicentem.gymtracker.sync

object SyncPaths {
    const val ROUTINE_PREFIX = "/routines/"
    const val SESSION_RESULT_PREFIX = "/session-results/"
    const val SESSION_ACK_PREFIX = "/session-acks/"

    fun routinePath(routineId: Long) = "$ROUTINE_PREFIX$routineId"

    fun routineIdFromPath(path: String): Long? =
        path.takeIf { it.startsWith(ROUTINE_PREFIX) }
            ?.removePrefix(ROUTINE_PREFIX)
            ?.toLongOrNull()

    fun sessionResultPath(sessionId: String) = "$SESSION_RESULT_PREFIX$sessionId"

    fun sessionAckPath(sessionId: String) = "$SESSION_ACK_PREFIX$sessionId"

    fun sessionIdFromAckPath(path: String): String? =
        path.takeIf { it.startsWith(SESSION_ACK_PREFIX) }?.removePrefix(SESSION_ACK_PREFIX)
}
