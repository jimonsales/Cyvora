package com.cyvora.app.data.repository

import com.cyvora.app.BuildConfig
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import com.cyvora.app.core.database.ScanJobDao
import com.cyvora.app.core.database.ScanJobEntity
import com.cyvora.app.core.model.AlertDto
import com.cyvora.app.core.model.AnalysisModuleDto
import com.cyvora.app.core.model.AnalysisResult
import com.cyvora.app.core.model.AiAnalysisDetails
import com.cyvora.app.core.model.Dashboard
import com.cyvora.app.core.model.DashboardScanDto
import com.cyvora.app.core.model.IncidentDto
import com.cyvora.app.core.model.FamilyDto
import com.cyvora.app.core.model.FamilyInvitationDto
import com.cyvora.app.core.model.FamilyMemberDto
import com.cyvora.app.core.model.ProfileDto
import com.cyvora.app.core.model.RegisteredDeviceDto
import com.cyvora.app.core.model.ScanRecordDto
import com.cyvora.app.core.model.ThreatScanResultDto
import com.cyvora.app.core.model.UserSettingsDto
import com.cyvora.app.core.model.PublicControlPlaneDto
import com.cyvora.app.core.model.intOrNull
import com.cyvora.app.core.model.stringList
import com.cyvora.app.core.model.stringOrNull
import com.cyvora.app.core.network.CyvoraApi
import com.cyvora.app.core.security.EncryptedSessionManager
import com.cyvora.app.feature.scanner.ScanPollingWorker
import com.cyvora.app.feature.scanner.SecurityCheck
import com.cyvora.app.feature.scanner.SecurityScanHistoryRecord
import com.cyvora.app.feature.scanner.SecurityScanReport
import com.cyvora.app.feature.scanner.buildSanitizedAiPrompt
import com.google.firebase.messaging.FirebaseMessaging
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import android.provider.Settings
import androidx.work.ExistingWorkPolicy
import androidx.work.WorkManager
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.add
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.builtins.ListSerializer
import java.util.UUID
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import javax.inject.Provider

private val dashboardResponseJson = Json { ignoreUnknownKeys = true }

internal fun decodeDashboardResponse(response: JsonObject): Dashboard = Dashboard(
    profile = response["profile"]?.let {
        dashboardResponseJson.decodeFromJsonElement(ProfileDto.serializer(), it)
    },
    settings = response["settings"]?.let {
        dashboardResponseJson.decodeFromJsonElement(UserSettingsDto.serializer(), it)
    },
    scans = response["scans"]?.let {
        dashboardResponseJson.decodeFromJsonElement(ListSerializer(DashboardScanDto.serializer()), it)
    }.orEmpty(),
    alerts = response["alerts"]?.let {
        dashboardResponseJson.decodeFromJsonElement(ListSerializer(AlertDto.serializer()), it)
    }.orEmpty(),
)

private fun JsonObject.toFamilyOverview(): FamilyOverview = FamilyOverview(
    family = this["family"]?.takeUnless { it is JsonNull }?.let {
        dashboardResponseJson.decodeFromJsonElement(FamilyDto.serializer(), it)
    },
    members = this["members"]?.let {
        dashboardResponseJson.decodeFromJsonElement(ListSerializer(FamilyMemberDto.serializer()), it)
    }.orEmpty(),
    invitations = this["invitations"]?.let {
        dashboardResponseJson.decodeFromJsonElement(ListSerializer(FamilyInvitationDto.serializer()), it)
    }.orEmpty(),
    role = this["membership"]?.takeUnless { it is JsonNull }
        ?.let { it.jsonObject["role"]?.stringOrNull() },
)

internal fun decodeCreatedFamilyOverview(response: JsonObject): FamilyOverview {
    val overview = response.toFamilyOverview()
    val family = checkNotNull(overview.family) {
        "Family was created but the backend returned no family details."
    }
    return if (overview.role == null) {
        overview.copy(
            members = overview.members.ifEmpty {
                listOf(FamilyMemberDto(userId = family.ownerId, role = "owner"))
            },
            role = "owner",
        )
    } else {
        overview
    }
}

@Singleton
class CyvoraRepositoryImpl @Inject constructor(
    private val api: CyvoraApi,
    private val supabaseProvider: Provider<SupabaseClient>,
    private val sessionManager: EncryptedSessionManager,
    private val scanJobDao: ScanJobDao,
    @ApplicationContext context: Context,
) : CyvoraRepository {
    private val appContext = context
    private val workManager = WorkManager.getInstance(context)
    private val supabase: SupabaseClient
        get() = supabaseProvider.get()

    override suspend fun dashboard(): Dashboard {
        if (isLocalApiMode()) {
            return decodeDashboardResponse(localAction("get_dashboard"))
        }
        if (!isSupabaseConfigured()) {
            return Dashboard(
                profile = null,
                settings = UserSettingsDto(),
                scans = emptyList(),
                alerts = emptyList(),
            )
        }
        return decodeDashboardResponse(api.cyvoraAction("get_dashboard"))
    }

    override suspend fun registerCurrentDevice(): RegisteredDeviceDto {
        check(isSupabaseConfigured() && !isLocalApiMode()) {
            "Device registration requires the hosted security service."
        }
        val response = api.cyvoraAction(
            "upsert_device",
            buildJsonObject {
                put("platform", "ANDROID")
                put("deviceIdentifier", appScopedDeviceIdentifier())
                put("applicationVersion", BuildConfig.VERSION_NAME)
            },
        )
        return response["device"]?.let {
            dashboardResponseJson.decodeFromJsonElement(RegisteredDeviceDto.serializer(), it)
        } ?: error("The device registration response was invalid.")
    }

    override suspend fun incidents(): List<IncidentDto> {
        check(isSupabaseConfigured() && !isLocalApiMode()) {
            "Incident history requires the hosted security service."
        }
        val response = api.cyvoraAction("get_incidents")
        return response["incidents"]?.let {
            dashboardResponseJson.decodeFromJsonElement(ListSerializer(IncidentDto.serializer()), it)
        }.orEmpty()
    }

    override suspend fun explainSecurityReport(report: SecurityScanReport): String {
        check(isSupabaseConfigured() && !isLocalApiMode()) {
            "AI scan explanations require the hosted security service."
        }
        val response = api.assistantChat(
            buildJsonArray {
                add(
                    buildJsonObject {
                        put("role", "user")
                        put("content", buildSanitizedAiPrompt(report))
                    },
                )
            },
        )
        return response["reply"]?.stringOrNull()?.trim()
            ?.takeIf { it.isNotBlank() && it.length <= 1800 }
            ?: error("The AI service returned an empty or oversized scan explanation.")
    }

    override suspend fun publicControlPlane(): PublicControlPlaneDto? =
        api.publicControlPlane()?.let {
            Json.decodeFromJsonElement(PublicControlPlaneDto.serializer(), it)
        }

    override suspend fun updatePrivacyPreference(name: String, enabled: Boolean) {
        val column = when (name) {
            "share_protection_status",
            "share_scan_results",
            "share_security_alerts",
            "family_activity_notifications",
            "push_notifications_enabled" -> name
            else -> error("Unsupported privacy preference.")
        }
        if (isLocalApiMode()) {
            localAction(
                "update_privacy",
                buildJsonObject {
                    put("name", column)
                    put("enabled", enabled)
                },
            )
            return
        }
        val userId = supabase.auth.currentUserOrNull()?.id
            ?: error("No active account.")
        supabase.from("user_settings").update(
            buildJsonObject { put(column, enabled) },
        ) {
            filter { eq("user_id", userId) }
        }
    }

    override suspend fun setPushNotificationsEnabled(enabled: Boolean) {
        if (isLocalApiMode()) {
            error("Push notifications require a hosted cloud account.")
        }
        if (enabled) {
            val token = try {
                FirebaseMessaging.getInstance().token.await()
                    .trim()
                    .takeIf(String::isNotBlank)
            } catch (failure: Exception) {
                throw IllegalStateException(
                    "This device could not register with Google push notifications. Check Google Play services, internet access, and try again.",
                    failure,
                )
            } ?: throw IllegalStateException(
                "This device could not create a push notification registration.",
            )
            try {
                api.cyvoraAction(
                    "register_notification_device",
                    buildJsonObject {
                        put("platform", "ANDROID")
                        put("pushToken", token)
                    },
                )
            } catch (failure: Exception) {
                throw IllegalStateException(
                    "The notification server could not register this device. Sign in again and retry.",
                    failure,
                )
            }
        } else {
            api.cyvoraAction("disable_push_notifications")
        }
    }

    override suspend fun quickScan(
        type: String,
        input: String,
        useAi: Boolean,
    ): AnalysisResult {
        if (isLocalApiMode()) {
            return localAction(
                "quick_scan",
                buildJsonObject {
                    put("type", type)
                    put("input", input.trim())
                    put("useAi", useAi)
                },
            ).toAnalysisResult(toolName = typeLabel(type))
        }
        val response = api.intelligenceAction(
            type = type,
            input = input.trim(),
            useAi = useAi,
            useUrlReputation = type == "url",
        )
        val result = response.toAnalysisResult(toolName = typeLabel(type))
        if (!useAi) return result
        if (result.aiAnalysis?.status == "available" &&
            !result.aiAnalysis?.summary.isNullOrBlank()
        ) return result

        val fallback = runCatching {
            val response = api.assistantChat(
                buildJsonArray {
                    add(
                        buildJsonObject {
                            put("role", "user")
                            put(
                                "content",
                                "Give an easy-to-understand AI analysis for this ${type} scan. " +
                                    "Classification=${result.classification}; risk=${result.riskLevel}; " +
                                    "summary=${result.summary}; indicators=${result.indicators.joinToString("; ")}. " +
                                    "Use 2-4 short sentences. Explain what the findings mean and give 3 practical next steps. " +
                                    "Do not claim anything beyond the supplied findings.",
                            )
                        },
                    )
                },
            )
            val reply = response["reply"]?.stringOrNull()?.trim()
                ?.takeIf { it.isNotBlank() && it.length <= 1800 }
                ?: return@runCatching null
            AiAnalysisDetails(
                status = "available",
                signals = result.indicators.take(5),
                summary = reply,
                recommendedActions = result.recommendations.take(5),
            )
        }.getOrNull()

        return fallback?.let { result.copy(aiAnalysis = it) } ?: result
    }

    override suspend fun queueFullScan(
        type: String,
        input: String,
        useAi: Boolean,
    ): ScanJobEntity {
        if (isLocalApiMode()) {
            error("Queued full scans require the configured Supabase scan service.")
        }
        val idempotencyKey = UUID.randomUUID().toString()
        val response = api.cyvoraAction(
            "create_scan",
            buildJsonObject {
                put("type", type)
                put("input", input.trim())
                put("useAi", useAi)
                put("useUrlReputation", type == "url")
                put("idempotencyKey", idempotencyKey)
            },
        )
        val jobId = response["job_id"]?.stringOrNull()
            ?: error("The scan queue returned an invalid response.")
        val job = ScanJobEntity(
            jobId = jobId,
            scanType = type,
            status = response["status"]?.stringOrNull() ?: "queued",
            scanId = null,
            createdAt = null,
            errorCode = null,
        )
        scanJobDao.save(job)
        val request = OneTimeWorkRequestBuilder<ScanPollingWorker>()
            .setInputData(Data.Builder().putString(ScanPollingWorker.JOB_ID, jobId).build())
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build(),
            )
            .setBackoffCriteria(BackoffPolicy.LINEAR, 15, TimeUnit.SECONDS)
            .build()
        workManager.enqueueUniqueWork(jobId, ExistingWorkPolicy.KEEP, request)
        return job
    }

    override suspend fun refreshScanJob(jobId: String): ScanJobEntity {
        if (isLocalApiMode()) {
            error("Queued full scans require the configured Supabase scan service.")
        }
        val response = api.cyvoraAction(
            "get_scan_job",
            buildJsonObject { put("jobId", jobId) },
        )
        val old = scanJobDao.find(jobId)
        val updated = ScanJobEntity(
            jobId = jobId,
            scanType = old?.scanType ?: "message",
            status = response["status"]?.stringOrNull() ?: "unknown",
            scanId = response["scan_id"]?.stringOrNull(),
            createdAt = response["created_at"]?.stringOrNull(),
            errorCode = response["error_code"]?.stringOrNull(),
        )
        scanJobDao.save(updated)
        return updated
    }

    override suspend fun cancelScan(jobId: String) {
        if (isLocalApiMode()) {
            error("Queued full scans require the configured Supabase scan service.")
        }
        api.cyvoraAction(
            "cancel_scan",
            buildJsonObject { put("jobId", jobId) },
        )
        workManager.cancelUniqueWork(jobId)
        scanJobDao.find(jobId)?.let { scanJobDao.save(it.copy(status = "cancelled")) }
    }

    override suspend fun markScanPollUnavailable(jobId: String) {
        scanJobDao.find(jobId)?.let {
            scanJobDao.save(it.copy(status = "unavailable", errorCode = "STATUS_UNAVAILABLE"))
        }
    }

    override suspend fun scanHistory(): List<ScanRecordDto> {
        if (isLocalApiMode()) {
            val response = localAction("get_scan_history")
            return response["scans"]?.let {
                Json.decodeFromJsonElement(ListSerializer(ScanRecordDto.serializer()), it)
            }.orEmpty()
        }
        return supabase.from("scan_records")
            .select(
                columns = Columns.list("id,scan_type,risk_level,indicators,created_at"),
            ) {
                order("created_at", Order.DESCENDING)
                limit(50)
            }
            .decodeList<ScanRecordDto>()
    }

    override suspend fun saveSecurityScanReport(report: SecurityScanReport) {
        val fields = buildJsonObject {
            put("mode", report.mode)
            put("riskLevel", report.riskLevel)
            put(
                "checks",
                Json.encodeToJsonElement(
                    ListSerializer(SecurityCheck.serializer()),
                    report.checks,
                ),
            )
            put("completedAt", report.completedAt)
        }
        if (isLocalApiMode()) {
            localAction("save_security_scan", fields)
        } else {
            api.cyvoraAction("save_security_scan", fields)
        }
    }

    override suspend fun securityScanHistory(): List<SecurityScanHistoryRecord> {
        val response = if (isLocalApiMode()) {
            localAction("get_security_scan_history")
        } else {
            api.cyvoraAction("get_security_scan_history")
        }
        return response["reports"]?.let {
            Json.decodeFromJsonElement(
                ListSerializer(SecurityScanHistoryRecord.serializer()),
                it,
            )
        }.orEmpty()
    }

    override suspend fun scanResult(scanId: String): AnalysisResult {
        if (isLocalApiMode()) {
            return localAction(
                "get_scan_result",
                buildJsonObject { put("scanId", scanId) },
            ).toAnalysisResult(toolName = "Scan")
        }
        val record = supabase.from("scan_records")
            .select(columns = Columns.list("id,scan_type,risk_level,indicators,created_at")) {
                filter { eq("id", scanId) }
            }
            .decodeList<ScanRecordDto>()
            .firstOrNull() ?: error("Scan result was not found.")
        val result = supabase.from("threat_scan_results")
            .select(
                columns = Columns.list(
                    "id,scan_record_id,analysis_classification,analysis_risk_level," +
                        "analysis_confidence,analysis_summary,recommended_actions,evidence,analyzed_at",
                ),
            ) {
                filter { eq("scan_record_id", scanId) }
            }
            .decodeList<ThreatScanResultDto>()
            .firstOrNull()
        val modules = result?.id?.takeIf(String::isNotBlank)?.let { resultId ->
            supabase.from("analysis_module_results")
                .select(
                    columns = Columns.list(
                        "module,indicator_type,indicator_hash,status,evidence_kind,confidence," +
                            "evidence,source,error_reason,category,details,checked_at",
                    ),
                ) {
                    filter { eq("threat_scan_result_id", resultId) }
                    order("checked_at", Order.ASCENDING)
                }
                .decodeList<AnalysisModuleDto>()
        }.orEmpty()
        return AnalysisResult(
            scanId = scanId,
            toolName = typeLabel(record.scanType),
            classification = result?.classification ?: record.riskLevel.uppercase(),
            riskLevel = result?.riskLevel ?: record.riskLevel.uppercase(),
            confidence = result?.confidence,
            summary = result?.summary ?: "No detailed explanation is available for this scan.",
            indicators = record.indicators,
            recommendations = result?.recommendations.orEmpty(),
            createdAt = result?.analyzedAt ?: record.createdAt,
            analysisModules = modules,
        )
    }

    override fun observeScanJobs(): Flow<List<ScanJobEntity>> = scanJobDao.observeRecent()

    override suspend fun alerts(): List<AlertDto> {
        if (isLocalApiMode()) {
            val response = localAction("get_alerts")
            return response["alerts"]?.let {
                Json.decodeFromJsonElement(ListSerializer(AlertDto.serializer()), it)
            }.orEmpty()
        }
        val response = api.cyvoraAction("get_dashboard")
        return response["alerts"]?.let {
            Json.decodeFromJsonElement(ListSerializer(AlertDto.serializer()), it)
        }.orEmpty()
    }

    override suspend fun markAlertRead(alertId: String) {
        if (isLocalApiMode()) {
            localAction(
                "mark_alert_read",
                buildJsonObject { put("alertId", alertId) },
            )
            return
        }
        api.cyvoraAction(
            "mark_alert_read",
            buildJsonObject { put("alertId", alertId) },
        )
    }

    override suspend fun family(): FamilyOverview {
        val response = if (isLocalApiMode()) localAction("get_family")
        else api.cyvoraAction("get_family")
        return response.toFamilyOverview()
    }

    override suspend fun createFamily(name: String): FamilyOverview {
        val fields = buildJsonObject {
            put("name", name.trim())
            put("shareReports", true)
        }
        val response = if (isLocalApiMode()) localAction("create_family", fields)
        else api.cyvoraAction("create_family", fields)
        return decodeCreatedFamilyOverview(response)
    }

    override suspend fun setFamilyReportSharing(enabled: Boolean) {
        val fields = buildJsonObject { put("enabled", enabled) }
        if (isLocalApiMode()) localAction("set_family_report_sharing", fields)
        else api.cyvoraAction("set_family_report_sharing", fields)
    }

    override suspend fun removeFamilyMember(memberUserId: String) {
        val fields = buildJsonObject { put("memberUserId", memberUserId) }
        if (isLocalApiMode()) localAction("remove_family_member", fields)
        else api.cyvoraAction("remove_family_member", fields)
    }

    override suspend fun revokeInvitation(familyId: String, email: String) {
        val fields = buildJsonObject {
            put("familyId", familyId)
            put("email", email.trim())
        }
        if (isLocalApiMode()) localAction("revoke_invitation", fields)
        else api.familyAction("revoke", fields)
    }

    override suspend fun inviteMember(
        familyId: String,
        email: String,
        role: String,
    ): String {
        val fields = buildJsonObject {
            put("familyId", familyId)
            put("email", email.trim())
            put("role", role)
        }
        val response = if (isLocalApiMode()) localAction("invite_member", fields)
        else api.familyAction("invite", fields)
        return response["invitationCode"]?.stringOrNull()
            ?: response["invitation_code"]?.stringOrNull()
            ?: response["token"]?.stringOrNull()
            ?: error("Invitation was created but the backend returned no code.")
    }

    override suspend fun acceptInvitation(token: String) {
        val fields = buildJsonObject { put("token", token.trim()) }
        if (isLocalApiMode()) localAction("accept_invitation", fields)
        else api.familyAction("accept", fields)
    }

    override suspend fun grantPrivacyConsent(key: String, version: String) {
        val fields = buildJsonObject {
                put("consentKey", key)
                put("consentVersion", version)
                put("granted", true)
        }
        if (isLocalApiMode()) localAction("grant_privacy_consent", fields)
        else api.cyvoraAction("grant_privacy_consent", fields)
    }

    private suspend fun localAction(
        action: String,
        fields: JsonObject = buildJsonObject {},
    ): JsonObject {
        val token = sessionManager.loadLocalToken() ?: error("No active local account session.")
        return api.localAppAction(token, action, fields)
    }

    private fun isLocalApiMode() =
        !isSupabaseConfigured() && BuildConfig.LARAVEL_API_URL.isNotBlank()

    private fun isSupabaseConfigured() =
        BuildConfig.SUPABASE_URL.startsWith("https://") &&
            BuildConfig.SUPABASE_ANON_KEY.isNotBlank()

    private fun appScopedDeviceIdentifier(): String {
        val androidId = Settings.Secure.getString(
            appContext.contentResolver,
            Settings.Secure.ANDROID_ID,
        )?.takeIf(String::isNotBlank) ?: error("The device identifier is unavailable.")
        val input = "${BuildConfig.APPLICATION_ID}:$androidId".toByteArray(Charsets.UTF_8)
        return MessageDigest.getInstance("SHA-256").digest(input).joinToString("") {
            "%02x".format(it)
        }
    }

    private fun typeLabel(type: String): String = when (type.lowercase()) {
        "url" -> "URL Scan"
        "photo", "screenshot" -> "Photo/Screenshot Scan"
        "message" -> "Message Scan"
        "quick" -> "Quick Scan"
        "full" -> "Full Scan"
        else -> "Scan"
    }

    private fun JsonObject.toAnalysisResult(toolName: String = "Scan") = AnalysisResult(
        scanId = this["scan_id"]?.stringOrNull() ?: this["record_id"]?.stringOrNull(),
        toolName = toolName,
        classification = this["classification"]?.stringOrNull() ?: "UNKNOWN",
        riskLevel = this["risk_level"]?.stringOrNull() ?: "UNKNOWN",
        confidence = this["confidence"]?.intOrNull(),
        summary = this["ai_analysis"]?.jsonObject?.get("summary")?.stringOrNull()
            ?: this["analysis_summary"]?.stringOrNull()
            ?: this["summary"]?.stringOrNull()
            ?: this["explanation"]?.stringOrNull()
            ?: "The analysis completed without a summary.",
        indicators = this["indicators"]?.stringList().orEmpty(),
        recommendations = this["recommendations"]?.stringList()
            ?: this["recommended_actions"]?.stringList().orEmpty(),
        createdAt = this["analyzed_at"]?.stringOrNull()
            ?: this["created_at"]?.stringOrNull(),
        analysisModules = this["analysis_modules"]?.let {
            dashboardResponseJson.decodeFromJsonElement(
                ListSerializer(AnalysisModuleDto.serializer()),
                it,
            )
        }.orEmpty(),
        aiAnalysis = this["ai_analysis"]?.let {
            dashboardResponseJson.decodeFromJsonElement(AiAnalysisDetails.serializer(), it)
        },
    )
}
