package com.cyvora.app.feature.scanner

import com.cyvora.app.core.network.CyvoraApi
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
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ScanToolsViewModelTest {
    @Test
    fun reportSubmitsSelectedIndicatorAndCategory() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val api = mockk<CyvoraApi>()
            coEvery {
                api.reportIndicator("https://example.test/fake", "Phishing")
            } returns buildJsonObject {
                put("status", "pending_review")
                put("submitted_count", 2)
            }

            val viewModel = ScamReportViewModel(api)
            viewModel.updateIndicator(" https://example.test/fake ")
            viewModel.submit()
            advanceUntilIdle()

            assertEquals(
                "Thank you. Your report was submitted for review.",
                viewModel.state.value.notice,
            )
            assertNull(viewModel.state.value.error)
            coVerify(exactly = 1) {
                api.reportIndicator("https://example.test/fake", "Phishing")
            }
        } finally {
            Dispatchers.resetMain()
        }
    }

    @Test
    fun assistantChatSendsUserMessageAndShowsAssistantReply() = runTest {
        Dispatchers.setMain(StandardTestDispatcher(testScheduler))
        try {
            val api = mockk<CyvoraApi>()
            coEvery { api.assistantChat(any()) } returns buildJsonObject {
                put("reply", "Do not open the link.")
            }

            val viewModel = AssistantChatViewModel(api)
            viewModel.updateDraft("Is this link safe?")
            viewModel.send()
            advanceUntilIdle()

            assertEquals(
                listOf(
                    AssistantChatMessage("user", "Is this link safe?"),
                    AssistantChatMessage("assistant", "Do not open the link."),
                ),
                viewModel.state.value.messages,
            )
            assertNull(viewModel.state.value.error)
            coVerify(exactly = 1) { api.assistantChat(any()) }
        } finally {
            Dispatchers.resetMain()
        }
    }
}
