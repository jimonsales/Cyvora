package com.cyvora.app.feature.family

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cyvora.app.data.repository.CyvoraRepository
import com.cyvora.app.data.repository.FamilyOverview
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FamilyUiState(
    val loading: Boolean = true,
    val family: FamilyOverview? = null,
    val invitationCode: String? = null,
    val error: String? = null,
    val notice: String? = null,
)

@HiltViewModel
class FamilyViewModel @Inject constructor(
    private val repository: CyvoraRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(FamilyUiState())
    val state = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            try {
                loadFamily()
                _state.value = _state.value.copy(loading = false)
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = failure.message?.takeIf(String::isNotBlank)
                        ?: "Family information could not be loaded.",
                )
            }
        }
    }

    fun createFamily(name: String) {
        if (name.trim().isEmpty() || name.trim().length > 80) {
            _state.value = _state.value.copy(error = "Enter a family name of 1 to 80 characters.")
            return
        }
        execute {
            val family = repository.createFamily(name)
            _state.value = _state.value.copy(family = family)
            _state.value = _state.value.copy(notice = "Family created.")
        }
    }

    fun setReportSharing(enabled: Boolean) {
        execute {
            repository.setFamilyReportSharing(enabled)
            loadFamily()
            _state.value = _state.value.copy(
                notice = if (enabled) "Family report sharing is on." else "Family report sharing is off.",
            )
        }
    }

    fun invite(familyId: String, email: String, role: String) {
        if (!email.trim().matches(Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$"))) {
            _state.value = _state.value.copy(error = "Enter a valid email address.")
            return
        }
        execute {
            val code = repository.inviteMember(familyId, email, role)
            _state.value = _state.value.copy(
                invitationCode = code,
                notice = "The backend does not send invitation email. Share this code securely.",
            )
        }
    }

    fun accept(token: String) {
        if (!token.trim().matches(Regex("^[a-fA-F0-9]{64}$"))) {
            _state.value = _state.value.copy(error = "Enter a valid 64-character invitation code.")
            return
        }
        execute {
            repository.acceptInvitation(token)
            loadFamily()
            _state.value = _state.value.copy(notice = "Invitation accepted.")
        }
    }

    fun removeMember(memberUserId: String) {
        execute {
            repository.removeFamilyMember(memberUserId)
            loadFamily()
            _state.value = _state.value.copy(notice = "Family member removed.")
        }
    }

    fun revokeInvitation(familyId: String, email: String) {
        execute {
            repository.revokeInvitation(familyId, email)
            loadFamily()
            _state.value = _state.value.copy(notice = "Invitation revoked.")
        }
    }

    fun clearCode() {
        _state.value = _state.value.copy(invitationCode = null)
    }

    private suspend fun loadFamily() {
        _state.value = _state.value.copy(family = repository.family())
    }

    private fun execute(block: suspend () -> Unit) {
        if (_state.value.loading) return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null, notice = null)
            try {
                block()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                _state.value = _state.value.copy(
                    error = failure.message?.takeIf(String::isNotBlank)
                        ?: "The family request could not be completed.",
                )
            } finally {
                _state.value = _state.value.copy(loading = false)
            }
        }
    }
}
