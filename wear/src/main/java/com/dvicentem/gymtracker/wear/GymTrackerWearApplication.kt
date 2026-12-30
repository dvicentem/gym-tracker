package com.dvicentem.gymtracker.wear

import android.app.Application
import com.dvicentem.gymtracker.data.db.GymDatabase
import com.dvicentem.gymtracker.data.repository.ExerciseRepository
import com.dvicentem.gymtracker.data.repository.RoutineRepository
import com.dvicentem.gymtracker.data.repository.SessionRepository
import com.dvicentem.gymtracker.sync.SessionSyncSender
import com.dvicentem.gymtracker.wear.sync.FinishedSessionSender

class GymTrackerWearApplication : Application() {

    lateinit var routineRepository: RoutineRepository
        private set

    lateinit var exerciseRepository: ExerciseRepository
        private set

    lateinit var sessionRepository: SessionRepository
        private set

    lateinit var finishedSessionSender: FinishedSessionSender
        private set

    override fun onCreate() {
        super.onCreate()
        val database = GymDatabase.getInstance(this)
        routineRepository = RoutineRepository(database.routineDao())
        exerciseRepository = ExerciseRepository(database.exerciseDao())
        sessionRepository = SessionRepository(database.sessionDao())
        finishedSessionSender = FinishedSessionSender(sessionRepository, SessionSyncSender(this)::sendSessionResult)
    }
}
