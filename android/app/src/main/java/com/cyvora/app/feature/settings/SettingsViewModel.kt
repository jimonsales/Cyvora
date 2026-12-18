package com.cyvora.app.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cyvora.app.BuildConfig
import com.cyvora.app.core.model.UserSettingsDto
import com.cyvora.app.data.repository.AuthRepository
import com.cyvora.app.data.repository.CyvoraRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val loading: Boolean = true,
    val settings: UserSettingsDto? = null,
    val firstName: String = "",
    val lastName: String = "",
    val mfaEnabled: Boolean = false,
    val mfaSetupAvailable: Boolean = false,
    val mfaEnrollment: com.cyvora.app.data.repository.MfaEnrollment? = null,
    val mfaCode: String = "",
    val error: String? = null,
    val notice: String? = null,
    val mfaError: String? = null,
    val mfaNotice: String? = null,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: CyvoraRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val mfaSetupAvailable = BuildConfig.SUPABASE_URL.startsWith("https://") &&
        BuildConfig.SUPABASE_ANON_KEY.isNotBlank()
    private val _state = MutableStateFlow(
        SettingsUiState(mfaSetupAvailable = mfaSetupAvailable),
    )
    val state = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, notice = null)
            try {
                val dashboard = repository.dashboard()
                val mfaEnabled = authRepository.mfaEnabled()
                _state.value = _state.value.copy(
                    settings = dashboard.settings,
                    firstName = dashboard.profile?.firstName.orEmpty(),
                    lastName = dashboard.profile?.lastName.orEmpty(),
                    mfaEnabled = mfaEnabled,
                    loading = false,
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = failure.message?.takeIf(String::isNotBlank)
                        ?: "Privacy preferences could not be loaded.",
                )
            }
        }
    }

    fun update(name: String, enabled: Boolean) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            try {
                repository.updatePrivacyPreference(name, enabled)
                _state.value = _state.value.copy(
                    settings = repository.dashboard().settings,
                    loading = false,
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = failure.message?.takeIf(String::isNotBlank)
                        ?: "The preference could not be updated.",
                )
            }
        }

    }

    fun setPushNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            val previousSettings = _state.value.settings
            _state.value = _state.value.copy(loading = true, error = null)
            try {
                repository.setPushNotificationsEnabled(enabled)
                _state.value = _state.value.copy(
                    settings = repository.dashboard().settings,
                    loading = false,
                    notice = if (enabled) "Push notifications enabled on this device."
                    else "Push notifications disabled on this device.",
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                _state.value = _state.value.copy(
                    settings = previousSettings,
                    loading = false,
                    error = failure.message?.takeIf(String::isNotBlank)
                        ?: "The preference could not be updated.",
                )
            }
        }
    }

    fun showPushPermissionDenied() {
        _state.value = _state.value.copy(
            error = "Allow notifications to receive security alerts.",
        )
    }

    fun updateMfaCode(code: String) {
        _state.value = _state.value.copy(
            mfaCode = code.filter { it in '0'..'9' }.take(6),
        )
    }

    fun beginMfaEnrollment() {
        viewModelScope.launch {
            _state.value = _state.value.copy(
                loading = true,
                mfaError = null,
                mfaNotice = null,
            )
            try {
                val enrollment = authRepository.beginMfaEnrollment()
                _state.value = _state.value.copy(
                    mfaEnrollment = enrollment,
                    mfaCode = "",
                    loading = false,
                    mfaNotice = "Add this key to your authenticator app, then enter its six-digit code.",
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    mfaError = failure.message?.takeIf(String::isNotBlank)
                        ?: "Authenticator setup could not be started.",
                )
            }
        }
    }

    fun verifyMfaEnrollment() {
        val enrollment = _state.value.mfaEnrollment ?: return
        val code = _state.value.mfaCode
        if (code.length != 6) {
            _state.value = _state.value.copy(
                mfaError = "Enter the six-digit authenticator code.",
                mfaNotice = null,
            )
            return
        }
        viewModelScope.launch {
            _state.value = _state.value.copy(
                loading = true,
                mfaError = null,
                mfaNotice = null,
            )
            try {
                authRepository.verifyMfaEnrollment(enrollment.factorId, code)
                _state.value = _state.value.copy(
                    loading = false,
                    mfaEnabled = true,
                    mfaEnrollment = null,
                    mfaCode = "",
                    mfaNotice = "Authenticator verified. Multi-factor authentication is enabled.",
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    mfaError = failure.message?.takeIf(String::isNotBlank)
                        ?: "The authenticator code could not be verified.",
                )
            }
        }
    }

    fun cancelMfaEnrollment() {
        val enrollment = _state.value.mfaEnrollment ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(
                loading = true,
                mfaError = null,
                mfaNotice = null,
            )
            try {
                authRepository.cancelMfaEnrollment(enrollment.factorId)
                _state.value = _state.value.copy(
                    loading = false,
                    mfaEnrollment = null,
                    mfaCode = "",
                    mfaNotice = "Authenticator setup canceled.",
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    mfaError = failure.message?.takeIf(String::isNotBlank)
                        ?: "Authenticator setup could not be canceled.",
                )
            }
        }
    }
}
