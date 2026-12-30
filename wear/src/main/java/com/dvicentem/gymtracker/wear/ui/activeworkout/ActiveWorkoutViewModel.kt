package com.dvicentem.gymtracker.wear.ui.activeworkout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dvicentem.gymtracker.data.db.dto.RoutineWithExercises
import com.dvicentem.gymtracker.data.repository.SessionRepository
import com.dvicentem.gymtracker.data.repository.SessionWithSetLogs
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

data class ActiveWorkoutUiState(
    val exerciseName: String,
    val exerciseIndex: Int,
    val exerciseCount: Int,
    val setIndex: Int,
    val setCount: Int,
    val currentWeightKg: Double,
    val currentReps: Int,
    val isFinished: Boolean = false
)

class ActiveWorkoutViewModel(
    private val routine: RoutineWithExercises,
    private val sessionRepository: SessionRepository,
    val sessionId: String = UUID.randomUUID().toString(),
    /** The session with [sessionId] if it was already started, to continue it instead of starting it. */
    startedSession: SessionWithSetLogs? = null
) : ViewModel() {

    private val startPosition = resumePosition(routine.exercises, startedSession?.setLogs.orEmpty())
    private var exerciseIndex = startPosition.exerciseIndex
    private var setIndex = startPosition.setIndex
    private var weightKg = startPosition.weightKg
    private var reps = startPosition.reps

    private val _uiState = MutableStateFlow(buildState())
    val uiState: StateFlow<ActiveWorkoutUiState> = _uiState.asStateFlow()

    private var lastWrite: Job? = null
    private var isFinishing = false

    init {
        if (startedSession == null) {
            write {
                sessionRepository.startSession(
                    sessionId = sessionId,
                    routineId = routine.routineId,
                    routineName = routine.routineName,
                    originDevice = "watch"
                )
            }
        }
        if (startPosition.isCompleted) finish()
    }

    fun completeSet() {
        if (isFinishing) return
        val exercise = routine.exercises[exerciseIndex]
        val completedExerciseIndex = exerciseIndex
        val completedSetNumber = setIndex + 1
        val completedWeightKg = weightKg
        val completedReps = reps

        write {
            sessionRepository.recordSet(
                sessionId = sessionId,
                exerciseId = exercise.exerciseId,
                exerciseNameSnapshot = exercise.exerciseName,
                setNumber = completedSetNumber,
                actualWeightKg = completedWeightKg,
                actualReps = completedReps,
                exerciseIndex = completedExerciseIndex
            )
        }

        if (setIndex < exercise.targetSets - 1) {
            setIndex++
            _uiState.value = buildState()
        } else {
            advanceToNextExercise()
        }
    }

    fun skipExercise() {
        if (isFinishing) return
        advanceToNextExercise()
    }

    fun previousExercise() {
        if (exerciseIndex > 0 && !isFinishing) {
            exerciseIndex--
            resetSetAndTargetsForCurrentExercise()
            _uiState.value = buildState()
        }
    }

    fun adjustWeight(increment: Boolean) {
        weightKg = computeNextWeightKg(weightKg, increment).coerceAtLeast(0.0)
        _uiState.value = buildState()
    }

    fun adjustReps(delta: Int) {
        reps = (reps + delta).coerceAtLeast(0)
        _uiState.value = buildState()
    }

    private fun advanceToNextExercise() {
        if (exerciseIndex < routine.exercises.size - 1) {
            exerciseIndex++
            resetSetAndTargetsForCurrentExercise()
            _uiState.value = buildState()
        } else {
            finish()
        }
    }

    /** The summary sends whatever sets are saved, so it must not open until all of them are. */
    private fun finish() {
        isFinishing = true
        viewModelScope.launch {
            lastWrite?.join()
            _uiState.value = buildState(finished = true)
        }
    }

    /** Runs database writes one by one, in order, and completes them even if the screen is closed. */
    private fun write(block: suspend () -> Unit) {
        val previousWrite = lastWrite
        lastWrite = viewModelScope.launch {
            withContext(NonCancellable) {
                previousWrite?.join()
                block()
            }
        }
    }

    private fun weightStepFor(weightKg: Double): Double = when {
        weightKg < 10.0 -> 1.0
        weightKg < 40.0 -> 2.5
        else -> 5.0
    }

    private fun roundToStep(value: Double, step: Double): Double =
        Math.round(value / step) * step

    private fun computeNextWeightKg(current: Double, increment: Boolean): Double {
        val step = weightStepFor(current)
        val stepped = roundToStep(if (increment) current + step else current - step, step)

        // If `stepped` isn't a clean value in the band it actually landed in (i.e. we
        // crossed a boundary and the old band's step doesn't fit the new band), redo
        // the step using the destination band's own step size instead.
        val destinationStep = weightStepFor(stepped)
        if (destinationStep == step || roundToStep(stepped, destinationStep) == stepped) {
            return stepped
        }
        return roundToStep(
            if (increment) current + destinationStep else current - destinationStep,
            destinationStep
        )
    }

    private fun resetSetAndTargetsForCurrentExercise() {
        setIndex = 0
        val exercise = routine.exercises[exerciseIndex]
        weightKg = exercise.targetWeightKg
        reps = exercise.targetReps
    }

    private fun buildState(finished: Boolean = false): ActiveWorkoutUiState {
        val exercise = routine.exercises[exerciseIndex]
        return ActiveWorkoutUiState(
            exerciseName = exercise.exerciseName,
            exerciseIndex = exerciseIndex,
            exerciseCount = routine.exercises.size,
            setIndex = setIndex,
            setCount = exercise.targetSets,
            currentWeightKg = weightKg,
            currentReps = reps,
            isFinished = finished
        )
    }
}
