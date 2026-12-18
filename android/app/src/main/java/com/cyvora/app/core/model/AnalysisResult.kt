package com.cyvora.app.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

data class AnalysisResult(
    val scanId: String?,
    val toolName: String = "Scan",
    val classification: String,
    val riskLevel: String,
    val confidence: Int?,
    val summary: String,
    val indicators: List<String>,
    val recommendations: List<String>,
    val createdAt: String?,
    val analysisModules: List<AnalysisModuleDto> = emptyList(),
    val aiAnalysis: AiAnalysisDetails? = null,
)

@Serializable
data class AiAnalysisDetails(
    val status: String = "disabled",
    val provider: String? = null,
    @SerialName("providers_tried")
    val providersTried: List<String> = emptyList(),
    val signals: List<String> = emptyList(),
    val summary: String? = null,
    @SerialName("recommended_actions")
    val recommendedActions: List<String> = emptyList(),
)

data class Dashboard(
    val profile: ProfileDto?,
    val settings: UserSettingsDto?,
    val scans: List<DashboardScanDto>,
    val alerts: List<AlertDto>,
)
