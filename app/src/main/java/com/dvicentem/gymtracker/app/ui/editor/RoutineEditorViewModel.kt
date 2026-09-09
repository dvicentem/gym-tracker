package com.dvicentem.gymtracker.app.ui.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dvicentem.gymtracker.data.repository.RoutineExerciseInput
import com.dvicentem.gymtracker.data.repository.RoutineRepository
import com.dvicentem.gymtracker.sync.RoutineExerciseSyncDto
import com.dvicentem.gymtracker.sync.RoutineSyncDto
import com.dvicentem.gymtracker.sync.RoutineSyncSender
import kotlinx.coroutines.launch

class RoutineEditorViewModel(
    private val routineId: Long?,
    private val routineRepository: RoutineRepository,
    private val routineSyncSender: RoutineSyncSender
) : ViewModel() {

    var name by mutableStateOf("")
        private set

    val exercises = mutableStateListOf<RoutineExerciseDraft>()

    var isLoading by mutableStateOf(routineId != null)
        private set

    init {
        routineId?.let { id ->
            viewModelScope.launch {
                val routine = routineRepository.getRoutineWithExercisesOnce(id)
                if (routine != null) {
                    name = routine.routineName
                    exercises.clear()
                    exercises.addAll(
                        routine.exercises.map {
                            RoutineExerciseDraft(
                                exerciseId = it.exerciseId,
                                exerciseName = it.exerciseName,
                                weightKg = it.targetWeightKg,
                                reps = it.targetReps,
                                sets = it.targetSets
                            )
                        }
                    )
                }
                isLoading = false
            }
        }
    }

    fun updateName(newName: String) {
        name = newName
    }

    fun addExercise(exerciseId: Long, exerciseName: String) {
        exercises.add(
            RoutineExerciseDraft(
                exerciseId = exerciseId,
                exerciseName = exerciseName,
                weightKg = 0.0,
                reps = 10,
                sets = 3
            )
        )
    }

    fun updateExercise(localId: String, weightKg: Double, reps: Int, sets: Int) {
        val index = exercises.indexOfFirst { it.localId == localId }
        if (index != -1) {
            exercises[index] = exercises[index].copy(weightKg = weightKg, reps = reps, sets = sets)
        }
    }

    fun removeExercise(localId: String) {
        exercises.removeAll { it.localId == localId }
    }

    fun moveExercise(localId: String, delta: Int) {
        val index = exercises.indexOfFirst { it.localId == localId }
        val newIndex = index + delta
        if (index == -1 || newIndex !in exercises.indices) return
        val item = exercises.removeAt(index)
        exercises.add(newIndex, item)
    }

    fun save(onSaved: (Long) -> Unit) {
        viewModelScope.launch {
            val savedId = routineRepository.saveRoutine(
                routineId = routineId,
                name = name,
                exercises = exercises.map {
                    RoutineExerciseInput(
                        exerciseId = it.exerciseId,
                        targetWeightKg = it.weightKg,
                        targetReps = it.reps,
                        targetSets = it.sets
                    )
                }
            )
            routineSyncSender.pushRoutine(
                RoutineSyncDto(
                    routineId = savedId,
                    name = name,
                    exercises = exercises.mapIndexed { index, draft ->
                        RoutineExerciseSyncDto(
                            exerciseId = draft.exerciseId,
                            exerciseName = draft.exerciseName,
                            orderIndex = index,
                            targetWeightKg = draft.weightKg,
                            targetReps = draft.reps,
                            targetSets = draft.sets
                        )
                    }
                )
            )
            onSaved(savedId)
        }
    }
}
