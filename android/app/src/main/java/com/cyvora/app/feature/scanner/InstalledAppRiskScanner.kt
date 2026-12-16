package com.cyvora.app.feature.scanner

import android.content.Context
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InstalledAppRiskScanner @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    fun check(): SecurityCheck {
        val packageManager = context.packageManager
        val packages = try {
            val flags = PackageManager.GET_PERMISSIONS or PackageManager.GET_SERVICES
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                packageManager.getInstalledPackages(
                    PackageManager.PackageInfoFlags.of(flags.toLong()),
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getInstalledPackages(flags)
            }
        } catch (_: SecurityException) {
            return SecurityCheck(
                id = "installed-app-risk",
                title = "Installed app risk review",
                status = SecurityCheckStatus.UNAVAILABLE,
                details = "Android did not allow Cyvora to review installed-app metadata.",
                recommendation = "Check app visibility settings and try Full Scan again.",
            )
        }

        val userPackages = packages.filter { info ->
            info.packageName != context.packageName &&
                info.applicationInfo?.let {
                    (it.flags and ApplicationInfo.FLAG_SYSTEM) == 0
                } == true
        }
        if (userPackages.isEmpty()) {
            return SecurityCheck(
                id = "installed-app-risk",
                title = "Installed app risk review",
                status = SecurityCheckStatus.INFO,
                details = "No user-installed apps were available to review.",
            )
        }

        val permissionCounts = RISK_PERMISSIONS.associateWith { permission ->
            userPackages.count { permission in it.requestedPermissions.orEmpty() }
        }
        val accessibilityCount = userPackages.count { info ->
            info.services.orEmpty().any { it.permission == ACCESSIBILITY_PERMISSION }
        }
        val flaggedApps = userPackages.count { info ->
            info.requestedPermissions.orEmpty().any(RISK_PERMISSIONS::contains) ||
                info.services.orEmpty().any { it.permission == ACCESSIBILITY_PERMISSION }
        }
        val signals = buildList {
            permissionCounts.forEach { (permission, count) ->
                if (count > 0) add("${PERMISSION_LABELS.getValue(permission)}: $count")
            }
            if (accessibilityCount > 0) add("accessibility service: $accessibilityCount")
        }

        return SecurityCheck(
            id = "installed-app-risk",
            title = "Installed app risk review",
            status = if (flaggedApps > 0) {
                SecurityCheckStatus.WARNING
            } else {
                SecurityCheckStatus.CLEAR
            },
            details = buildString {
                append("Reviewed ${userPackages.size} user-installed app(s). ")
                if (flaggedApps == 0) {
                    append("No selected high-impact permission indicators were found.")
                } else {
                    append("$flaggedApps app(s) request potentially sensitive capabilities: ")
                    append(signals.joinToString()).append(". ")
                    append("These can be legitimate and are not proof of adware.")
                }
                append(" Cyvora cannot inspect other apps' code.")
                append(" App names and package IDs are not included in scan reports.")
            },
            recommendation = if (flaggedApps > 0) {
                "Review permissions for apps you do not recognize in Android Settings."
            } else {
                null
            },
        )
    }

    private companion object {
        const val ACCESSIBILITY_PERMISSION = "android.permission.BIND_ACCESSIBILITY_SERVICE"

        val RISK_PERMISSIONS = listOf(
            "android.permission.SYSTEM_ALERT_WINDOW",
            "android.permission.REQUEST_INSTALL_PACKAGES",
            "android.permission.READ_SMS",
            "android.permission.RECEIVE_SMS",
            "android.permission.READ_CALL_LOG",
        )
        val PERMISSION_LABELS = mapOf(
            "android.permission.SYSTEM_ALERT_WINDOW" to "display over other apps",
            "android.permission.REQUEST_INSTALL_PACKAGES" to "install other apps",
            "android.permission.READ_SMS" to "read text messages",
            "android.permission.RECEIVE_SMS" to "receive text messages",
            "android.permission.READ_CALL_LOG" to "read call history",
        )
    }
}
