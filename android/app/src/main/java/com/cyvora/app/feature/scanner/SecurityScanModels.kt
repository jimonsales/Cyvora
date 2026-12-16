package com.cyvora.app.feature.scanner

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class SecurityCheckStatus {
    CLEAR,
    WARNING,
    HIGH,
    INFO,
    UNAVAILABLE,
    PENDING,
}

@Serializable
data class SecurityCheck(
    val id: String,
    val title: String,
    val status: SecurityCheckStatus,
    val details: String,
    val recommendation: String? = null,
)

@Serializable
data class SecurityScanReport(
    val mode: String,
    @SerialName("risk_level")
    val riskLevel: String,
    val checks: List<SecurityCheck>,
    @SerialName("completed_at")
    val completedAt: String,
)

internal fun buildSanitizedAiPrompt(report: SecurityScanReport): String {
    val checkLabels = mapOf(
        "installed-app-risk" to "installed_app_permissions",
        "notification-monitoring" to "app_notification_monitoring",
        "caller-monitoring" to "incoming_caller_metadata",
        "recent-alerts" to "recent_security_alerts",
        "scan-history" to "recent_scan_history",
        "extended-scan-history" to "extended_scan_history",
        "incident-history" to "incident_history",
    )
    val statuses = report.checks
        .filter { it.id in checkLabels }
        .joinToString(", ") { "${checkLabels.getValue(it.id)}=${it.status.name}" }
        .ifBlank { "no category checks completed" }
    val counts = SecurityCheckStatus.entries.joinToString(", ") { status ->
        "${status.name}=${report.checks.count { it.status == status }}"
    }
    return "Explain this Cyvora ${report.mode} result briefly and suggest safe next steps. " +
        "Overall risk=${report.riskLevel}. Category statuses: $statuses. " +
        "Status counts: $counts. These are limited permission and metadata checks, not " +
        "proof that an app is malicious and not a complete malware scan. Do not claim " +
        "to have read inboxes, message bodies, call audio, browser history, or app code. " +
        "Only use these status labels and counts; do not request private content."
}

@Serializable
data class SecurityScanHistoryRecord(
    val id: String,
    val mode: String,
    @SerialName("risk_level")
    val riskLevel: String,
    val checks: List<SecurityCheck>,
    @SerialName("completed_at")
    val completedAt: String,
) {
    fun toReport() = SecurityScanReport(mode, riskLevel, checks, completedAt)
}

internal fun buildSecurityScanReport(
    mode: String,
    checks: List<SecurityCheck>,
    completedAt: String,
): SecurityScanReport {
    val riskLevel = when {
        checks.any { it.status == SecurityCheckStatus.HIGH } -> "HIGH"
        checks.any { it.status == SecurityCheckStatus.WARNING } -> "REVIEW"
        checks.any { it.status == SecurityCheckStatus.UNAVAILABLE } -> "UNDETERMINED"
        else -> "LOW"
    }
    return SecurityScanReport(mode, riskLevel, checks, completedAt)
}
