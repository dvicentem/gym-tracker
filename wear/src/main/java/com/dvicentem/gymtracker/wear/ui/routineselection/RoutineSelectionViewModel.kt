package com.dvicentem.gymtracker.wear.ui.routineselection

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dvicentem.gymtracker.data.db.entity.RoutineEntity
import com.dvicentem.gymtracker.data.repository.RoutineRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class RoutineSelectionViewModel(
    routineRepository: RoutineRepository
) : ViewModel() {

    val routines: StateFlow<List<RoutineEntity>> = routineRepository.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
}
