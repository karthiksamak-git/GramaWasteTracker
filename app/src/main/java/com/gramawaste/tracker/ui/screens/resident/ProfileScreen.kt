package com.gramawaste.tracker.ui.screens.resident

import android.app.Activity
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.gramawaste.tracker.R
import com.gramawaste.tracker.data.model.UserRole
import com.gramawaste.tracker.ui.theme.GramaWasteTrackerTheme
import com.gramawaste.tracker.utils.LocaleHelper
import com.gramawaste.tracker.utils.UserPreferencesStore
import com.gramawaste.tracker.viewmodel.AuthViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun ProfileScreen(
    modifier: Modifier = Modifier,
    authViewModel: AuthViewModel,
    onLogout: () -> Unit,
) {

    val state by authViewModel.state.collectAsState()
    val user = state.user

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = UserPreferencesStore(context)

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {

        Text(
            stringResource(R.string.profile_title),
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(Modifier.height(12.dp))

        if (user != null) {

            Text(
                user.displayName,
                style = MaterialTheme.typography.titleMedium
            )

            Spacer(Modifier.height(4.dp))

            Text(
                user.email,
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(Modifier.height(4.dp))

            val roleLabel = when (user.role) {
                UserRole.RESIDENT -> stringResource(R.string.role_resident)
                UserRole.DRIVER -> stringResource(R.string.role_driver)
                UserRole.ADMIN -> stringResource(R.string.role_admin)
            }

            Text(
                "${stringResource(R.string.role_label)}: $roleLabel",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Spacer(Modifier.height(16.dp))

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
                        R.string.generic_error,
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
                                R.string.generic_error,
                                Toast.LENGTH_SHORT
                            ).show()

                            return@addOnSuccessListener
                        }

                        authViewModel.saveHomeLocation(
                            loc.latitude,
                            loc.longitude
                        )

                        Toast.makeText(
                            context,
                            R.string.profile_home_saved,
                            Toast.LENGTH_SHORT
                        ).show()
                    }
            },
            modifier = Modifier.fillMaxWidth(),
        ) {

            Text(stringResource(R.string.profile_save_home))
        }

        Spacer(Modifier.height(8.dp))

        OutlinedButton(
            onClick = {

                scope.launch {

                    val next =
                        if (prefs.languageFlow.first() == "kn") {
                            "en"
                        } else {
                            "kn"
                        }

                    prefs.setLanguage(next)

                    LocaleHelper.applyAppLocale(next)

                    (context as? Activity)?.recreate()
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) {

            Text(stringResource(R.string.profile_language_toggle))
        }

        Spacer(Modifier.height(8.dp))

        OutlinedButton(
            onClick = {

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
private fun ProfileScreenPreview() {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
    ) {

        Text(
            stringResource(R.string.profile_title),
            style = MaterialTheme.typography.titleLarge
        )

        Spacer(Modifier.height(12.dp))

        Text(
            "Rama Kumar",
            style = MaterialTheme.typography.titleMedium
        )

        Spacer(Modifier.height(4.dp))

        Text(
            "rama@grama.test",
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(Modifier.height(4.dp))

        Text(
            "${stringResource(R.string.role_label)}: ${stringResource(R.string.role_resident)}",
            style = MaterialTheme.typography.bodyMedium,
        )

        Spacer(Modifier.height(16.dp))

        Button(
            onClick = {},
            modifier = Modifier.fillMaxWidth(),
            enabled = false
        ) {

            Text(stringResource(R.string.profile_save_home))
        }

        Spacer(Modifier.height(8.dp))

        OutlinedButton(
            onClick = {},
            modifier = Modifier.fillMaxWidth(),
            enabled = false
        ) {

            Text(stringResource(R.string.profile_language_toggle))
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
private fun ProfileScreenLightPreview() {

    GramaWasteTrackerTheme(darkTheme = false) {
        ProfileScreenPreview()
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun ProfileScreenDarkPreview() {

    GramaWasteTrackerTheme(darkTheme = true) {
        ProfileScreenPreview()
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    locale = "kn",
)
@Composable
private fun ProfileScreenKannadaPreview() {

    GramaWasteTrackerTheme(darkTheme = false) {
        ProfileScreenPreview()
    }
}