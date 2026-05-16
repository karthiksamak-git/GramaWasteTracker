package com.gramawaste.tracker.ui.screens.resident

import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Recycling
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.gramawaste.tracker.R
import com.gramawaste.tracker.ui.theme.GramaWasteTrackerTheme
import com.gramawaste.tracker.utils.PermissionUtils
import com.gramawaste.tracker.utils.ProximityScheduler
import com.gramawaste.tracker.viewmodel.AuthViewModel

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun ResidentHomeScreen(
    authViewModel: AuthViewModel,
    onLogout: () -> Unit,
) {
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(0) }

    val notifPerms = remember {
        buildList {
            addAll(PermissionUtils.locationPermissions)
            PermissionUtils.notificationPermission?.let { add(it) }
        }
    }
    val permissionState = rememberMultiplePermissionsState(notifPerms)

    LaunchedEffect(Unit) {
        ProximityScheduler.startChain(context.applicationContext)
        if (!permissionState.allPermissionsGranted) {
            permissionState.launchMultiplePermissionRequest()
        }
    }

    Scaffold(
        bottomBar = {
            ResidentHomeBottomBar(tab = tab, onTabChange = { tab = it })
        },
    ) { padding ->
        val modifier = Modifier.padding(padding)
        when (tab) {
            0 -> LiveMapScreen(modifier)
            1 -> BlackspotReportScreen(modifier, authViewModel)
            2 -> WasteGuideScreen(modifier)
            3 -> ProfileScreen(modifier, authViewModel, onLogout)
        }
    }
}

@Composable
private fun ResidentHomeBottomBar(
    tab: Int,
    onTabChange: (Int) -> Unit,
) {
    NavigationBar {
        NavigationBarItem(
            selected = tab == 0,
            onClick = { onTabChange(0) },
            icon = { Icon(Icons.Default.Map, contentDescription = null) },
            label = { Text(stringResource(R.string.tab_live_map)) },
        )
        NavigationBarItem(
            selected = tab == 1,
            onClick = { onTabChange(1) },
            icon = { Icon(Icons.Default.PhotoCamera, contentDescription = null) },
            label = { Text(stringResource(R.string.tab_blackspot)) },
        )
        NavigationBarItem(
            selected = tab == 2,
            onClick = { onTabChange(2) },
            icon = { Icon(Icons.Default.Recycling, contentDescription = null) },
            label = { Text(stringResource(R.string.tab_waste_guide)) },
        )
        NavigationBarItem(
            selected = tab == 3,
            onClick = { onTabChange(3) },
            icon = { Icon(Icons.Default.Person, contentDescription = null) },
            label = { Text(stringResource(R.string.tab_profile)) },
        )
    }
}

/** Static shell for @Preview (no ViewModel, no WorkManager, no permissions). */
@Composable
private fun ResidentHomeScreenPreviewShell() {
    var tab by remember { mutableIntStateOf(0) }
    Scaffold(
        bottomBar = { ResidentHomeBottomBar(tab = tab, onTabChange = { tab = it }) },
    ) { padding ->
        Box(
            Modifier
                .padding(padding)
                .fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = when (tab) {
                    0 -> "Live map (device)"
                    1 -> "Blackspot (device)"
                    2 -> "Waste guide (device)"
                    else -> "Profile (device)"
                },
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun ResidentHomeScreenLightPreview() {
    GramaWasteTrackerTheme(darkTheme = false) {
        ResidentHomeScreenPreviewShell()
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ResidentHomeScreenDarkPreview() {
    GramaWasteTrackerTheme(darkTheme = true) {
        ResidentHomeScreenPreviewShell()
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    locale = "kn",
)
@Composable
private fun ResidentHomeScreenKannadaPreview() {
    GramaWasteTrackerTheme(darkTheme = false) {
        ResidentHomeScreenPreviewShell()
    }
}
