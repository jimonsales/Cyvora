package com.cyvora.app.feature.settings

import android.Manifest
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cyvora.app.R
import com.cyvora.app.core.designsystem.AuthMessage
import com.cyvora.app.core.designsystem.PageTitle
import com.cyvora.app.core.designsystem.SectionRow
import com.cyvora.app.core.localization.AppLocale
import com.cyvora.app.core.localization.CyvoraText as Text
import com.cyvora.app.feature.authentication.AuthUiState

@Composable
fun SettingsScreen(
    darkTheme: Boolean,
    onDarkThemeChange: (Boolean) -> Unit,
    appLanguage: String,
    onAppLanguageChange: (String) -> Unit,
    onSignOut: () -> Unit,
    authState: AuthUiState,
    onUpdateProfile: (String, String) -> Unit,
    onUpdatePassword: (String, String) -> Unit,
    onAccountSettingsChanged: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val settings = state.settings
    val mfaEnrollment = state.mfaEnrollment
    val context = LocalContext.current
    var languageDialogOpen by rememberSaveable { mutableStateOf(false) }
    var firstName by rememberSaveable(state.firstName) { mutableStateOf(state.firstName) }
    var lastName by rememberSaveable(state.lastName) { mutableStateOf(state.lastName) }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    androidx.compose.runtime.LaunchedEffect(authState.notice) {
        if (authState.notice == "Profile updated.") viewModel.refresh()
    }
    androidx.compose.runtime.LaunchedEffect(state.mfaNotice) {
        if (state.mfaNotice?.startsWith("Authenticator verified.") == true) {
            onAccountSettingsChanged()
        }
    }
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            viewModel.setPushNotificationsEnabled(true)
        } else {
            viewModel.showPushPermissionDenied()
        }
    }
    val languageOptions = listOf(
        AppLocale.SYSTEM_DEFAULT to R.string.settings_system_default,
        AppLocale.ENGLISH to R.string.settings_language_english,
        AppLocale.FILIPINO to R.string.settings_language_filipino,
        AppLocale.CEBUANO to R.string.settings_language_cebuano,
    )
    LazyColumn(
        modifier = Modifier.padding(horizontal = 20.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item { PageTitle("Settings", "Control local appearance and backend-supported privacy preferences.") }
        item { SectionRow("Account") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = firstName,
                    onValueChange = { firstName = it },
                    label = { Text("First name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !authState.loading,
                )
                OutlinedTextField(
                    value = lastName,
                    onValueChange = { lastName = it },
                    label = { Text("Last name") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !authState.loading,
                )
                Button(
                    onClick = { onUpdateProfile(firstName, lastName) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !authState.loading,
                ) {
                    Text(if (authState.loading) "Saving..." else "Save name")
                }
                AuthMessage(authState.error, authState.notice)
            }
        }
        item { SectionRow("Password") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("New password") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !authState.loading,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
                OutlinedTextField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = { Text("Confirm new password") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !authState.loading,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                )
                Button(
                    onClick = { onUpdatePassword(password, confirmPassword) },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !authState.loading && password.isNotBlank() &&
                        confirmPassword.isNotBlank(),
                ) {
                    Text(if (authState.loading) "Updating..." else "Update password")
                }
            }
        }
        item { SectionRow("Multi-factor authentication") }
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        if (state.mfaEnabled) "Authenticator app enabled"
                        else "Add an authenticator app",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (state.mfaEnabled) {
                        Text(
                            "A verification code will be required when you sign in.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else if (mfaEnrollment != null) {
                        Text(
                            "Add a new account in your authenticator app using this setup key:",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        SelectionContainer {
                            Text(
                                mfaEnrollment.secret,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        OutlinedTextField(
                            value = state.mfaCode,
                            onValueChange = viewModel::updateMfaCode,
                            label = { Text("Six-digit authenticator code") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            enabled = !state.loading,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.NumberPassword,
                            ),
                        )
                        Button(
                            onClick = viewModel::verifyMfaEnrollment,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.loading && state.mfaCode.length == 6,
                        ) {
                            Text("Verify and enable MFA")
                        }
                        TextButton(
                            onClick = viewModel::cancelMfaEnrollment,
                            enabled = !state.loading,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("Cancel setup")
                        }
                    } else {
                        Text(
                            "Use an authenticator app to generate one-time sign-in codes.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = viewModel::beginMfaEnrollment,
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.loading && state.mfaSetupAvailable,
                        ) {
                            Text("Set up MFA")
                        }
                        if (!state.mfaSetupAvailable) {
                            Text(
                                "Authenticator setup requires a connected Supabase account.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    AuthMessage(state.mfaError, state.mfaNotice)
                }
            }
        }
        item { SectionRow("Appearance") }
        item {
            PreferenceRow(
                title = "Dark theme",
                description = "Choose a comfortable look for this device.",
                checked = darkTheme,
                enabled = true,
                onCheckedChange = onDarkThemeChange,
            )
        }
        item { SectionRow("Language") }
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text("App language", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Choose a language",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = { languageDialogOpen = true }) {
                        val selectedLabel = languageOptions.firstOrNull { it.first == appLanguage }?.second
                            ?: R.string.settings_system_default
                        Text(stringResource(selectedLabel))
                    }
                }
            }
        }
        if (settings != null) {
            item { SectionRow("Privacy and sharing") }
            item {
                PreferenceRow(
                    "Share protection status",
                    "Family visibility setting from your account.",
                    settings.shareProtectionStatus,
                    !state.loading,
                ) { viewModel.update("share_protection_status", it) }
            }
            item {
                PreferenceRow(
                    "Share scan results",
                    "Family visibility setting from your account.",
                    settings.shareScanResults,
                    !state.loading,
                ) { viewModel.update("share_scan_results", it) }
            }
            item {
                PreferenceRow(
                    "Share security alerts",
                    "Family visibility setting from your account.",
                    settings.shareSecurityAlerts,
                    !state.loading,
                ) { viewModel.update("share_security_alerts", it) }
            }
            item {
                PreferenceRow(
                    "Family activity notifications",
                    "Stored in your account preferences.",
                    settings.familyActivityNotifications,
                    !state.loading,
                ) { viewModel.update("family_activity_notifications", it) }
            }
            item {
                PreferenceRow(
                    "Push notifications",
                    "Receive security alerts and scan-completion notices on this device.",
                    settings.pushNotificationsEnabled,
                    !state.loading,
                ) { enabled ->
                    if (
                        enabled &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        notificationPermissionLauncher.launch(
                            Manifest.permission.POST_NOTIFICATIONS,
                        )
                    } else if (
                        enabled &&
                        !context.getSystemService(NotificationManager::class.java)
                            .areNotificationsEnabled()
                    ) {
                        viewModel.showPushPermissionDenied()
                    } else {
                        viewModel.setPushNotificationsEnabled(enabled)
                    }
                }
            }
        }
        item {
            AuthMessage(state.error, state.notice)
        }
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
            ) {
                TextButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth().padding(4.dp)) {
                    Text("Sign out", color = MaterialTheme.colorScheme.onErrorContainer)
                }
            }
        }
    }
    if (languageDialogOpen) {
        AlertDialog(
            onDismissRequest = { languageDialogOpen = false },
            title = { Text("Choose a language") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    languageOptions.forEach { (tag, labelResource) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    languageDialogOpen = false
                                    onAppLanguageChange(tag)
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(
                                selected = appLanguage == tag,
                                onClick = {
                                    languageDialogOpen = false
                                    onAppLanguageChange(tag)
                                },
                            )
                            Text(
                                stringResource(labelResource),
                                modifier = Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { languageDialogOpen = false }) {
                    Text("Close")
                }
            },
        )
    }
}

@Composable
private fun PreferenceRow(
    title: String,
    description: String,
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange, enabled = enabled)
        }
    }
}
