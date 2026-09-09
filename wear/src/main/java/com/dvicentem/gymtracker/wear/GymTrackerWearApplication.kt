package com.dvicentem.gymtracker.wear

import android.app.Application
import com.dvicentem.gymtracker.data.db.GymDatabase
import com.dvicentem.gymtracker.data.repository.ExerciseRepository
import com.dvicentem.gymtracker.data.repository.RoutineRepository
import com.dvicentem.gymtracker.data.repository.SessionRepository
import com.dvicentem.gymtracker.sync.SessionSyncSender

class GymTrackerWearApplication : Application() {

    lateinit var routineRepository: RoutineRepository
        private set

    lateinit var exerciseRepository: ExerciseRepository
        private set

    lateinit var sessionRepository: SessionRepository
        private set

    lateinit var sessionSyncSender: SessionSyncSender
        private set

    override fun onCreate() {
        super.onCreate()
        val database = GymDatabase.getInstance(this)
        routineRepository = RoutineRepository(database.routineDao())
        exerciseRepository = ExerciseRepository(database.exerciseDao())
        sessionRepository = SessionRepository(database.sessionDao())
        sessionSyncSender = SessionSyncSender(this)
    }
}
