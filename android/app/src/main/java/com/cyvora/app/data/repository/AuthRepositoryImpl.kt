package com.cyvora.app.data.repository

import com.cyvora.app.BuildConfig
import com.cyvora.app.core.model.AccountStatusDto
import com.cyvora.app.core.network.CyvoraApi
import com.cyvora.app.core.security.EncryptedSessionManager
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.mfa.AuthenticatorAssuranceLevel
import io.github.jan.supabase.auth.mfa.FactorType
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.providers.builtin.Phone
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.storage.storage
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull
import io.ktor.http.ContentType
import kotlin.time.Duration.Companion.seconds
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton

@Singleton
class AuthRepositoryImpl @Inject constructor(
    private val supabaseProvider: Provider<SupabaseClient>,
    private val sessionManager: EncryptedSessionManager,
    private val api: CyvoraApi,
) : AuthRepository {
    private val supabase: SupabaseClient
        get() = supabaseProvider.get()

    override suspend fun signIn(
        email: String,
        password: String,
        rememberSession: Boolean,
    ): SignInOutcome {
        if (!isSupabaseConfigured() && isLocalApiConfigured()) {
            sessionManager.setPersistenceEnabled(rememberSession)
            val response = api.localLogin(email, password, rememberSession)
            val token = response["token"]?.jsonPrimitive?.content
                ?: error("The account session could not be established.")
            sessionManager.saveLocalToken(token)
            val user = response["user"]?.jsonObject
                ?.let(::parseAuthenticatedUser)
                ?: error("The account session could not be established.")
            response["user"]?.jsonObject?.let {
                sessionManager.saveLocalUser(it.toString())
            }
            return SignInOutcome.SignedIn(user)
        }
        sessionManager.setPersistenceEnabled(rememberSession)
        supabase.auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
        val user = supabase.auth.currentUserOrNull()
            ?: error("The account session could not be established.")

        val verifiedFactor = supabase.auth.mfa.verifiedFactors.firstOrNull()
        if (verifiedFactor != null) {
            val (current, _) = supabase.auth.mfa.getAuthenticatorAssuranceLevel()
            if (current != AuthenticatorAssuranceLevel.AAL2) {
                val challenge = if (verifiedFactor.factorType == "phone") {
                    supabase.auth.mfa.createChallenge(
                        verifiedFactor.id,
                        channel = Phone.Channel.SMS,
                    )
                } else {
                    supabase.auth.mfa.createChallenge(verifiedFactor.id)
                }
                return SignInOutcome.RequiresMfa(verifiedFactor.id, challenge.id)
            }
        }
        checkAccountStatus(user.id)
        return SignInOutcome.SignedIn(AuthenticatedUser(user.id, user.email ?: email))
    }

    override suspend fun signUp(
        firstName: String,
        lastName: String,
        email: String,
        password: String,
    ): Boolean {
        if (!isSupabaseConfigured() && isLocalApiConfigured()) {
            error("Account creation is unavailable in the local demo.")
        }
        supabase.auth.signUpWith(provider = Email) {
            this.email = email.trim()
            this.password = password
            data = buildJsonObject {
                put("first_name", firstName.trim())
                put("last_name", lastName.trim())
            }
        }
        val user = supabase.auth.currentUserOrNull() ?: return false
        checkAccountStatus(user.id)
        return true
    }

    override suspend fun verifySignupOtp(email: String, code: String) {
        supabase.auth.verifyEmailOtp(
            type = OtpType.Email.SIGNUP,
            email = email.trim(),
            token = code,
        )
    }

    override suspend fun resendSignupOtp(email: String) {
        supabase.auth.resendEmail(OtpType.Email.SIGNUP, email.trim())
    }

    override suspend fun verifyMfa(factorId: String, challengeId: String, code: String) =
        supabase.auth.mfa.verifyChallenge(factorId, challengeId, code).let { session ->
            val (current, _) = supabase.auth.mfa.getAuthenticatorAssuranceLevel(session.accessToken)
            check(current == AuthenticatorAssuranceLevel.AAL2) {
                "The second authentication factor was not verified."
            }
            val user = session.user ?: error("The verified session could not be loaded.")
            checkAccountStatus(user.id)
            AuthenticatedUser(user.id, user.email ?: "")
        }

    override suspend fun sendPasswordRecovery(email: String) {
        if (!isSupabaseConfigured() && isLocalApiConfigured()) {
            error("Password recovery is unavailable in the local demo.")
        }
        supabase.auth.resetPasswordForEmail(email.trim(), redirectUrl = AUTH_REDIRECT)
    }

    override suspend fun updatePassword(password: String) {
        if (!isSupabaseConfigured() && isLocalApiConfigured()) {
            error("Password updates are unavailable in the local demo.")
        }
        supabase.auth.updateUser { this.password = password }
        supabase.auth.signOut()
    }

    override suspend fun updateProfile(firstName: String, lastName: String) {
        if (!isSupabaseConfigured() && isLocalApiConfigured()) {
            val token = sessionManager.loadLocalToken()
                ?: error("No active account.")
            api.localAppAction(
                token,
                "update_profile",
                buildJsonObject {
                    put("firstName", firstName.trim())
                    put("lastName", lastName.trim())
                },
            )
            return
        }
        api.cyvoraAction(
            "update_profile",
            buildJsonObject {
                put("firstName", firstName.trim())
                put("lastName", lastName.trim())
            },
        )
    }

    override suspend fun signOut() {
        if (!isSupabaseConfigured() && isLocalApiConfigured()) {
            sessionManager.loadLocalToken()?.let { token ->
                runCatching { api.localLogout(token) }
            }
            sessionManager.deleteLocalToken()
            sessionManager.deleteLocalUser()
            return
        }
        supabase.auth.signOut()
    }

    override suspend fun currentUser(): AuthenticatedUser? {
        if (!isSupabaseConfigured() && isLocalApiConfigured()) {
            val token = sessionManager.loadLocalToken() ?: return null
            val response = api.localCurrentUser(token)
            val user = response["user"]?.jsonObject
                ?: error("The account session could not be verified.")
            sessionManager.saveLocalUser(user.toString())
            return parseAuthenticatedUser(user)
        }
        val user = supabase.auth.currentUserOrNull() ?: return null
        return AuthenticatedUser(user.id, user.email ?: "")
    }

    override suspend fun accountStatus(): String {
        if (!isSupabaseConfigured() && isLocalApiConfigured()) {
            return if (sessionManager.loadLocalToken() != null) ACTIVE_STATUS
            else error("No active account.")
        }
        val userId = supabase.auth.currentUserOrNull()?.id
            ?: error("No active account.")
        return loadAccountStatus(userId)
    }

    override suspend fun mfaEnabled(): Boolean =
        isSupabaseConfigured() && supabase.auth.mfa.verifiedFactors.isNotEmpty()

    override suspend fun beginMfaEnrollment(): MfaEnrollment {
        requireSupabaseForMfa()
        check(supabase.auth.mfa.verifiedFactors.isEmpty()) {
            "Multi-factor authentication is already enabled."
        }
        val factor = supabase.auth.mfa.enroll(
            FactorType.TOTP,
            friendlyName = "Cyvora authenticator",
        ) {
            issuer = "Cyvora"
        }
        return MfaEnrollment(factor.id, factor.data.secret)
    }

    override suspend fun verifyMfaEnrollment(factorId: String, code: String) {
        requireSupabaseForMfa()
        require(code.matches(Regex("^\\d{6}$"))) {
            "Enter the six-digit authenticator code."
        }
        val challenge = supabase.auth.mfa.createChallenge(factorId)
        val session = supabase.auth.mfa.verifyChallenge(factorId, challenge.id, code)
        val (current, _) = supabase.auth.mfa.getAuthenticatorAssuranceLevel(session.accessToken)
        check(current == AuthenticatorAssuranceLevel.AAL2) {
            "The authenticator code could not be verified."
        }
    }

    override suspend fun cancelMfaEnrollment(factorId: String) {
        requireSupabaseForMfa()
        check(supabase.auth.mfa.verifiedFactors.none { it.id == factorId }) {
            "An enabled authenticator cannot be removed from Settings."
        }
        supabase.auth.mfa.unenroll(factorId)
    }

    override suspend fun avatarUrl(): String? {
        if (!isSupabaseConfigured() && isLocalApiConfigured()) return null
        val userId = supabase.auth.currentUserOrNull()?.id ?: return null
        val profile = supabase.from("profiles")
            .select(columns = Columns.list("avatar_path")) {
                filter { eq("user_id", userId) }
            }
            .decodeList<com.cyvora.app.core.model.ProfileDto>()
            .firstOrNull()
        val path = profile?.avatarPath ?: return null
        return supabase.storage.from(AVATAR_BUCKET)
            .createSignedUrl(path, expiresIn = AVATAR_URL_TTL_SECONDS.seconds)
    }

    override suspend fun uploadAvatar(bytes: ByteArray, contentType: String): String {
        if (!isSupabaseConfigured() && isLocalApiConfigured()) {
            error("Profile photos are not available in the local demo.")
        }
        require(contentType in SUPPORTED_AVATAR_TYPES)
        require(bytes.isNotEmpty() && bytes.size <= MAX_AVATAR_BYTES)
        val userId = supabase.auth.currentUserOrNull()?.id
            ?: error("No active account.")
        val path = "$userId/avatar"
        supabase.storage.from(AVATAR_BUCKET).upload(path, bytes) {
            upsert = true
            this.contentType = ContentType.parse(contentType)
        }
        supabase.auth.updateUser {
            data = buildJsonObject { put("avatar_path", path) }
        }
        return supabase.storage.from(AVATAR_BUCKET)
            .createSignedUrl(path, expiresIn = AVATAR_URL_TTL_SECONDS.seconds)
    }

    override suspend fun restoreSession(): SignInOutcome? {
        if (!isSupabaseConfigured() && isLocalApiConfigured()) {
            val user = currentUser() ?: return null
            return SignInOutcome.SignedIn(user)
        }
        val user = currentUser() ?: return null
        val verifiedFactor = supabase.auth.mfa.verifiedFactors.firstOrNull()
        if (verifiedFactor != null) {
            val (current, _) = supabase.auth.mfa.getAuthenticatorAssuranceLevel()
            if (current != AuthenticatorAssuranceLevel.AAL2) {
                val challenge = if (verifiedFactor.factorType == "phone") {
                    supabase.auth.mfa.createChallenge(
                        verifiedFactor.id,
                        channel = Phone.Channel.SMS,
                    )
                } else {
                    supabase.auth.mfa.createChallenge(verifiedFactor.id)
                }
                return SignInOutcome.RequiresMfa(verifiedFactor.id, challenge.id)
            }
        }
        checkAccountStatus(user.id)
        return SignInOutcome.SignedIn(user)
    }

    private suspend fun checkAccountStatus(userId: String) {
        val status = loadAccountStatus(userId)
        if (status != ACTIVE_STATUS) {
            supabase.auth.signOut()
            error("This account is not active. Contact Cyvora support.")
        }
    }

    private suspend fun loadAccountStatus(userId: String): String {
        val records = supabase.from("user_security_settings")
            .select(columns = Columns.list("account_status")) {
                filter {
                    eq("user_id", userId)
                }
            }
            .decodeList<AccountStatusDto>()
        return records.firstOrNull()?.accountStatus
            ?: error("Account status could not be verified.")
    }

    private fun isSupabaseConfigured() =
        BuildConfig.SUPABASE_URL.startsWith("https://") &&
            BuildConfig.SUPABASE_ANON_KEY.isNotBlank()

    private fun isLocalApiConfigured() = BuildConfig.LARAVEL_API_URL.isNotBlank()

    private fun requireSupabaseForMfa() {
        check(isSupabaseConfigured()) {
            "Authenticator setup requires a connected Supabase account."
        }
    }

    private fun parseAuthenticatedUser(user: kotlinx.serialization.json.JsonObject): AuthenticatedUser =
        AuthenticatedUser(
            id = user["id"]?.jsonPrimitive?.contentOrNull ?: "",
            email = user["email"]?.jsonPrimitive?.contentOrNull ?: "",
            name = user["name"]?.jsonPrimitive?.contentOrNull,
        )

    private companion object {
        const val AUTH_REDIRECT = "cyvora://auth-callback"
        const val ACTIVE_STATUS = "ACTIVE"
        const val AVATAR_BUCKET = "profile-avatars"
        const val MAX_AVATAR_BYTES = 5 * 1024 * 1024
        const val AVATAR_URL_TTL_SECONDS = 3600
        val SUPPORTED_AVATAR_TYPES = setOf("image/jpeg", "image/png", "image/webp")
    }
}
