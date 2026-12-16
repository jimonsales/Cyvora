package com.cyvora.app.domain.validation

object AuthValidation {
    private val emailPattern = Regex("^[^\\s@]+@[^\\s@]+\\.[^\\s@]{2,}$")

    fun emailError(value: String): String? =
        if (emailPattern.matches(value.trim())) null else "Enter a valid email address."

    fun passwordError(value: String): String? {
        if (value.length < 12) return "Use at least 12 characters."
        val categories = listOf(
            value.any(Char::isUpperCase),
            value.any(Char::isLowerCase),
            value.any(Char::isDigit),
            value.any { !it.isLetterOrDigit() },
        )
        return if (categories.count { it } >= 3) null
        else "Use at least three of uppercase, lowercase, number, or symbol."
    }

    fun signupOtpError(value: String): String? =
        if (value.length == 6 && value.all { it in '0'..'9' }) null
        else "Enter the six-digit code from your email."

    fun nameError(value: String): String? =
        if (value.trim().isNotEmpty() && value.length <= 80) null
        else "Enter a name of 1 to 80 characters."

    fun scanInputError(type: String, value: String): String? {
        val trimmed = value.trim()
        val maxLength = if (type == "url") 2048 else 5000
        if (trimmed.isEmpty() || trimmed.length > maxLength || trimmed.any { it.isISOControl() }) {
            return "Enter valid scan content of at most $maxLength characters."
        }
        if (type == "url") {
            val uri = runCatching { java.net.URI(trimmed) }.getOrNull()
            if (uri == null || uri.scheme?.lowercase() !in setOf("http", "https") ||
                uri.host.isNullOrBlank() ||
                uri.rawUserInfo != null
            ) {
                return "Enter an HTTP or HTTPS URL without embedded credentials."
            }
        }
        return null
    }
}
