package com.cyvora.app.feature.authentication

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SignupPolicyGateTest {
    @Test
    fun bypassIsLimitedToDebugBuildsWithoutConfiguredPolicies() {
        assertTrue(isDebugSignupPolicyBypassEnabled(debugBuild = true, legalPoliciesConfigured = false))
        assertFalse(isDebugSignupPolicyBypassEnabled(debugBuild = false, legalPoliciesConfigured = false))
        assertFalse(isDebugSignupPolicyBypassEnabled(debugBuild = true, legalPoliciesConfigured = true))
    }
}
