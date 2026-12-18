package com.cyvora.app.data.repository

import com.cyvora.app.core.database.ScanJobEntity
import com.cyvora.app.core.model.AlertDto
import com.cyvora.app.core.model.AnalysisResult
import com.cyvora.app.core.model.Dashboard
import com.cyvora.app.core.model.IncidentDto
import com.cyvora.app.core.model.FamilyDto
import com.cyvora.app.core.model.FamilyInvitationDto
import com.cyvora.app.core.model.FamilyMemberDto
import com.cyvora.app.core.model.RegisteredDeviceDto
import com.cyvora.app.core.model.ScanRecordDto
import com.cyvora.app.core.model.UserSettingsDto
import com.cyvora.app.core.model.PublicControlPlaneDto
import com.cyvora.app.feature.scanner.SecurityScanHistoryRecord
import com.cyvora.app.feature.scanner.SecurityScanReport
import kotlinx.coroutines.flow.Flow

interface CyvoraRepository {
    suspend fun dashboard(): Dashboard
    suspend fun publicControlPlane(): PublicControlPlaneDto?
    suspend fun updatePrivacyPreference(name: String, enabled: Boolean)
    suspend fun setPushNotificationsEnabled(enabled: Boolean)
    suspend fun quickScan(type: String, input: String, useAi: Boolean): AnalysisResult
    suspend fun queueFullScan(type: String, input: String, useAi: Boolean = false): ScanJobEntity
    suspend fun refreshScanJob(jobId: String): ScanJobEntity
    suspend fun cancelScan(jobId: String)
    suspend fun markScanPollUnavailable(jobId: String)
    suspend fun scanHistory(): List<ScanRecordDto>
    suspend fun saveSecurityScanReport(report: SecurityScanReport)
    suspend fun securityScanHistory(): List<SecurityScanHistoryRecord>
    suspend fun explainSecurityReport(report: SecurityScanReport): String
    suspend fun scanResult(scanId: String): AnalysisResult
    suspend fun registerCurrentDevice(): RegisteredDeviceDto
    suspend fun incidents(): List<IncidentDto>
    fun observeScanJobs(): Flow<List<ScanJobEntity>>
    suspend fun alerts(): List<AlertDto>
    suspend fun markAlertRead(alertId: String)
    suspend fun family(): FamilyOverview
    suspend fun createFamily(name: String): FamilyOverview
    suspend fun setFamilyReportSharing(enabled: Boolean)
    suspend fun removeFamilyMember(memberUserId: String)
    suspend fun revokeInvitation(familyId: String, email: String)
    suspend fun inviteMember(familyId: String, email: String, role: String): String
    suspend fun acceptInvitation(token: String)
    suspend fun grantPrivacyConsent(key: String, version: String)
}

data class FamilyOverview(
    val family: FamilyDto?,
    val members: List<FamilyMemberDto>,
    val invitations: List<FamilyInvitationDto>,
    val role: String?,
)
