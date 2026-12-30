package com.dvicentem.gymtracker.wear.ui.activeworkout

import com.dvicentem.gymtracker.data.db.dto.RoutineExerciseDetail
import com.dvicentem.gymtracker.data.db.dto.RoutineWithExercises
import com.dvicentem.gymtracker.data.repository.SessionRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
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

    private fun newViewModel(routine: RoutineWithExercises = this.routine) =
        ActiveWorkoutViewModel(routine, SessionRepository(FakeSessionDao()))

    private fun singleExerciseRoutine(targetWeightKg: Double) = RoutineWithExercises(
        routineId = 1L,
        routineName = "Test",
        exercises = listOf(
            RoutineExerciseDetail(
                routineExerciseId = 1L,
                exerciseId = 10L,
                exerciseName = "Exercise",
                orderIndex = 0,
                targetWeightKg = targetWeightKg,
                targetReps = 10,
                targetSets = 1
            )
        )
    )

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
        assertFalse(viewModel.uiState.value.isFinished) // The last set isn't saved yet.
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(1, state.exerciseIndex)
        assertTrue(state.isFinished)
    }

    @Test
    fun `an exercise repeated in the routine keeps the sets of each repetition`() = runTest(testDispatcher) {
        val squat = singleExerciseRoutine(targetWeightKg = 100.0).exercises.single()
        val repeated = RoutineWithExercises(
            routineId = 1L,
            routineName = "Squats twice",
            exercises = listOf(squat, squat.copy(routineExerciseId = 2L, orderIndex = 1, targetWeightKg = 60.0))
        )
        val repository = SessionRepository(FakeSessionDao())
        val viewModel = ActiveWorkoutViewModel(repeated, repository)

        viewModel.completeSet()
        viewModel.completeSet()
        advanceUntilIdle()

        val setLogs = repository.getSessionWithSetLogs(viewModel.sessionId)!!.setLogs
        assertEquals(listOf(100.0, 60.0), setLogs.map { it.actualWeightKg })
    }

    @Test
    fun `redoing a set after going back replaces it`() = runTest(testDispatcher) {
        val repository = SessionRepository(FakeSessionDao())
        val viewModel = ActiveWorkoutViewModel(routine, repository)

        viewModel.completeSet()
        viewModel.skipExercise()
        viewModel.previousExercise()
        viewModel.adjustReps(-2)
        viewModel.completeSet()
        advanceUntilIdle()

        val setLogs = repository.getSessionWithSetLogs(viewModel.sessionId)!!.setLogs
        assertEquals(listOf(8), setLogs.map { it.actualReps })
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
        viewModel.adjustWeight(increment = true)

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

        repeat(50) { viewModel.adjustWeight(increment = false) }

        assertEquals(0.0, viewModel.uiState.value.currentWeightKg, 0.0)
    }

    @Test
    fun `adjustReps never goes below zero`() = runTest(testDispatcher) {
        val viewModel = newViewModel()

        viewModel.adjustReps(-1000)

        assertEquals(0, viewModel.uiState.value.currentReps)
    }

    @Test
    fun `adjustWeight steps by 1kg below 10kg`() = runTest(testDispatcher) {
        val viewModel = newViewModel(singleExerciseRoutine(5.0))

        viewModel.adjustWeight(increment = true)

        assertEquals(6.0, viewModel.uiState.value.currentWeightKg, 0.0)
    }

    @Test
    fun `adjustWeight steps down by 1kg below 10kg`() = runTest(testDispatcher) {
        val viewModel = newViewModel(singleExerciseRoutine(5.0))

        viewModel.adjustWeight(increment = false)

        assertEquals(4.0, viewModel.uiState.value.currentWeightKg, 0.0)
    }

    @Test
    fun `adjustWeight steps by 2_5kg between 10 and 40kg`() = runTest(testDispatcher) {
        val viewModel = newViewModel(singleExerciseRoutine(20.0))

        viewModel.adjustWeight(increment = true)

        assertEquals(22.5, viewModel.uiState.value.currentWeightKg, 0.0)
    }

    @Test
    fun `adjustWeight steps down by 2_5kg between 10 and 40kg`() = runTest(testDispatcher) {
        val viewModel = newViewModel(singleExerciseRoutine(20.0))

        viewModel.adjustWeight(increment = false)

        assertEquals(17.5, viewModel.uiState.value.currentWeightKg, 0.0)
    }

    @Test
    fun `adjustWeight steps by 5kg at 40kg and above`() = runTest(testDispatcher) {
        val viewModel = newViewModel(singleExerciseRoutine(50.0))

        viewModel.adjustWeight(increment = true)

        assertEquals(55.0, viewModel.uiState.value.currentWeightKg, 0.0)
    }

    @Test
    fun `adjustWeight steps down by 5kg at 40kg and above`() = runTest(testDispatcher) {
        val viewModel = newViewModel(singleExerciseRoutine(50.0))

        viewModel.adjustWeight(increment = false)

        assertEquals(45.0, viewModel.uiState.value.currentWeightKg, 0.0)
    }

    @Test
    fun `adjustWeight rounds an unaligned weight to the nearest step`() = runTest(testDispatcher) {
        val viewModel = newViewModel(singleExerciseRoutine(23.3))

        viewModel.adjustWeight(increment = true)

        assertEquals(25.0, viewModel.uiState.value.currentWeightKg, 0.0)
    }

    @Test
    fun `adjustWeight crossing up from 9kg lands cleanly on 10kg`() = runTest(testDispatcher) {
        val viewModel = newViewModel(singleExerciseRoutine(9.0))

        viewModel.adjustWeight(increment = true)

        assertEquals(10.0, viewModel.uiState.value.currentWeightKg, 0.0)
    }

    @Test
    fun `adjustWeight crossing down from 10kg drops to the nearest integer`() = runTest(testDispatcher) {
        val viewModel = newViewModel(singleExerciseRoutine(10.0))

        viewModel.adjustWeight(increment = false)

        assertEquals(9.0, viewModel.uiState.value.currentWeightKg, 0.0)
    }

    @Test
    fun `adjustWeight crossing up from 37_5kg lands cleanly on 40kg`() = runTest(testDispatcher) {
        val viewModel = newViewModel(singleExerciseRoutine(37.5))

        viewModel.adjustWeight(increment = true)

        assertEquals(40.0, viewModel.uiState.value.currentWeightKg, 0.0)
    }

    @Test
    fun `adjustWeight crossing down from 40kg lands cleanly on 35kg`() = runTest(testDispatcher) {
        val viewModel = newViewModel(singleExerciseRoutine(40.0))

        viewModel.adjustWeight(increment = false)

        assertEquals(35.0, viewModel.uiState.value.currentWeightKg, 0.0)
    }
}
