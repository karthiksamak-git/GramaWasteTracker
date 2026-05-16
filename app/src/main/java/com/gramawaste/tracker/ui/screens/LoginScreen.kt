package com.gramawaste.tracker.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.gramawaste.tracker.R
import com.gramawaste.tracker.data.model.UserRole
import com.gramawaste.tracker.ui.theme.GramaWasteTrackerTheme
import com.gramawaste.tracker.viewmodel.AuthViewModel

@Composable
fun LoginScreen(
    authViewModel: AuthViewModel,
    onLoggedIn: (UserRole) -> Unit,
) {
    val state by authViewModel.state.collectAsState()
    var isRegister by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf(UserRole.RESIDENT) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }
    var nameError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(state.user) {
        val u = state.user ?: return@LaunchedEffect
        onLoggedIn(u.role)
    }

    val context = LocalContext.current

    LoginScreenForm(
        isRegister = isRegister,
        email = email,
        password = password,
        name = name,
        role = role,
        emailError = emailError,
        passwordError = passwordError,
        nameError = nameError,
        loading = state.loading,
        errorMessage = state.errorMessage,
        onEmailChange = { email = it; emailError = null },
        onPasswordChange = { password = it; passwordError = null },
        onNameChange = { name = it; nameError = null },
        onRoleChange = { role = it },
        onSubmit = {
            var ok = true
            if (!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                emailError = context.getString(R.string.validation_email)
                ok = false
            }
            if (password.length < 6) {
                passwordError = context.getString(R.string.validation_password)
                ok = false
            }
            if (isRegister && name.isBlank()) {
                nameError = context.getString(R.string.validation_name)
                ok = false
            }
            if (ok) {
                if (isRegister) {
                    authViewModel.register(email, password, name, role)
                } else {
                    authViewModel.login(email, password)
                }
            }
        },
        onToggleRegister = {
            isRegister = !isRegister
            authViewModel.clearError()
        },
    )
}

@Composable
private fun LoginScreenForm(
    isRegister: Boolean,
    email: String,
    password: String,
    name: String,
    role: UserRole,
    emailError: String?,
    passwordError: String?,
    nameError: String?,
    loading: Boolean,
    errorMessage: String?,
    onEmailChange: (String) -> Unit,
    onPasswordChange: (String) -> Unit,
    onNameChange: (String) -> Unit,
    onRoleChange: (UserRole) -> Unit,
    onSubmit: () -> Unit,
    onToggleRegister: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = if (isRegister) stringResource(R.string.register_title) else stringResource(R.string.login_title),
            style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(Modifier.height(16.dp))
        OutlinedTextField(
            value = email,
            onValueChange = onEmailChange,
            label = { Text(stringResource(R.string.email_label)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
            isError = emailError != null,
            supportingText = { emailError?.let { Text(it) } },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = password,
            onValueChange = onPasswordChange,
            label = { Text(stringResource(R.string.password_label)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            isError = passwordError != null,
            supportingText = { passwordError?.let { Text(it) } },
            modifier = Modifier.fillMaxWidth(),
        )
        if (isRegister) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = name,
                onValueChange = onNameChange,
                label = { Text(stringResource(R.string.display_name_label)) },
                singleLine = true,
                isError = nameError != null,
                supportingText = { nameError?.let { Text(it) } },
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.role_label), style = MaterialTheme.typography.labelLarge)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 8.dp),
            ) {
                RoleChip(UserRole.RESIDENT, role, onRoleChange)
                RoleChip(UserRole.DRIVER, role, onRoleChange)
                RoleChip(UserRole.ADMIN, role, onRoleChange)
            }
        }
        Spacer(Modifier.height(16.dp))
        if (errorMessage != null) {
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(8.dp))
        }
        Button(
            onClick = onSubmit,
            modifier = Modifier.fillMaxWidth(),
            enabled = !loading,
        ) {
            if (loading) {
                CircularProgressIndicator(
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(22.dp),
                )
            } else {
                Text(
                    if (isRegister) stringResource(R.string.register_button)
                    else stringResource(R.string.login_button),
                )
            }
        }
        TextButton(
            onClick = onToggleRegister,
            modifier = Modifier.padding(top = 8.dp),
        ) {
            Text(
                if (isRegister) stringResource(R.string.toggle_login)
                else stringResource(R.string.toggle_register),
            )
        }
    }
}

@Composable
private fun RoleChip(
    value: UserRole,
    selected: UserRole,
    onSelect: (UserRole) -> Unit,
) {
    val label = when (value) {
        UserRole.RESIDENT -> stringResource(R.string.role_resident)
        UserRole.DRIVER -> stringResource(R.string.role_driver)
        UserRole.ADMIN -> stringResource(R.string.role_admin)
    }
    FilterChip(
        selected = selected == value,
        onClick = { onSelect(value) },
        label = { Text(label) },
    )
}

@Composable
private fun LoginScreenPreviewContent() {
    var isRegister by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("demo@grama.test") }
    var password by remember { mutableStateOf("secret12") }
    var name by remember { mutableStateOf("Demo User") }
    var role by remember { mutableStateOf(UserRole.RESIDENT) }
    LoginScreenForm(
        isRegister = isRegister,
        email = email,
        password = password,
        name = name,
        role = role,
        emailError = null,
        passwordError = null,
        nameError = null,
        loading = false,
        errorMessage = null,
        onEmailChange = { email = it },
        onPasswordChange = { password = it },
        onNameChange = { name = it },
        onRoleChange = { role = it },
        onSubmit = { },
        onToggleRegister = { isRegister = !isRegister },
    )
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun LoginScreenLightPreview() {
    GramaWasteTrackerTheme(darkTheme = false) {
        LoginScreenPreviewContent()
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES,
)
@Composable
private fun LoginScreenDarkPreview() {
    GramaWasteTrackerTheme(darkTheme = true) {
        LoginScreenPreviewContent()
    }
}

@Preview(
    showBackground = true,
    showSystemUi = true,
    locale = "kn",
)
@Composable
private fun LoginScreenKannadaPreview() {
    GramaWasteTrackerTheme(darkTheme = false) {
        LoginScreenPreviewContent()
    }
}
