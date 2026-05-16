package com.gramawaste.tracker.ui.screens.admin

import android.content.res.Configuration
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.Marker as MapsMarker
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.gramawaste.tracker.R
import com.gramawaste.tracker.data.model.BlackspotReport
import com.gramawaste.tracker.ui.theme.GramaWasteTrackerTheme
import com.gramawaste.tracker.utils.GeocoderUtils
import com.gramawaste.tracker.viewmodel.AuthViewModel
import com.gramawaste.tracker.viewmodel.BlackspotViewModel
import java.text.DateFormat
import java.util.Date

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    authViewModel: AuthViewModel,
    onLogout: () -> Unit,
) {
    val vm: BlackspotViewModel = viewModel()
    val state by vm.state.collectAsState()
    var filter by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<BlackspotReport?>(null) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val cameraPositionState = rememberCameraPositionState()

    LaunchedEffect(filter) {
        vm.observeAdminReports(filter)
    }

    LaunchedEffect(state.reports) {
        val list = state.reports
        if (list.isEmpty()) return@LaunchedEffect
        runCatching {
            val builder = LatLngBounds.builder()
            list.forEach { builder.include(LatLng(it.lat, it.lng)) }
            val bounds = builder.build()
            cameraPositionState.animate(CameraUpdateFactory.newLatLngBounds(bounds, 120))
        }
    }

    Box(Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
        ) {
            state.reports.forEach { report ->
                key(report.id) {
                    Marker(
                        state = MarkerState(position = LatLng(report.lat, report.lng)),
                        title = report.status,
                        snippet = report.id,
                        onClick = { _: MapsMarker ->
                            selected = report
                            true
                        },
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(12.dp),
        ) {
            Text(
                stringResource(R.string.admin_reports_count, state.reports.size),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(
                    onClick = { filter = null },
                    label = { Text(stringResource(R.string.admin_filter_all)) },
                )
                AssistChip(
                    onClick = { filter = BlackspotReport.STATUS_PENDING },
                    label = { Text(stringResource(R.string.admin_filter_pending)) },
                )
                AssistChip(
                    onClick = { filter = BlackspotReport.STATUS_RESOLVED },
                    label = { Text(stringResource(R.string.admin_filter_resolved)) },
                )
            }
        }

        Button(
            onClick = {
                authViewModel.logout()
                onLogout()
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
        ) {
            Text(stringResource(R.string.profile_logout))
        }

        if (state.reportsLoading && state.reports.isEmpty()) {
            CircularProgressIndicator(Modifier.align(Alignment.Center))
        }
    }

    selected?.let { report ->
        ModalBottomSheet(
            onDismissRequest = { selected = null },
            sheetState = sheetState,
        ) {
            AdminReportSheet(
                report = report,
                onResolved = {
                    vm.markResolved(report.id)
                    selected = null
                },
                onClose = { selected = null },
            )
        }
    }
}

@Composable
private fun AdminReportSheet(
    report: BlackspotReport,
    onResolved: () -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    var address by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(report.id) {
        address = null
        address = GeocoderUtils.getAddressLine(context, report.lat, report.lng)
            .ifBlank { context.getString(R.string.admin_address_error) }
    }
    Column(Modifier.padding(16.dp)) {
        Text(stringResource(R.string.admin_report_detail), style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        AsyncImage(
            model = report.photoUrl,
            contentDescription = null,
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp),
            contentScale = ContentScale.Crop,
        )
        Spacer(Modifier.height(8.dp))
        val df = remember { DateFormat.getDateTimeInstance() }
        Text(df.format(Date(report.timestamp)), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            address ?: stringResource(R.string.admin_address_loading),
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(12.dp))
        if (report.status != BlackspotReport.STATUS_RESOLVED) {
            Button(
                onClick = onResolved,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(stringResource(R.string.admin_mark_resolved))
            }
        }
        Spacer(Modifier.height(8.dp))
        Button(onClick = onClose, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.action_close))
        }
    }
}

@Composable
private fun AdminDashboardScreenPreview() {
    val fakeReports = remember {
        listOf(
            BlackspotReport(
                id = "1",
                photoUrl = "",
                lat = 12.97,
                lng = 77.59,
                timestamp = System.currentTimeMillis(),
                status = BlackspotReport.STATUS_PENDING,
                userId = "u1",
            ),
            BlackspotReport(
                id = "2",
                photoUrl = "",
                lat = 12.98,
                lng = 77.60,
                timestamp = System.currentTimeMillis() - 86_400_000L,
                status = BlackspotReport.STATUS_RESOLVED,
                userId = "u2",
            ),
        )
    }
    Box(Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFE3F2FD)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("📍", style = MaterialTheme.typography.displaySmall)
                Text(
                    "Map + pins preview",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    "Run on device for live map",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray,
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(12.dp),
        ) {
            Text(
                stringResource(R.string.admin_reports_count, fakeReports.size),
                style = MaterialTheme.typography.titleMedium,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AssistChip(onClick = {}, label = { Text(stringResource(R.string.admin_filter_all)) })
                AssistChip(onClick = {}, label = { Text(stringResource(R.string.admin_filter_pending)) })
                AssistChip(onClick = {}, label = { Text(stringResource(R.string.admin_filter_resolved)) })
            }
            Spacer(Modifier.height(12.dp))
            fakeReports.forEach { r ->
                Text(
                    "• ${r.id} — ${r.status} (${r.lat}, ${r.lng})",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(vertical = 4.dp),
                )
            }
        }
        Button(
            onClick = {},
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp),
            enabled = false,
        ) {
            Text(stringResource(R.string.profile_logout))
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun AdminDashboardScreenLightPreview() {
    GramaWasteTrackerTheme(darkTheme = false) {
        AdminDashboardScreenPreview()
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun AdminDashboardScreenDarkPreview() {
    GramaWasteTrackerTheme(darkTheme = true) {
        AdminDashboardScreenPreview()
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    locale = "kn",
)
@Composable
private fun AdminDashboardScreenKannadaPreview() {
    GramaWasteTrackerTheme(darkTheme = false) {
        AdminDashboardScreenPreview()
    }
}
