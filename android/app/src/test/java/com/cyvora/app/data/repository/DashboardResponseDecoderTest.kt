package com.cyvora.app.data.repository

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Test

class DashboardResponseDecoderTest {
    @Test
    fun decodesDashboardWhenServerIncludesFieldsAndroidDoesNotUse() {
        val response = Json.parseToJsonElement(
            """
            {
              "profile": {
                "user_id": "user-1",
                "first_name": "Ada",
                "last_name": "Lovelace",
                "updated_at": "2026-01-01T00:00:00Z"
              },
              "settings": {
                "share_protection_status": true,
                "share_scan_results": false,
                "share_security_alerts": true,
                "family_activity_notifications": false,
                "push_notifications_enabled": true,
                "scan_history_retention_days": 90,
                "updated_at": "2026-01-01T00:00:00Z"
              },
              "scans": [{
                "id": "scan-1",
                "scan_type": "MESSAGE_SCAN",
                "status": "COMPLETED",
                "risk_score": 30,
                "risk_level": "LOW",
                "confidence": 95,
                "verdict": "SAFE",
                "started_at": "2026-01-01T00:00:00Z",
                "completed_at": "2026-01-01T00:00:01Z",
                "created_at": "2026-01-01T00:00:00Z"
              }],
              "alerts": [{
                "id": "alert-1",
                "alert_type": "SCAN_COMPLETE",
                "safe_summary": "Scan complete",
                "severity": "LOW",
                "read_at": null,
                "delivery_status": "DELIVERED",
                "created_at": "2026-01-01T00:00:00Z"
              }]
            }
            """.trimIndent(),
        ).jsonObject

        val dashboard = decodeDashboardResponse(response)

        assertEquals("Ada", dashboard.profile?.firstName)
        assertEquals(true, dashboard.settings?.pushNotificationsEnabled)
        assertEquals("scan-1", dashboard.scans.single().id)
        assertEquals("alert-1", dashboard.alerts.single().id)
    }

    @Test
    fun createdFamilyResponseWithoutMembershipStillShowsTheNewOwner() {
        val response = Json.parseToJsonElement(
            """
            {
              "family": {
                "id": "family-1",
                "name": "Reed family",
                "owner_id": "user-1",
                "share_reports": false,
                "created_at": "2026-12-13T00:00:00Z"
              }
            }
            """.trimIndent(),
        ).jsonObject

        val overview = decodeCreatedFamilyOverview(response)

        assertEquals("owner", overview.role)
        assertEquals("user-1", overview.members.single().userId)
        assertEquals("owner", overview.members.single().role)
    }
}
