package com.cyvora.app.feature.scanner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalScamDetectorTest {
    private val detector = LocalScamDetector()

    @Test
    fun detectsUrgentSensitiveInformationRequestsWithShortLinks() {
        val signal = detector.inspectNotification(
            "Urgent: verify now with your OTP at https://bit.ly/secure-account",
        )

        assertEquals("Suspicious link with urgent request", signal?.category)
        assertTrue(signal?.summary?.contains("detected locally") == true)
    }

    @Test
    fun ignoresOrdinaryNotificationsWithoutScamSignals() {
        val signal = detector.inspectNotification(
            "Your account statement is ready in your banking app.",
        )

        assertNull(signal)
    }

    @Test
    fun doesNotTreatPinInsideShippingAsSensitiveInfoRequest() {
        val signal = detector.inspectNotification(
            "Urgent shipping update: your delivery is still in transit.",
        )

        assertNull(signal)
    }
}
