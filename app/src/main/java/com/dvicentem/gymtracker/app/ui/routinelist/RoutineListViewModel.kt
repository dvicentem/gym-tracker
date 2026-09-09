package com.dvicentem.gymtracker.app.ui.routinelist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dvicentem.gymtracker.data.db.entity.RoutineEntity
import com.dvicentem.gymtracker.data.repository.RoutineRepository
import com.dvicentem.gymtracker.sync.RoutineSyncSender
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class RoutineListViewModel(
    private val routineRepository: RoutineRepository,
    private val routineSyncSender: RoutineSyncSender
) : ViewModel() {

    val routines: StateFlow<List<RoutineEntity>> = routineRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun deleteRoutine(routineId: Long) {
        viewModelScope.launch {
            routineRepository.deleteRoutine(routineId)
            routineSyncSender.removeRoutine(routineId)
        }
    }
}
