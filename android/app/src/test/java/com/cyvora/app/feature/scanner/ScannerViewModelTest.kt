package com.cyvora.app.feature.scanner

import com.cyvora.app.core.model.Dashboard
import com.cyvora.app.core.database.ScamFindingDao
import com.cyvora.app.core.database.ScamFindingEntity
import com.cyvora.app.core.database.ScanJobEntity
import com.cyvora.app.core.datastore.UserPreferences
import com.cyvora.app.core.model.AiAnalysisDetails
import com.cyvora.app.core.model.AnalysisResult
import com.cyvora.app.core.model.ScanRecordDto
import com.cyvora.app.data.repository.CyvoraRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.just
import io.mockk.Runs
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ScannerViewModelTest {
    @Test
    fun firstFullScanRequestsConsentBeforeCheckingInstalledApps() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = mockk<CyvoraRepository>()
            val findingDao = mockk<ScamFindingDao>()
            val backgroundAccess = mockk<BackgroundScanAccess>()
            val installedAppRiskScanner = mockk<InstalledAppRiskScanner>()
            val userPreferences = mockk<UserPreferences>()
            configureSecuritySources(
                repository,
                findingDao,
                backgroundAccess,
                installedAppRiskScanner,
                userPreferences,
            )
            every { userPreferences.installedAppReviewAllowed } returns flowOf(false)
            coEvery { userPreferences.isInstalledAppReviewAllowed() } returns false

            val viewModel = ScannerViewModel(
                repository,
                findingDao,
                backgroundAccess,
                installedAppRiskScanner,
                userPreferences,
            )
            viewModel.fullScan("message", "")
            advanceUntilIdle()

            assertTrue(viewModel.state.value.appInventoryConsentRequired)
            assertNull(viewModel.state.value.securityReport)
            coVerify(exactly = 0) { installedAppRiskScanner.check() }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun allowingInstalledAppReviewPersistsConsentAndRunsTheScan() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = mockk<CyvoraRepository>()
            val findingDao = mockk<ScamFindingDao>()
            val backgroundAccess = mockk<BackgroundScanAccess>()
            val installedAppRiskScanner = mockk<InstalledAppRiskScanner>()
            val userPreferences = mockk<UserPreferences>()
            configureSecuritySources(
                repository,
                findingDao,
                backgroundAccess,
                installedAppRiskScanner,
                userPreferences,
            )
            every { userPreferences.installedAppReviewAllowed } returns flowOf(false)
            coEvery { userPreferences.isInstalledAppReviewAllowed() } returns false

            val viewModel = ScannerViewModel(
                repository,
                findingDao,
                backgroundAccess,
                installedAppRiskScanner,
                userPreferences,
            )
            viewModel.fullScan("message", "")
            advanceUntilIdle()
            viewModel.allowInstalledAppReviewAndRun("message", "")
            advanceUntilIdle()

            assertFalse(viewModel.state.value.appInventoryConsentRequired)
            assertTrue(viewModel.state.value.securityReport?.checks?.any {
                it.id == "installed-app-risk"
            } == true)
            coVerify(exactly = 1) { userPreferences.setInstalledAppReviewAllowed(true) }
            coVerify(exactly = 1) { installedAppRiskScanner.check() }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun decliningInstalledAppReviewRunsOtherChecksWithoutInventory() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = mockk<CyvoraRepository>()
            val findingDao = mockk<ScamFindingDao>()
            val backgroundAccess = mockk<BackgroundScanAccess>()
            val installedAppRiskScanner = mockk<InstalledAppRiskScanner>()
            val userPreferences = mockk<UserPreferences>()
            configureSecuritySources(
                repository,
                findingDao,
                backgroundAccess,
                installedAppRiskScanner,
                userPreferences,
            )
            every { userPreferences.installedAppReviewAllowed } returns flowOf(false)
            coEvery { userPreferences.isInstalledAppReviewAllowed() } returns false

            val viewModel = ScannerViewModel(
                repository,
                findingDao,
                backgroundAccess,
                installedAppRiskScanner,
                userPreferences,
            )
            viewModel.fullScan("message", "")
            advanceUntilIdle()
            viewModel.continueFullScanWithoutAppReview("message", "")
            advanceUntilIdle()

            assertFalse(viewModel.state.value.appInventoryConsentRequired)
            assertNotNull(viewModel.state.value.securityReport)
            assertTrue(viewModel.state.value.securityReport?.checks?.any {
                it.id == "installed-app-risk" &&
                    it.status == SecurityCheckStatus.UNAVAILABLE &&
                    it.details.contains("not allowed", ignoreCase = true)
            } == true)
            coVerify(exactly = 0) { installedAppRiskScanner.check() }
            coVerify(exactly = 0) { userPreferences.setInstalledAppReviewAllowed(any()) }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun quickScanWithoutContentRunsChecksWithoutCallingContentAnalysis() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = mockk<CyvoraRepository>()
            val findingDao = mockk<ScamFindingDao>()
            val backgroundAccess = mockk<BackgroundScanAccess>()
            val installedAppRiskScanner = mockk<InstalledAppRiskScanner>()
            val userPreferences = mockk<UserPreferences>()
            configureSecuritySources(
                repository,
                findingDao,
                backgroundAccess,
                installedAppRiskScanner,
                userPreferences,
            )

            val viewModel = ScannerViewModel(
                repository,
                findingDao,
                backgroundAccess,
                installedAppRiskScanner,
                userPreferences,
            )
            viewModel.quickScan("message", "", useAi = false)
            advanceUntilIdle()

            val report = viewModel.state.value.securityReport
            assertNotNull(report)
            assertEquals("Quick scan", report?.mode)
            assertNull(viewModel.state.value.result)
            assertFalse(report?.checks?.any { it.id == "content-analysis" } == true)
            assertTrue(
                report?.checks?.any {
                    it.id == "notification-monitoring" &&
                        it.status == SecurityCheckStatus.UNAVAILABLE
                } == true,
            )
            coVerify(exactly = 0) { repository.quickScan(any(), any(), any()) }
            coVerify(exactly = 1) { repository.saveSecurityScanReport(any()) }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun manualScanReturnsOnlyContentAnalysisAndRequestsOptionalAi() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = mockk<CyvoraRepository>()
            val findingDao = mockk<ScamFindingDao>()
            val backgroundAccess = mockk<BackgroundScanAccess>()
            val installedAppRiskScanner = mockk<InstalledAppRiskScanner>()
            val userPreferences = mockk<UserPreferences>()
            configureSecuritySources(
                repository,
                findingDao,
                backgroundAccess,
                installedAppRiskScanner,
                userPreferences,
            )
            val content = "Verify your account at https://example.test"
            val expected = AnalysisResult(
                scanId = "manual-scan-1",
                classification = "SUSPICIOUS",
                riskLevel = "MEDIUM",
                confidence = 82,
                summary = "The message contains an unverified account request.",
                indicators = listOf("Account verification request"),
                recommendations = listOf("Verify through the official app."),
                createdAt = "2026-12-16T00:00:00Z",
                aiAnalysis = AiAnalysisDetails(
                    status = "available",
                    provider = "groq",
                    providersTried = listOf("gemini", "groq"),
                    signals = listOf("Urgent or coercive language"),
                    summary = "The message asks you to verify an account using an unverified link.",
                    recommendedActions = listOf("Open the official app instead."),
                ),
            )
            coEvery { repository.quickScan("message", content, true) } returns expected

            val viewModel = ScannerViewModel(
                repository,
                findingDao,
                backgroundAccess,
                installedAppRiskScanner,
                userPreferences,
            )
            viewModel.manualScan("message", content, useAi = true)
            advanceUntilIdle()

            assertEquals(expected, viewModel.state.value.result)
            assertNull(viewModel.state.value.securityReport)
            coVerify(exactly = 1) { repository.quickScan("message", content, true) }
            coVerify(exactly = 0) { repository.dashboard() }
            coVerify(exactly = 0) { repository.saveSecurityScanReport(any()) }
            coVerify(exactly = 0) { findingDao.recentSince(any(), any()) }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun historyLoadsSecurityReportsWhenLegacyScanHistoryFails() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = mockk<CyvoraRepository>()
            val findingDao = mockk<ScamFindingDao>()
            val backgroundAccess = mockk<BackgroundScanAccess>()
            val installedAppRiskScanner = mockk<InstalledAppRiskScanner>()
            val userPreferences = mockk<UserPreferences>()
            configureSecuritySources(
                repository,
                findingDao,
                backgroundAccess,
                installedAppRiskScanner,
                userPreferences,
            )
            val report = SecurityScanHistoryRecord(
                id = "report-1",
                mode = "Full scan",
                riskLevel = "LOW",
                checks = emptyList(),
                completedAt = "2026-12-14T01:00:00Z",
            )
            coEvery { repository.scanHistory() } throws
                IllegalStateException("Legacy scan history is unavailable.")
            coEvery { repository.securityScanHistory() } returns listOf(report)

            val viewModel = ScannerViewModel(
                repository,
                findingDao,
                backgroundAccess,
                installedAppRiskScanner,
                userPreferences,
            )
            viewModel.loadHistory()
            advanceUntilIdle()

            assertEquals(listOf(report), viewModel.state.value.securityHistory)
            assertEquals("Legacy scan history is unavailable.", viewModel.state.value.error)
            assertFalse(viewModel.state.value.historyLoading)
            coVerify(exactly = 1) { repository.scanHistory() }
            coVerify(exactly = 1) { repository.securityScanHistory() }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun fullScanWithoutContentDoesNotQueueContentAnalysis() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = mockk<CyvoraRepository>()
            val findingDao = mockk<ScamFindingDao>()
            val backgroundAccess = mockk<BackgroundScanAccess>()
            val installedAppRiskScanner = mockk<InstalledAppRiskScanner>()
            val userPreferences = mockk<UserPreferences>()
            configureSecuritySources(
                repository,
                findingDao,
                backgroundAccess,
                installedAppRiskScanner,
                userPreferences,
            )
            coEvery { repository.incidents() } returns emptyList()

            val viewModel = ScannerViewModel(
                repository,
                findingDao,
                backgroundAccess,
                installedAppRiskScanner,
                userPreferences,
            )
            viewModel.fullScan("message", "")
            advanceUntilIdle()

            val report = viewModel.state.value.securityReport
            assertNotNull(report)
            assertEquals("Full scan", report?.mode)
            assertFalse(report?.checks?.any { it.id == "deep-content-analysis" } == true)
            assertTrue(report?.checks?.any { it.id == "installed-app-risk" } == true)
            assertTrue(report?.checks?.any { it.id == "ai-explanation" } == true)
            coVerify(exactly = 0) { repository.queueFullScan(any(), any()) }
            coVerify(exactly = 1) { installedAppRiskScanner.check() }
            coVerify(exactly = 1) { repository.saveSecurityScanReport(any()) }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun fullScanRetainsResultsAndShowsWhyAiExplanationFailed() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = mockk<CyvoraRepository>()
            val findingDao = mockk<ScamFindingDao>()
            val backgroundAccess = mockk<BackgroundScanAccess>()
            val installedAppRiskScanner = mockk<InstalledAppRiskScanner>()
            val userPreferences = mockk<UserPreferences>()
            configureSecuritySources(
                repository,
                findingDao,
                backgroundAccess,
                installedAppRiskScanner,
                userPreferences,
            )
            coEvery { repository.explainSecurityReport(any()) } throws
                IllegalStateException("The AI assistant is not configured.")
            coEvery { repository.scanHistory() } returns emptyList()
            coEvery { repository.securityScanHistory() } returns emptyList()

            val viewModel = ScannerViewModel(
                repository,
                findingDao,
                backgroundAccess,
                installedAppRiskScanner,
                userPreferences,
            )
            viewModel.fullScan("message", "")
            advanceUntilIdle()

            val report = viewModel.state.value.securityReport
            val aiCheck = report?.checks?.first { it.id == "ai-explanation" }
            assertNotNull(report)
            assertTrue(aiCheck?.details?.contains("AI assistant is not configured.") == true)
            coVerify(exactly = 1) { repository.saveSecurityScanReport(any()) }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun fullScanQueuesSharedContentWithoutSendingItToAi() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = mockk<CyvoraRepository>()
            val findingDao = mockk<ScamFindingDao>()
            val backgroundAccess = mockk<BackgroundScanAccess>()
            val installedAppRiskScanner = mockk<InstalledAppRiskScanner>()
            val userPreferences = mockk<UserPreferences>()
            configureSecuritySources(
                repository,
                findingDao,
                backgroundAccess,
                installedAppRiskScanner,
                userPreferences,
            )
            coEvery { repository.incidents() } returns emptyList()
            val sharedContent = "Verify your account at https://bit.ly/secure-account"
            coEvery {
                repository.queueFullScan("message", sharedContent, useAi = false)
            } returns ScanJobEntity(
                jobId = "job-1",
                scanType = "message",
                status = "queued",
                scanId = null,
                createdAt = null,
                errorCode = null,
            )

            val viewModel = ScannerViewModel(
                repository,
                findingDao,
                backgroundAccess,
                installedAppRiskScanner,
                userPreferences,
            )
            viewModel.fullScan("message", sharedContent)
            advanceUntilIdle()

            coVerify(exactly = 1) {
                repository.queueFullScan("message", sharedContent, useAi = false)
            }
            assertTrue(viewModel.state.value.securityReport?.checks?.any {
                it.id == "ai-explanation" && it.details == "Review any flagged indicators."
            } == true)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun fullScanCorrelatesSavedHistoryAndLoadsMoreLocalFindings() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = mockk<CyvoraRepository>()
            val findingDao = mockk<ScamFindingDao>()
            val backgroundAccess = mockk<BackgroundScanAccess>()
            val installedAppRiskScanner = mockk<InstalledAppRiskScanner>()
            val userPreferences = mockk<UserPreferences>()
            configureSecuritySources(
                repository,
                findingDao,
                backgroundAccess,
                installedAppRiskScanner,
                userPreferences,
            )
            coEvery { repository.scanHistory() } returns listOf(
                ScanRecordDto(
                    id = "scan-1",
                    scanType = "url",
                    riskLevel = "HIGH",
                    indicators = listOf("repeated-signal", "first-signal"),
                    createdAt = "2026-12-12T10:00:00Z",
                ),
                ScanRecordDto(
                    id = "scan-2",
                    scanType = "message",
                    riskLevel = "REVIEW",
                    indicators = listOf("repeated-signal", "second-signal"),
                    createdAt = "2026-12-13T10:00:00Z",
                ),
            )

            val viewModel = ScannerViewModel(
                repository,
                findingDao,
                backgroundAccess,
                installedAppRiskScanner,
                userPreferences,
            )
            viewModel.fullScan("message", "")
            advanceUntilIdle()

            val report = viewModel.state.value.securityReport
            val historyCheck = report?.checks?.first { it.id == "extended-scan-history" }
            assertEquals(SecurityCheckStatus.WARNING, historyCheck?.status)
            assertTrue(historyCheck?.details?.contains("1 indicator(s) repeated") == true)
            coVerify(exactly = 1) { repository.scanHistory() }
            coVerify(exactly = 1) { findingDao.recentSince(any(), 500) }
            coVerify(exactly = 1) { installedAppRiskScanner.check() }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun quickScanDisplaysStoredScamSignalsWithoutRaisingThemToConfirmedThreats() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = mockk<CyvoraRepository>()
            val findingDao = mockk<ScamFindingDao>()
            val backgroundAccess = mockk<BackgroundScanAccess>()
            val installedAppRiskScanner = mockk<InstalledAppRiskScanner>()
            val userPreferences = mockk<UserPreferences>()
            configureSecuritySources(
                repository,
                findingDao,
                backgroundAccess,
                installedAppRiskScanner,
                userPreferences,
            )
            every { backgroundAccess.notificationAccessEnabled() } returns true
            coEvery { findingDao.recentSince(any(), any()) } returns listOf(
                ScamFindingEntity(
                    id = "finding-1",
                    source = "Messages",
                    category = "Urgent payment request",
                    severity = "WARNING",
                    summary = "Possible scam signals detected locally.",
                    detectedAt = System.currentTimeMillis(),
                ),
            )

            val viewModel = ScannerViewModel(
                repository,
                findingDao,
                backgroundAccess,
                installedAppRiskScanner,
                userPreferences,
            )
            viewModel.quickScan("message", "", useAi = false)
            advanceUntilIdle()

            val report = viewModel.state.value.securityReport
            assertEquals("REVIEW", report?.riskLevel)
            assertTrue(report?.checks?.any { it.title == "Messages: Urgent payment request" } == true)
            assertNull(viewModel.state.value.result)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun riskAggregationPrioritizesHighRiskOverUnavailableChecks() {
        val report = buildSecurityScanReport(
            mode = "Full scan",
            checks = listOf(
                SecurityCheck("known-threat", "Known threat", SecurityCheckStatus.HIGH, "Threat found."),
                SecurityCheck("breach", "Breach intelligence", SecurityCheckStatus.UNAVAILABLE, "Not configured."),
            ),
            completedAt = "2026-12-13T00:00:00Z",
        )

        assertEquals("HIGH", report.riskLevel)
    }

    @Test
    fun aiPromptContainsOnlySanitizedCheckStatusesAndCounts() {
        val report = SecurityScanReport(
            mode = "Full scan",
            riskLevel = "REVIEW",
            checks = listOf(
                SecurityCheck(
                    id = "installed-app-risk",
                    title = "Installed app risk review",
                    status = SecurityCheckStatus.WARNING,
                    details = "PrivatePackage: com.example.secret and private message contents",
                ),
                SecurityCheck(
                    id = "background-private-id",
                    title = "Private sender name",
                    status = SecurityCheckStatus.HIGH,
                    details = "Urgent wire payment to account 123456",
                ),
            ),
            completedAt = "2026-12-13T00:00:00Z",
        )

        val prompt = buildSanitizedAiPrompt(report)

        assertTrue(prompt.contains("installed_app_permissions=WARNING"))
        assertTrue(prompt.contains("HIGH=1"))
        assertFalse(prompt.contains("com.example.secret"))
        assertFalse(prompt.contains("private message contents"))
        assertFalse(prompt.contains("123456"))
    }

    private fun configureSecuritySources(
        repository: CyvoraRepository,
        findingDao: ScamFindingDao,
        backgroundAccess: BackgroundScanAccess,
        installedAppRiskScanner: InstalledAppRiskScanner,
        userPreferences: UserPreferences,
    ) {
        every { repository.observeScanJobs() } returns flowOf(emptyList())
        coEvery { repository.dashboard() } returns Dashboard(
            profile = null,
            settings = null,
            scans = emptyList(),
            alerts = emptyList(),
        )
        coEvery { repository.scanHistory() } returns emptyList()
        coEvery { repository.securityScanHistory() } returns emptyList()
        coEvery { repository.explainSecurityReport(any()) } returns "Review any flagged indicators."
        coEvery { repository.saveSecurityScanReport(any()) } just Runs
        coEvery { repository.incidents() } returns emptyList()
        coEvery { findingDao.deleteBefore(any()) } just Runs
        coEvery { findingDao.recentSince(any(), any()) } returns emptyList()
        every { backgroundAccess.notificationAccessEnabled() } returns false
        every { backgroundAccess.callScreeningSupported() } returns false
        every { backgroundAccess.callScreeningEnabled() } returns false
        every { backgroundAccess.contactsPermissionGranted() } returns false
        every { userPreferences.installedAppReviewAllowed } returns flowOf(true)
        coEvery { userPreferences.isInstalledAppReviewAllowed() } returns true
        coEvery { userPreferences.setInstalledAppReviewAllowed(any()) } just Runs
        every { installedAppRiskScanner.check() } returns SecurityCheck(
            id = "installed-app-risk",
            title = "Installed app risk review",
            status = SecurityCheckStatus.CLEAR,
            details = "No selected indicators were found.",
        )
    }
}
