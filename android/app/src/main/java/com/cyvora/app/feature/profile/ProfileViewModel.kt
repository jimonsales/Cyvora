package com.cyvora.app.feature.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cyvora.app.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileSecurityState(
    val loading: Boolean = true,
    val email: String? = null,
    val accountStatus: String? = null,
    val mfaEnabled: Boolean = false,
    val avatarUrl: String? = null,
    val error: String? = null,
    val notice: String? = null,
)

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val repository: AuthRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(ProfileSecurityState())
    val state = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            try {
                val user = repository.currentUser()
                _state.value = ProfileSecurityState(
                    loading = false,
                    email = user?.email,
                    accountStatus = repository.accountStatus(),
                    mfaEnabled = repository.mfaEnabled(),
                    avatarUrl = repository.avatarUrl(),
                )
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = failure.message?.takeIf(String::isNotBlank)
                        ?: "Profile security details could not be loaded.",
                )
            }
        }
    }

    fun uploadAvatar(bytes: ByteArray, contentType: String) {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, notice = null)
            try {
                val url = repository.uploadAvatar(bytes, contentType)
                _state.value = _state.value.copy(
                    loading = false,
                    avatarUrl = url,
                    notice = "Profile photo updated.",
                )
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = failure.message?.takeIf(String::isNotBlank)
                        ?: "Profile photo could not be uploaded. Use JPEG, PNG, or WebP under 5 MB.",
                )
            }

        }
    }

    fun rejectAvatar() {
        _state.value = _state.value.copy(
            error = "Choose a valid JPEG, PNG, or WebP image smaller than 5 MB.",
        )
    }
}
