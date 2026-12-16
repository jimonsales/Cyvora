package com.cyvora.backend

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class ServerConfigTest {
    @Test
    fun readsRenderPortAndSupabaseSettings() {
        val config = ServerConfig.fromEnvironment(
            mapOf(
                "PORT" to "10000",
                "SUPABASE_URL" to "https://project.supabase.co/",
                "SUPABASE_ANON_KEY" to "publishable",
                "SUPABASE_SERVICE_ROLE_KEY" to "service-role",
            ),
        )

        assertEquals(10000, config.port)
        assertEquals("https://project.supabase.co", config.supabaseUrl)
        assertEquals(
            "ServerConfig(port=10000, supabaseUrl=https://project.supabase.co)",
            config.toString(),
        )
    }

    @Test
    fun rejectsNonHttpsSupabaseUrl() {
        assertFailsWith<IllegalArgumentException> {
            ServerConfig.fromEnvironment(
                mapOf(
                    "SUPABASE_URL" to "http://project.supabase.co",
                    "SUPABASE_ANON_KEY" to "publishable",
                    "SUPABASE_SERVICE_ROLE_KEY" to "service-role",
                ),
            )
        }
    }

    @Test
    fun doesNotUseInvalidPort() {
        val config = ServerConfig.fromEnvironment(
            mapOf(
                "PORT" to "70000",
                "SUPABASE_URL" to "https://project.supabase.co",
                "SUPABASE_ANON_KEY" to "publishable",
                "SUPABASE_SERVICE_ROLE_KEY" to "service-role",
            ),
        )

        assertEquals(8080, config.port)
    }
}
