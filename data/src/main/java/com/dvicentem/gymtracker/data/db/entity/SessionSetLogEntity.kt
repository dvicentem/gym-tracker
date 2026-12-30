package com.dvicentem.gymtracker.data.db.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "session_set_logs",
    foreignKeys = [
        ForeignKey(
            entity = WorkoutSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId")]
)
data class SessionSetLogEntity(
    val sessionId: String,
    val exerciseId: Long,
    val exerciseNameSnapshot: String,
    val setNumber: Int,
    val actualWeightKg: Double,
    val actualReps: Int,
    val completedAt: Long,
    // Position of the exercise in the routine, which tells apart repetitions of the same exercise.
    // Null in sets recorded before schema version 2; those keep their original id format.
    val exerciseIndex: Int? = null,
    // Deterministic on (session, exercise position, exercise, set number) so re-applying the same set — a resend, a
    // Data Layer redelivery, or the user redoing a set via previousExercise() — replaces the row
    // instead of creating a duplicate.
    @PrimaryKey val id: String =
        listOfNotNull(sessionId, exerciseIndex, exerciseId, setNumber).joinToString(":")
)
