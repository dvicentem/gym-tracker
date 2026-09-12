package com.dvicentem.gymtracker.app.ui.history

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val STARTED_AT_FORMATTER =
    DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.forLanguageTag("es-ES"))

internal fun formatStartedAt(epochMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String =
    Instant.ofEpochMilli(epochMillis).atZone(zoneId).format(STARTED_AT_FORMATTER)

internal fun formatDuration(startedAt: Long, finishedAt: Long?): String {
    if (finishedAt == null) return "En curso"
    val totalMinutes = (finishedAt - startedAt).coerceAtLeast(0L) / 60_000
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return if (hours > 0) "$hours h $minutes min" else "$minutes min"
}
