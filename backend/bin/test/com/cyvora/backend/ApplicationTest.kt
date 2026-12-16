package com.cyvora.backend

import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ApplicationTest {
    @Test
    fun healthEndpointDoesNotRequireSupabaseCredentials() = testApplication {
        application {
            module(object : SupabaseAuthVerifier {
                override suspend fun verify(accessToken: String): AuthenticatedUser? =
                    error("Health checks must not verify user sessions.")
            })
        }

        val response = client.get("/healthz")

        assertEquals(HttpStatusCode.OK, response.status)
        assertEquals("""{"status":"ok"}""", response.bodyAsText())
    }

    @Test
    fun sessionEndpointRequiresBearerToken() = testApplication {
        application {
            module(object : SupabaseAuthVerifier {
                override suspend fun verify(accessToken: String): AuthenticatedUser? =
                    error("A missing bearer token must not reach Supabase.")
            })
        }

        val response = client.get("/api/v1/session")

        assertEquals(HttpStatusCode.Unauthorized, response.status)
        assertTrue(response.bodyAsText().contains("Sign in to continue."))
    }

    @Test
    fun sessionEndpointReturnsVerifiedSupabaseUser() = testApplication {
        application {
            module(object : SupabaseAuthVerifier {
                override suspend fun verify(accessToken: String): AuthenticatedUser? {
                    assertEquals("verified-token", accessToken)
                    return AuthenticatedUser("user-123", "user@example.test")
                }
            })
        }

        val response = client.get("/api/v1/session") {
            header(HttpHeaders.Authorization, "Bearer verified-token")
        }

        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(response.bodyAsText().contains("user-123"))
        assertTrue(response.bodyAsText().contains("user@example.test"))
    }

    @Test
    fun sessionEndpointMapsSupabaseOutageToServiceUnavailable() = testApplication {
        application {
            module(object : SupabaseAuthVerifier {
                override suspend fun verify(accessToken: String): AuthenticatedUser? =
                    throw SupabaseAuthUnavailable()
            })
        }

        val response = client.get("/api/v1/session") {
            header(HttpHeaders.Authorization, "Bearer verified-token")
        }

        assertEquals(HttpStatusCode.ServiceUnavailable, response.status)
        assertTrue(response.bodyAsText().contains("temporarily unavailable"))
    }
}
