package com.dvicentem.gymtracker.data.db

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.dvicentem.gymtracker.data.db.dao.ExerciseDao
import com.dvicentem.gymtracker.data.db.dao.RoutineDao
import com.dvicentem.gymtracker.data.db.dao.SessionDao
import com.dvicentem.gymtracker.data.db.entity.ExerciseEntity
import com.dvicentem.gymtracker.data.db.entity.RoutineEntity
import com.dvicentem.gymtracker.data.db.entity.RoutineExerciseEntity
import com.dvicentem.gymtracker.data.db.entity.SessionSetLogEntity
import com.dvicentem.gymtracker.data.db.entity.WorkoutSessionEntity

@Database(
    entities = [
        ExerciseEntity::class,
        RoutineEntity::class,
        RoutineExerciseEntity::class,
        WorkoutSessionEntity::class,
        SessionSetLogEntity::class
    ],
    version = 2,
    autoMigrations = [
        AutoMigration(from = 1, to = 2) // Adds session_set_logs.exerciseIndex
    ],
    exportSchema = true
)
abstract class GymDatabase : RoomDatabase() {

    abstract fun exerciseDao(): ExerciseDao
    abstract fun routineDao(): RoutineDao
    abstract fun sessionDao(): SessionDao

    companion object {
        private const val DATABASE_NAME = "gym-tracker.db"

        @Volatile
        private var instance: GymDatabase? = null

        fun getInstance(context: Context): GymDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    GymDatabase::class.java,
                    DATABASE_NAME
                ).build().also { instance = it }
            }
    }
}
