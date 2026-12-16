package com.cyvora.app.core.network

import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.exceptions.HttpRequestException
import io.github.jan.supabase.functions.functions
import com.cyvora.app.BuildConfig
import io.ktor.client.HttpClient
import io.ktor.client.plugins.ResponseException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.get
import io.ktor.client.request.request
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.HttpMethod
import io.ktor.http.contentType
import io.ktor.client.statement.bodyAsText
import io.ktor.client.call.body
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import kotlinx.coroutines.CancellationException
import javax.inject.Provider
import javax.inject.Inject
import javax.inject.Singleton
import java.io.IOException

private fun serverErrorMessage(responseBody: String): String? {
    val payload = try {
        Json.parseToJsonElement(responseBody) as? JsonObject
    } catch (_: SerializationException) {
        null
    }
    val message = (payload?.get("error") as? JsonPrimitive)?.contentOrNull
        ?: (payload?.get("message") as? JsonPrimitive)?.contentOrNull
    return message?.takeIf(String::isNotBlank)?.take(240)
}

internal fun safeHttpErrorMessage(responseBody: String, statusCode: Int): String =
    serverErrorMessage(responseBody) ?: "The request failed (HTTP $statusCode)."

internal fun safeSupabaseFunctionErrorMessage(exceptionMessage: String?): String {
    val responseBody = exceptionMessage?.substringBefore("\nURL:")?.trim().orEmpty()
    return serverErrorMessage(responseBody) ?: "The server request failed."
}

internal fun safeTransportErrorMessage(): String =
    "The server request could not be completed. Check your connection and try again."

@Singleton
class CyvoraApi @Inject constructor(
    private val supabaseProvider: Provider<SupabaseClient>,
    private val httpClient: HttpClient,
) {
    suspend fun localLogin(email: String, password: String, rememberSession: Boolean): JsonObject =
        localRequest(
            path = "/api/mobile/auth/login",
            body = buildJsonObject {
                put("email", email)
                put("password", password)
                put("rememberSession", rememberSession)
            },
        )

    suspend fun localCurrentUser(token: String): JsonObject =
        localRequest(path = "/api/mobile/auth/me", token = token, method = HttpMethod.Get)

    suspend fun localLogout(token: String): JsonObject =
        localRequest(path = "/api/mobile/auth/logout", token = token)

    suspend fun localAppAction(
        token: String,
        action: String,
        fields: JsonObject = buildJsonObject {},
    ): JsonObject = localRequest(
        path = "/api/mobile/app",
        token = token,
        body = buildJsonObject {
            put("action", action)
            fields.forEach { (key, value) -> put(key, value) }
        },
    )

    suspend fun publicControlPlane(): JsonObject? {
        val configuredUrl = BuildConfig.CONTROL_PLANE_API_URL.trim().trimEnd('/')
        if (configuredUrl.isEmpty()) return null
        val endpoint = runCatching {
            val uri = java.net.URI(configuredUrl)
            require(uri.scheme == "https" || uri.host in setOf("localhost", "127.0.0.1"))
            require(uri.userInfo == null && uri.query == null && uri.fragment == null)
            require(uri.path.isEmpty() || uri.path == "/")
            "$configuredUrl/api/control-plane?platform=android"
        }.getOrElse { error("Control-plane API URL is invalid.") }
        val response = httpClient.get(endpoint).bodyAsText()
        return Json.parseToJsonElement(response).jsonObject
    }

    suspend fun cyvoraAction(
        action: String,
        fields: JsonObject = buildJsonObject {},
    ): JsonObject = invoke("cyvora-api", action, fields)

    suspend fun intelligenceAction(
        type: String,
        input: String,
        useAi: Boolean = false,
        useUrlReputation: Boolean = false,
    ): JsonObject = invokeBody(
        function = "scam-intelligence",
        body = buildJsonObject {
            put("type", type)
            put("input", input)
            put("use_ai", useAi)
            put("use_url_reputation", useUrlReputation)
        },
    )

    suspend fun reportIndicator(indicator: String, category: String): JsonObject =
        invoke(
            function = "scam-intelligence",
            action = "report_indicator",
            fields = buildJsonObject {
                put("indicator", indicator)
                put("category", category)
            },
        )

    suspend fun assistantChat(messages: JsonArray): JsonObject = invoke(
        function = "scam-intelligence",
        action = "assistant_chat",
        fields = buildJsonObject {
            put("messages", messages)
        },
    )

    suspend fun familyAction(
        action: String,
        fields: JsonObject = buildJsonObject {},
    ): JsonObject = invoke("family-invitations", action, fields)

    private suspend fun localRequest(
        path: String,
        body: JsonObject? = null,
        token: String? = null,
        method: HttpMethod = HttpMethod.Post,
    ): JsonObject {
        val baseUrl = BuildConfig.LARAVEL_API_URL.trim().trimEnd('/')
        require(baseUrl.startsWith("http://") || baseUrl.startsWith("https://")) {
            "Laravel API URL is invalid."
        }
        val uri = java.net.URI(baseUrl)
        require(uri.userInfo == null && uri.query == null && uri.fragment == null) {
            "Laravel API URL is invalid."
        }
        val response = try {
            httpClient.request("$baseUrl$path") {
                this.method = method
                contentType(ContentType.Application.Json)
                if (token != null) headers["Authorization"] = "Bearer $token"
                if (body != null) setBody(body.toString())
            }
        } catch (failure: ResponseException) {
            val payload = Json.parseToJsonElement(failure.response.bodyAsText()).jsonObject
            val message = payload["error"]?.jsonPrimitive?.contentOrNull
                ?: payload["message"]?.jsonPrimitive?.contentOrNull
            throw IllegalStateException(
                message ?: "The local API request failed (${failure.response.status.value}).",
                failure,
            )
        } catch (failure: HttpRequestTimeoutException) {
            throw IllegalStateException(safeTransportErrorMessage(), failure)
        } catch (failure: IOException) {
            throw IllegalStateException(safeTransportErrorMessage(), failure)
        }
        val payload = Json.parseToJsonElement(response.bodyAsText()).jsonObject
        return payload
    }

    private suspend fun invoke(
        function: String,
        action: String,
        fields: JsonObject,
    ): JsonObject {
        val body = buildJsonObject {
            put("action", action)
            fields.forEach { (key, value) -> put(key, value) }
        }
        return invokeBody(function, body)
    }

    private suspend fun invokeBody(function: String, body: JsonObject): JsonObject {
        return try {
            supabaseProvider.get().functions.invoke(function = function, body = body).body()
        } catch (failure: HttpRequestException) {
            throw IllegalStateException(
                safeSupabaseFunctionErrorMessage(failure.message),
                failure,
            )
        } catch (failure: ResponseException) {
            val message = safeHttpErrorMessage(
                responseBody = failure.response.bodyAsText(),
                statusCode = failure.response.status.value,
            )
            throw IllegalStateException(message, failure)
        } catch (failure: HttpRequestTimeoutException) {
            throw IllegalStateException(safeTransportErrorMessage(), failure)
        } catch (failure: IOException) {
            throw IllegalStateException(safeTransportErrorMessage(), failure)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            throw IllegalStateException(
                safeSupabaseFunctionErrorMessage(failure.message),
                failure,
            )
        }
    }

}
