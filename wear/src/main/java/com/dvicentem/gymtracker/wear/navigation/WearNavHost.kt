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
import com.dvicentem.gymtracker.wear.GymTrackerWearApplication
import com.dvicentem.gymtracker.wear.ui.activeworkout.ActiveWorkoutScreen
import com.dvicentem.gymtracker.wear.ui.routineselection.RoutineSelectionScreen
import com.dvicentem.gymtracker.wear.ui.summary.WorkoutSummaryScreen

private const val ROUTE_ROUTINE_SELECTION = "routineSelection"
private const val ROUTE_ACTIVE_WORKOUT = "activeWorkout"
private const val ROUTE_WORKOUT_SUMMARY = "workoutSummary"
private const val ARG_ROUTINE_ID = "routineId"
private const val ARG_ROUTINE_NAME = "routineName"
private const val ARG_SESSION_ID = "sessionId"

@Composable
fun WearNavHost() {
    val navController = rememberSwipeDismissableNavController()
    val app = LocalContext.current.applicationContext as GymTrackerWearApplication

    SwipeDismissableNavHost(navController = navController, startDestination = ROUTE_ROUTINE_SELECTION) {
        composable(ROUTE_ROUTINE_SELECTION) {
            RoutineSelectionScreen(
                onRoutineClick = { routineId ->
                    navController.navigate("$ROUTE_ACTIVE_WORKOUT/$routineId")
                }
            )
        }
        composable("$ROUTE_ACTIVE_WORKOUT/{$ARG_ROUTINE_ID}") { backStackEntry ->
            val routineId = backStackEntry.arguments?.getString(ARG_ROUTINE_ID)?.toLongOrNull()
            if (routineId == null) return@composable

            val routine by produceState<RoutineWithExercises?>(initialValue = null, routineId) {
                value = app.routineRepository.getRoutineWithExercisesOnce(routineId)
            }
            val loadedRoutine = routine

            if (loadedRoutine == null) {
                LoadingMessage()
            } else {
                ActiveWorkoutScreen(
                    routine = loadedRoutine,
                    onFinished = { sessionId ->
                        navController.navigate(
                            "$ROUTE_WORKOUT_SUMMARY/${loadedRoutine.routineName}/$sessionId"
                        ) {
                            popUpTo(ROUTE_ROUTINE_SELECTION)
                        }
                    }
                )
            }
        }
        composable("$ROUTE_WORKOUT_SUMMARY/{$ARG_ROUTINE_NAME}/{$ARG_SESSION_ID}") { backStackEntry ->
            val routineName = backStackEntry.arguments?.getString(ARG_ROUTINE_NAME) ?: ""
            val sessionId = backStackEntry.arguments?.getString(ARG_SESSION_ID) ?: ""
            WorkoutSummaryScreen(
                routineName = routineName,
                sessionId = sessionId,
                onFinish = { navController.popBackStack(ROUTE_ROUTINE_SELECTION, inclusive = false) }
            )
        }
    }
}

@Composable
private fun LoadingMessage() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("Cargando...")
    }
}
