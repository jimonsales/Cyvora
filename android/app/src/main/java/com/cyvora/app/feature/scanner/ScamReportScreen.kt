package com.cyvora.app.feature.scanner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.cyvora.app.core.designsystem.AuthMessage
import com.cyvora.app.core.designsystem.FormField
import com.cyvora.app.core.designsystem.PageTitle
import com.cyvora.app.core.designsystem.PrimaryAction
import com.cyvora.app.core.network.CyvoraApi
import com.cyvora.app.core.localization.CyvoraText as Text
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject

private val reportCategories = listOf(
    "Phishing",
    "Impersonation",
    "Payment scam",
    "Fake offer",
    "Other",
)

data class ScamReportUiState(
    val indicator: String = "",
    val category: String = reportCategories.first(),
    val submitting: Boolean = false,
    val error: String? = null,
    val notice: String? = null,
)

@HiltViewModel
class ScamReportViewModel @Inject constructor(
    private val api: CyvoraApi,
) : ViewModel() {
    private val _state = MutableStateFlow(ScamReportUiState())
    val state = _state.asStateFlow()

    fun updateIndicator(value: String) {
        _state.value = _state.value.copy(indicator = value, error = null, notice = null)
    }

    fun selectCategory(value: String) {
        if (value !in reportCategories) return
        _state.value = _state.value.copy(category = value, error = null, notice = null)
    }

    fun submit() {
        val current = _state.value
        val indicator = current.indicator.trim()
        if (current.submitting) return
        if (indicator.isEmpty()) {
            _state.value = current.copy(error = "Enter a website URL or domain.", notice = null)
            return
        }
        if (indicator.length > 2048) {
            _state.value = current.copy(error = "The URL or domain is too long.", notice = null)
            return
        }

        viewModelScope.launch {
            _state.value = _state.value.copy(submitting = true, error = null, notice = null)
            try {
                val response = api.reportIndicator(indicator, current.category)
                check(response["status"]?.jsonPrimitive?.contentOrNull == "pending_review") {
                    "The report could not be submitted for review."
                }
                _state.value = _state.value.copy(
                    submitting = false,
                    notice = "Thank you. Your report was submitted for review.",
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                _state.value = _state.value.copy(
                    submitting = false,
                    error = failure.message?.takeIf(String::isNotBlank)
                        ?: "The scam report could not be submitted. Try again later.",
                )
            }
        }
    }
}

@Composable
fun ScamReportScreen(
    viewModel: ScamReportViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LazyColumn(
        modifier = Modifier.padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            PageTitle(
                "Report a scam",
                "Send a suspicious website or domain to Cyvora for review.",
            )
        }
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Text(
                    "Only submit a URL or domain. Do not include passwords, verification codes, or private account details.",
                    modifier = Modifier.padding(16.dp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        item {
            FormField(
                value = state.indicator,
                onValueChange = viewModel::updateIndicator,
                label = "Website URL or domain",
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Report category", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(reportCategories) { category ->
                        FilterChip(
                            selected = state.category == category,
                            onClick = { viewModel.selectCategory(category) },
                            label = { Text(category) },
                        )
                    }
                }
            }
        }
        item {
            AuthMessage(state.error, state.notice)
        }
        item {
            PrimaryAction(
                label = "Submit report",
                loading = state.submitting,
                enabled = state.indicator.isNotBlank() && state.indicator.length <= 2048,
                onClick = viewModel::submit,
            )
        }
    }
}
