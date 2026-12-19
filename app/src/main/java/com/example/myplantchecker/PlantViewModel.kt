package com.example.myplantchecker

import android.database.sqlite.SQLiteException
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.myplantchecker.data.Plant
import com.example.myplantchecker.data.PlantRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SaveState { Idle, Saving, Saved, Failed }

class PlantViewModel(private val repository: PlantRepository) : ViewModel() {
    // Null while Room loads, then an empty list or the saved plants.
    val plants: StateFlow<List<Plant>?> = repository.plants.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    private val _saveState = MutableStateFlow(SaveState.Idle)
    val saveState = _saveState.asStateFlow()

    fun addPlant(plant: Plant) {
        if (_saveState.value == SaveState.Saving || _saveState.value == SaveState.Saved) return
        _saveState.value = SaveState.Saving
        viewModelScope.launch {
            try {
                repository.add(plant)
                _saveState.value = SaveState.Saved
            } catch (error: SQLiteException) {
                _saveState.value = SaveState.Failed
            }
        }
    }
}
