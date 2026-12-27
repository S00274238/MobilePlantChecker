package com.example.myplantchecker

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myplantchecker.data.Plant

@Composable
fun PlantFormScreen(model: PlantViewModel, plantId: Long? = null, onClose: () -> Unit) {
    if (plantId == null) {
        PlantForm(model, Plant(name = ""), onClose)
        return
    }

    val details by remember(model, plantId) { model.observeDetails(plantId) }
        .collectAsStateWithLifecycle(initialValue = null)
    val plant = details?.plant
    when {
        details == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
        plant == null -> Text(stringResource(R.string.plant_missing), Modifier.padding(20.dp))
        else -> PlantForm(model, plant, onClose)
    }
}

@Composable
private fun PlantForm(model: PlantViewModel, plant: Plant, onClose: () -> Unit) {
    val editing = plant.id != 0L
    var name by rememberSaveable { mutableStateOf(plant.name) }
    var species by rememberSaveable { mutableStateOf(plant.species) }
    var location by rememberSaveable { mutableStateOf(plant.location) }
    var interval by rememberSaveable { mutableStateOf(plant.wateringIntervalDays.toString()) }
    var notes by rememberSaveable { mutableStateOf(plant.notes) }
    var submitted by rememberSaveable { mutableStateOf(false) }
    val days = interval.toIntOrNull()
    val validInterval = days != null && days in 1..365
    val state by model.saveState.collectAsStateWithLifecycle()
    val busy = state == SaveState.Saving || state == SaveState.Saved

    BackHandler(enabled = busy) { }
    LaunchedEffect(state) {
        if (state == SaveState.Saved) onClose()
    }

    Column(
        modifier = Modifier.fillMaxSize().imePadding()
            .verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = stringResource(if (editing) R.string.edit_plant else R.string.add_plant),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )
        AdaptiveSections(first = {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.plant_name)) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
                singleLine = true,
                isError = submitted && name.isBlank(),
                supportingText = if (submitted && name.isBlank()) {
                    { Text(stringResource(R.string.name_required)) }
                } else null
            )
            OutlinedTextField(
                value = species,
                onValueChange = { species = it },
                label = { Text(stringResource(R.string.species)) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
                singleLine = true
            )
        }, second = {
            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text(stringResource(R.string.location)) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
                singleLine = true
            )
            OutlinedTextField(
                value = interval,
                onValueChange = { interval = it },
                label = { Text(stringResource(R.string.interval_days)) },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = submitted && !validInterval,
                supportingText = { Text(stringResource(R.string.interval_hint)) }
            )
        })
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text(stringResource(R.string.care_notes)) },
            modifier = Modifier.fillMaxWidth(),
            enabled = !busy,
            minLines = 2,
            maxLines = 5
        )
        if (state == SaveState.Failed) {
            Text(stringResource(R.string.save_failed), color = MaterialTheme.colorScheme.error)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(onClick = onClose, enabled = !busy, modifier = Modifier.weight(1f)) {
                Text(stringResource(R.string.cancel))
            }
            Button(
                enabled = !busy,
                modifier = Modifier.weight(1f),
                onClick = {
                    submitted = true
                    if (name.isNotBlank() && validInterval) {
                        model.savePlant(
                            plant.copy(
                                name = name,
                                species = species,
                                location = location,
                                wateringIntervalDays = days,
                                notes = notes
                            )
                        )
                    }
                }
            ) {
                Text(stringResource(when {
                    busy -> R.string.saving
                    editing -> R.string.save_changes
                    else -> R.string.save_plant
                }))
            }
        }
    }
}
