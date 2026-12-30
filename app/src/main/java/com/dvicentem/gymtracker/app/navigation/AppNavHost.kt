package com.dvicentem.gymtracker.app.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.dvicentem.gymtracker.app.ui.editor.RoutineEditorScreen
import com.dvicentem.gymtracker.app.ui.history.SessionDetailScreen
import com.dvicentem.gymtracker.app.ui.history.SessionHistoryScreen
import com.dvicentem.gymtracker.app.ui.routineimport.RoutineImportScreen
import com.dvicentem.gymtracker.app.ui.routinelist.RoutineListScreen

private const val ROUTE_ROUTINE_LIST = "routineList"
private const val ROUTE_ROUTINE_EDITOR = "routineEditor"
private const val ROUTE_ROUTINE_IMPORT = "routineImport"
private const val ROUTE_SESSION_HISTORY = "sessionHistory"
private const val ROUTE_SESSION_DETAIL = "sessionDetail"
private const val ARG_ROUTINE_ID = "routineId"
private const val ARG_SESSION_ID = "sessionId"
private const val NO_ROUTINE_ID = -1L

@Composable
fun AppNavHost() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = ROUTE_ROUTINE_LIST) {
        composable(ROUTE_ROUTINE_LIST) {
            RoutineListScreen(
                onRoutineClick = { id -> navController.navigate("$ROUTE_ROUTINE_EDITOR/$id") },
                onCreateRoutine = { navController.navigate("$ROUTE_ROUTINE_EDITOR/$NO_ROUTINE_ID") },
                onImport = { navController.navigate(ROUTE_ROUTINE_IMPORT) },
                onOpenHistory = { navController.navigate(ROUTE_SESSION_HISTORY) }
            )
        }
        composable(ROUTE_ROUTINE_IMPORT) {
            RoutineImportScreen(
                onImported = { navController.popBackStack() },
                onBack = { navController.popBackStack() }
            )
        }
        composable(ROUTE_SESSION_HISTORY) {
            SessionHistoryScreen(
                onBack = { navController.popBackStack() },
                onSessionClick = { sessionId -> navController.navigate("$ROUTE_SESSION_DETAIL/$sessionId") }
            )
        }
        composable(
            route = "$ROUTE_SESSION_DETAIL/{$ARG_SESSION_ID}",
            arguments = listOf(navArgument(ARG_SESSION_ID) { type = NavType.StringType })
        ) { backStackEntry ->
            val sessionId = backStackEntry.arguments?.getString(ARG_SESSION_ID).orEmpty()
            SessionDetailScreen(sessionId = sessionId, onBack = { navController.popBackStack() })
        }
        composable(
            route = "$ROUTE_ROUTINE_EDITOR/{$ARG_ROUTINE_ID}",
            arguments = listOf(navArgument(ARG_ROUTINE_ID) { type = NavType.LongType })
        ) { backStackEntry ->
            val routineId = backStackEntry.arguments?.getLong(ARG_ROUTINE_ID) ?: NO_ROUTINE_ID
            RoutineEditorScreen(
                routineId = routineId.takeIf { it != NO_ROUTINE_ID },
                onSaved = { navController.popBackStack() },
                onBack = { navController.popBackStack() }
            )
        }
    }
}
