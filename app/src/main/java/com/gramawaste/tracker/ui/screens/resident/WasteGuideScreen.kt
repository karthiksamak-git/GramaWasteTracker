package com.gramawaste.tracker.ui.screens.resident

import android.content.res.Configuration
import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.rememberAsyncImagePainter
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.PermissionStatus
import com.google.accompanist.permissions.rememberPermissionState
import com.gramawaste.tracker.R
import com.gramawaste.tracker.ui.theme.EarthBrown
import com.gramawaste.tracker.ui.theme.GramaWasteTrackerTheme
import com.gramawaste.tracker.ui.theme.HazardRed
import com.gramawaste.tracker.ui.theme.WetTeal
import com.gramawaste.tracker.utils.PermissionUtils
import com.gramawaste.tracker.viewmodel.WasteCategory
import com.gramawaste.tracker.viewmodel.WasteGuideViewModel
import java.io.File

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun WasteGuideScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val vm: WasteGuideViewModel = viewModel()
    val state by vm.state.collectAsStateWithLifecycle()

    val cameraPermission = rememberPermissionState(PermissionUtils.cameraPermission)
    val imageCapture = remember { ImageCapture.Builder().build() }
    var previewFile by remember { mutableStateOf<File?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        Text(stringResource(R.string.tab_waste_guide), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))

        if (cameraPermission.status !is PermissionStatus.Granted) {
            Button(onClick = { cameraPermission.launchPermissionRequest() }) {
                Text(stringResource(R.string.waste_guide_capture))
            }
            return
        }

        AndroidView(
            factory = { ctx ->
                PreviewView(ctx).also { previewView ->
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        runCatching {
                            val provider = cameraProviderFuture.get()
                            val preview = androidx.camera.core.Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }
                            provider.unbindAll()
                            provider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                imageCapture,
                            )
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        )

        Spacer(Modifier.height(8.dp))

        Button(
            onClick = {
                val file = File(context.cacheDir, "waste_${System.currentTimeMillis()}.jpg")
                val opts = ImageCapture.OutputFileOptions.Builder(file).build()
                imageCapture.takePicture(
                    opts,
                    ContextCompat.getMainExecutor(context),
                    object : ImageCapture.OnImageSavedCallback {
                        override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                            previewFile = file
                            val bmp = BitmapFactory.decodeFile(file.absolutePath)
                            if (bmp != null) {
                                vm.analyze(bmp, context)
                            } else {
                                Toast.makeText(context, R.string.generic_error, Toast.LENGTH_SHORT).show()
                            }
                        }

                        override fun onError(exc: ImageCaptureException) {
                            Toast.makeText(context, exc.message, Toast.LENGTH_SHORT).show()
                        }
                    },
                )
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !state.loading,
        ) {
            Text(stringResource(R.string.waste_guide_analyze))
        }

        if (state.loading) {
            Spacer(Modifier.height(8.dp))
            CircularProgressIndicator()
        }

        previewFile?.let { file ->
            Spacer(Modifier.height(8.dp))
            Image(
                painter = rememberAsyncImagePainter(file),
                contentDescription = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp),
                contentScale = ContentScale.Crop,
            )
        }

        state.category?.let { cat ->
            Spacer(Modifier.height(12.dp))
            val (label, color, iconRes) = when (cat) {
                WasteCategory.DRY -> Triple(
                    stringResource(R.string.waste_guide_result_dry),
                    EarthBrown,
                    R.drawable.ic_dry_waste,
                )
                WasteCategory.WET -> Triple(
                    stringResource(R.string.waste_guide_result_wet),
                    WetTeal,
                    R.drawable.ic_wet_waste,
                )
                WasteCategory.HAZARDOUS -> Triple(
                    stringResource(R.string.waste_guide_result_hazardous),
                    HazardRed,
                    null,
                )
                WasteCategory.UNKNOWN -> Triple(
                    stringResource(R.string.waste_guide_result_unknown),
                    MaterialTheme.colorScheme.secondary,
                    null,
                )
            }
            Card(
                colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.15f)),
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(label, style = MaterialTheme.typography.titleMedium, color = color)
                    when {
                        iconRes != null -> {
                            Image(
                                painter = painterResource(iconRes),
                                contentDescription = null,
                                modifier = Modifier
                                    .height(48.dp)
                                    .padding(top = 8.dp),
                            )
                        }
                        cat == WasteCategory.HAZARDOUS -> {
                            Icon(
                                Icons.Default.Warning,
                                contentDescription = null,
                                tint = HazardRed,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        }
                    }
                    state.instructions?.let {
                        Text(it, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }
        }

        state.error?.let {
            Spacer(Modifier.height(8.dp))
            Text(it, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun WasteGuideScreenPreview() {
    val dryLabel = stringResource(R.string.waste_guide_result_dry)
    val instructions = stringResource(R.string.waste_guide_instructions_dry)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {
        Text(stringResource(R.string.tab_waste_guide), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                "Camera preview placeholder",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        Spacer(Modifier.height(8.dp))
        Button(onClick = {}, enabled = false, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.waste_guide_analyze))
        }
        Spacer(Modifier.height(12.dp))
        Card(
            colors = CardDefaults.cardColors(containerColor = EarthBrown.copy(alpha = 0.15f)),
        ) {
            Column(Modifier.padding(12.dp)) {
                Text(dryLabel, style = MaterialTheme.typography.titleMedium, color = EarthBrown)
                Image(
                    painter = painterResource(R.drawable.ic_dry_waste),
                    contentDescription = null,
                    modifier = Modifier
                        .height(48.dp)
                        .padding(top = 8.dp),
                )
                Text(instructions, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun WasteGuideScreenLightPreview() {
    GramaWasteTrackerTheme(darkTheme = false) {
        WasteGuideScreenPreview()
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun WasteGuideScreenDarkPreview() {
    GramaWasteTrackerTheme(darkTheme = true) {
        WasteGuideScreenPreview()
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    locale = "kn",
)
@Composable
private fun WasteGuideScreenKannadaPreview() {
    GramaWasteTrackerTheme(darkTheme = false) {
        WasteGuideScreenPreview()
    }
}
