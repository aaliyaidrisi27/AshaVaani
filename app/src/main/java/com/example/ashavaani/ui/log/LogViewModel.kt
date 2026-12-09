package com.example.ashavaani.ui.log

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ashavaani.data.CaseRepository
import com.example.ashavaani.domain.SavedCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class LogViewModel(repository: CaseRepository) : ViewModel() {

    val cases: StateFlow<List<SavedCase>> = repository.observeCases()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
}
