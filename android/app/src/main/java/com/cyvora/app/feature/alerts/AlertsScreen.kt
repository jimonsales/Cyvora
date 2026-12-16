package com.cyvora.app.feature.alerts

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cyvora.app.core.designsystem.AuthMessage
import com.cyvora.app.core.designsystem.CyvoraLoadingIndicator
import com.cyvora.app.core.designsystem.PageTitle
import com.cyvora.app.core.localization.CyvoraText as Text

@Composable
fun AlertsScreen(viewModel: AlertsViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LazyColumn(
        modifier = Modifier.padding(horizontal = 20.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            PageTitle("Security alerts", "Alerts returned for your signed-in account.")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        "${state.alerts.count { it.readAt == null }} unread",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                TextButton(onClick = viewModel::refresh) { Text("Refresh") }
            }
        }
        if (state.loading && state.alerts.isEmpty()) {
            item {
                androidx.compose.foundation.layout.Box(
                    Modifier.fillMaxWidth().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) { CyvoraLoadingIndicator() }
            }
        }
        if (state.error != null) item { AuthMessage(state.error, null) }
        if (!state.loading && state.alerts.isEmpty() && state.error == null) {
            item {
                Text(
                    "No alerts are available.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        items(state.alerts, key = { it.id }) { alert ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                onClick = { viewModel.markRead(alert) },
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(
                    containerColor = if (alert.readAt == null) MaterialTheme.colorScheme.surface
                    else MaterialTheme.colorScheme.surfaceVariant,
                ),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            alert.safeSummary,
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (alert.readAt == null) FontWeight.SemiBold else FontWeight.Normal,
                        )
                        SeverityBadge(alert.severity)
                    }
                    Text(
                        alert.alertType,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(alert.createdAt, style = MaterialTheme.typography.bodySmall)
                        Text(
                            if (alert.readAt == null) "New · Tap to review" else "Read",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }

    state.selected?.let { alert ->
        AlertDialog(
            onDismissRequest = viewModel::closeDetails,
            shape = MaterialTheme.shapes.large,
            title = { Text("Security alert") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(alert.safeSummary)
                    Text("Severity: ${alert.severity}")
                    Text("Type: ${alert.alertType}")
                    Text("Created: ${alert.createdAt}")
                }
            },
            confirmButton = {
                Button(onClick = viewModel::closeDetails) { Text("Close") }
            },
        )
    }
}

@Composable
private fun SeverityBadge(severity: String) {
    val darkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val tint = when (severity.lowercase()) {
        "critical", "high" -> if (darkTheme) {
            com.cyvora.app.core.designsystem.CyvoraColors.critical
        } else {
            androidx.compose.ui.graphics.Color(0xFFB4234D)
        }
        "medium", "warning" -> if (darkTheme) {
            com.cyvora.app.core.designsystem.CyvoraColors.warning
        } else {
            androidx.compose.ui.graphics.Color(0xFF925100)
        }
        "low", "safe" -> if (darkTheme) {
            com.cyvora.app.core.designsystem.CyvoraColors.safe
        } else {
            androidx.compose.ui.graphics.Color(0xFF157347)
        }
        else -> if (darkTheme) {
            com.cyvora.app.core.designsystem.CyvoraColors.informational
        } else {
            androidx.compose.ui.graphics.Color(0xFF155EEF)
        }
    }
    Surface(
        shape = CircleShape,
        color = tint.copy(alpha = 0.16f),
    ) {
        Text(
            severity.uppercase(),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            color = tint,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
        )
    }
}
