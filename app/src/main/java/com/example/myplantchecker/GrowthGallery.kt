package com.example.myplantchecker

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import coil.compose.SubcomposeAsyncImage
import com.example.myplantchecker.data.photoDirectory
import java.io.File
import java.text.DateFormat
import java.util.Date
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private fun File.captureTime() = name.substringBefore("-").toLongOrNull() ?: lastModified()

@Composable
fun GrowthGallery(plantId: Long) {
    val directory = LocalContext.current.filesDir.photoDirectory(plantId)
    val owner = LocalLifecycleOwner.current
    var photos by remember(plantId) { mutableStateOf<List<File>?>(null) }
    var selected by rememberSaveable(plantId) { mutableStateOf<String?>(null) }
    val date = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }
    val dateTime = remember { DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT) }

    LaunchedEffect(owner, directory) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            photos = withContext(Dispatchers.IO) {
                directory.listFiles().orEmpty()
                    .filter { it.isFile && it.extension.equals("jpg", ignoreCase = true) }
                    .sortedByDescending { it.captureTime() }
            }
        }
    }

    Text(stringResource(R.string.growth_photos), style = MaterialTheme.typography.titleMedium)
    val images = photos ?: return
    if (images.isEmpty()) {
        Text(stringResource(R.string.empty_gallery))
        return
    }
    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        items(images, key = { it.name }) { file ->
            val taken = Date(file.captureTime())
            Card(onClick = { selected = file.name }) {
                PlantPhoto(file, dateTime.format(taken), Modifier.size(124.dp), ContentScale.Crop)
                Text(date.format(taken), Modifier.padding(8.dp), style = MaterialTheme.typography.labelMedium)
            }
        }
    }

    val photo = images.find { it.name == selected } ?: return
    val timestamp = dateTime.format(Date(photo.captureTime()))
    Dialog(onDismissRequest = { selected = null }) {
        Surface(shape = MaterialTheme.shapes.large) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PlantPhoto(photo, timestamp, Modifier.fillMaxWidth().weight(1f, fill = false), ContentScale.Fit)
                Text(timestamp, Modifier.padding(8.dp))
                TextButton(onClick = { selected = null }) { Text(stringResource(R.string.close_photo)) }
            }
        }
    }
}

@Composable
private fun PlantPhoto(file: File, timestamp: String, modifier: Modifier, scale: ContentScale) {
    SubcomposeAsyncImage(
        model = file,
        contentDescription = stringResource(R.string.growth_photo, timestamp),
        modifier = modifier,
        contentScale = scale,
        error = { Text(stringResource(R.string.photo_unavailable)) }
    )
}
