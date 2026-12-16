package com.cyvora.app.core.network

import org.junit.Assert.assertEquals
import org.junit.Test

class CyvoraApiErrorTest {
    @Test
    fun extractsOnlyTheSafeServerMessage() {
        val message = safeHttpErrorMessage(
            """{"error":"Family could not be created.","details":"URL and Authorization headers"}""",
            500,
        )

        assertEquals("Family could not be created.", message)
    }

    @Test
    fun stripsSupabaseRequestDiagnosticsFromTheDisplayedError() {
        val message = safeSupabaseFunctionErrorMessage(
            """
            {"error":"Family could not be created."}
            URL: https://example.supabase.co/functions/v1/cyvora-api
            Headers: {Authorization=Bearer sensitive, apikey=secret}
            HTTP Method: POST
            """.trimIndent(),
        )

        assertEquals("Family could not be created.", message)
    }

    @Test
    fun hidesUnrecognizedSupabaseRequestDiagnostics() {
        val message = safeSupabaseFunctionErrorMessage(
            "Function request failed.\nURL: https://example.supabase.co/functions/v1/cyvora-api" +
                "\nHeaders: {Authorization=Bearer sensitive, apikey=secret}",
        )

        assertEquals("The server request failed.", message)
    }

    @Test
    fun usesHttpStatusWhenErrorBodyIsNotUsable() {
        assertEquals(
            "The request failed (HTTP 503).",
            safeHttpErrorMessage("not json", 503),
        )
        assertEquals(
            "The request failed (HTTP 400).",
            safeHttpErrorMessage("""{"error":{"details":"invalid"}}""", 400),
        )
    }

    @Test
    fun usesASafeMessageForTransportFailures() {
        assertEquals(
            "The server request could not be completed. Check your connection and try again.",
            safeTransportErrorMessage(),
        )
    }
}
