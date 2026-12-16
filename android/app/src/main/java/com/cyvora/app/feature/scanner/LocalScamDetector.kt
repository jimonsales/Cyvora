package com.cyvora.app.feature.scanner

import java.net.URI
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class LocalScamSignal(
    val category: String,
    val summary: String,
)

@Singleton
class LocalScamDetector @Inject constructor() {
    fun inspectNotification(text: String): LocalScamSignal? {
        val normalized = text.lowercase(Locale.ROOT)
        if (normalized.isBlank()) return null

        val links = URL_PATTERN.findAll(text)
            .map { it.value.trimEnd('.', ',', ';', ':', ')', ']', '}') }
            .toList()
        val suspiciousLink = links.any(::isShortenedLink)
        val asksForSensitiveInfo = containsAnyTerm(normalized, SENSITIVE_INFO)
        val asksForPayment = containsAnyTerm(normalized, PAYMENT_TERMS)
        val createsUrgency = containsAnyTerm(normalized, URGENCY_TERMS)
        val promisesPrize = containsAnyTerm(normalized, PRIZE_TERMS)

        val category = when {
            suspiciousLink && (asksForSensitiveInfo || asksForPayment || createsUrgency) ->
                "Suspicious link with urgent request"
            asksForSensitiveInfo && createsUrgency ->
                "Urgent request for sensitive information"
            asksForPayment && createsUrgency ->
                "Urgent payment request"
            promisesPrize && links.isNotEmpty() ->
                "Prize or giveaway link"
            suspiciousLink -> "Shortened link"
            else -> return null
        }
        return LocalScamSignal(
            category = category,
            summary = "Possible scam signals detected locally. Verify through the organization's official app or website.",
        )
    }

    private fun isShortenedLink(value: String): Boolean {
        val candidate = if (value.startsWith("www.", ignoreCase = true)) "https://$value" else value
        val host = runCatching { URI(candidate).host }
            .getOrNull()
            ?.lowercase(Locale.ROOT)
            ?.removePrefix("www.")
        return host in SHORTENER_HOSTS
    }

    private fun containsAnyTerm(text: String, terms: Set<String>) = terms.any { term ->
        Regex("""\b${Regex.escape(term)}\b""").containsMatchIn(text)
    }

    private companion object {
        val URL_PATTERN = Regex("""(?i)\b(?:https?://|www\.)[^\s<>()]+""")
        val SENSITIVE_INFO = setOf(
            "password",
            "passcode",
            "verification code",
            "security code",
            "one-time code",
            "otp",
            "pin",
            "bank details",
        )
        val PAYMENT_TERMS = setOf(
            "send money",
            "transfer",
            "payment",
            "pay now",
            "gift card",
            "crypto",
            "wallet",
            "delivery fee",
        )
        val URGENCY_TERMS = setOf(
            "urgent",
            "immediately",
            "verify now",
            "account suspended",
            "account locked",
            "final warning",
            "act now",
            "expires today",
        )
        val PRIZE_TERMS = setOf(
            "you won",
            "winner",
            "claim your prize",
            "free gift",
            "giveaway",
        )
        val SHORTENER_HOSTS = setOf(
            "bit.ly",
            "t.co",
            "tinyurl.com",
            "cutt.ly",
            "is.gd",
            "rb.gy",
            "rebrand.ly",
        )
    }
}
