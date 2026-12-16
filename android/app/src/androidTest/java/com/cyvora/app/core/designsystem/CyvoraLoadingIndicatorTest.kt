package com.cyvora.app.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test

class CyvoraLoadingIndicatorTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun loadingIndicatorRotatesAsFramesAdvance() {
        composeRule.mainClock.autoAdvance = false
        composeRule.setContent {
            MaterialTheme {
                CyvoraLoadingIndicator(modifier = Modifier.testTag("loading-indicator"))
            }
        }

        composeRule.mainClock.advanceTimeBy(16)
        val initialPixels = composeRule.onNodeWithTag("loading-indicator")
            .captureToImage()
            .toPixelMap()
            .let { pixelMap ->
                buildList {
                    for (y in 0 until pixelMap.height) {
                        for (x in 0 until pixelMap.width) {
                            add(pixelMap[x, y])
                        }
                    }
                }
            }

        composeRule.mainClock.advanceTimeBy(500)
        val laterPixels = composeRule.onNodeWithTag("loading-indicator")
            .captureToImage()
            .toPixelMap()
            .let { pixelMap ->
                buildList {
                    for (y in 0 until pixelMap.height) {
                        for (x in 0 until pixelMap.width) {
                            add(pixelMap[x, y])
                        }
                    }
                }
            }

        assertNotEquals(initialPixels, laterPixels)
    }
}
