package com.cyvora.app.feature.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cyvora.app.BuildConfig
import com.cyvora.app.core.designsystem.CyvoraLoadingIndicator
import com.cyvora.app.core.designsystem.SectionRow
import com.cyvora.app.core.localization.CyvoraText as Text
import com.cyvora.app.core.model.isEnabledFor
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

@Composable
fun DashboardScreen(
    onNavigate: (String) -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val cloudAnalysisAvailable = BuildConfig.SUPABASE_URL.startsWith("https://") &&
        BuildConfig.SUPABASE_ANON_KEY.isNotBlank()
    LazyColumn(
        modifier = Modifier.padding(horizontal = 20.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(
            top = 20.dp,
            bottom = 24.dp,
        ),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "YOUR SECURITY AT A GLANCE",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                )
                val firstName = state.dashboard?.profile?.firstName.orEmpty()
                val fallbackName = state.userEmail?.substringBefore('@').orEmpty()
                Text(
                    when {
                        firstName.isNotBlank() -> "Welcome, $firstName"
                        fallbackName.isNotBlank() -> "Welcome, $fallbackName"
                        else -> "Welcome back"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (state.loading && state.dashboard == null) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                ) {
                    CyvoraLoadingIndicator()
                    Text(
                        "Loading your security overview...",
                        modifier = Modifier.padding(top = 12.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (state.error != null) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(state.error!!, color = MaterialTheme.colorScheme.onErrorContainer)
                        OutlinedButton(onClick = viewModel::refresh) { Text("Try again") }
                    }
                }
            }
        }

        if (state.controlPlaneUnavailable) {
            item {
                Text(
                    "Shared announcements and settings are temporarily unavailable.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        state.controlPlane?.announcements?.forEach { announcement ->
            item(key = announcement.id) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(announcement.title, style = MaterialTheme.typography.titleMedium)
                        Text(announcement.body, color = MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                }
            }
        }

        val remoteBanner = (state.controlPlane?.remoteSettings
            ?.firstOrNull { it.settingKey == "android.banner" }
            ?.settingValue as? JsonObject)
            ?.get("text")
            ?.let { it as? JsonPrimitive }
            ?.contentOrNull
        if (!remoteBanner.isNullOrBlank()) {
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Text(remoteBanner, modifier = Modifier.padding(16.dp))
                }
            }
        }

        val dashboard = state.dashboard
        if (dashboard != null) {
            fun featureEnabled(key: String): Boolean =
                (cloudAnalysisAvailable || key != "full_scan") &&
                    state.controlPlane?.featureFlags?.firstOrNull { it.flagKey == key }
                    ?.isEnabledFor(state.controlPlaneSubjectId) != false
            val quickScanEnabled = featureEnabled("quick_scan")
            val fullScanEnabled = featureEnabled("full_scan")
            val recentRisk = dashboard.scans.take(5).mapNotNull { it.riskScore }
                .takeIf { it.isNotEmpty() }?.average()
            val securityScore = recentRisk?.let { (100 - it.toInt()).coerceIn(0, 100) }
            val unreadAlerts = dashboard.alerts.count { it.readAt == null }
            val highPriorityAlerts = dashboard.alerts.count {
                it.severity.equals("high", ignoreCase = true) ||
                    it.severity.equals("critical", ignoreCase = true)
            }
            val liveProtection = state.liveProtection
            val enabledProtectionCount = listOf(
                liveProtection.notificationAccessEnabled,
                liveProtection.callScreeningSupported && liveProtection.callScreeningEnabled,
                liveProtection.contactsPermissionGranted,
            ).count { it }
            val protectionStatus = when {
                enabledProtectionCount == 3 -> "Protected"
                enabledProtectionCount > 0 -> "Partially protected"
                else -> "Protection setup needed"
            }

            state.controlPlane?.contentEntries?.forEach { entry ->
                val blocks = (entry.content as? JsonObject)?.get("blocks") as? JsonArray
                val paragraphs = blocks?.mapNotNull { block ->
                    ((block as? JsonObject)?.get("text") as? JsonPrimitive)?.contentOrNull
                }.orEmpty()
                if (paragraphs.isNotEmpty()) item(key = entry.id) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(entry.title, style = MaterialTheme.typography.titleMedium)
                            paragraphs.forEach { text -> Text(text) }
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primaryContainer,
                                    MaterialTheme.colorScheme.surfaceVariant,
                                ),
                            ),
                            MaterialTheme.shapes.extraLarge,
                        ),
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                ) {
                    Column(
                        Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    "PROTECTION SNAPSHOT",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.76f),
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                )
                                Text(
                                    protectionStatus,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    "$enabledProtectionCount of 3 live device protections enabled",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                                )
                            }
                            SecurityScoreRing(
                                score = securityScore,
                                modifier = Modifier.size(92.dp),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            MetricTile(
                                value = state.recentAnalysisCount.toString(),
                                label = "Recent analyses",
                                modifier = Modifier.weight(1f),
                            )
                            MetricTile(
                                value = unreadAlerts.toString(),
                                label = "Unread alerts",
                                modifier = Modifier.weight(1f),
                            )
                            MetricTile(
                                value = highPriorityAlerts.toString(),
                                label = "High priority",
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiveProtectionChip(
                                label = "Notifications",
                                enabled = liveProtection.notificationAccessEnabled,
                                modifier = Modifier.weight(1f),
                            )
                            LiveProtectionChip(
                                label = "Calls",
                                enabled = liveProtection.callScreeningSupported && liveProtection.callScreeningEnabled,
                                modifier = Modifier.weight(1f),
                            )
                            LiveProtectionChip(
                                label = "Contacts",
                                enabled = liveProtection.contactsPermissionGranted,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Text(
                            "Live · Last analysis · ${dashboard.scans.firstOrNull()?.createdAt ?: "Not yet run"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.84f),
                        )
                        Text(
                            "Live snapshot · refreshes from notification access, caller screening, contacts, alerts, and recent analyses.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.76f),
                        )
                    }
                }
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionRow("Quick actions")
                    if (quickScanEnabled || fullScanEnabled) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (quickScanEnabled) {
                                ActionCard(
                                    title = "Quick scan",
                                    subtitle = "Check a message",
                                    route = "quick-scan",
                                    icon = Icons.Filled.Search,
                                    modifier = Modifier.weight(1f),
                                    onNavigate = onNavigate,
                                )
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                            if (fullScanEnabled) {
                                ActionCard(
                                    title = "Full scan",
                                    subtitle = "Review in depth",
                                    route = "full-scan",
                                    icon = Icons.Filled.Security,
                                    modifier = Modifier.weight(1f),
                                    onNavigate = onNavigate,
                                )
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ActionCard(
                            title = "Family",
                            subtitle = "Manage circle",
                            route = "family",
                            icon = Icons.Filled.People,
                            modifier = Modifier.weight(1f),
                            onNavigate = onNavigate,
                        )
                        ActionCard(
                            title = "Tools",
                            subtitle = "Manual message, URL, and photo scans",
                            route = "tools",
                            icon = Icons.Filled.Build,
                            modifier = Modifier.weight(1f),
                            onNavigate = onNavigate,
                        )
                    }
                }
            }
            item {
                SectionRow("Recent scans", "History") { onNavigate("history") }
            }
            if (dashboard.scans.isEmpty()) {
                item {
                    EmptyCard(
                        "No recent scans yet. Run a quick scan to check a message or website.",
                        action = "Start a scan",
                        onAction = { onNavigate("quick-scan") },
                    )
                }
            } else {
                items(dashboard.scans.take(3), key = { it.id }) { scan ->
                    Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
                        Row(
                            Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Filled.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    scan.verdict?.takeIf(String::isNotBlank)
                                        ?: scan.riskLevel?.takeIf(String::isNotBlank)
                                        ?: scan.status,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    "${scan.scanType} · ${scan.createdAt}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            scan.riskScore?.let {
                                Text(
                                    "$it/100",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
            item {
                SectionRow("Security alerts", "View all") { onNavigate("alerts") }
            }
            if (dashboard.alerts.isEmpty()) {
                item { EmptyCard("No security alerts are available.") }
            } else {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigate("alerts") },
                        shape = MaterialTheme.shapes.large,
                    ) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(dashboard.alerts.first().safeSummary, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "${dashboard.alerts.first().severity} · ${if (dashboard.alerts.first().readAt == null) "Unread" else "Read"} · ${dashboard.alerts.first().createdAt}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text("Open notification center", color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionCard(
    title: String,
    subtitle: String,
    route: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onNavigate: (String) -> Unit,
) {
    Card(
        modifier = modifier.heightIn(min = 144.dp).clickable { onNavigate(route) },
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SecurityScoreRing(score: Int?, modifier: Modifier = Modifier) {
    val ringColor = MaterialTheme.colorScheme.onPrimaryContainer
    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxWidth().size(92.dp)) {
            val strokeWidth = 7.dp.toPx()
            drawArc(
                color = ringColor.copy(alpha = 0.18f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
            if (score != null) {
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * score / 100f,
                    useCenter = false,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                score?.toString() ?: "—",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = ringColor,
            )
            Text(
                "SCORE",
                style = MaterialTheme.typography.labelSmall,
                color = ringColor.copy(alpha = 0.76f),
                letterSpacing = 0.7.sp,
            )
        }
    }
}

@Composable
private fun MetricTile(value: String, label: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(value, style = MaterialTheme.typography.headlineSmall)
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun LiveProtectionChip(
    label: String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = if (enabled)
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
        else MaterialTheme.colorScheme.surface.copy(alpha = 0.64f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .background(
                        if (enabled) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline,
                        CircleShape,
                    ),
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun EmptyCard(message: String, action: String? = null, onAction: (() -> Unit)? = null) {
    Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(message, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (action != null && onAction != null) {
                TextButton(onClick = onAction) { Text(action) }
            }
        }
    }
}
