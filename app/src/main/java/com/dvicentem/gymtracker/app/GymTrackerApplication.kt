package com.dvicentem.gymtracker.app

import android.app.Application
import com.dvicentem.gymtracker.app.import.RoutineImporter
import com.dvicentem.gymtracker.data.db.GymDatabase
import com.dvicentem.gymtracker.data.repository.ExerciseRepository
import com.dvicentem.gymtracker.data.repository.RoutineRepository
import com.dvicentem.gymtracker.data.repository.SessionRepository
import com.dvicentem.gymtracker.sync.RoutineSyncSender

class GymTrackerApplication : Application() {

    lateinit var exerciseRepository: ExerciseRepository
        private set

    lateinit var routineRepository: RoutineRepository
        private set

    lateinit var sessionRepository: SessionRepository
        private set

    lateinit var routineSyncSender: RoutineSyncSender
        private set

    lateinit var routineImporter: RoutineImporter
        private set

    override fun onCreate() {
        super.onCreate()
        val database = GymDatabase.getInstance(this)
        exerciseRepository = ExerciseRepository(database.exerciseDao())
        routineRepository = RoutineRepository(database.routineDao())
        sessionRepository = SessionRepository(database.sessionDao())
        routineSyncSender = RoutineSyncSender(this)
        routineImporter = RoutineImporter(routineRepository, routineSyncSender::pushRoutine)
    }
}
