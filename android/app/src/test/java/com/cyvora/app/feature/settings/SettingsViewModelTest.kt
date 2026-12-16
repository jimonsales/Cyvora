package com.cyvora.app.feature.settings

import com.cyvora.app.core.model.Dashboard
import com.cyvora.app.core.model.UserSettingsDto
import com.cyvora.app.data.repository.AuthRepository
import com.cyvora.app.data.repository.CyvoraRepository
import com.cyvora.app.data.repository.MfaEnrollment
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {
    @Test
    fun enrollmentShowsSecretAndVerificationEnablesMfa() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = mockk<CyvoraRepository>(relaxed = true)
            coEvery { repository.dashboard() } returns Dashboard(
                profile = null,
                settings = UserSettingsDto(),
                scans = emptyList(),
                alerts = emptyList(),
            )
            val authRepository = mockk<AuthRepository>(relaxed = true)
            coEvery { authRepository.mfaEnabled() } returns false
            coEvery { authRepository.beginMfaEnrollment() } returns
                MfaEnrollment("factor-1", "TOTP-SETUP-KEY")

            val viewModel = SettingsViewModel(repository, authRepository)
            advanceUntilIdle()

            viewModel.beginMfaEnrollment()
            advanceUntilIdle()
            assertEquals("TOTP-SETUP-KEY", viewModel.state.value.mfaEnrollment?.secret)

            viewModel.updateMfaCode("123456")
            viewModel.verifyMfaEnrollment()
            advanceUntilIdle()

            coVerify(exactly = 1) {
                authRepository.verifyMfaEnrollment("factor-1", "123456")
            }
            assertTrue(viewModel.state.value.mfaEnabled)
            assertEquals(null, viewModel.state.value.mfaEnrollment)
            assertFalse(viewModel.state.value.loading)
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun enrollmentRequiresSixDigitCodeBeforeCallingRepository() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = mockk<CyvoraRepository>(relaxed = true)
            coEvery { repository.dashboard() } returns Dashboard(
                profile = null,
                settings = UserSettingsDto(),
                scans = emptyList(),
                alerts = emptyList(),
            )
            val authRepository = mockk<AuthRepository>(relaxed = true)
            coEvery { authRepository.mfaEnabled() } returns false
            coEvery { authRepository.beginMfaEnrollment() } returns
                MfaEnrollment("factor-1", "TOTP-SETUP-KEY")

            val viewModel = SettingsViewModel(repository, authRepository)
            advanceUntilIdle()

            viewModel.beginMfaEnrollment()
            advanceUntilIdle()
            viewModel.updateMfaCode("12a")
            viewModel.verifyMfaEnrollment()
            advanceUntilIdle()

            coVerify(exactly = 0) { authRepository.verifyMfaEnrollment(any(), any()) }
            assertEquals("12", viewModel.state.value.mfaCode)
            assertFalse(viewModel.state.value.mfaEnabled)
            assertEquals("Enter the six-digit authenticator code.", viewModel.state.value.mfaError)
        } finally {
            Dispatchers.resetMain()
        }
    }
}
