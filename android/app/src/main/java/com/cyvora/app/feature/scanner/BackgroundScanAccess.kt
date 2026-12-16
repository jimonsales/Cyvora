package com.cyvora.app.feature.scanner

import android.Manifest
import android.app.role.RoleManager
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class BackgroundScanAccess @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun notificationAccessEnabled(): Boolean {
        val enabledListeners = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners",
        ).orEmpty()
        return enabledListeners.split(':').any { flattened ->
            ComponentName.unflattenFromString(flattened)?.let {
                it.packageName == context.packageName &&
                    it.className == ScamNotificationListenerService::class.java.name
            } == true
        }
    }

    fun callScreeningSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
        context.getSystemService(RoleManager::class.java)
            ?.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) == true

    fun callScreeningEnabled(): Boolean =
        callScreeningSupported() &&
            context.getSystemService(RoleManager::class.java)
                ?.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) == true

    fun contactsPermissionGranted(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED
}
