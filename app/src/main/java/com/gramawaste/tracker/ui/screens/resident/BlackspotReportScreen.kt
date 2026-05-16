package com.gramawaste.tracker.ui.screens.resident

import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.widget.Toast
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.rememberAsyncImagePainter
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.gramawaste.tracker.R
import com.gramawaste.tracker.ui.theme.GramaWasteTrackerTheme
import com.gramawaste.tracker.utils.PermissionUtils
import com.gramawaste.tracker.viewmodel.AuthViewModel
import com.gramawaste.tracker.viewmodel.BlackspotViewModel
import java.io.File

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun BlackspotReportScreen(
    modifier: Modifier = Modifier,
    authViewModel: AuthViewModel,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val blackspotVm: BlackspotViewModel = viewModel()
    val authState by authViewModel.state.collectAsStateWithLifecycle()
    val bsState by blackspotVm.state.collectAsStateWithLifecycle()

    val perms = buildList {
        add(PermissionUtils.cameraPermission)
        addAll(PermissionUtils.locationPermissions)
    }

    val permissionState = rememberMultiplePermissionsState(perms)

    var captureUri by remember { mutableStateOf<Uri?>(null) }
    var pendingLat by remember { mutableStateOf<Double?>(null) }
    var pendingLng by remember { mutableStateOf<Double?>(null) }

    val imageCapture = remember {
        ImageCapture.Builder().build()
    }

    LaunchedEffect(bsState.message) {
        val msg = bsState.message ?: return@LaunchedEffect

        Toast.makeText(
            context,
            msg,
            Toast.LENGTH_SHORT,
        ).show()

        blackspotVm.consumeMessage()

        if (!bsState.isError) {
            captureUri = null
        }
    }

    LaunchedEffect(Unit) {
        if (!permissionState.allPermissionsGranted) {
            permissionState.launchMultiplePermissionRequest()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {

        Text(
            stringResource(R.string.tab_blackspot),
            style = MaterialTheme.typography.titleLarge,
        )

        Spacer(Modifier.height(8.dp))

        if (!permissionState.allPermissionsGranted) {
            Text(stringResource(R.string.camera_permission_rationale))
            return
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
        ) {

            if (captureUri == null) {

                AndroidView(
                    factory = { ctx ->

                        PreviewView(ctx).also { previewView ->

                            val cameraProviderFuture =
                                ProcessCameraProvider.getInstance(ctx)

                            cameraProviderFuture.addListener({

                                runCatching {
                                    val provider = cameraProviderFuture.get()

                                    val preview =
                                        androidx.camera.core.Preview.Builder()
                                            .build()
                                            .also {
                                                it.setSurfaceProvider(
                                                    previewView.surfaceProvider
                                                )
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
                    modifier = Modifier.fillMaxSize(),
                )

            } else {

                Image(
                    painter = rememberAsyncImagePainter(captureUri),
                    contentDescription = stringResource(R.string.blackspot_preview),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )
            }

            if (bsState.submitting) {
                CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Button(
            onClick = {

                if (
                    ContextCompat.checkSelfPermission(
                        context,
                        android.Manifest.permission.ACCESS_FINE_LOCATION
                    ) != PackageManager.PERMISSION_GRANTED
                ) {

                    Toast.makeText(
                        context,
                        "Location permission not granted",
                        Toast.LENGTH_SHORT
                    ).show()

                    return@Button
                }

                val fused =
                    LocationServices.getFusedLocationProviderClient(context)

                val token = CancellationTokenSource()

                fused.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    token.token
                )
                    .addOnSuccessListener { loc ->

                        if (loc == null) {

                            Toast.makeText(
                                context,
                                "Unable to get location",
                                Toast.LENGTH_SHORT
                            ).show()

                            return@addOnSuccessListener
                        }

                        pendingLat = loc.latitude
                        pendingLng = loc.longitude

                        val file = File(
                            context.cacheDir,
                            "blackspot_${System.currentTimeMillis()}.jpg"
                        )

                        val opts =
                            ImageCapture.OutputFileOptions.Builder(file)
                                .build()

                        imageCapture.takePicture(
                            opts,
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageSavedCallback {

                                override fun onImageSaved(
                                    output: ImageCapture.OutputFileResults
                                ) {

                                    val uri = FileProvider.getUriForFile(
                                        context,
                                        "${context.packageName}.fileprovider",
                                        file,
                                    )

                                    captureUri = uri
                                }

                                override fun onError(
                                    exc: ImageCaptureException
                                ) {

                                    Toast.makeText(
                                        context,
                                        exc.message,
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            },
                        )
                    }
                    .addOnFailureListener {

                        Toast.makeText(
                            context,
                            "Failed to get location",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !bsState.submitting && captureUri == null,
        ) {

            Text(stringResource(R.string.blackspot_capture))
        }

        Spacer(Modifier.height(8.dp))

        Button(
            onClick = {

                val uri = captureUri ?: return@Button
                val uid = authState.user?.uid ?: return@Button
                val lat = pendingLat ?: return@Button
                val lng = pendingLng ?: return@Button

                blackspotVm.submitReport(
                    uri,
                    lat,
                    lng,
                    uid
                )
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = captureUri != null &&
                    !bsState.submitting &&
                    pendingLat != null,
        ) {

            Text(stringResource(R.string.blackspot_submit))
        }
    }
}

@Composable
private fun BlackspotReportScreenPreview() {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {

        Text(
            stringResource(R.string.tab_blackspot),
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(Modifier.height(8.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color(0xFFBDBDBD)),
            contentAlignment = Alignment.Center,
        ) {

            Text(
                "Camera preview placeholder",
                style = MaterialTheme.typography.bodyLarge,
            )
        }

        Spacer(Modifier.height(8.dp))

        Button(
            onClick = {},
            modifier = Modifier.fillMaxWidth(),
            enabled = false
        ) {
            Text(stringResource(R.string.blackspot_capture))
        }

        Spacer(Modifier.height(8.dp))

        Button(
            onClick = {},
            modifier = Modifier.fillMaxWidth(),
            enabled = false
        ) {
            Text(stringResource(R.string.blackspot_submit))
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun BlackspotReportScreenLightPreview() {

    GramaWasteTrackerTheme(darkTheme = false) {
        BlackspotReportScreenPreview()
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun BlackspotReportScreenDarkPreview() {

    GramaWasteTrackerTheme(darkTheme = true) {
        BlackspotReportScreenPreview()
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    locale = "kn",
)
@Composable
private fun BlackspotReportScreenKannadaPreview() {

    GramaWasteTrackerTheme(darkTheme = false) {
        BlackspotReportScreenPreview()
    }
}
