package com.cyvora.app.core.model

import java.nio.ByteBuffer
import java.security.MessageDigest

fun PublicFeatureFlagDto.isEnabledFor(subjectId: String?): Boolean {
    if (!enabled || rolloutPercentage <= 0) return false
    if (rolloutPercentage >= 100) return true
    if (subjectId.isNullOrBlank()) return false

    val digest = MessageDigest.getInstance("SHA-256")
        .digest("$subjectId:$flagKey".toByteArray(Charsets.UTF_8))
    val bucket = Integer.toUnsignedLong(ByteBuffer.wrap(digest).int) % 100
    return bucket < rolloutPercentage
}
