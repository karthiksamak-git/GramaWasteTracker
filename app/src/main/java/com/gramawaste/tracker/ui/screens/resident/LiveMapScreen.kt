package com.gramawaste.tracker.ui.screens.resident

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.gramawaste.tracker.R
import com.gramawaste.tracker.ui.theme.GramaWasteTrackerTheme
import com.gramawaste.tracker.utils.PermissionUtils
import com.gramawaste.tracker.utils.rememberTractorDescriptor
import com.gramawaste.tracker.viewmodel.MapViewModel

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun LiveMapScreen(modifier: Modifier = Modifier) {
    val mapViewModel: MapViewModel = viewModel()
    val state by mapViewModel.state.collectAsState()
    val context = LocalContext.current
    val locationPermissions = rememberMultiplePermissionsState(PermissionUtils.locationPermissions)
    val tractorIcon = rememberTractorDescriptor(R.drawable.ic_tractor)

    LaunchedEffect(Unit) {
        if (!locationPermissions.allPermissionsGranted) {
            locationPermissions.launchMultiplePermissionRequest()
        }
    }

    LaunchedEffect(locationPermissions.allPermissionsGranted) {
        if (locationPermissions.allPermissionsGranted) {
            mapViewModel.refreshDeviceLocation(context)
        }
    }

    val cameraPositionState = rememberCameraPositionState()

    LaunchedEffect(state.tractor?.lat, state.tractor?.lng, state.tractor?.status) {
        val t = state.tractor
        if (t != null && t.isOnline) {
            val latLng = LatLng(t.lat, t.lng)
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(latLng, 16f),
            )
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (!locationPermissions.allPermissionsGranted) {
            Text(
                text = stringResource(R.string.location_permission_rationale),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp),
            )
        } else {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
            ) {
                val t = state.tractor
                if (t != null && t.isOnline) {
                    key(t.updatedAt) {
                        Marker(
                            state = MarkerState(position = LatLng(t.lat, t.lng)),
                            title = context.getString(R.string.app_name),
                            icon = tractorIcon,
                        )
                    }
                }
            }
        }

        val tractor = state.tractor
        val distanceText = when {
            tractor == null || !tractor.isOnline -> stringResource(R.string.tractor_offline)
            state.distanceMeters == null -> stringResource(R.string.tractor_distance_unknown)
            else -> stringResource(R.string.tractor_distance_m, state.distanceMeters!!)
        }

        Card(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)),
        ) {
            Text(
                text = distanceText,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(12.dp),
            )
        }

        if (state.loading && state.tractor == null) {
            CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
        }
    }
}

@Composable
private fun LiveMapScreenPreview() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFE8F5E9)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🚛", fontSize = 48.sp)
            Text(
                "Live Map Preview",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "Run on device to see real map",
                fontSize = 14.sp,
                color = Color.Gray,
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun LiveMapScreenLightPreview() {
    GramaWasteTrackerTheme(darkTheme = false) {
        LiveMapScreenPreview()
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun LiveMapScreenDarkPreview() {
    GramaWasteTrackerTheme(darkTheme = true) {
        LiveMapScreenPreview()
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    locale = "kn",
)
@Composable
private fun LiveMapScreenKannadaPreview() {
    GramaWasteTrackerTheme(darkTheme = false) {
        LiveMapScreenPreview()
    }
}
