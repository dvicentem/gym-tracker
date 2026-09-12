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
    // Deterministic on (session, exercise, set number) so re-applying the same set — a resend, a
    // Data Layer redelivery, or the user redoing a set via previousExercise() — replaces the row
    // instead of creating a duplicate.
    @PrimaryKey val id: String = "$sessionId:$exerciseId:$setNumber"
)
