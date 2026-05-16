package com.gramawaste.tracker.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import com.gramawaste.tracker.R
import com.gramawaste.tracker.data.model.UserRole
import com.gramawaste.tracker.ui.theme.GramaWasteTrackerTheme
import com.gramawaste.tracker.viewmodel.AuthViewModel
import kotlinx.coroutines.delay

@Composable
fun SplashScreen(
    authViewModel: AuthViewModel,
    onNavigateLogin: () -> Unit,
    onNavigateResident: () -> Unit,
    onNavigateDriver: () -> Unit,
    onNavigateAdmin: () -> Unit,
) {
    LaunchedEffect(Unit) {
        delay(2_000)
        var waited = 0
        while (FirebaseAuth.getInstance().currentUser != null &&
            authViewModel.state.value.user == null &&
            authViewModel.state.value.loading &&
            waited < 8_000
        ) {
            delay(200)
            waited += 200
        }
        val user = authViewModel.state.value.user
        val role = user?.role
        when (role) {
            UserRole.RESIDENT -> onNavigateResident()
            UserRole.DRIVER -> onNavigateDriver()
            UserRole.ADMIN -> onNavigateAdmin()
            null -> onNavigateLogin()
        }
    }

    SplashScreenContent()
}

@Composable
private fun SplashScreenContent() {
    val appName = stringResource(R.string.app_name)
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                .padding(20.dp),
        ) {
            Image(
                painter = painterResource(R.drawable.ic_launcher_foreground),
                contentDescription = null,
                modifier = Modifier.height(72.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            text = appName,
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.splash_tagline_kannada),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 12.dp),
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun SplashScreenLightPreview() {
    GramaWasteTrackerTheme(darkTheme = false) {
        SplashScreenContent()
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun SplashScreenDarkPreview() {
    GramaWasteTrackerTheme(darkTheme = true) {
        SplashScreenContent()
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    locale = "kn",
)
@Composable
private fun SplashScreenKannadaPreview() {
    GramaWasteTrackerTheme(darkTheme = false) {
        SplashScreenContent()
    }
}
