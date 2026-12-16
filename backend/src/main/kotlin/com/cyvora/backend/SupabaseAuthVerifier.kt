package com.cyvora.backend

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class AuthenticatedUser(
    val id: String,
    val email: String? = null,
    @SerialName("app_metadata")
    val appMetadata: Map<String, String> = emptyMap(),
)

interface SupabaseAuthVerifier {
    suspend fun verify(accessToken: String): AuthenticatedUser?
}

class SupabaseAuthUnavailable(cause: Throwable? = null) :
    RuntimeException("Supabase Auth is temporarily unavailable.", cause)

class SupabaseHttpAuthVerifier(
    private val config: ServerConfig,
    private val client: HttpClient,
) : SupabaseAuthVerifier {
    override suspend fun verify(accessToken: String): AuthenticatedUser? {
        val response = try {
            client.get("${config.supabaseUrl}/auth/v1/user") {
                header("apikey", config.supabasePublishableKey)
                header(HttpHeaders.Authorization, "Bearer $accessToken")
            }
        } catch (failure: Exception) {
            throw SupabaseAuthUnavailable(failure)
        }

        if (response.status.value == 401 || response.status.value == 403) {
            return null
        }
        if (!response.status.isSuccess()) {
            throw SupabaseAuthUnavailable()
        }
        return try {
            response.body<AuthenticatedUser>()
        } catch (failure: Exception) {
            throw SupabaseAuthUnavailable(failure)
        }
    }
}

fun createSupabaseHttpClient(): HttpClient = HttpClient {
    expectSuccess = false
    install(ContentNegotiation) {
        json(Json { ignoreUnknownKeys = true })
    }
    install(HttpTimeout) {
        connectTimeoutMillis = 5_000
        requestTimeoutMillis = 10_000
        socketTimeoutMillis = 5_000
    }
}
