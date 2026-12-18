package com.cyvora.app.feature.authentication

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cyvora.app.BuildConfig
import com.cyvora.app.R
import com.cyvora.app.core.designsystem.AuthMessage
import com.cyvora.app.core.designsystem.CyvoraBrand
import com.cyvora.app.core.designsystem.FormField
import com.cyvora.app.core.designsystem.PageTitle
import com.cyvora.app.core.designsystem.PrimaryAction
import com.cyvora.app.core.designsystem.SecondaryAction
import com.cyvora.app.core.designsystem.SecretField
import com.cyvora.app.core.localization.CyvoraText as Text

@Composable
private fun AuthPage(content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 22.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            CyvoraBrand(Modifier.padding(top = 8.dp, bottom = 2.dp))
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.extraLarge,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp),
                    content = content,
                )
            }
            Text(
                "A little more clarity. A lot more confidence.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun LoginScreen(
    state: AuthUiState,
    onLogin: (String, String, Boolean) -> Unit,
    onForgotPassword: () -> Unit,
    onSignUp: () -> Unit,
    configured: Boolean,
) {
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var rememberSession by rememberSaveable { mutableStateOf(true) }

    AuthPage {
        PageTitle("Welcome back", "Sign in to keep your digital life protected.")
        if (!configured) {
            androidx.compose.material3.Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.small,
                color = MaterialTheme.colorScheme.errorContainer,
            ) {
                Text(
                    "Backend connection is not configured on this build.",
                    modifier = Modifier.padding(14.dp),
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
        FormField(
            value = email,
            onValueChange = { email = it },
            label = "Email address",
            singleLine = true,
        )
        SecretField(
            value = password,
            onValueChange = { password = it },
            label = "Password",
            visible = passwordVisible,
            onToggle = { passwordVisible = !passwordVisible },
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Checkbox(checked = rememberSession, onCheckedChange = { rememberSession = it })
            Text("Remember this device", style = MaterialTheme.typography.bodyMedium)
        }
        AuthMessage(state.error, state.notice)
        PrimaryAction(
            label = "Sign in",
            loading = state.loading,
            enabled = configured,
            onClick = { onLogin(email, password, rememberSession) },
        )
        SecondaryAction("Create an account", onSignUp)
        androidx.compose.foundation.layout.Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center,
        ) {
            androidx.compose.material3.TextButton(onClick = onForgotPassword) {
                Text("Forgot password?")
            }
        }
    }
}

@Composable
fun SignUpScreen(
    state: AuthUiState,
    onSignUp: (String, String, String, String, String, Boolean, Boolean) -> Unit,
    onLogin: () -> Unit,
) {
    var firstName by rememberSaveable { mutableStateOf("") }
    var lastName by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var termsAccepted by rememberSaveable { mutableStateOf(false) }
    var privacyAccepted by rememberSaveable { mutableStateOf(false) }
    val legalConfigured = BuildConfig.TERMS_URL.startsWith("https://") &&
        BuildConfig.TERMS_VERSION.isNotBlank() &&
        BuildConfig.PRIVACY_URL.startsWith("https://") &&
        BuildConfig.PRIVACY_VERSION.isNotBlank()
    val debugPolicyBypass = isDebugSignupPolicyBypassEnabled(
        debugBuild = BuildConfig.DEBUG,
        legalPoliciesConfigured = legalConfigured,
    )

    AuthPage {
        PageTitle("Create your account", "Secure your account with Cyvora.")
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FormField(firstName, { firstName = it }, "First name", Modifier.weight(1f))
            FormField(lastName, { lastName = it }, "Last name", Modifier.weight(1f))
        }
        FormField(
            value = email,
            onValueChange = { email = it },
            label = "Email address",
        )
        SecretField(
            value = password,
            onValueChange = { password = it },
            label = "Password",
            visible = passwordVisible,
            onToggle = { passwordVisible = !passwordVisible },
        )
        Text(
            "Use at least 12 characters and three of uppercase, lowercase, number, or symbol.",
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
        SecretField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            label = "Confirm password",
            visible = passwordVisible,
            onToggle = { passwordVisible = !passwordVisible },
        )
        if (legalConfigured) {
            LegalCheck(
                checked = termsAccepted,
                onCheckedChange = { termsAccepted = it },
                prefix = "I accept the ",
                link = "Terms of Service",
                url = BuildConfig.TERMS_URL,
            )
            LegalCheck(
                checked = privacyAccepted,
                onCheckedChange = { privacyAccepted = it },
                prefix = "I accept the ",
                link = "Privacy Policy",
                url = BuildConfig.PRIVACY_URL,
            )
        } else if (debugPolicyBypass) {
            Text(
                "DEBUG TEST MODE: Sign-up skips Terms and Privacy consent. Accounts are created in this build's configured Supabase project; do not use for production.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        } else {
            Text(
                "Signup is unavailable until the official policy URLs and versions are configured.",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
            )
        }
        AuthMessage(state.error, state.notice)
        PrimaryAction(
            label = "Create account",
            loading = state.loading,
            enabled = legalConfigured || debugPolicyBypass,
            onClick = {
                onSignUp(
                    firstName,
                    lastName,
                    email,
                    password,
                    confirmPassword,
                    termsAccepted,
                    privacyAccepted,
                )
            },
        )
        SecondaryAction("Already have an account? Sign in", onLogin)
    }
}

@Composable
private fun LegalCheck(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    prefix: String,
    link: String,
    url: String,
) {
    val uriHandler = LocalUriHandler.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(prefix, style = MaterialTheme.typography.bodySmall)
            Text(
                link,
                modifier = Modifier.clickable(enabled = url.startsWith("https://")) {
                    uriHandler.openUri(url)
                },
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
fun ForgotPasswordScreen(
    state: AuthUiState,
    onSubmit: (String) -> Unit,
    onBack: () -> Unit,
) {
    var email by rememberSaveable { mutableStateOf("") }
    AuthPage {
        PageTitle("Reset your password", "We’ll send recovery instructions to your email.")
        FormField(
            email,
            { email = it },
            "Email address",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
        )
        AuthMessage(state.error, state.notice)
        PrimaryAction("Send recovery email", state.loading, { onSubmit(email) })
        SecondaryAction("Back to sign in", onBack)
    }
}

@Composable
fun MfaScreen(
    state: AuthUiState,
    onVerify: (String) -> Unit,
    onCancel: () -> Unit,
) {
    var code by rememberSaveable { mutableStateOf("") }
    AuthPage {
        PageTitle("Verify it’s you", "Enter the six-digit code from your verified factor.")
        FormField(
            value = code,
            onValueChange = { code = it.filter(Char::isDigit).take(6) },
            label = "Authenticator code",
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        )
        AuthMessage(state.error, state.notice)
        PrimaryAction("Verify", state.loading, { onVerify(code) })
        SecondaryAction("Cancel and return to sign in", onCancel)
    }
}

@Composable
fun EmailVerificationScreen(
    state: AuthUiState,
    onVerify: (String) -> Unit,
    onResend: () -> Unit,
    onBack: () -> Unit,
) {
    var code by rememberSaveable { mutableStateOf("") }
    AuthPage {
        PageTitle(
            "Verify your email",
            "Enter the six-digit code sent to your email to activate your account.",
        )
        if (state.email.isNotBlank()) {
            Text(
                state.email,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        OtpCodeBoxes(code, onCodeChange = { code = it })
        AuthMessage(state.error, state.notice)
        PrimaryAction(
            label = "Verify email",
            loading = state.loading,
            enabled = code.length == 6,
            onClick = { onVerify(code) },
        )
        SecondaryAction("Resend code", onResend)
        SecondaryAction("Back to sign in", onBack)
    }
}

@Composable
private fun OtpCodeBoxes(
    value: String,
    onCodeChange: (String) -> Unit,
) {
    val codeLabel = stringResource(R.string.auth_email_otp_code)
    BasicTextField(
        value = value,
        onValueChange = { input ->
            onCodeChange(input.filter { it in '0'..'9' }.take(6))
        },
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .semantics { contentDescription = codeLabel },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        textStyle = MaterialTheme.typography.headlineSmall.copy(color = Color.Transparent),
        cursorBrush = SolidColor(Color.Transparent),
        decorationBox = { innerTextField ->
            Box {
                innerTextField()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    repeat(6) { index ->
                        val shape = RoundedCornerShape(10.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .background(MaterialTheme.colorScheme.surface, shape)
                                .border(
                                    width = 1.dp,
                                    color = if (index == value.length.coerceAtMost(5)) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outline
                                    },
                                    shape = shape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                value.getOrNull(index)?.toString().orEmpty(),
                                style = MaterialTheme.typography.headlineSmall,
                            )
                        }
                    }
                }
            }
        },
    )
}

@Composable
fun ResetPasswordScreen(
    state: AuthUiState,
    onSubmit: (String, String) -> Unit,
    onCancel: () -> Unit,
) {
    var password by rememberSaveable { mutableStateOf("") }
    var confirmation by rememberSaveable { mutableStateOf("") }
    var visible by rememberSaveable { mutableStateOf(false) }
    AuthPage {
        PageTitle("Choose a new password", "Use a strong password you have not used before.")
        SecretField(password, { password = it }, "New password", visible) { visible = !visible }
        SecretField(
            confirmation,
            { confirmation = it },
            "Confirm new password",
            visible,
        ) { visible = !visible }
        AuthMessage(state.error, state.notice)
        PrimaryAction(
            "Update password",
            state.loading,
            { onSubmit(password, confirmation) },
        )
        SecondaryAction("Cancel", onCancel)
    }
}

@Composable
fun ConsentScreen(
    state: AuthUiState,
    onSubmit: (Boolean, Boolean) -> Unit,
    onSignOut: () -> Unit,
) {
    var termsAccepted by rememberSaveable(state.termsAccepted) {
        mutableStateOf(state.termsAccepted)
    }
    var privacyAccepted by rememberSaveable(state.privacyAccepted) {
        mutableStateOf(state.privacyAccepted)
    }
    val legalConfigured = BuildConfig.TERMS_URL.startsWith("https://") &&
        BuildConfig.TERMS_VERSION.isNotBlank() &&
        BuildConfig.PRIVACY_URL.startsWith("https://") &&
        BuildConfig.PRIVACY_VERSION.isNotBlank()

    AuthPage {
        PageTitle("Privacy and terms", "Review and confirm the policies for your account.")
        LegalCheck(
            checked = termsAccepted,
            onCheckedChange = { termsAccepted = it },
            prefix = "I agree to the ",
            link = "Terms of Service",
            url = BuildConfig.TERMS_URL,
        )
        LegalCheck(
            checked = privacyAccepted,
            onCheckedChange = { privacyAccepted = it },
            prefix = "I agree to the ",
            link = "Privacy Policy",
            url = BuildConfig.PRIVACY_URL,
        )
        if (!legalConfigured) {
            Text(
                "Legal policy URLs and versions are not configured. Contact the app administrator.",
                color = MaterialTheme.colorScheme.error,
            )
        }
        AuthMessage(state.error, state.notice)
        PrimaryAction(
            "Continue",
            state.loading,
            { onSubmit(termsAccepted, privacyAccepted) },
            enabled = legalConfigured,
        )
        SecondaryAction("Sign out", onSignOut)
    }
}
