package com.example.myplantchecker

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.res.stringResource
import java.text.DateFormat
import java.util.Calendar
import java.util.Date
import kotlinx.coroutines.delay

private fun startOfDay(time: Long) = Calendar.getInstance().apply {
    timeInMillis = time
    set(Calendar.HOUR_OF_DAY, 0)
    set(Calendar.MINUTE, 0)
    set(Calendar.SECOND, 0)
    set(Calendar.MILLISECOND, 0)
}

@Composable
fun rememberToday() = produceState(initialValue = startOfDay(System.currentTimeMillis()).timeInMillis) {
    while (true) {
        val day = startOfDay(System.currentTimeMillis())
        value = day.timeInMillis
        day.add(Calendar.DAY_OF_YEAR, 1)
        delay((day.timeInMillis - System.currentTimeMillis()).coerceAtLeast(1L))
    }
}

fun nextWateringDay(lastWatered: Long, intervalDays: Int): Long {
    val day = startOfDay(lastWatered)
    day.add(Calendar.DAY_OF_YEAR, intervalDays)
    return day.timeInMillis
}

@Composable
fun WateringDate(due: Long, today: Long) {
    val date = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(due))
    val label = when {
        due < today -> R.string.watering_overdue
        due == today -> R.string.watering_today
        else -> R.string.next_watering
    }
    Text(
        text = stringResource(label, date),
        style = MaterialTheme.typography.titleMedium,
        color = if (due < today) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.primary
    )
}
