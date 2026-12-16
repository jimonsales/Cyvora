package com.cyvora.app.feature.authentication

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cyvora.app.BuildConfig
import com.cyvora.app.core.datastore.UserPreferences
import com.cyvora.app.data.repository.AuthRepository
import com.cyvora.app.data.repository.CyvoraRepository
import com.cyvora.app.data.repository.SignInOutcome
import com.cyvora.app.domain.validation.AuthValidation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AuthUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
    val route: String? = null,
    val userId: String? = null,
    val email: String = "",
    val pendingFactorId: String? = null,
    val pendingChallengeId: String? = null,
    val termsAccepted: Boolean = false,
    val privacyAccepted: Boolean = false,
    val hasLocalConsent: Boolean = false,
    val accountSettingsVersion: Int = 0,
)

@HiltViewModel
class AuthViewModel @Inject constructor(
    private val authRepository: AuthRepository,
    private val cyvoraRepository: CyvoraRepository,
    private val preferences: UserPreferences,
) : ViewModel() {
    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()
    val darkTheme = preferences.darkTheme.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        true,
    )
    init {
        if (isAuthConfigured()) {
            viewModelScope.launch {
                try {
                    when (val outcome = authRepository.restoreSession()) {
                        null -> Unit
                        is SignInOutcome.RequiresMfa -> {
                            _state.value = _state.value.copy(
                                pendingFactorId = outcome.factorId,
                                pendingChallengeId = outcome.challengeId,
                                route = "mfa",
                            )
                        }
                        is SignInOutcome.SignedIn -> authenticated(outcome.user.id)
                    }
                } catch (_: Exception) {
                    _state.value = _state.value.copy(
                        notice = "Your session could not be restored. Please sign in again.",
                    )
                }
            }
        }
        viewModelScope.launch {
            preferences.consentRecorded.collect {
                _state.value = _state.value.copy(hasLocalConsent = it)
            }
        }
    }

    fun signIn(email: String, password: String, rememberSession: Boolean) {
        val normalizedEmail = email.trim()
        AuthValidation.emailError(normalizedEmail)?.let { updateError(it); return }
        if (password.isBlank()) {
            updateError("Enter your password.")
            return
        }
        if (!isAuthConfigured()) {
            updateError("Add the Laravel API URL or Supabase credentials to android/local.properties.")
            return
        }
        execute {
            _state.value = _state.value.copy(email = normalizedEmail)
            when (val outcome = authRepository.signIn(normalizedEmail, password, rememberSession)) {
                is SignInOutcome.RequiresMfa -> {
                    _state.value = _state.value.copy(
                        pendingFactorId = outcome.factorId,
                        pendingChallengeId = outcome.challengeId,
                        route = "mfa",
                        error = null,
                    )
                }
                is SignInOutcome.SignedIn -> authenticated(outcome.user.id)
            }
        }
    }

    fun signUp(
        firstName: String,
        lastName: String,
        email: String,
        password: String,
        confirmPassword: String,
        termsAccepted: Boolean,
        privacyAccepted: Boolean,
    ) {
        AuthValidation.nameError(firstName)?.let { updateError(it); return }
        AuthValidation.nameError(lastName)?.let { updateError(it); return }
        AuthValidation.emailError(email)?.let { updateError(it); return }
        AuthValidation.passwordError(password)?.let { updateError(it); return }
        if (confirmPassword != password) {
            updateError("Passwords do not match.")
            return
        }
        val legalPoliciesConfigured = hasLegalConfiguration()
        val debugPolicyBypass = isDebugSignupPolicyBypassEnabled(
            debugBuild = BuildConfig.DEBUG,
            legalPoliciesConfigured = legalPoliciesConfigured,
        )
        if (!debugPolicyBypass && (!termsAccepted || !privacyAccepted)) {
            updateError("Accept the Terms of Service and Privacy Policy to continue.")
            return
        }
        if (!legalPoliciesConfigured && !debugPolicyBypass) {
            updateError("Configure the official Terms and Privacy URLs and policy versions before signup.")
            return
        }
        if (!isSupabaseConfigured()) {
            updateError("Add the Supabase URL and public key to android/local.properties.")
            return
        }
        execute {
            val normalizedEmail = email.trim()
            val signedIn = authRepository.signUp(
                firstName = firstName,
                lastName = lastName,
                email = normalizedEmail,
                password = password,
            )
            _state.value = _state.value.copy(
                email = normalizedEmail,
                termsAccepted = termsAccepted,
                privacyAccepted = privacyAccepted,
            )
            if (signedIn) {
                when (val outcome = authRepository.restoreSession()) {
                    is SignInOutcome.SignedIn -> authenticated(outcome.user.id)
                    is SignInOutcome.RequiresMfa -> _state.value = _state.value.copy(
                        pendingFactorId = outcome.factorId,
                        pendingChallengeId = outcome.challengeId,
                        route = "mfa",
                    )
                    null -> _state.value = _state.value.copy(
                        route = "email-verification",
                        notice = "Check your email for the six-digit verification code.",
                    )
                }
            } else {
                _state.value = _state.value.copy(
                    route = "email-verification",
                    notice = if (debugPolicyBypass) {
                        "Check your email for the six-digit verification code."
                    } else {
                        "Check your email for the six-digit verification code. Consent will be recorded after sign-in."
                    },
                )
            }
        }
    }

    fun verifySignupOtp(code: String) {
        val email = _state.value.email
        if (AuthValidation.emailError(email) != null) {
            updateError("Sign up again to request a new verification code.")
            _state.value = _state.value.copy(route = "login")
            return
        }
        AuthValidation.signupOtpError(code)?.let { updateError(it); return }
        execute {
            authRepository.verifySignupOtp(email, code)
            when (val outcome = authRepository.restoreSession()) {
                is SignInOutcome.SignedIn -> authenticated(outcome.user.id)
                is SignInOutcome.RequiresMfa -> _state.value = _state.value.copy(
                    pendingFactorId = outcome.factorId,
                    pendingChallengeId = outcome.challengeId,
                    route = "mfa",
                )
                null -> error("The verified account session could not be established.")
            }
        }
    }

    fun resendSignupOtp() {
        val email = _state.value.email
        if (AuthValidation.emailError(email) != null) {
            updateError("Sign up again to request a new verification code.")
            _state.value = _state.value.copy(route = "login")
            return
        }
        execute {
            authRepository.resendSignupOtp(email)
            _state.value = _state.value.copy(
                notice = "A new verification code was sent to your email.",
                error = null,
            )
        }
    }

    fun verifyMfa(code: String) {
        val factorId = _state.value.pendingFactorId
        val challengeId = _state.value.pendingChallengeId
        if (factorId == null || challengeId == null) {
            updateError("Sign in again to continue with MFA.")
            _state.value = _state.value.copy(route = "login")
            return
        }
        if (!code.matches(Regex("^\\d{6}$"))) {
            updateError("Enter the six-digit authenticator code.")
            return
        }
        execute {
            val user = authRepository.verifyMfa(factorId, challengeId, code)
            authenticated(user.id)
        }
    }

    fun sendPasswordRecovery(email: String) {
        AuthValidation.emailError(email)?.let { updateError(it); return }
        if (!isSupabaseConfigured()) {
            updateError("Add the Supabase URL and public key to android/local.properties.")
            return
        }
        execute {
            authRepository.sendPasswordRecovery(email.trim())
            _state.value = _state.value.copy(
                notice = "If an account exists for that address, recovery instructions have been sent.",
                error = null,
            )
        }
    }

    fun updatePassword(password: String, confirmation: String) {
        AuthValidation.passwordError(password)?.let { updateError(it); return }
        if (password != confirmation) {
            updateError("Passwords do not match.")
            return
        }
        execute {
            authRepository.updatePassword(password)
            _state.value = _state.value.copy(
                route = "login",
                notice = "Password updated. Sign in with your new password.",
                error = null,
            )
        }
    }

    fun submitConsent(termsAccepted: Boolean, privacyAccepted: Boolean) {
        if (!termsAccepted || !privacyAccepted) {
            updateError("Accept both policies to continue.")
            return
        }
        if (!hasLegalConfiguration()) {
            updateError("Legal policy URLs and versions are not configured.")
            return
        }
        execute {
            cyvoraRepository.grantPrivacyConsent("terms_of_service", BuildConfig.TERMS_VERSION)
            cyvoraRepository.grantPrivacyConsent("privacy_policy", BuildConfig.PRIVACY_VERSION)
            preferences.setConsentRecorded(true)
            _state.value = _state.value.copy(
                route = "dashboard",
                termsAccepted = false,
                privacyAccepted = false,
                error = null,
            )
        }
    }

    fun updateProfile(firstName: String, lastName: String) {
        AuthValidation.nameError(firstName)?.let { updateError(it); return }
        AuthValidation.nameError(lastName)?.let { updateError(it); return }
        execute {
            authRepository.updateProfile(firstName, lastName)
            _state.value = _state.value.copy(
                notice = "Profile updated.",
                error = null,
                accountSettingsVersion = _state.value.accountSettingsVersion + 1,
            )
        }
    }

    fun notifyAccountSettingsChanged() {
        _state.value = _state.value.copy(
            accountSettingsVersion = _state.value.accountSettingsVersion + 1,
        )
    }

    fun signOut() {
        execute {
            authRepository.signOut()
            preferences.setConsentRecorded(false)
            _state.value = AuthUiState(route = "login", notice = "You have been signed out.")
        }
    }

    fun onNavigationHandled() {
        _state.value = _state.value.copy(route = null)
    }

    fun onAuthDeepLink(isRecovery: Boolean) {
        if (isRecovery) {
            _state.value = _state.value.copy(route = "reset-password", error = null)
            return
        }
        viewModelScope.launch {
            try {
                when (val outcome = authRepository.restoreSession()) {
                    is SignInOutcome.SignedIn -> authenticated(outcome.user.id)
                    is SignInOutcome.RequiresMfa -> _state.value = _state.value.copy(
                        pendingFactorId = outcome.factorId,
                        pendingChallengeId = outcome.challengeId,
                        route = "mfa",
                    )
                    null -> Unit
                }
            } catch (_: Exception) {
                _state.value = _state.value.copy(
                    notice = "Link could not be completed. Sign in after confirming your email.",
                )
            }
        }
    }

    fun onAuthDeepLinkFailure() {
        _state.value = _state.value.copy(
            notice = "Link could not be completed. Sign in after confirming your email.",
        )
    }

    fun cancelMfa() {
        execute {
            authRepository.signOut()
            preferences.setConsentRecorded(false)
            _state.value = AuthUiState(route = "login")
        }
    }

    fun clearMessage() {
        _state.value = _state.value.copy(error = null, notice = null)
    }

    fun saveDarkTheme(enabled: Boolean) {
        viewModelScope.launch { preferences.setDarkTheme(enabled) }
    }

    private suspend fun authenticated(userId: String) {
        val hasConsent = preferences.consentRecorded.first()
        val debugPolicyBypass = isDebugSignupPolicyBypassEnabled(
            debugBuild = BuildConfig.DEBUG,
            legalPoliciesConfigured = hasLegalConfiguration(),
        )
        _state.value = _state.value.copy(
            userId = userId,
            pendingFactorId = null,
            pendingChallengeId = null,
            route = if (hasConsent || !isSupabaseConfigured() || debugPolicyBypass) {
                "dashboard"
            } else {
                "consent"
            },
            error = null,
        )
    }

    private fun execute(block: suspend () -> Unit) {
        if (_state.value.loading) return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, notice = null)
            try {
                block()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                _state.value = _state.value.copy(
                    error = when (error.message) {
                        "This account is not active. Contact Cyvora support." ->
                            "This account is not active. Contact Cyvora support."
                        "Account status could not be verified." ->
                            "Account status could not be verified. Please try again later."
                        else ->
                            error.message?.takeIf(String::isNotBlank)
                                ?: "The request could not be completed. Check your connection and account details."
                    },
                )
            } finally {
                _state.value = _state.value.copy(loading = false)
            }
        }
    }

    private fun updateError(message: String) {
        _state.value = _state.value.copy(error = message, notice = null)
    }

    private fun isSupabaseConfigured() =
        BuildConfig.SUPABASE_URL.startsWith("https://") &&
            BuildConfig.SUPABASE_ANON_KEY.isNotBlank()

    private fun isAuthConfigured() =
        isSupabaseConfigured() || BuildConfig.LARAVEL_API_URL.isNotBlank()

    private fun hasLegalConfiguration() =
        BuildConfig.TERMS_URL.startsWith("https://") &&
            BuildConfig.TERMS_VERSION.isNotBlank() &&
            BuildConfig.PRIVACY_URL.startsWith("https://") &&
            BuildConfig.PRIVACY_VERSION.isNotBlank()

}
