package com.example.myplantchecker

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.net.toUri
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.core.content.ContextCompat
import com.example.myplantchecker.data.photoDirectory
import java.io.File
import java.util.UUID

@Composable
fun CameraScreen(plantId: Long, onBack: () -> Unit) {
    val context = LocalContext.current
    fun hasPermission() = context.checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    var granted by remember { mutableStateOf(hasPermission()) }
    var saving by remember { mutableStateOf(false) }
    BackHandler(enabled = saving) { }
    var denied by rememberSaveable { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
        denied = !it
    }
    LifecycleResumeEffect(context) {
        granted = hasPermission()
        onPauseOrDispose { }
    }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, enabled = !saving) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back))
            }
            Text(stringResource(R.string.camera_preview), style = MaterialTheme.typography.titleLarge)
        }
        if (granted) {
            LivePreview(plantId, saving) { saving = it }
        } else {
            Text(stringResource(R.string.camera_explanation))
            Button(onClick = { permission.launch(Manifest.permission.CAMERA) }) {
                Text(stringResource(R.string.allow_camera))
            }
            if (denied) {
                TextButton(onClick = {
                    val uri = ("package:" + context.packageName).toUri()
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, uri))
                }) { Text(stringResource(R.string.camera_settings)) }
            }
        }
    }
}

@Composable
private fun ColumnScope.LivePreview(
    plantId: Long,
    saving: Boolean,
    onSaving: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val view = remember(context) {
        PreviewView(context).apply { implementationMode = PreviewView.ImplementationMode.COMPATIBLE }
    }
    val capture = remember(view) { ImageCapture.Builder().build() }
    var ready by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<Int?>(null) }
    var unavailable by remember { mutableStateOf(false) }
    DisposableEffect(owner, view) {
        ready = false
        val future = ProcessCameraProvider.getInstance(context)
        val preview = Preview.Builder().build()
        var provider: ProcessCameraProvider? = null
        var disposed = false
        future.addListener({
            if (!disposed) {
                try {
                    val camera = future.get()
                    val selector = if (camera.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                        CameraSelector.DEFAULT_BACK_CAMERA
                    } else {
                        CameraSelector.DEFAULT_FRONT_CAMERA
                    }
                    preview.surfaceProvider = view.surfaceProvider
                    camera.bindToLifecycle(owner, selector, preview, capture)
                    provider = camera
                    ready = true
                } catch (error: Exception) {
                    android.util.Log.e("PlantCamera", "Unable to start camera preview", error)
                    unavailable = true
                }
            }
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            disposed = true
            provider?.unbind(preview, capture)
        }
    }
    if (unavailable) {
        Text(stringResource(R.string.camera_unavailable))
    } else {
        AndroidView(factory = { view }, modifier = Modifier.fillMaxWidth().weight(1f))
        message?.let { Text(stringResource(it)) }
        Button(
            enabled = ready && !saving,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                message = null
                val directory = context.filesDir.photoDirectory(plantId)
                if (!directory.isDirectory && !directory.mkdirs()) {
                    message = R.string.photo_failed
                } else {
                    val file = File(directory, "${System.currentTimeMillis()}-${UUID.randomUUID()}.jpg")
                    capture.targetRotation = view.display.rotation
                    onSaving(true)
                    capture.takePicture(
                        ImageCapture.OutputFileOptions.Builder(file).build(),
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                onSaving(false)
                                message = R.string.photo_saved
                            }

                            override fun onError(error: ImageCaptureException) {
                                file.delete()
                                onSaving(false)
                                message = R.string.photo_failed
                            }
                        }
                    )
                }
            }
        ) {
            Text(stringResource(if (saving) R.string.saving else R.string.take_photo))
        }
    }
}
