package com.example.myplantchecker

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.DateFormat
import java.util.Date

@Composable
fun PlantDetailsScreen(
    model: PlantViewModel,
    plantId: Long,
    onEdit: () -> Unit,
    onCamera: () -> Unit,
    onCheckLight: () -> Unit,
    onBack: () -> Unit
) {
    val details = remember(model, plantId) { model.observeDetails(plantId) }
        .collectAsStateWithLifecycle(initialValue = null).value
    val plant = details?.plant
    var selectedPhoto by rememberSaveable(plantId) { mutableStateOf<String?>(null) }
    var historyExpanded by rememberSaveable(plantId) { mutableStateOf(false) }
    var showConfirmation by rememberSaveable(plantId) { mutableStateOf(false) }
    val deleteState by model.deleteState.collectAsStateWithLifecycle()
    val busy = deleteState == DeleteState.Deleting || deleteState == DeleteState.Deleted

    BackHandler(enabled = busy) { }
    LaunchedEffect(deleteState) {
        if (deleteState == DeleteState.Deleted) onBack()
    }

    if (showConfirmation && plant != null) {
        AlertDialog(
            onDismissRequest = { showConfirmation = false },
            title = { Text(stringResource(R.string.delete_plant)) },
            text = { Text(stringResource(R.string.delete_confirmation, plant.name)) },
            confirmButton = {
                TextButton(onClick = {
                    showConfirmation = false
                    model.deletePlant(plant)
                }) {
                    Text(stringResource(R.string.delete_action), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmation = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, enabled = !busy) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back))
            }
            Text(stringResource(R.string.plant_details), style = MaterialTheme.typography.titleLarge)
        }
        when {
            details == null || busy -> LinearProgressIndicator(Modifier.fillMaxWidth())
            plant == null -> Text(stringResource(R.string.plant_missing))
            else -> {
                Text(
                    text = plant.name,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                AdaptiveSections(first = {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            DetailField(R.string.species, plant.species)
                            DetailField(R.string.location, plant.location)
                            DetailField(
                                R.string.watering_schedule,
                                pluralStringResource(
                                    R.plurals.watering_interval,
                                    plant.wateringIntervalDays,
                                    plant.wateringIntervalDays
                                )
                            )
                            DetailField(R.string.care_notes, plant.notes)
                        }
                    }
                }, second = {
                    WateringHistory(model, plantId, plant.wateringIntervalDays, historyExpanded) {
                        historyExpanded = !historyExpanded
                    }
                })
                AdaptiveSections(first = {
                    plant.lightCheck?.let { check ->
                        val date = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(stringResource(R.string.last_light_check, date.format(Date(check.measuredAt))))
                                Text(stringResource(R.string.light_spots, check.spotALux, check.spotBLux))
                                LightResult(check.spotALux, check.spotBLux)
                            }
                        }
                    }
                    Button(onClick = onCheckLight, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.check_light))
                    }
                }, second = {
                    GrowthGallery(plantId, selectedPhoto) { selectedPhoto = it }
                    Button(onClick = onCamera, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(R.string.open_camera))
                    }
                })
                Button(onClick = onEdit, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.edit_plant))
                }
                TextButton(onClick = { showConfirmation = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.delete_plant), color = MaterialTheme.colorScheme.error)
                }
                if (deleteState == DeleteState.Failed) {
                    Text(stringResource(R.string.delete_failed), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun WateringHistory(
    model: PlantViewModel,
    plantId: Long,
    intervalDays: Int,
    expanded: Boolean,
    onToggle: () -> Unit
) {
    val history by remember(model, plantId) { model.observeWaterings(plantId) }
        .collectAsStateWithLifecycle(initialValue = null)
    val state by model.wateringState.collectAsStateWithLifecycle()
    val dateFormat = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        history?.firstOrNull()?.let { latest ->
            WateringDate(nextWateringDay(latest.wateredAt, intervalDays), rememberToday().value)
        }
        Text(stringResource(R.string.watering_history), style = MaterialTheme.typography.titleMedium)
        Button(
            onClick = { model.logWatering(plantId) },
            enabled = state != SaveState.Saving,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(stringResource(R.string.log_watering))
        }
        if (state == SaveState.Failed) {
            Text(stringResource(R.string.watering_failed), color = MaterialTheme.colorScheme.error)
        }
        history?.let { entries ->
            if (entries.isEmpty()) Text(stringResource(R.string.no_waterings))
            val visible = if (expanded) entries else entries.take(3)
            visible.forEach { Text(dateFormat.format(Date(it.wateredAt))) }
            if (entries.size > 3) {
                TextButton(onClick = onToggle) {
                    Text(stringResource(if (expanded) R.string.show_less else R.string.show_all))
                }
            }
        }
    }
}

@Composable
private fun DetailField(@StringRes label: Int, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = stringResource(label),
            color = MaterialTheme.colorScheme.primary,
            style = MaterialTheme.typography.labelLarge
        )
        Text(value.ifBlank { stringResource(R.string.not_specified) })
    }
}
