package com.dvicentem.gymtracker.wear.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.wear.compose.material.Text
import androidx.wear.compose.navigation.SwipeDismissableNavHost
import androidx.wear.compose.navigation.composable
import androidx.wear.compose.navigation.rememberSwipeDismissableNavController
import com.dvicentem.gymtracker.data.db.dto.RoutineWithExercises
import com.dvicentem.gymtracker.data.repository.SessionWithSetLogs
import com.dvicentem.gymtracker.wear.GymTrackerWearApplication
import com.dvicentem.gymtracker.wear.ui.activeworkout.ActiveWorkoutScreen
import com.dvicentem.gymtracker.wear.ui.routineselection.RoutineSelectionScreen
import com.dvicentem.gymtracker.wear.ui.summary.WorkoutSummaryScreen
import java.util.UUID

private const val ROUTE_ROUTINE_SELECTION = "routineSelection"
private const val ROUTE_ACTIVE_WORKOUT = "activeWorkout"
private const val ROUTE_WORKOUT_SUMMARY = "workoutSummary"
private const val ARG_ROUTINE_ID = "routineId"
private const val ARG_SESSION_ID = "sessionId"

@Composable
fun WearNavHost() {
    val navController = rememberSwipeDismissableNavController()
    val app = LocalContext.current.applicationContext as GymTrackerWearApplication

    SwipeDismissableNavHost(navController = navController, startDestination = ROUTE_ROUTINE_SELECTION) {
        composable(ROUTE_ROUTINE_SELECTION) {
            RoutineSelectionScreen(
                // The session id is part of the route, so that if the system closes the app during the
                // workout and restores this screen, it continues the same session.
                onRoutineClick = { routineId ->
                    navController.navigate("$ROUTE_ACTIVE_WORKOUT/$routineId/${UUID.randomUUID()}")
                },
                onContinueWorkout = { routineId, sessionId ->
                    navController.navigate("$ROUTE_ACTIVE_WORKOUT/$routineId/$sessionId")
                }
            )
        }
        composable("$ROUTE_ACTIVE_WORKOUT/{$ARG_ROUTINE_ID}/{$ARG_SESSION_ID}") { backStackEntry ->
            val routineId = backStackEntry.arguments?.getString(ARG_ROUTINE_ID)?.toLongOrNull()
            val sessionId = backStackEntry.arguments?.getString(ARG_SESSION_ID)
            if (routineId == null || sessionId == null) return@composable

            val workout by produceState<WorkoutToShow?>(initialValue = null, routineId, sessionId) {
                val startedSession = app.sessionRepository.getSessionWithSetLogs(sessionId)
                value = app.routineRepository.getRoutineWithExercisesOnce(routineId)
                    ?.let { WorkoutToShow(it, startedSession) }
            }
            val loadedWorkout = workout

            if (loadedWorkout == null) {
                LoadingMessage()
            } else {
                ActiveWorkoutScreen(
                    routine = loadedWorkout.routine,
                    sessionId = sessionId,
                    startedSession = loadedWorkout.startedSession,
                    onFinished = {
                        // Only ids in routes: a name can be empty or contain "/", "?", "#"...
                        navController.navigate("$ROUTE_WORKOUT_SUMMARY/$sessionId") {
                            popUpTo(ROUTE_ROUTINE_SELECTION)
                        }
                    }
                )
            }
        }
        composable("$ROUTE_WORKOUT_SUMMARY/{$ARG_SESSION_ID}") { backStackEntry ->
            val sessionId = backStackEntry.arguments?.getString(ARG_SESSION_ID) ?: ""
            WorkoutSummaryScreen(
                sessionId = sessionId,
                onFinish = { navController.popBackStack(ROUTE_ROUTINE_SELECTION, inclusive = false) }
            )
        }
    }
}

private data class WorkoutToShow(val routine: RoutineWithExercises, val startedSession: SessionWithSetLogs?)

@Composable
private fun LoadingMessage() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("Cargando...")
    }
}
