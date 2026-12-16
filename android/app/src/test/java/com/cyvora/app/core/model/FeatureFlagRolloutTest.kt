package com.cyvora.app.core.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FeatureFlagRolloutTest {
    @Test
    fun disabledFlagsStayDisabledAndFullRolloutStaysEnabled() {
        val disabled = PublicFeatureFlagDto("scanner", false, 100, listOf("android"))
        val full = PublicFeatureFlagDto("scanner", true, 100, listOf("android"))

        assertFalse(disabled.isEnabledFor("user-1"))
        assertTrue(full.isEnabledFor(null))
    }

    @Test
    fun partialRolloutIsStableForAnAccountAndFailsClosedWithoutAnIdentity() {
        val flag = PublicFeatureFlagDto("scanner", true, 40, listOf("android"))
        val sameBucketLowerLimit = flag.copy(rolloutPercentage = 30)

        assertFalse(flag.isEnabledFor(null))
        assertTrue(flag.isEnabledFor("user-1"))
        assertFalse(sameBucketLowerLimit.isEnabledFor("user-1"))
    }
}
