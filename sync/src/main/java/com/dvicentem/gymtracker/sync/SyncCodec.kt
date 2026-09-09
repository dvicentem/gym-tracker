package com.dvicentem.gymtracker.sync

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

object SyncCodec {
    private val json = Json { ignoreUnknownKeys = true }

    fun encodeRoutine(routine: RoutineSyncDto): ByteArray =
        json.encodeToString(routine).encodeToByteArray()

    fun decodeRoutine(bytes: ByteArray): RoutineSyncDto =
        json.decodeFromString(bytes.decodeToString())

    fun encodeSessionResult(result: SessionResultSyncDto): ByteArray =
        json.encodeToString(result).encodeToByteArray()

    fun decodeSessionResult(bytes: ByteArray): SessionResultSyncDto =
        json.decodeFromString(bytes.decodeToString())
}
