package com.cyvora.app.feature.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cyvora.app.core.model.Dashboard
import com.cyvora.app.core.model.PublicControlPlaneDto
import com.cyvora.app.data.repository.AuthRepository
import com.cyvora.app.data.repository.CyvoraRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class DashboardUiState(
    val loading: Boolean = true,
    val dashboard: Dashboard? = null,
    val userEmail: String? = null,
    val controlPlaneSubjectId: String? = null,
    val error: String? = null,
    val controlPlane: PublicControlPlaneDto? = null,
    val controlPlaneUnavailable: Boolean = false,
)

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repository: CyvoraRepository,
    private val authRepository: AuthRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(DashboardUiState())
    val state = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            try {
                val user = authRepository.currentUser()
                val dashboard = repository.dashboard()
                var controlPlane: PublicControlPlaneDto? = null
                var controlPlaneUnavailable = false
                try {
                    controlPlane = repository.publicControlPlane()
                } catch (cancelled: kotlinx.coroutines.CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    controlPlaneUnavailable = true
                }
                _state.value = DashboardUiState(
                    loading = false,
                    dashboard = dashboard,
                    userEmail = user?.email,
                    controlPlaneSubjectId = user?.id,
                    controlPlane = controlPlane,
                    controlPlaneUnavailable = controlPlaneUnavailable,
                )
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = failure.message?.takeIf(String::isNotBlank)
                        ?: "Dashboard data could not be loaded. Pull to refresh or try again.",
                )
            }
        }
    }
}
