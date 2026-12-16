package com.cyvora.app.notification

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import com.cyvora.app.MainActivity
import com.cyvora.app.R
import com.cyvora.app.core.network.CyvoraApi
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import javax.inject.Inject

@AndroidEntryPoint
class CyvoraMessagingService : FirebaseMessagingService() {
    @Inject
    lateinit var api: CyvoraApi

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        runCatching {
            runBlocking {
                withTimeout(TOKEN_SYNC_TIMEOUT_MS) {
                    val dashboard = api.cyvoraAction("get_dashboard")
                    val pushEnabled = dashboard["settings"]?.jsonObject
                        ?.get("push_notifications_enabled")
                        ?.jsonPrimitive
                        ?.booleanOrNull == true
                    if (pushEnabled) {
                        api.cyvoraAction(
                            "register_notification_device",
                            buildJsonObject {
                                put("platform", "ANDROID")
                                put("pushToken", token)
                            },
                        )
                    }
                }
            }
        }.onFailure { failure ->
            Log.w(TAG, "FCM token synchronization failed (${failure.javaClass.simpleName}).")
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val manager = getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) return

        val title = message.data["title"]
            ?: message.notification?.title
            ?: getString(R.string.notification_title_fallback)
        val body = message.data["body"] ?: message.notification?.body.orEmpty()
        if (body.isBlank()) return

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            message.data["alert_id"]?.hashCode() ?: title.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = Notification.Builder(
            this,
            getString(R.string.notification_channel_security_id),
        )
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify(
            message.data["alert_id"]?.hashCode() ?: System.currentTimeMillis().toInt(),
            notification,
        )
    }

    private companion object {
        const val TAG = "CyvoraPush"
        const val TOKEN_SYNC_TIMEOUT_MS = 15_000L
    }
}
