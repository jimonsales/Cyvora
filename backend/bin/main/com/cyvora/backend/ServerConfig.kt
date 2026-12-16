package com.cyvora.backend

import java.net.URI

class ServerConfig(
    val port: Int,
    val supabaseUrl: String,
    val supabasePublishableKey: String,
    val supabaseServiceRoleKey: String,
) {
    override fun toString(): String =
        "ServerConfig(port=$port, supabaseUrl=$supabaseUrl)"

    companion object {
        fun fromEnvironment(environment: Map<String, String>): ServerConfig {
            val port = environment["PORT"]
                ?.toIntOrNull()
                ?.takeIf { it in 1..65535 }
                ?: 8080
            val supabaseUrl = environment["SUPABASE_URL"]
                ?.trim()
                ?.trimEnd('/')
                ?.takeIf(String::isNotEmpty)
                ?: error("SUPABASE_URL must be configured.")
            val uri = runCatching { URI(supabaseUrl) }
                .getOrElse { error("SUPABASE_URL must be a valid HTTPS URL.") }
            require(
                uri.scheme == "https" &&
                    !uri.host.isNullOrBlank() &&
                    uri.userInfo == null &&
                    uri.query == null &&
                    uri.fragment == null &&
                    (uri.path.isEmpty() || uri.path == "/"),
            ) {
                "SUPABASE_URL must be a valid HTTPS project URL."
            }

            val publishableKey = environment["SUPABASE_ANON_KEY"]
                ?.trim()
                ?.takeIf(String::isNotEmpty)
                ?: error("SUPABASE_ANON_KEY must be configured.")
            val serviceRoleKey = environment["SUPABASE_SERVICE_ROLE_KEY"]
                ?.trim()
                ?.takeIf(String::isNotEmpty)
                ?: error("SUPABASE_SERVICE_ROLE_KEY must be configured.")

            return ServerConfig(
                port = port,
                supabaseUrl = supabaseUrl,
                supabasePublishableKey = publishableKey,
                supabaseServiceRoleKey = serviceRoleKey,
            )
        }
    }
}
