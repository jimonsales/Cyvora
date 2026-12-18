package com.cyvora.app.core.model

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class AiAnalysisDetailsTest {
    @Test
    fun decodesStructuredAiExplanationFromScanResponse() {
        val ai = Json.decodeFromString(
            AiAnalysisDetails.serializer(),
            """
                {
                  "status": "available",
                  "provider": "groq",
                  "providers_tried": ["gemini", "groq"],
                  "signals": ["Urgent or coercive language"],
                  "summary": "The message asks for urgent account verification.",
                  "recommended_actions": ["Verify through the official app."]
                }
            """.trimIndent(),
        )

        assertEquals("available", ai.status)
        assertEquals("groq", ai.provider)
        assertEquals(listOf("gemini", "groq"), ai.providersTried)
        assertEquals(listOf("Urgent or coercive language"), ai.signals)
        assertEquals("The message asks for urgent account verification.", ai.summary)
        assertEquals(listOf("Verify through the official app."), ai.recommendedActions)
    }
}
