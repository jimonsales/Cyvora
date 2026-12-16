package com.cyvora.app.data.repository

import io.github.jan.supabase.auth.user.UserInfo

data class AuthenticatedUser(
    val id: String,
    val email: String,
    val name: String? = null,
)

data class MfaEnrollment(
    val factorId: String,
    val secret: String,
)

sealed interface SignInOutcome {
    data class SignedIn(val user: AuthenticatedUser) : SignInOutcome
    data class RequiresMfa(val factorId: String, val challengeId: String) : SignInOutcome
}

interface AuthRepository {
    suspend fun signIn(email: String, password: String, rememberSession: Boolean): SignInOutcome
    suspend fun signUp(
        firstName: String,
        lastName: String,
        email: String,
        password: String,
    ): Boolean
    suspend fun verifySignupOtp(email: String, code: String)
    suspend fun resendSignupOtp(email: String)
    suspend fun verifyMfa(factorId: String, challengeId: String, code: String): AuthenticatedUser
    suspend fun sendPasswordRecovery(email: String)
    suspend fun updatePassword(password: String)
    suspend fun updateProfile(firstName: String, lastName: String)
    suspend fun signOut()
    suspend fun currentUser(): AuthenticatedUser?
    suspend fun restoreSession(): SignInOutcome?
    suspend fun accountStatus(): String
    suspend fun mfaEnabled(): Boolean
    suspend fun beginMfaEnrollment(): MfaEnrollment
    suspend fun verifyMfaEnrollment(factorId: String, code: String)
    suspend fun cancelMfaEnrollment(factorId: String)
    suspend fun avatarUrl(): String?
    suspend fun uploadAvatar(bytes: ByteArray, contentType: String): String
}
