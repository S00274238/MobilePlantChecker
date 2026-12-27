package com.example.myplantchecker

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.BackHandler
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myplantchecker.data.LightComparison
import kotlin.math.roundToInt

@Composable
fun LightCheckScreen(model: PlantViewModel, plantId: Long, onBack: () -> Unit) {
    val details by remember(model, plantId) { model.observeDetails(plantId) }
        .collectAsStateWithLifecycle(initialValue = null)
    val plant = details?.plant
    val state by model.saveState.collectAsStateWithLifecycle()
    val busy = state == SaveState.Saving || state == SaveState.Saved
    var spotA by rememberSaveable(plantId) { mutableStateOf<Int?>(null) }
    var spotB by rememberSaveable(plantId) { mutableStateOf<Int?>(null) }

    BackHandler(enabled = busy) { }
    LaunchedEffect(state) {
        if (state == SaveState.Saved) onBack()
    }

    val context = LocalContext.current
    var lux by remember { mutableStateOf<Int?>(null) }
    var unavailable by remember { mutableStateOf(false) }

    LifecycleResumeEffect(context) {
        val manager = context.getSystemService(SensorManager::class.java)
        val sensor = manager?.getDefaultSensor(Sensor.TYPE_LIGHT)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                lux = event.values[0].roundToInt()
            }

            override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
        }
        lux = null
        unavailable = sensor == null ||
            !manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
        onPauseOrDispose { manager?.unregisterListener(listener) }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, enabled = !busy) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back))
            }
            Text(stringResource(R.string.light_title), style = MaterialTheme.typography.titleLarge)
        }
        if (details == null) return@Column
        if (plant == null) {
            Text(stringResource(R.string.plant_missing))
        } else if (unavailable) {
            Text(stringResource(R.string.light_unavailable))
        } else {
            Text(stringResource(R.string.compare_light, plant.name), style = MaterialTheme.typography.titleMedium)
            val reading = lux
            AdaptiveSections(first = {
                Card(Modifier.fillMaxWidth()) {
                    Text(
                        text = if (reading == null) stringResource(R.string.light_waiting)
                            else stringResource(R.string.light_value, reading),
                        modifier = Modifier.align(Alignment.CenterHorizontally).padding(24.dp),
                        style = if (reading == null) MaterialTheme.typography.bodyLarge
                            else MaterialTheme.typography.displaySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(stringResource(R.string.light_hint))
            }, second = {
                val a = spotA
                val b = spotB
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SpotButton(Modifier.weight(1f), stringResource(R.string.record_a), a, reading != null && !busy) {
                        spotA = reading
                    }
                    SpotButton(Modifier.weight(1f), stringResource(R.string.record_b), b, reading != null && !busy) {
                        spotB = reading
                    }
                }
                if (a != null && b != null) {
                    LightResult(a, b)
                    Button(
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy,
                        onClick = {
                            val check = LightComparison(a, b, System.currentTimeMillis())
                            model.savePlant(plant.copy(lightCheck = check))
                        }
                    ) {
                        Text(stringResource(if (busy) R.string.saving else R.string.save_light))
                    }
                }
                if (state == SaveState.Failed) {
                    Text(stringResource(R.string.save_failed), color = MaterialTheme.colorScheme.error)
                }
            })
        }
    }
}

@Composable
private fun SpotButton(modifier: Modifier, label: String, value: Int?, enabled: Boolean, record: () -> Unit) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(if (value == null) stringResource(R.string.light_empty) else stringResource(R.string.light_value, value))
        Button(onClick = record, enabled = enabled, modifier = Modifier.fillMaxWidth()) { Text(label) }
    }
}

@Composable
fun LightResult(a: Int, b: Int) {
    val text = when {
        a > b -> stringResource(R.string.brighter_a, a - b)
        b > a -> stringResource(R.string.brighter_b, b - a)
        else -> stringResource(R.string.equal_light)
    }
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
}
