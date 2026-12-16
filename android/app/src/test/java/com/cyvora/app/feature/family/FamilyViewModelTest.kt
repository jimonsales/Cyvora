package com.cyvora.app.feature.family

import com.cyvora.app.core.model.FamilyDto
import com.cyvora.app.data.repository.CyvoraRepository
import com.cyvora.app.data.repository.FamilyOverview
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FamilyViewModelTest {
    @Test
    fun createFamilyUsesTheCreatedOverviewWithoutASecondNetworkRead() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val repository = mockk<CyvoraRepository>(relaxed = true)
            val initialOverview = FamilyOverview(
                family = null,
                members = emptyList(),
                invitations = emptyList(),
                role = null,
            )
            val createdOverview = FamilyOverview(
                family = FamilyDto(
                    id = "family-1",
                    name = "Test family",
                    ownerId = "owner-1",
                    shareReports = false,
                    createdAt = "2026-12-13T00:00:00Z",
                ),
                members = emptyList(),
                invitations = emptyList(),
                role = "owner",
            )
            coEvery { repository.family() } returns initialOverview
            coEvery { repository.createFamily("Test family") } returns createdOverview

            val viewModel = FamilyViewModel(repository)
            advanceUntilIdle()

            viewModel.createFamily("Test family")
            advanceUntilIdle()

            assertEquals(createdOverview, viewModel.state.value.family)
            assertEquals("Family created.", viewModel.state.value.notice)
            assertFalse(viewModel.state.value.loading)
            coVerify(exactly = 1) { repository.family() }
            coVerify(exactly = 1) { repository.createFamily("Test family") }
        } finally {
            Dispatchers.resetMain()
        }
    }
}
