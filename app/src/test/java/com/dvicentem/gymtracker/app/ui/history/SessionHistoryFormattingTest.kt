package com.dvicentem.gymtracker.app.ui.history

import org.junit.Assert.assertEquals
import org.junit.Test

class SessionHistoryFormattingTest {

    @Test
    fun `formatDuration shows in progress when finishedAt is null`() {
        assertEquals("En curso", formatDuration(startedAt = 0L, finishedAt = null))
    }

    @Test
    fun `formatDuration shows only minutes when under an hour`() {
        val startedAt = 0L
        val finishedAt = startedAt + 45 * 60_000
        assertEquals("45 min", formatDuration(startedAt, finishedAt))
    }

    @Test
    fun `formatDuration shows hours and minutes when exactly one hour`() {
        val startedAt = 0L
        val finishedAt = startedAt + 60 * 60_000
        assertEquals("1 h 0 min", formatDuration(startedAt, finishedAt))
    }

    @Test
    fun `formatDuration shows hours and minutes when over an hour`() {
        val startedAt = 0L
        val finishedAt = startedAt + 90 * 60_000
        assertEquals("1 h 30 min", formatDuration(startedAt, finishedAt))
    }
}
