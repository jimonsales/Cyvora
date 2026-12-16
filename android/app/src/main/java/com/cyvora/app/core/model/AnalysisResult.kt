package com.cyvora.app.core.model

data class AnalysisResult(
    val scanId: String?,
    val classification: String,
    val riskLevel: String,
    val confidence: Int?,
    val summary: String,
    val indicators: List<String>,
    val recommendations: List<String>,
    val createdAt: String?,
    val analysisModules: List<AnalysisModuleDto> = emptyList(),
)

data class Dashboard(
    val profile: ProfileDto?,
    val settings: UserSettingsDto?,
    val scans: List<DashboardScanDto>,
    val alerts: List<AlertDto>,
)
