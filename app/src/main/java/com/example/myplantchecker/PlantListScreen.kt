package com.example.myplantchecker

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myplantchecker.data.PlantSummary

private enum class PlantFilter(val label: Int) {
    ALL(R.string.filter_all), DUE(R.string.filter_due), UPCOMING(R.string.filter_upcoming)
}

@Composable
fun PlantListScreen(
    model: PlantViewModel,
    onAdd: () -> Unit,
    onPlantSelected: (Long) -> Unit
) {
    val collection by model.dashboard.collectAsStateWithLifecycle(initialValue = null)
    var search by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf(PlantFilter.ALL) }
    // The filter controls disappear when the last plant is removed.
    LaunchedEffect(collection?.isEmpty()) {
        if (collection?.isEmpty() == true) {
            search = ""
            filter = PlantFilter.ALL
        }
    }

    val today by rememberToday()
    val query = search.trim()
    val matches = collection.orEmpty().filter { plant ->
        val found = query.isEmpty() || plant.name.contains(query, ignoreCase = true) ||
            plant.species.contains(query, ignoreCase = true) || plant.location.contains(query, ignoreCase = true)
        val due = plant.lastWatered?.let { nextWateringDay(it, plant.wateringIntervalDays) }
        found && when (filter) {
            PlantFilter.ALL -> true
            PlantFilter.DUE -> due != null && due <= today
            PlantFilter.UPCOMING -> due != null && due > today
        }
    }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(280.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.my_plants),
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.headlineMedium
                )
                Button(onClick = onAdd) {
                    Text(stringResource(R.string.add_plant))
                }
            }
        }
        if (!collection.isNullOrEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                AdaptiveSections(first = {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        label = { Text(stringResource(R.string.search_plants)) },
                        leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        trailingIcon = {
                            if (search.isNotEmpty()) {
                                IconButton(onClick = { search = "" }) {
                                    Icon(Icons.Outlined.Close, stringResource(R.string.clear_search))
                                }
                            }
                        }
                    )
                }, second = {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlantFilter.entries.forEach { option ->
                            FilterChip(
                                selected = filter == option,
                                onClick = { filter = option },
                                label = { Text(stringResource(option.label)) }
                            )
                        }
                    }
                })
            }
        }
        when {
            collection == null -> item(span = { GridItemSpan(maxLineSpan) }) { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            collection.isNullOrEmpty() -> item(span = { GridItemSpan(maxLineSpan) }) { Text(stringResource(R.string.no_plants)) }
            matches.isEmpty() -> item(span = { GridItemSpan(maxLineSpan) }) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(stringResource(R.string.no_matches))
                    TextButton(onClick = {
                        search = ""
                        filter = PlantFilter.ALL
                    }) { Text(stringResource(R.string.reset_filters)) }
                }
            }
            else -> items(matches, key = { it.id }) { plant ->
                PlantCard(plant) { onPlantSelected(plant.id) }
            }
        }
    }
}

@Composable
private fun PlantCard(plant: PlantSummary, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(plant.name, style = MaterialTheme.typography.titleLarge)
            val details = listOf(plant.species, plant.location).filter { it.isNotBlank() }
            if (details.isNotEmpty()) {
                Text(
                    text = details.joinToString(" · "),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Text(
                text = pluralStringResource(
                    R.plurals.watering_interval, plant.wateringIntervalDays, plant.wateringIntervalDays
                ),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}
