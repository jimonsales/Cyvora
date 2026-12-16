package com.cyvora.app.core.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProfileDto(
    @SerialName("user_id") val userId: String = "",
    @SerialName("first_name") val firstName: String = "",
    @SerialName("last_name") val lastName: String = "",
    @SerialName("avatar_path") val avatarPath: String? = null,
)

@Serializable
data class ScanRecordDto(
    val id: String,
    @SerialName("scan_type") val scanType: String,
    @SerialName("risk_level") val riskLevel: String,
    val indicators: List<String> = emptyList(),
    @SerialName("created_at") val createdAt: String,
)

@Serializable
data class ThreatScanResultDto(
    val id: String = "",
    @SerialName("scan_record_id") val scanRecordId: String,
    @SerialName("analysis_classification") val classification: String? = null,
    @SerialName("analysis_risk_level") val riskLevel: String? = null,
    @SerialName("analysis_confidence") val confidence: Int? = null,
    @SerialName("analysis_summary") val summary: String? = null,
    @SerialName("recommended_actions") val recommendations: List<String> = emptyList(),
    val evidence: List<kotlinx.serialization.json.JsonElement> = emptyList(),
    @SerialName("analyzed_at") val analyzedAt: String? = null,
)

@Serializable
data class AnalysisModuleDto(
    val module: String,
    @SerialName("indicator_type") val indicatorType: String? = null,
    @SerialName("indicator_hash") val indicatorHash: String? = null,
    val status: String,
    @SerialName("evidence_kind") val evidenceKind: String,
    val confidence: Double = 0.0,
    val evidence: List<String> = emptyList(),
    val source: String = "",
    @SerialName("error_reason") val errorReason: String? = null,
    val category: String? = null,
    val details: kotlinx.serialization.json.JsonElement? = null,
    @SerialName("checked_at") val checkedAt: String? = null,
)

@Serializable
data class DashboardScanDto(
    val id: String,
    @SerialName("scan_type") val scanType: String,
    val status: String,
    @SerialName("risk_score") val riskScore: Int? = null,
    @SerialName("risk_level") val riskLevel: String? = null,
    val verdict: String? = null,
    @SerialName("created_at") val createdAt: String,
)

@Serializable
data class AlertDto(
    val id: String,
    @SerialName("alert_type") val alertType: String,
    @SerialName("safe_summary") val safeSummary: String,
    val severity: String,
    @SerialName("read_at") val readAt: String? = null,
    @SerialName("created_at") val createdAt: String,
)

@Serializable
data class FamilyMemberDto(
    @SerialName("user_id") val userId: String,
    val role: String,
    @SerialName("joined_at") val joinedAt: String? = null,
)

@Serializable
data class FamilyDto(
    val id: String,
    val name: String,
    @SerialName("owner_id") val ownerId: String,
    @SerialName("share_reports") val shareReports: Boolean,
    @SerialName("created_at") val createdAt: String,
)

@Serializable
data class FamilyInvitationDto(
    val id: String,
    @SerialName("invited_email") val invitedEmail: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("expires_at") val expiresAt: String,
)

@Serializable
data class AccountStatusDto(
    @SerialName("account_status") val accountStatus: String,
)

@Serializable
data class RegisteredDeviceDto(
    val id: String,
    val platform: String,
    @SerialName("application_version") val applicationVersion: String? = null,
    @SerialName("enrollment_status") val enrollmentStatus: String,
    @SerialName("last_synchronized_at") val lastSynchronizedAt: String? = null,
)

@Serializable
data class IncidentDto(
    val id: String,
    val title: String,
    val category: String,
    val severity: String,
    val status: String,
    @SerialName("created_at") val createdAt: String,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("resolved_at") val resolvedAt: String? = null,
)

@Serializable
data class UserSettingsDto(
    @SerialName("share_protection_status") val shareProtectionStatus: Boolean = false,
    @SerialName("share_scan_results") val shareScanResults: Boolean = false,
    @SerialName("share_security_alerts") val shareSecurityAlerts: Boolean = false,
    @SerialName("family_activity_notifications") val familyActivityNotifications: Boolean = false,
    @SerialName("push_notifications_enabled") val pushNotificationsEnabled: Boolean = false,
)

@Serializable
data class PublicFeatureFlagDto(
    @SerialName("flag_key") val flagKey: String,
    val enabled: Boolean,
    @SerialName("rollout_percentage") val rolloutPercentage: Int,
    val platforms: List<String>,
    @SerialName("starts_at") val startsAt: String? = null,
    @SerialName("ends_at") val endsAt: String? = null,
)

@Serializable
data class PublicRemoteSettingDto(
    @SerialName("setting_key") val settingKey: String,
    val platform: String,
    @SerialName("setting_value") val settingValue: kotlinx.serialization.json.JsonElement,
)

@Serializable
data class PublicAnnouncementDto(
    val id: String,
    val title: String,
    val body: String,
    val locale: String,
    val platforms: List<String>,
    @SerialName("starts_at") val startsAt: String? = null,
    @SerialName("ends_at") val endsAt: String? = null,
)

@Serializable
data class PublicContentEntryDto(
    val id: String,
    @SerialName("content_type") val contentType: String,
    val slug: String,
    val locale: String,
    val platforms: List<String>,
    val title: String,
    val content: kotlinx.serialization.json.JsonElement,
    @SerialName("starts_at") val startsAt: String? = null,
    @SerialName("ends_at") val endsAt: String? = null,
)

@Serializable
data class PublicControlPlaneDto(
    @SerialName("feature_flags") val featureFlags: List<PublicFeatureFlagDto> = emptyList(),
    @SerialName("remote_settings") val remoteSettings: List<PublicRemoteSettingDto> = emptyList(),
    val announcements: List<PublicAnnouncementDto> = emptyList(),
    @SerialName("content_entries") val contentEntries: List<PublicContentEntryDto> = emptyList(),
)
