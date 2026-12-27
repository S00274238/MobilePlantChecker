package com.example.myplantchecker

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.myplantchecker.data.PlantSummary
import com.example.myplantchecker.ui.theme.MyPlantCheckerTheme

@Composable
fun HomeScreen(plants: List<PlantSummary>?, onAdd: () -> Unit, onPlantSelected: (Long) -> Unit) {
    val today by rememberToday()
    LazyVerticalGrid(
        columns = GridCells.Adaptive(280.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Image(painterResource(R.drawable.ic_plant), null, Modifier.size(40.dp))
                Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.primary)
            }
        }
        if (plants == null) {
            item(span = { GridItemSpan(maxLineSpan) }) { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            return@LazyVerticalGrid
        }
        if (plants.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) { Text(stringResource(R.string.no_plants)) }
            item(span = { GridItemSpan(maxLineSpan) }) { Button(onClick = onAdd) { Text(stringResource(R.string.add_plant)) } }
            return@LazyVerticalGrid
        }

        val due = plants.mapNotNull { plant ->
            val last = plant.lastWatered ?: return@mapNotNull null
            val date = nextWateringDay(last, plant.wateringIntervalDays)
            if (date <= today) plant to date else null
        }.sortedBy { it.second }
        val overdue = due.count { it.second < today }
        val unlogged = plants.filter { it.lastWatered == null }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Statistic(stringResource(R.string.total_plants), plants.size)
                    Statistic(stringResource(R.string.due_today), due.size - overdue)
                    Statistic(stringResource(R.string.overdue), overdue)
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) { Text(stringResource(R.string.watering_list), style = MaterialTheme.typography.titleLarge) }
        if (due.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) { Text(stringResource(R.string.nothing_due)) }
        }
        items(due, key = { it.first.id }) { (plant, date) ->
            DashboardCard(plant, onPlantSelected) { WateringDate(date, today) }
        }
        if (unlogged.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) { Text(stringResource(R.string.first_watering), style = MaterialTheme.typography.titleLarge) }
            items(unlogged, key = { it.id }) { plant ->
                DashboardCard(plant, onPlantSelected) { Text(stringResource(R.string.no_waterings)) }
            }
        }
    }
}

@Composable
private fun Statistic(label: String, count: Int) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(count.toString(), style = MaterialTheme.typography.headlineMedium)
        Text(label, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun DashboardCard(plant: PlantSummary, onSelect: (Long) -> Unit, status: @Composable () -> Unit) {
    Card(onClick = { onSelect(plant.id) }, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(plant.name, style = MaterialTheme.typography.titleLarge)
            if (plant.location.isNotBlank()) Text(plant.location)
            status()
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun HomePreview() {
    MyPlantCheckerTheme {
        HomeScreen(listOf(PlantSummary(1, "Fern", "Boston fern", "Study", 7, null)), {}, {})
    }
}
