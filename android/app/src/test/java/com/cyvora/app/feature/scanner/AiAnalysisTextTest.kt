package com.cyvora.app.feature.scanner

import org.junit.Assert.assertEquals
import org.junit.Test

class AiAnalysisTextTest {
    @Test
    fun removesCommonMarkdownWithoutLosingReadableLineBreaks() {
        assertEquals(
            "The sender requests a code.\nVerify it through the official app.",
            cleanAiDisplayText(
                """
                    **The sender requests a code.**

                    - Verify it through the [official app](https://example.com).
                """.trimIndent(),
            ),
        )
    }
}
