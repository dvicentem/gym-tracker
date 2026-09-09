package com.dvicentem.gymtracker.wear.ui.activeworkout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dvicentem.gymtracker.data.db.dto.RoutineWithExercises
import com.dvicentem.gymtracker.data.repository.SessionRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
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
    private val sessionRepository: SessionRepository
) : ViewModel() {

    val sessionId: String = UUID.randomUUID().toString()

    private var exerciseIndex = 0
    private var setIndex = 0
    private var weightKg = routine.exercises.first().targetWeightKg
    private var reps = routine.exercises.first().targetReps

    private val _uiState = MutableStateFlow(buildState())
    val uiState: StateFlow<ActiveWorkoutUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            sessionRepository.startSession(
                sessionId = sessionId,
                routineId = routine.routineId,
                routineName = routine.routineName,
                originDevice = "watch"
            )
        }
    }

    fun completeSet() {
        val exercise = routine.exercises[exerciseIndex]
        val completedSetNumber = setIndex + 1
        val completedWeightKg = weightKg
        val completedReps = reps

        viewModelScope.launch {
            sessionRepository.recordSet(
                sessionId = sessionId,
                exerciseId = exercise.exerciseId,
                exerciseNameSnapshot = exercise.exerciseName,
                setNumber = completedSetNumber,
                actualWeightKg = completedWeightKg,
                actualReps = completedReps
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
        advanceToNextExercise()
    }

    fun previousExercise() {
        if (exerciseIndex > 0) {
            exerciseIndex--
            resetSetAndTargetsForCurrentExercise()
            _uiState.value = buildState()
        }
    }

    fun adjustWeight(deltaKg: Double) {
        weightKg = (weightKg + deltaKg).coerceAtLeast(0.0)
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
            _uiState.value = buildState(finished = true)
        }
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
