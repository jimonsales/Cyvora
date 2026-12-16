package com.cyvora.app.domain.validation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidationTest {
    @Test
    fun passwordRequiresTwelveCharactersAndThreeCharacterClasses() {
        assertEquals(
            "Use at least 12 characters.",
            AuthValidation.passwordError("Aa1!short"),
        )
        assertEquals(
            "Use at least three of uppercase, lowercase, number, or symbol.",
            AuthValidation.passwordError("longlowercaseonly"),
        )
        assertNull(AuthValidation.passwordError("LongPassword123"))
        assertNull(AuthValidation.passwordError("LongPassword!!"))
    }

    @Test
    fun signupOtpRequiresExactlySixAsciiDigits() {
        assertNull(AuthValidation.signupOtpError("012345"))
        assertEquals(
            "Enter the six-digit code from your email.",
            AuthValidation.signupOtpError("12345"),
        )
        assertEquals(
            "Enter the six-digit code from your email.",
            AuthValidation.signupOtpError("12a456"),
        )
        assertEquals(
            "Enter the six-digit code from your email.",
            AuthValidation.signupOtpError("1234567"),
        )
    }

    @Test
    fun urlValidationRejectsNonHttpSchemesAndEmbeddedCredentials() {
        assertNull(AuthValidation.scanInputError("url", "https://example.com/path"))
        assertNull(AuthValidation.scanInputError("url", "HTTPS://example.com"))
        assertEquals(
            "Enter an HTTP or HTTPS URL without embedded credentials.",
            AuthValidation.scanInputError("url", "javascript:alert(1)"),
        )
        assertEquals(
            "Enter an HTTP or HTTPS URL without embedded credentials.",
            AuthValidation.scanInputError("url", "https://user:pass@example.com"),
        )
    }

    @Test
    fun scanInputLimitsAndControlCharactersAreEnforced() {
        assertNull(AuthValidation.scanInputError("message", "Suspicious message"))
        assertEquals(
            "Enter valid scan content of at most 5000 characters.",
            AuthValidation.scanInputError("message", "a".repeat(5001)),
        )
        assertEquals(
            "Enter valid scan content of at most 2048 characters.",
            AuthValidation.scanInputError("url", "https://example.com/" + "a".repeat(2048)),
        )
        assertEquals(
            "Enter valid scan content of at most 5000 characters.",
            AuthValidation.scanInputError("message", "safe\u0000text"),
        )
    }
}
