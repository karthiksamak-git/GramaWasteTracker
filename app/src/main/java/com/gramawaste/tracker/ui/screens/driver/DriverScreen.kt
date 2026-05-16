package com.gramawaste.tracker.ui.screens.driver

import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.gramawaste.tracker.R
import com.gramawaste.tracker.ui.theme.GramaWasteTrackerTheme
import com.gramawaste.tracker.utils.PermissionUtils
import com.gramawaste.tracker.viewmodel.AuthViewModel
import com.gramawaste.tracker.viewmodel.DriverViewModel

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun DriverScreen(
    authViewModel: AuthViewModel,
    onLogout: () -> Unit,
) {

    val context = LocalContext.current

    val driverVm: DriverViewModel = viewModel()

    val state by driverVm.state.collectAsState()

    val perms = buildList {

        addAll(PermissionUtils.locationPermissions)

        PermissionUtils.notificationPermission?.let {
            add(it)
        }
    }

    val permissionState =
        rememberMultiplePermissionsState(perms)

    LaunchedEffect(Unit) {

        if (!permissionState.allPermissionsGranted) {

            permissionState.launchMultiplePermissionRequest()
        }
    }

    LaunchedEffect(
        permissionState.allPermissionsGranted,
        state.tracking
    ) {

        if (
            permissionState.allPermissionsGranted &&
            state.tracking
        ) {

            driverVm.refreshLocation(context)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {

        Text(
            stringResource(R.string.driver_title),
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(Modifier.height(16.dp))

        if (!permissionState.allPermissionsGranted) {

            Text(
                stringResource(
                    R.string.location_permission_rationale
                )
            )

            return
        }

        val trackingLabel =
            if (state.tracking) {

                stringResource(
                    R.string.driver_stop_tracking
                )

            } else {

                stringResource(
                    R.string.driver_start_tracking
                )
            }

        RowSwitch(
            label = trackingLabel,
            checked = state.tracking,
            onCheckedChange = {
                driverVm.setTracking(context, it)
            },
        )

        Spacer(Modifier.height(12.dp))

        Text(
            if (state.tracking)
                stringResource(R.string.driver_tracking_active)
            else
                stringResource(R.string.driver_tracking_inactive),

            style = MaterialTheme.typography.bodyMedium,
        )

        Spacer(Modifier.height(12.dp))

        val lat = state.lat
        val lng = state.lng

        if (lat != null && lng != null) {

            Text(
                stringResource(
                    R.string.driver_lat_lng,
                    lat,
                    lng
                ),
                style = MaterialTheme.typography.bodyLarge,
            )
        }

        state.error?.let {
            Spacer(Modifier.height(8.dp))
            Text(
                it,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = {
                driverVm.refreshLocation(context)
            },
            modifier = Modifier.fillMaxWidth(),
        ) {

            Text(stringResource(R.string.retry))
        }

        Spacer(Modifier.height(8.dp))

        OutlinedButton(
            onClick = {

                if (state.tracking) {

                    driverVm.setTracking(context, false)
                }

                authViewModel.logout()

                onLogout()
            },
            modifier = Modifier.fillMaxWidth(),
        ) {

            Text(stringResource(R.string.profile_logout))
        }
    }
}

@Composable
private fun RowSwitch(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {

        Text(
            label,
            modifier = Modifier.weight(1f)
        )

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
private fun DriverScreenPreview() {

    var tracking by remember {
        mutableStateOf(true)
    }

    val lat = 12.971598
    val lng = 77.594566

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {

        Text(
            stringResource(R.string.driver_title),
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(Modifier.height(16.dp))

        RowSwitch(
            label =
                if (tracking)
                    stringResource(R.string.driver_stop_tracking)
                else
                    stringResource(R.string.driver_start_tracking),

            checked = tracking,

            onCheckedChange = {
                tracking = it
            },
        )

        Spacer(Modifier.height(12.dp))

        Text(
            if (tracking)
                stringResource(R.string.driver_tracking_active)
            else
                stringResource(R.string.driver_tracking_inactive),

            style = MaterialTheme.typography.bodyMedium,
        )

        Spacer(Modifier.height(12.dp))

        Text(
            stringResource(
                R.string.driver_lat_lng,
                lat,
                lng
            ),
            style = MaterialTheme.typography.bodyLarge,
        )

        Spacer(Modifier.height(24.dp))

        Button(
            onClick = {},
            modifier = Modifier.fillMaxWidth(),
            enabled = false
        ) {

            Text(stringResource(R.string.retry))
        }

        Spacer(Modifier.height(8.dp))

        OutlinedButton(
            onClick = {},
            modifier = Modifier.fillMaxWidth(),
            enabled = false
        ) {

            Text(stringResource(R.string.profile_logout))
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun DriverScreenLightPreview() {

    GramaWasteTrackerTheme(darkTheme = false) {
        DriverScreenPreview()
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun DriverScreenDarkPreview() {

    GramaWasteTrackerTheme(darkTheme = true) {
        DriverScreenPreview()
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    locale = "kn",
)
@Composable
private fun DriverScreenKannadaPreview() {

    GramaWasteTrackerTheme(darkTheme = false) {
        DriverScreenPreview()
    }
}
