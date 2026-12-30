package com.dvicentem.gymtracker.wear.navigation

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.dvicentem.gymtracker.data.repository.RoutineExerciseInput
import com.dvicentem.gymtracker.wear.GymTrackerWearApplication
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** Walks through whole workouts in the real navigation graph, with the app's own database. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w400dp-h1000dp") // Tall enough for ScalingLazyColumn to compose every item.
class WearNavHostTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val app get() = RuntimeEnvironment.getApplication() as GymTrackerWearApplication

    @Test
    fun `a workout can be finished whatever the routine is called`() {
        val names = listOf("Legs", "Pecho/Espalda", "", "¿Fuerza?", "100% #1")
        saveOnlyRoutine(names.first())
        composeRule.setContent { WearNavHost() }

        names.forEach { name ->
            saveOnlyRoutine(name)
            composeRule.waitUntilAtLeastOneExists(hasClickAction() and hasText(name), TIMEOUT)
            composeRule.onNode(hasClickAction()).performClick()

            composeRule.waitUntilAtLeastOneExists(hasText("Serie completada"), TIMEOUT)
            composeRule.onNodeWithText("Serie completada").performClick()

            composeRule.waitUntilAtLeastOneExists(hasText("Finalizar"), TIMEOUT)
            if (name.isNotEmpty()) composeRule.waitUntilAtLeastOneExists(hasText(name), TIMEOUT)
            // Finished without pressing "Finalizar", which only leaves the summary.
            composeRule.waitUntil(TIMEOUT) { savedSession(name)?.finishedAt != null }
            composeRule.onNodeWithText("Finalizar").performClick()
            composeRule.waitUntilDoesNotExist(hasText("Finalizar"), TIMEOUT)
        }

        names.forEach { name ->
            val session = runBlocking { app.sessionRepository.getSessionWithSetLogs(savedSession(name)!!.id)!! }
            assertEquals(1, session.setLogs.size)
        }
    }

    @Test
    fun `a workout interrupted by closing the app can be continued`() {
        saveOnlyRoutine("Interrupted", targetSets = 2)
        var isAppOpen by mutableStateOf(true)
        composeRule.setContent { if (isAppOpen) WearNavHost() }
        composeRule.waitUntilAtLeastOneExists(hasText("Interrupted"), TIMEOUT)
        composeRule.onNodeWithText("Interrupted").performClick()
        composeRule.waitUntilAtLeastOneExists(hasText("Serie completada"), TIMEOUT)
        composeRule.onNodeWithText("Serie completada").performClick()
        composeRule.waitUntilAtLeastOneExists(hasText("Serie 2/2"), TIMEOUT)

        isAppOpen = false
        composeRule.waitForIdle()
        isAppOpen = true

        composeRule.waitUntilAtLeastOneExists(hasText("Continuar"), TIMEOUT)
        composeRule.onNodeWithText("Continuar").performClick()
        composeRule.waitUntilAtLeastOneExists(hasText("Serie 2/2"), TIMEOUT)
        composeRule.onNodeWithText("Serie completada").performClick()
        composeRule.waitUntilAtLeastOneExists(hasText("Finalizar"), TIMEOUT)

        val session = runBlocking { app.sessionRepository.getSessionWithSetLogs(savedSession("Interrupted")!!.id)!! }
        assertEquals(listOf(1, 2), session.setLogs.map { it.setNumber })
    }

    private fun savedSession(routineName: String) = runBlocking {
        app.sessionRepository.observeAll().first().singleOrNull { it.routineNameSnapshot == routineName }
    }

    private fun saveOnlyRoutine(name: String, targetSets: Int = 1) = runBlocking {
        app.exerciseRepository.upsertSyncedExercise(id = 10L, name = "Squat")
        app.routineRepository.upsertSyncedRoutine(
            routineId = 1L,
            name = name,
            exercises = listOf(
                RoutineExerciseInput(exerciseId = 10L, targetWeightKg = 60.0, targetReps = 10, targetSets = targetSets)
            )
        )
    }

    private companion object {
        const val TIMEOUT = 5_000L
    }
}
