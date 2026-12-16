package com.cyvora.app.core.security

import io.github.jan.supabase.auth.CodeVerifierCache
import io.github.jan.supabase.auth.SessionManager
import io.github.jan.supabase.auth.exception.NoSessionFoundException
import io.github.jan.supabase.auth.user.UserSession
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EncryptedSessionManager @Inject constructor(
    private val vault: EncryptedVault,
) : SessionManager, CodeVerifierCache {
    @Volatile
    private var persistSession = true

    fun setPersistenceEnabled(enabled: Boolean) {
        persistSession = enabled
    }

    suspend fun saveLocalToken(token: String) {
        if (persistSession) vault.write(LOCAL_TOKEN_KEY, token)
        else vault.delete(LOCAL_TOKEN_KEY)
    }

    suspend fun loadLocalToken(): String? = try {
        vault.read(LOCAL_TOKEN_KEY)
    } catch (_: Exception) {
        vault.delete(LOCAL_TOKEN_KEY)
        null
    }

    suspend fun deleteLocalToken() = vault.delete(LOCAL_TOKEN_KEY)

    suspend fun saveLocalUser(userJson: String) {
        vault.write(LOCAL_USER_KEY, userJson)
    }

    suspend fun loadLocalUser(): String? = try {
        vault.read(LOCAL_USER_KEY)
    } catch (_: Exception) {
        vault.delete(LOCAL_USER_KEY)
        null
    }

    suspend fun deleteLocalUser() = vault.delete(LOCAL_USER_KEY)

    override suspend fun saveSession(session: UserSession) {
        if (persistSession) {
            vault.write(SESSION_KEY, Json.encodeToString(UserSession.serializer(), session))
        } else {
            vault.delete(SESSION_KEY)
        }
    }

    override suspend fun loadSession(): UserSession {
        val serialized = try {
            vault.read(SESSION_KEY)
        } catch (_: Exception) {
            vault.delete(SESSION_KEY)
            null
        } ?: throw NoSessionFoundException()

        return try {
            Json.decodeFromString(UserSession.serializer(), serialized)
        } catch (_: Exception) {
            vault.delete(SESSION_KEY)
            throw NoSessionFoundException()
        }
    }

    override suspend fun deleteSession() {
        vault.delete(SESSION_KEY)
    }

    override suspend fun saveCodeVerifier(codeVerifier: String) {
        vault.write(VERIFIER_KEY, codeVerifier)
    }

    override suspend fun loadCodeVerifier(): String? = try {
        vault.read(VERIFIER_KEY)
    } catch (_: Exception) {
        vault.delete(VERIFIER_KEY)
        null
    }

    override suspend fun deleteCodeVerifier() {
        vault.delete(VERIFIER_KEY)
    }

    private companion object {
        const val SESSION_KEY = "supabase_session"
        const val VERIFIER_KEY = "pkce_verifier"
        const val LOCAL_TOKEN_KEY = "cyvora_local_token"
        const val LOCAL_USER_KEY = "cyvora_local_user"
    }
}
