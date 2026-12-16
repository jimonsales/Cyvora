package com.cyvora.app.feature.scanner

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.app.Notification
import com.cyvora.app.core.database.ScamFindingDao
import com.cyvora.app.core.database.ScamFindingEntity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.security.MessageDigest
import javax.inject.Inject

@AndroidEntryPoint
class ScamNotificationListenerService : NotificationListenerService() {
    @Inject lateinit var findingDao: ScamFindingDao
    @Inject lateinit var detector: LocalScamDetector

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        val text = notificationText(sbn.notification)
        if (text.isBlank()) return
        val signal = detector.inspectNotification(text) ?: return
        val source = applicationInfoLabel(sbn.packageName)
        val id = notificationId(sbn.key, sbn.postTime)
        serviceScope.launch {
            findingDao.save(
                ScamFindingEntity(
                    id = id,
                    source = source,
                    category = signal.category,
                    severity = "WARNING",
                    summary = signal.summary,
                    detectedAt = sbn.postTime,
                ),
            )
            findingDao.deleteBefore(sbn.postTime - FINDING_RETENTION_MILLIS)
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun notificationText(notification: Notification): String {
        val extras = notification.extras ?: return ""
        return listOfNotNull(
            extras.getCharSequence(Notification.EXTRA_TITLE),
            extras.getCharSequence(Notification.EXTRA_TEXT),
            extras.getCharSequence(Notification.EXTRA_BIG_TEXT),
            extras.getCharSequence(Notification.EXTRA_SUB_TEXT),
        ).plus(extras.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.toList().orEmpty())
            .joinToString("\n")
    }

    private fun applicationInfoLabel(packageName: String): String =
        try {
            packageManager.getApplicationLabel(
                packageManager.getApplicationInfo(packageName, 0),
            ).toString().take(80)
        } catch (_: android.content.pm.PackageManager.NameNotFoundException) {
            "Another app"
        }

    private fun notificationId(key: String, postedAt: Long): String {
        val bytes = MessageDigest.getInstance("SHA-256")
            .digest("$key:$postedAt".toByteArray(Charsets.UTF_8))
        return bytes.take(16).joinToString("") { "%02x".format(it) }
    }

    private companion object {
        const val FINDING_RETENTION_MILLIS = 30 * 24 * 60 * 60 * 1000L
    }
}
