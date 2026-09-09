package com.dvicentem.gymtracker.sync

object SyncPaths {
    const val ROUTINE_PREFIX = "/routines/"
    const val SESSION_COMPLETE = "/session-complete"
    const val SESSION_RESULT_PREFIX = "/session-results/"

    fun routinePath(routineId: Long) = "$ROUTINE_PREFIX$routineId"

    fun routineIdFromPath(path: String): Long? =
        path.takeIf { it.startsWith(ROUTINE_PREFIX) }
            ?.removePrefix(ROUTINE_PREFIX)
            ?.toLongOrNull()

    fun sessionResultPath(sessionId: String) = "$SESSION_RESULT_PREFIX$sessionId"
}
