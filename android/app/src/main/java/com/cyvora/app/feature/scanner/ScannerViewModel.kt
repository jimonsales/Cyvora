package com.cyvora.app.feature.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cyvora.app.core.database.ScamFindingDao
import com.cyvora.app.core.database.ScanJobEntity
import com.cyvora.app.core.database.ScamFindingEntity
import com.cyvora.app.core.datastore.UserPreferences
import com.cyvora.app.core.model.AnalysisResult
import com.cyvora.app.core.model.AiAnalysisDetails
import com.cyvora.app.core.model.Dashboard
import com.cyvora.app.core.model.IncidentDto
import com.cyvora.app.core.model.ScanRecordDto
import com.cyvora.app.data.repository.CyvoraRepository
import com.cyvora.app.domain.validation.AuthValidation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import java.time.Instant

data class ScannerUiState(
    val loading: Boolean = false,
    val error: String? = null,
    val result: AnalysisResult? = null,
    val securityReport: SecurityScanReport? = null,
    val jobs: List<ScanJobEntity> = emptyList(),
    val history: List<ScanRecordDto> = emptyList(),
    val securityHistory: List<SecurityScanHistoryRecord> = emptyList(),
    val historyLoading: Boolean = false,
    val openedResult: AnalysisResult? = null,
    val notificationAccessEnabled: Boolean = false,
    val callScreeningSupported: Boolean = false,
    val callScreeningEnabled: Boolean = false,
    val contactsPermissionGranted: Boolean = false,
    val installedAppReviewAllowed: Boolean = false,
    val appInventoryConsentRequired: Boolean = false,
)

@HiltViewModel
class ScannerViewModel @Inject constructor(
    private val repository: CyvoraRepository,
    private val findingDao: ScamFindingDao,
    private val backgroundScanAccess: BackgroundScanAccess,
    private val installedAppRiskScanner: InstalledAppRiskScanner,
    private val userPreferences: UserPreferences,
) : ViewModel() {
    private val _state = MutableStateFlow(ScannerUiState())
    val state = _state.asStateFlow()

    init {
        refreshBackgroundAccess()
        viewModelScope.launch {
            repository.observeScanJobs().collect { jobs ->
                _state.value = _state.value.copy(jobs = jobs)
            }
        }
        viewModelScope.launch {
            userPreferences.installedAppReviewAllowed.collect { allowed ->
                _state.value = _state.value.copy(installedAppReviewAllowed = allowed)
            }
        }
    }

    fun quickScan(type: String, input: String, useAi: Boolean) {
        if (input.isNotBlank()) AuthValidation.scanInputError(type, input)?.let {
            _state.value = _state.value.copy(error = it)
            return
        }
        refreshBackgroundAccess()
        execute {
            _state.value = _state.value.copy(result = null, securityReport = null)
            val checks = loadSecurityChecks(full = false).toMutableList()
            val result = if (input.isBlank()) {
                null
            } else {
                try {
                    repository.quickScan(type, input, true).copy(toolName = "Quick Scan").also { contentResult ->
                        checks += contentResultCheck(contentResult)
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: IllegalStateException) {
                    checks += SecurityCheck(
                        "content-analysis",
                        "Message and URL analysis",
                        SecurityCheckStatus.UNAVAILABLE,
                        "The content analysis service could not be reached.",
                        "Try the content check again when the service is available.",
                    )
                    AnalysisResult(
                        scanId = null,
                        toolName = "Quick Scan",
                        classification = "UNKNOWN",
                        riskLevel = "UNKNOWN",
                        confidence = null,
                        summary = "The quick scan could not finish the content analysis.",
                        indicators = emptyList(),
                        recommendations = listOf("Try the quick scan again.", "Keep the original message or link available.", "Do not act on the link or request before independent verification."),
                        createdAt = null,
                        aiAnalysis = AiAnalysisDetails(
                            status = "unavailable",
                            summary = "The quick scan could not reach the analysis service. ${failure.message?.takeIf(String::isNotBlank)?.take(180) ?: ""}".trim(),
                            recommendedActions = listOf("Try again.", "Verify the request through an official channel."),
                        ),
                    )
                }
            }
            val report = buildSecurityScanReport(
                mode = "Quick scan",
                checks = checks,
                completedAt = Instant.now().toString(),
            )
            val reportWithAi = if (input.isBlank()) {
                val aiCheck = try {
                    SecurityCheck(
                        id = "ai-explanation",
                        title = "AI scan explanation",
                        status = SecurityCheckStatus.INFO,
                        details = repository.explainSecurityReport(report),
                    )
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    SecurityCheck(
                        id = "ai-explanation",
                        title = "AI scan explanation",
                        status = SecurityCheckStatus.INFO,
                        details = "AI analysis is temporarily unavailable.",
                    )
                }
                report.copy(checks = report.checks + aiCheck)
            } else {
                report
            }
            _state.value = _state.value.copy(
                result = result,
                securityReport = reportWithAi,
                error = null,
            )
            _state.value.securityReport?.let { repository.saveSecurityScanReport(it) }
            loadHistory()
        }
    }

    fun manualScan(type: String, input: String, useAi: Boolean) {
        AuthValidation.scanInputError(type, input)?.let {
            _state.value = _state.value.copy(error = it)
            return
        }
        execute {
            _state.value = _state.value.copy(
                result = null,
                securityReport = null,
                openedResult = null,
            )
            val result = repository.quickScan(type, input, useAi)
            _state.value = _state.value.copy(
                result = result,
                error = null,
            )
            loadHistory()
        }
    }

    fun fullScan(type: String, input: String) {
        if (input.isNotBlank()) AuthValidation.scanInputError(type, input)?.let {
            _state.value = _state.value.copy(error = it)
            return
        }
        refreshBackgroundAccess()
        execute {
            if (!userPreferences.isInstalledAppReviewAllowed()) {
                _state.value = _state.value.copy(
                    appInventoryConsentRequired = true,
                    error = null,
                )
                return@execute
            }
            runFullScan(type, input, includeInstalledAppScan = true)
        }
    }

    fun allowInstalledAppReviewAndRun(type: String, input: String) {
        execute {
            userPreferences.setInstalledAppReviewAllowed(true)
            _state.value = _state.value.copy(
                appInventoryConsentRequired = false,
                installedAppReviewAllowed = true,
            )
            runFullScan(type, input, includeInstalledAppScan = true)
        }
    }

    fun continueFullScanWithoutAppReview(type: String, input: String) {
        execute {
            _state.value = _state.value.copy(appInventoryConsentRequired = false)
            runFullScan(type, input, includeInstalledAppScan = false)
        }
    }

    fun disableInstalledAppReview() {
        viewModelScope.launch {
            userPreferences.setInstalledAppReviewAllowed(false)
            _state.value = _state.value.copy(installedAppReviewAllowed = false)
        }
    }

    private suspend fun runFullScan(
        type: String,
        input: String,
        includeInstalledAppScan: Boolean,
    ) {
        _state.value = _state.value.copy(result = null, securityReport = null)
        val checks = loadSecurityChecks(
            full = true,
            includeInstalledAppScan = includeInstalledAppScan,
        ).toMutableList()
        if (input.isNotBlank()) {
            try {
                val job = repository.queueFullScan(type, input, useAi = false)
                checks += SecurityCheck(
                    "deep-content-analysis",
                    "Advanced content analysis",
                    SecurityCheckStatus.PENDING,
                    "Queued for background threat intelligence and URL reputation analysis (${job.status}).",
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                checks += SecurityCheck(
                    "deep-content-analysis",
                    "Advanced content analysis",
                    SecurityCheckStatus.UNAVAILABLE,
                    "The cloud analysis job could not be queued.",
                    "Check the connection and configured analysis services, then try again.",
                )
            }
        }
        val report = buildSecurityScanReport(
            mode = "Full scan",
            checks = checks,
            completedAt = Instant.now().toString(),
        )
        val aiCheck = try {
            SecurityCheck(
                id = "ai-explanation",
                title = "AI scan explanation",
                status = SecurityCheckStatus.INFO,
                details = repository.explainSecurityReport(report),
            )
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: IllegalStateException) {
            SecurityCheck(
                id = "ai-explanation",
                title = "AI scan explanation",
                status = SecurityCheckStatus.INFO,
                details = "AI explanation unavailable: " +
                    (failure.message?.takeIf(String::isNotBlank)?.take(240)
                        ?: "The service could not respond."),
                recommendation = "Try again when the Cyvora AI service is available.",
            )
        }
        val completedReport = report.copy(checks = report.checks + aiCheck)
        _state.value = _state.value.copy(
            securityReport = completedReport,
            error = null,
        )
        repository.saveSecurityScanReport(completedReport)
    }

    fun refreshJob(jobId: String) {
        execute {
            repository.refreshScanJob(jobId)
            _state.value = _state.value.copy(error = null)
        }
    }

    fun cancelJob(jobId: String) {
        execute {
            repository.cancelScan(jobId)
            _state.value = _state.value.copy(error = null)
        }
    }

    fun loadHistory() {
        viewModelScope.launch {
            _state.value = _state.value.copy(historyLoading = true, error = null)
            val (scanHistory, securityHistory) = coroutineScope {
                suspend fun <T> load(block: suspend () -> T): Result<T> = try {
                    Result.success(block())
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    Result.failure(failure)
                }

                val scanHistory = async { load { repository.scanHistory() } }
                val securityHistory = async { load { repository.securityScanHistory() } }
                scanHistory.await() to securityHistory.await()
            }
            val failures = listOfNotNull(
                scanHistory.exceptionOrNull(),
                securityHistory.exceptionOrNull(),
            )
            _state.value = _state.value.copy(
                history = scanHistory.getOrElse { _state.value.history },
                securityHistory = securityHistory.getOrElse { _state.value.securityHistory },
                historyLoading = false,
                error = failures.joinToString("\n") { failure ->
                    failure.message?.takeIf(String::isNotBlank)
                        ?: "Scan history could not be loaded."
                }.ifEmpty { null },
            )
        }
    }

    fun openResult(scanId: String) {
        execute {
            _state.value = _state.value.copy(
                openedResult = repository.scanResult(scanId),
                error = null,
            )
        }
    }

    fun clearResult() {
        _state.value = _state.value.copy(
            result = null,
            securityReport = null,
            openedResult = null,
            error = null,
        )
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }

    fun refreshBackgroundAccess() {
        _state.value = _state.value.copy(
            notificationAccessEnabled = backgroundScanAccess.notificationAccessEnabled(),
            callScreeningSupported = backgroundScanAccess.callScreeningSupported(),
            callScreeningEnabled = backgroundScanAccess.callScreeningEnabled(),
            contactsPermissionGranted = backgroundScanAccess.contactsPermissionGranted(),
        )
    }

    private fun execute(block: suspend () -> Unit) {
        if (_state.value.loading) return
        viewModelScope.launch {
            _state.value = _state.value.copy(loading = true, error = null)
            try {
                block()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                _state.value = _state.value.copy(
                    error = failure.message?.takeIf(String::isNotBlank)
                        ?: "The scan request could not be completed. Try again later.",
                )
            } finally {
                _state.value = _state.value.copy(loading = false)
            }
        }
    }

    private suspend fun loadSecurityChecks(
        full: Boolean,
        includeInstalledAppScan: Boolean = false,
    ): List<SecurityCheck> = coroutineScope {
        val now = System.currentTimeMillis()
        val windowMillis = if (full) FULL_SCAN_WINDOW_MILLIS else QUICK_SCAN_WINDOW_MILLIS
        val findings = async {
            readSource("Locally stored scam findings could not be loaded.") {
                findingDao.deleteBefore(now - FINDING_RETENTION_MILLIS)
                findingDao.recentSince(
                    now - windowMillis,
                    limit = if (full) FULL_SCAN_FINDING_LIMIT else QUICK_SCAN_FINDING_LIMIT,
                )
            }
        }
        val dashboard = async {
            readSource("Recent scam alerts and scan history could not be loaded.") {
                repository.dashboard()
            }
        }
        val scanHistory = if (full) {
            async {
                readSource("Extended scan history could not be loaded.") {
                    repository.scanHistory()
                }
            }
        } else {
            null
        }
        val incidents = if (full) {
            async {
                readSource("Incident history could not be loaded.") {
                    repository.incidents()
                }
            }
        } else {
            null
        }
        val installedApps = if (full && includeInstalledAppScan) {
            async(Dispatchers.IO) {
                readSource("Installed-app metadata could not be reviewed.") {
                    installedAppRiskScanner.check()
                }
            }
        } else {
            null
        }

        buildList {
            when (val loaded = findings.await()) {
                is SourceResult.Available -> {
                    add(notificationMonitoringCheck(loaded.value, full))
                    add(callerMonitoringCheck(loaded.value))
                    loaded.value.forEach { add(findingCheck(it)) }
                }
                is SourceResult.Unavailable -> add(
                    unavailableCheck("local-scam-findings", "Background scam findings", loaded.reason),
                )
            }
            when (val loaded = dashboard.await()) {
                is SourceResult.Available -> {
                    add(alertsCheck(loaded.value))
                    if (!full) add(historyCheck(loaded.value))
                }
                is SourceResult.Unavailable -> {
                    add(unavailableCheck("recent-alerts", "Recent scam alerts", loaded.reason))
                    if (!full) {
                        add(unavailableCheck("scan-history", "Previous scam analyses", loaded.reason))
                    }
                }
            }
            if (full) {
                if (!includeInstalledAppScan) {
                    add(
                        unavailableCheck(
                            "installed-app-risk",
                            "Installed app risk review",
                            "Not reviewed because installed-app access was not allowed.",
                        ),
                    )
                } else {
                    when (val loaded = installedApps?.await()) {
                        is SourceResult.Available -> add(loaded.value)
                        is SourceResult.Unavailable -> add(
                            unavailableCheck(
                                "installed-app-risk",
                                "Installed app risk review",
                                loaded.reason,
                            ),
                        )
                        null -> Unit
                    }
                }
                when (val loaded = scanHistory?.await()) {
                    is SourceResult.Available -> add(extendedHistoryCheck(loaded.value))
                    is SourceResult.Unavailable -> add(
                        unavailableCheck("extended-scan-history", "Extended scan history", loaded.reason),
                    )
                    null -> Unit
                }
                when (val loaded = incidents?.await()) {
                    is SourceResult.Available -> add(incidentCheck(loaded.value))
                    is SourceResult.Unavailable -> add(
                        unavailableCheck("incident-history", "Incident correlation", loaded.reason),
                    )
                    null -> Unit
                }
            }
        }
    }

    private fun notificationMonitoringCheck(
        findings: List<ScamFindingEntity>,
        full: Boolean,
    ): SecurityCheck {
        val notificationFindings = findings.filterNot { it.source == "Phone" }
        val timeRange = if (full) "30 days" else "24 hours"
        return when {
            !_state.value.notificationAccessEnabled -> SecurityCheck(
                "notification-monitoring",
                "Message and link monitoring",
                SecurityCheckStatus.UNAVAILABLE,
                "Notification access is off. New scam messages and links from apps are not being checked.",
                "Enable notification access to scan new app notifications locally.",
            )
            notificationFindings.isEmpty() -> SecurityCheck(
                "notification-monitoring",
                "Message and link monitoring",
                SecurityCheckStatus.CLEAR,
                "No likely scam signals were found in app notifications from the last $timeRange. Local checks can miss scams.",
            )
            else -> SecurityCheck(
                "notification-monitoring",
                "Message and link monitoring",
                SecurityCheckStatus.WARNING,
                "${notificationFindings.size} possible scam signal(s) found in app notifications from the last $timeRange.",
                "Review each finding before opening links or sharing codes or payment information.",
            )
        }
    }

    private fun callerMonitoringCheck(findings: List<ScamFindingEntity>): SecurityCheck {
        val unverifiedCalls = findings.count {
            it.source == "Phone" && it.category == "Unverified caller"
        }
        val withheldCalls = findings.count {
            it.source == "Phone" && it.category == "Hidden caller ID"
        }
        return when {
            !_state.value.callScreeningSupported -> SecurityCheck(
                "caller-monitoring",
                "Unknown caller screening",
                SecurityCheckStatus.UNAVAILABLE,
                "Cellular caller screening is not supported on this Android version.",
            )
            !_state.value.callScreeningEnabled -> SecurityCheck(
                "caller-monitoring",
                "Unknown caller screening",
                SecurityCheckStatus.UNAVAILABLE,
                "Cyvora is not enabled as the call-screening app; calls are not checked.",
                "Enable caller screening to identify numbers not saved in Contacts.",
            )
            !_state.value.contactsPermissionGranted -> SecurityCheck(
                "caller-monitoring",
                "Unknown caller screening",
                SecurityCheckStatus.UNAVAILABLE,
                "Contacts access is off, so Cyvora cannot tell whether a caller is saved.",
                "Allow local contact matching to check unknown cellular callers.",
            )
            else -> SecurityCheck(
                "caller-monitoring",
                "Unknown caller screening",
                SecurityCheckStatus.INFO,
                "$unverifiedCalls incoming call(s) were not matched to saved contacts; $withheldCalls withheld caller ID(s). This does not confirm a scam.",
                "Do not share passwords, verification codes, or payment details with an unverified caller.",
            )
        }
    }

    private fun findingCheck(finding: ScamFindingEntity) = SecurityCheck(
        id = "background-${finding.id}",
        title = "${finding.source}: ${finding.category}",
        status = when (finding.severity.uppercase()) {
            "HIGH" -> SecurityCheckStatus.HIGH
            "WARNING" -> SecurityCheckStatus.WARNING
            else -> SecurityCheckStatus.INFO
        },
        details = finding.summary,
        recommendation = when {
            finding.category == "Hidden caller ID" ->
                "Let unknown callers leave a voicemail; never share verification codes."
            finding.severity.equals("WARNING", ignoreCase = true) ->
                "Verify the sender and destination using an official channel before acting."
            else -> null
        },
    )

    private fun alertsCheck(dashboard: Dashboard): SecurityCheck {
            val alerts = dashboard.alerts
            val urgent = alerts.filter {
                it.severity.equals("HIGH", ignoreCase = true) ||
                    it.severity.equals("CRITICAL", ignoreCase = true)
            }
            val unread = alerts.count { it.readAt == null }
            return when {
                urgent.isNotEmpty() -> SecurityCheck(
                    "recent-alerts",
                    "Recent security alerts",
                    SecurityCheckStatus.HIGH,
                    "${urgent.size} recent high-severity alert(s); $unread alert(s) are unread.",
                    "Review the alert details and follow their recommendations.",
                )
                alerts.isNotEmpty() -> SecurityCheck(
                    "recent-alerts",
                    "Recent security alerts",
                    SecurityCheckStatus.WARNING,
                    "${alerts.size} recent alert(s); $unread alert(s) are unread.",
                    "Review unread alerts in the Alerts section.",
                )
                else -> SecurityCheck(
                    "recent-alerts",
                    "Recent security alerts",
                    SecurityCheckStatus.CLEAR,
                    "No recent security alerts were returned.",
                )
            }
        }

    private fun historyCheck(dashboard: Dashboard): SecurityCheck {
            val scans = dashboard.scans
            val urgent = scans.count {
                it.riskLevel.equals("HIGH", ignoreCase = true) ||
                    it.riskLevel.equals("CRITICAL", ignoreCase = true)
            }
            return when {
                urgent > 0 -> SecurityCheck(
                    "scan-history",
                    "Recent scan history",
                    SecurityCheckStatus.WARNING,
                    "$urgent recent scan(s) were classified as high risk.",
                    "Review the saved scan reports.",
                )
                scans.isEmpty() -> SecurityCheck(
                    "scan-history",
                    "Recent scan history",
                    SecurityCheckStatus.INFO,
                    "No recent scan records are available.",
                )
                else -> SecurityCheck(
                    "scan-history",
                    "Recent scan history",
                    SecurityCheckStatus.CLEAR,
                    "${scans.size} recent scan record(s) were reviewed.",
                )
            }
        }

    private fun extendedHistoryCheck(scans: List<ScanRecordDto>): SecurityCheck {
        if (scans.isEmpty()) {
            return SecurityCheck(
                "extended-scan-history",
                "Extended scan history",
                SecurityCheckStatus.INFO,
                "No saved scan records were available for deeper correlation.",
            )
        }

        val highRiskScans = scans.count {
            it.riskLevel.equals("HIGH", ignoreCase = true) ||
                it.riskLevel.equals("CRITICAL", ignoreCase = true)
        }
        val reviewScans = scans.count {
            it.riskLevel.equals("MEDIUM", ignoreCase = true) ||
                it.riskLevel.equals("REVIEW", ignoreCase = true) ||
                it.riskLevel.equals("SUSPICIOUS", ignoreCase = true)
        }
        val recognizedScans = scans.count {
            it.riskLevel.uppercase() in RECOGNIZED_SCAN_RISK_LEVELS
        }
        val repeatedIndicators = scans.asSequence()
            .filter {
                it.riskLevel.equals("HIGH", ignoreCase = true) ||
                    it.riskLevel.equals("CRITICAL", ignoreCase = true) ||
                    it.riskLevel.equals("MEDIUM", ignoreCase = true) ||
                    it.riskLevel.equals("REVIEW", ignoreCase = true) ||
                    it.riskLevel.equals("SUSPICIOUS", ignoreCase = true)
            }
            .flatMap { scan ->
                scan.indicators.asSequence()
                    .map { it.trim().lowercase() }
                    .filter { it.isNotBlank() }
                    .distinct()
            }
            .groupingBy { it }
            .eachCount()
            .count { it.value > 1 }
        val status = when {
            highRiskScans > 0 || reviewScans > 0 || repeatedIndicators > 0 ->
                SecurityCheckStatus.WARNING
            recognizedScans < scans.size -> SecurityCheckStatus.UNAVAILABLE
            else -> SecurityCheckStatus.CLEAR
        }
        val unrecognizedScans = scans.size - recognizedScans

        return SecurityCheck(
            id = "extended-scan-history",
            title = "Extended scan history",
            status = status,
            details = buildString {
                append("${scans.size} saved scan record(s) reviewed; ")
                append("$highRiskScans high/critical and $reviewScans review/suspicious result(s)")
                append(" found, with $repeatedIndicators indicator(s) repeated across flagged scans.")
                if (unrecognizedScans > 0) {
                    append(" $unrecognizedScans record(s) had an unrecognized risk level.")
                }
            },
            recommendation = if (status == SecurityCheckStatus.WARNING) {
                "Review the saved reports; past scan results are historical signals, not proof of an active threat."
            } else {
                null
            },
        )
    }

    private fun incidentCheck(incidents: List<IncidentDto>): SecurityCheck {
            val openIncidents = incidents.filter {
                it.status.uppercase() !in setOf("RESOLVED", "CLOSED")
            }
            val urgent = openIncidents.count {
                it.severity.equals("HIGH", ignoreCase = true) ||
                    it.severity.equals("CRITICAL", ignoreCase = true)
            }
            return when {
                urgent > 0 -> SecurityCheck(
                    "incident-history",
                    "Historical incident correlation",
                    SecurityCheckStatus.HIGH,
                    "$urgent unresolved high-severity incident(s) were found.",
                    "Review the incident history and resolution status.",
                )
                openIncidents.isNotEmpty() -> SecurityCheck(
                    "incident-history",
                    "Historical incident correlation",
                    SecurityCheckStatus.WARNING,
                    "${openIncidents.size} unresolved incident(s) were found.",
                    "Review open incidents for updates.",
                )
                else -> SecurityCheck(
                    "incident-history",
                    "Historical incident correlation",
                    SecurityCheckStatus.CLEAR,
                    "No unresolved incidents were returned.",
                )
            }
        }

    private fun contentResultCheck(result: AnalysisResult) = when {
            result.riskLevel.equals("CRITICAL", ignoreCase = true) ||
                result.riskLevel.equals("HIGH", ignoreCase = true) ||
                result.classification.equals("MALICIOUS", ignoreCase = true) ||
                result.classification.equals("SCAM", ignoreCase = true) ->
                SecurityCheck(
                    "content-analysis",
                    "Message and URL analysis",
                    SecurityCheckStatus.HIGH,
                    "${result.classification} · ${result.summary}",
                    result.recommendations.firstOrNull(),
                )
            result.riskLevel.equals("MEDIUM", ignoreCase = true) ||
                result.riskLevel.equals("REVIEW", ignoreCase = true) ||
                result.classification.equals("SUSPICIOUS", ignoreCase = true) ->
                SecurityCheck(
                    "content-analysis",
                    "Message and URL analysis",
                    SecurityCheckStatus.WARNING,
                    "${result.classification} · ${result.summary}",
                    result.recommendations.firstOrNull(),
                )
            result.riskLevel.equals("LOW", ignoreCase = true) ||
                result.classification.equals("SAFE", ignoreCase = true) ->
                SecurityCheck(
                    "content-analysis",
                    "Message and URL analysis",
                    SecurityCheckStatus.CLEAR,
                    "${result.classification} · ${result.summary}",
                )
            else -> SecurityCheck(
                "content-analysis",
                "Message and URL analysis",
                SecurityCheckStatus.UNAVAILABLE,
                "${result.classification} · ${result.summary}",
            )
        }

    private fun unavailableCheck(id: String, title: String, reason: String) =
            SecurityCheck(id, title, SecurityCheckStatus.UNAVAILABLE, reason)

    private suspend fun <T> readSource(
            unavailableMessage: String,
            block: suspend () -> T,
        ): SourceResult<T> = try {
            SourceResult.Available(block())
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            SourceResult.Unavailable(unavailableMessage)
        }

    private sealed interface SourceResult<out T> {
        data class Available<T>(val value: T) : SourceResult<T>
        data class Unavailable(val reason: String) : SourceResult<Nothing>
    }

    private companion object {
        val RECOGNIZED_SCAN_RISK_LEVELS = setOf(
            "HIGH",
            "CRITICAL",
            "MEDIUM",
            "REVIEW",
            "SUSPICIOUS",
            "LOW",
            "SAFE",
            "CLEAR",
        )
        const val QUICK_SCAN_FINDING_LIMIT = 100
        const val FULL_SCAN_FINDING_LIMIT = 500
        const val QUICK_SCAN_WINDOW_MILLIS = 24 * 60 * 60 * 1000L
        const val FULL_SCAN_WINDOW_MILLIS = 30 * QUICK_SCAN_WINDOW_MILLIS
        const val FINDING_RETENTION_MILLIS = 30 * QUICK_SCAN_WINDOW_MILLIS
    }
}
