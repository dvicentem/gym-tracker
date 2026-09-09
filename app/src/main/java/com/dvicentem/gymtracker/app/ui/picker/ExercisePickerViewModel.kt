package com.dvicentem.gymtracker.app.ui.picker

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dvicentem.gymtracker.data.db.entity.ExerciseEntity
import com.dvicentem.gymtracker.data.repository.ExerciseRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ExercisePickerViewModel(
    private val exerciseRepository: ExerciseRepository
) : ViewModel() {

    private val query = MutableStateFlow("")

    val results: StateFlow<List<ExerciseEntity>> = query
        .flatMapLatest { q ->
            if (q.isBlank()) exerciseRepository.observeAll() else exerciseRepository.search(q)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun updateQuery(newQuery: String) {
        query.value = newQuery
    }

    fun createExercise(name: String, onCreated: (Long, String) -> Unit) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            val id = exerciseRepository.createExercise(trimmed, notes = null)
            onCreated(id, trimmed)
        }
    }
}
