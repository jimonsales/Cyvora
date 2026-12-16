package com.cyvora.backend

import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.application.Application
import io.ktor.server.application.call
import io.ktor.server.application.install
import io.ktor.server.application.log
import io.ktor.server.engine.embeddedServer
import io.ktor.server.cio.CIO
import io.ktor.server.plugins.contentnegotiation.ContentNegotiation
import io.ktor.server.request.header
import io.ktor.server.response.respond
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class StatusResponse(val status: String)

@Serializable
private data class SessionResponse(
    val userId: String,
    val email: String?,
)

@Serializable
private data class ApiError(val error: String)

fun main() {
    val config = ServerConfig.fromEnvironment(System.getenv())
    val httpClient = createSupabaseHttpClient()
    val authVerifier = SupabaseHttpAuthVerifier(config, httpClient)
    embeddedServer(
        CIO,
        host = "0.0.0.0",
        port = config.port,
    ) {
        module(authVerifier)
    }.start(wait = true)
}

fun Application.module(authVerifier: SupabaseAuthVerifier) {
    install(ContentNegotiation) {
        json(Json { explicitNulls = false })
    }

    routing {
        get("/healthz") {
            call.respond(StatusResponse("ok"))
        }

        get("/api/v1/session") {
            val accessToken = call.request.header(HttpHeaders.Authorization)
                ?.let(::bearerToken)
            if (accessToken == null) {
                call.respond(
                    HttpStatusCode.Unauthorized,
                    ApiError("Sign in to continue."),
                )
                return@get
            }

            val user = try {
                authVerifier.verify(accessToken)
            } catch (failure: SupabaseAuthUnavailable) {
                log.error("Supabase Auth verification failed.", failure)
                call.respond(
                    HttpStatusCode.ServiceUnavailable,
                    ApiError("Authentication is temporarily unavailable."),
                )
                return@get
            }
            if (user == null) {
                call.respond(
                    HttpStatusCode.Unauthorized,
                    ApiError("Your session is invalid or expired."),
                )
                return@get
            }
            call.respond(SessionResponse(user.id, user.email))
        }
    }
}

private fun bearerToken(value: String): String? {
    val match = Regex("^Bearer\\s+(\\S+)$", RegexOption.IGNORE_CASE)
        .matchEntire(value.trim())
        ?: return null
    return match.groupValues[1]
}
