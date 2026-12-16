package com.cyvora.app.feature.scanner

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cyvora.app.core.designsystem.PageTitle
import com.cyvora.app.core.localization.CyvoraText as Text

@Composable
fun ScanToolsScreen(
    onQuickScan: () -> Unit,
    onFullScan: () -> Unit,
    onManualTools: () -> Unit,
    onReportScam: () -> Unit,
    onAssistantChat: () -> Unit,
) {
    val tools = listOf(
        ScanTool("Quick scan", "Run everyday security checks.", Icons.Filled.Search, onQuickScan),
        ScanTool("Full scan", "Run a deeper account and device review.", Icons.Filled.Security, onFullScan),
        ScanTool("Manual scan", "Check a message, website link, or photo.", Icons.Filled.Build, onManualTools),
        ScanTool("Report a scam", "Submit a suspicious URL or domain for review.", Icons.Filled.Flag, onReportScam),
        ScanTool("Chat with Cyvora AI", "Ask for guidance about suspicious messages and online safety.", Icons.AutoMirrored.Filled.Chat, onAssistantChat),
    )

    LazyColumn(
        modifier = Modifier.padding(horizontal = 20.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            PageTitle(
                "Scan and safety tools",
                "Choose a tool to check something, report a scam, or get guidance.",
            )
        }
        items(tools.size) { index ->
            val tool = tools[index]
            ScanToolCard(tool)
        }
    }
}

private data class ScanTool(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

@Composable
private fun ScanToolCard(tool: ScanTool) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = tool.onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                tool.icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(tool.title, fontWeight = FontWeight.SemiBold)
                Text(
                    tool.description,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}
