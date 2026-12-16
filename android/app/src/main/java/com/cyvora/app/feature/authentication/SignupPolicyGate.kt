package com.cyvora.app.feature.authentication

internal fun isDebugSignupPolicyBypassEnabled(
    debugBuild: Boolean,
    legalPoliciesConfigured: Boolean,
): Boolean = debugBuild && !legalPoliciesConfigured
