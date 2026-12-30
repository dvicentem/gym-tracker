package com.dvicentem.gymtracker.wear.navigation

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
import org.junit.Assert.assertNotNull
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
            composeRule.onNodeWithText("Finalizar").performClick()
            composeRule.waitUntilDoesNotExist(hasText("Finalizar"), TIMEOUT)
        }

        val sessions = runBlocking { app.sessionRepository.observeAll().first() }
        assertEquals(names.toSet(), sessions.map { it.routineNameSnapshot }.toSet())
        sessions.forEach { assertNotNull(it.finishedAt) }
    }

    private fun saveOnlyRoutine(name: String) = runBlocking {
        app.exerciseRepository.upsertSyncedExercise(id = 10L, name = "Squat")
        app.routineRepository.upsertSyncedRoutine(
            routineId = 1L,
            name = name,
            exercises = listOf(
                RoutineExerciseInput(exerciseId = 10L, targetWeightKg = 60.0, targetReps = 10, targetSets = 1)
            )
        )
    }

    private companion object {
        const val TIMEOUT = 5_000L
    }
}
