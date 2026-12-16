package com.cyvora.app.feature.alerts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cyvora.app.core.model.AlertDto
import com.cyvora.app.data.repository.CyvoraRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AlertsUiState(
    val loading: Boolean = true,
    val alerts: List<AlertDto> = emptyList(),
    val error: String? = null,
    val selected: AlertDto? = null,
)

@HiltViewModel
class AlertsViewModel @Inject constructor(
    private val repository: CyvoraRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(AlertsUiState())
    val state = _state.asStateFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            try {
                _state.value = _state.value.copy(
                    alerts = repository.alerts(),
                    loading = false,
                )
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = failure.message?.takeIf(String::isNotBlank)
                        ?: "Alerts could not be loaded.",
                )
            }
        }
    }

    fun markRead(alert: AlertDto) {
        _state.value = _state.value.copy(selected = alert)
        if (alert.readAt != null) return
        viewModelScope.launch {
            try {
                repository.markAlertRead(alert.id)
                refresh()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                _state.value = _state.value.copy(
                    error = failure.message?.takeIf(String::isNotBlank)
                        ?: "Alert could not be marked as read.",
                )
            }
        }
    }

    fun closeDetails() {
        _state.value = _state.value.copy(selected = null)
    }
}
