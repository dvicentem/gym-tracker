package com.dvicentem.gymtracker.wear.ui.activeworkout

import com.dvicentem.gymtracker.data.db.dto.RoutineExerciseDetail
import com.dvicentem.gymtracker.data.db.dto.RoutineWithExercises
import com.dvicentem.gymtracker.data.repository.SessionRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ActiveWorkoutViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    private val routine = RoutineWithExercises(
        routineId = 1L,
        routineName = "Push day",
        exercises = listOf(
            RoutineExerciseDetail(
                routineExerciseId = 1L,
                exerciseId = 10L,
                exerciseName = "Squat",
                orderIndex = 0,
                targetWeightKg = 100.0,
                targetReps = 10,
                targetSets = 2
            ),
            RoutineExerciseDetail(
                routineExerciseId = 2L,
                exerciseId = 20L,
                exerciseName = "Bench Press",
                orderIndex = 1,
                targetWeightKg = 60.0,
                targetReps = 8,
                targetSets = 1
            )
        )
    )

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun newViewModel() =
        ActiveWorkoutViewModel(routine, SessionRepository(FakeSessionDao()))

    @Test
    fun `completing a set within an exercise advances the set index only`() = runTest(testDispatcher) {
        val viewModel = newViewModel()

        viewModel.completeSet()

        val state = viewModel.uiState.value
        assertEquals(0, state.exerciseIndex)
        assertEquals(1, state.setIndex)
        assertFalse(state.isFinished)
    }

    @Test
    fun `completing the last set of an exercise advances to the next exercise with reset targets`() = runTest(testDispatcher) {
        val viewModel = newViewModel()

        viewModel.completeSet()
        viewModel.completeSet()

        val state = viewModel.uiState.value
        assertEquals(1, state.exerciseIndex)
        assertEquals(0, state.setIndex)
        assertEquals("Bench Press", state.exerciseName)
        assertEquals(60.0, state.currentWeightKg, 0.0)
        assertEquals(8, state.currentReps)
        assertFalse(state.isFinished)
    }

    @Test
    fun `completing the last set of the last exercise finishes the session`() = runTest(testDispatcher) {
        val viewModel = newViewModel()

        viewModel.completeSet()
        viewModel.completeSet()
        viewModel.completeSet()

        val state = viewModel.uiState.value
        assertEquals(1, state.exerciseIndex)
        assertTrue(state.isFinished)
    }

    @Test
    fun `skipExercise advances to the next exercise`() = runTest(testDispatcher) {
        val viewModel = newViewModel()

        viewModel.skipExercise()

        val state = viewModel.uiState.value
        assertEquals(1, state.exerciseIndex)
        assertEquals("Bench Press", state.exerciseName)
    }

    @Test
    fun `previousExercise is a no-op on the first exercise`() = runTest(testDispatcher) {
        val viewModel = newViewModel()

        viewModel.previousExercise()

        val state = viewModel.uiState.value
        assertEquals(0, state.exerciseIndex)
        assertEquals("Squat", state.exerciseName)
    }

    @Test
    fun `previousExercise goes back and resets targets`() = runTest(testDispatcher) {
        val viewModel = newViewModel()
        viewModel.skipExercise()
        viewModel.adjustWeight(5.0)

        viewModel.previousExercise()

        val state = viewModel.uiState.value
        assertEquals(0, state.exerciseIndex)
        assertEquals(0, state.setIndex)
        assertEquals("Squat", state.exerciseName)
        assertEquals(100.0, state.currentWeightKg, 0.0)
        assertEquals(10, state.currentReps)
    }

    @Test
    fun `adjustWeight never goes below zero`() = runTest(testDispatcher) {
        val viewModel = newViewModel()

        viewModel.adjustWeight(-1000.0)

        assertEquals(0.0, viewModel.uiState.value.currentWeightKg, 0.0)
    }

    @Test
    fun `adjustReps never goes below zero`() = runTest(testDispatcher) {
        val viewModel = newViewModel()

        viewModel.adjustReps(-1000)

        assertEquals(0, viewModel.uiState.value.currentReps)
    }
}
