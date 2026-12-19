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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class DeleteState { Idle, Deleting, Deleted, Failed }

enum class SaveState { Idle, Saving, Saved, Failed }

// A loaded result can contain a missing plant if the record was removed.
data class PlantDetails(val plant: Plant?)

class PlantViewModel(private val repository: PlantRepository) : ViewModel() {
    // Null while Room loads, then an empty list or the saved plants.
    val plants: StateFlow<List<Plant>?> = repository.plants.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = null
    )

    val dashboard = repository.dashboard

    fun observeDetails(id: Long) = repository.observePlant(id).map { PlantDetails(it) }

    fun observeWaterings(plantId: Long) = repository.observeWaterings(plantId)

    private val _wateringState = MutableStateFlow(SaveState.Idle)
    val wateringState = _wateringState.asStateFlow()

    fun logWatering(plantId: Long) {
        if (_wateringState.value == SaveState.Saving) return
        _wateringState.value = SaveState.Saving
        viewModelScope.launch {
            _wateringState.value = try {
                repository.logWatering(plantId)
                SaveState.Idle
            } catch (error: SQLiteException) {
                SaveState.Failed
            }
        }
    }

    private val _deleteState = MutableStateFlow(DeleteState.Idle)
    val deleteState = _deleteState.asStateFlow()

    fun deletePlant(plant: Plant) {
        if (_deleteState.value == DeleteState.Deleting || _deleteState.value == DeleteState.Deleted) return
        _deleteState.value = DeleteState.Deleting
        viewModelScope.launch {
            _deleteState.value = try {
                if (repository.delete(plant)) DeleteState.Deleted else DeleteState.Failed
            } catch (error: SQLiteException) {
                DeleteState.Failed
            }
        }
    }

    private val _saveState = MutableStateFlow(SaveState.Idle)
    val saveState = _saveState.asStateFlow()

    fun savePlant(plant: Plant) {
        if (_saveState.value == SaveState.Saving || _saveState.value == SaveState.Saved) return
        _saveState.value = SaveState.Saving
        viewModelScope.launch {
            try {
                val saved = if (plant.id == 0L) {
                    repository.add(plant) > 0
                } else {
                    repository.update(plant)
                }
                _saveState.value = if (saved) SaveState.Saved else SaveState.Failed
            } catch (error: SQLiteException) {
                _saveState.value = SaveState.Failed
            }
        }
    }
}
