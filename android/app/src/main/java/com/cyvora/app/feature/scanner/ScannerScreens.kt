package com.cyvora.app.feature.scanner

import android.Manifest
import android.app.role.RoleManager
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Security
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cyvora.app.BuildConfig
import com.cyvora.app.core.designsystem.AuthMessage
import com.cyvora.app.core.designsystem.CyvoraLoadingIndicator
import com.cyvora.app.core.designsystem.FormField
import com.cyvora.app.core.designsystem.PageTitle
import com.cyvora.app.core.designsystem.PrimaryAction
import com.cyvora.app.core.designsystem.SectionRow
import com.cyvora.app.core.localization.CyvoraText as Text
import com.cyvora.app.core.model.AnalysisResult
import com.cyvora.app.core.model.ScanRecordDto

@Composable
fun ScannerScreen(
    fullScanInitially: Boolean = false,
    autoStart: Boolean = false,
    showQuickResultsOnly: Boolean = false,
    initialInput: String = "",
    initialScanType: String = "message",
    onInitialInputConsumed: () -> Unit = {},
    onOpenResult: (String?) -> Unit,
    viewModel: ScannerViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val clipboardManager = context.getSystemService(ClipboardManager::class.java)
    val cloudAnalysisAvailable = BuildConfig.SUPABASE_URL.startsWith("https://") &&
        BuildConfig.SUPABASE_ANON_KEY.isNotBlank()
    var fullScan by rememberSaveable {
        mutableStateOf(fullScanInitially)
    }
    var scanType by rememberSaveable { mutableStateOf(initialScanType) }
    var input by rememberSaveable { mutableStateOf(initialInput) }
    var useAi by rememberSaveable { mutableStateOf(false) }
    var permissionSetupInProgress by remember { mutableStateOf(false) }
    var requestNotificationSettingsAfterRuntime by remember { mutableStateOf(false) }
    var requestCallerRoleAfterNotificationSettings by remember { mutableStateOf(false) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val scanOutputOnly = state.loading || state.securityReport != null || state.result != null
    val finishPermissionSetup = {
        permissionSetupInProgress = false
        viewModel.allowInstalledAppReviewAndRun(scanType, input)
    }
    val callerRoleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.refreshBackgroundAccess()
        finishPermissionSetup()
    }
    val launchCallerRole: () -> Unit = {
        val roleManager = context.getSystemService(RoleManager::class.java)
        val requestIntent = roleManager
            ?.takeIf { it.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) }
            ?.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING)
        if (requestIntent != null) {
            callerRoleLauncher.launch(requestIntent)
        } else {
            finishPermissionSetup()
        }
    }
    val continueAfterNotificationSettings = {
        viewModel.refreshBackgroundAccess()
        if (requestCallerRoleAfterNotificationSettings) {
            requestCallerRoleAfterNotificationSettings = false
            launchCallerRole()
        } else {
            finishPermissionSetup()
        }
    }
    val notificationSettingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        continueAfterNotificationSettings()
    }
    val requestSpecialAccess = {
        if (requestNotificationSettingsAfterRuntime) {
            requestNotificationSettingsAfterRuntime = false
            notificationSettingsLauncher.launch(
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS),
            )
        } else if (requestCallerRoleAfterNotificationSettings) {
            requestCallerRoleAfterNotificationSettings = false
            launchCallerRole()
        } else {
            finishPermissionSetup()
        }
    }
    val runtimePermissionsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) {
        requestSpecialAccess()
    }
    val contactsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        viewModel.refreshBackgroundAccess()
    }
    val beginPermissionSetup = {
        if (!permissionSetupInProgress) {
            permissionSetupInProgress = true
            requestNotificationSettingsAfterRuntime = !state.notificationAccessEnabled
            requestCallerRoleAfterNotificationSettings =
                state.callScreeningSupported && !state.callScreeningEnabled

            val runtimePermissions = mutableListOf<String>()
            if (
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) !=
                android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                runtimePermissions += Manifest.permission.READ_CONTACTS
            }
            if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ) != android.content.pm.PackageManager.PERMISSION_GRANTED
            ) {
                runtimePermissions += Manifest.permission.POST_NOTIFICATIONS
            }

            if (runtimePermissions.isNotEmpty()) {
                runtimePermissionsLauncher.launch(runtimePermissions.toTypedArray())
            } else {
                requestSpecialAccess()
            }
        }
    }

    LaunchedEffect(initialInput) {
        if (initialInput.isNotBlank()) onInitialInputConsumed()
    }

    LaunchedEffect(autoStart, fullScanInitially) {
        if (autoStart) {
            if (fullScanInitially) {
                fullScan = true
                viewModel.fullScan(scanType, input)
            } else {
                fullScan = false
                viewModel.quickScan(scanType, input, useAi)
            }
        }
    }

    LazyColumn(
        modifier = Modifier.padding(horizontal = 20.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        if (!scanOutputOnly) item {
            PageTitle(
                if (fullScan) "Full scan" else "Quick scan",
                if (fullScan) {
                    "Reviews installed-app permission signals, available notifications and caller metadata, and recent scan history."
                } else {
                    "Everyday account, device, alert, and history checks. Target: 10–30 seconds."
                },
            )
        }
        if (!scanOutputOnly) item {
            BackgroundMonitoringCard(
                notificationAccessEnabled = state.notificationAccessEnabled,
                callScreeningSupported = state.callScreeningSupported,
                callScreeningEnabled = state.callScreeningEnabled,
                contactsPermissionGranted = state.contactsPermissionGranted,
                onEnableNotifications = {
                    notificationSettingsLauncher.launch(
                        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS),
                    )
                },
                onEnableCallerScreening = {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        context.getSystemService(RoleManager::class.java)
                            ?.takeIf { it.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING) }
                            ?.let {
                                callerRoleLauncher.launch(
                                    it.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING),
                                )
                            }
                    }
                },
                onEnableContacts = {
                    contactsPermissionLauncher.launch(Manifest.permission.READ_CONTACTS)
                },
            )
        }
        if (!scanOutputOnly) {
        if (fullScan && state.installedAppReviewAllowed) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "Installed-app review is allowed",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                        )
                        TextButton(onClick = viewModel::disableInstalledAppReview) {
                            Text("Turn off")
                        }
                    }
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        Icons.Filled.Security,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            if (fullScan) "Comprehensive security assessment" else "Fast security check",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            if (fullScan) {
                                "Checks installed-app permission signals and available on-device monitoring, plus recent scans and incidents. It cannot inspect private inboxes, browser history, call audio, or app code."
                            } else {
                                "Checks your account, this device, alerts, and scan history. Optional message or URL analysis runs only when you provide content."
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
        item {
            SectionRow("Choose your scan")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (fullScan) {
                    OutlinedButton(
                        onClick = {
                            fullScan = false
                            viewModel.quickScan(scanType, input, useAi)
                        },
                        enabled = !state.loading,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text("Quick scan")
                    }
                    Button(
                        onClick = {
                            fullScan = true
                            viewModel.fullScan(scanType, input)
                        },
                        enabled = !state.loading,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text("Full scan")
                    }
                } else {
                    Button(
                        onClick = {
                            fullScan = false
                            viewModel.quickScan(scanType, input, useAi)
                        },
                        enabled = !state.loading,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text("Quick scan")
                    }
                    OutlinedButton(
                        onClick = {
                            fullScan = true
                            viewModel.fullScan(scanType, input)
                        },
                        enabled = !state.loading,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Text("Full scan")
                    }
                }
            }
        }
        item {
            SectionRow("Optional message or URL analysis")
            Text(
                if (fullScan) {
                    "Paste content or share selected text from another app with Cyvora. Shared content is sent to Cyvora's analysis service; it is not included in the sanitized AI explanation."
                } else {
                    "The security checks run without pasted content. If you add content, it is sent to Cyvora's analysis service."
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("message" to "Message", "url" to "URL").forEach { (type, label) ->
                    if (scanType == type) {
                        Button(
                            onClick = { scanType = type },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Text(label)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { scanType = type },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                        ) {
                            Text(label)
                        }
                    }
                }
            }
        }
        item {
            FormField(
                value = input,
                onValueChange = { input = it },
                label = if (scanType == "url") "Optional website URL" else "Optional message",
                singleLine = scanType == "url",
                minLines = if (scanType == "url") 1 else 3,
                keyboardOptions = if (scanType == "url") {
                    KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Uri)
                } else {
                    KeyboardOptions.Default
                },
            )
            OutlinedButton(
                onClick = {
                    clipboardManager?.primaryClip?.getItemAt(0)?.coerceToText(context)
                        ?.toString()
                        ?.takeIf(String::isNotBlank)
                        ?.let { input = it }
                },
                enabled = clipboardManager?.primaryClip?.itemCount?.let { it > 0 } == true,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.ContentPaste, contentDescription = null)
                Text("Paste from clipboard", modifier = Modifier.padding(start = 8.dp))
            }
        }
        if (!fullScan && cloudAnalysisAvailable && input.isNotBlank()) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(checked = useAi, onCheckedChange = { useAi = it })
                        Column {
                            Text("Optional AI analysis", fontWeight = FontWeight.SemiBold)
                            Text(
                                "Content may be sent to a configured AI provider. The service can skip AI when verified threat evidence is already available.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        } else if (fullScan) {
            item {
                Card(
                    shape = MaterialTheme.shapes.medium,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Text(
                        if (input.isBlank()) {
                            "Full Scan reviews installed-app permission signals, up to 500 local findings from the last 30 days, saved scan records, and incident history. Enable notification/call access for those checks. Share selected message, email, or browser text with Cyvora to scan it. App names and private content are excluded from the AI explanation."
                        } else {
                            "Full Scan adds installed-app permission review, 30-day local checks, saved-scan correlation, and incident history. Supplied content is sent to Cyvora's analysis service; AI receives only sanitized check statuses and counts."
                        },
                        modifier = Modifier.padding(14.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        } else {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Text(
                        "This build can still run on-device checks. Cloud content analysis, device registration, and incident history may be unavailable.",
                        modifier = Modifier.padding(14.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        }
        item {
            AuthMessage(state.error, null)
            if (!showQuickResultsOnly && !scanOutputOnly) {
                PrimaryAction(
                    if (fullScan) "Run Full Scan" else "Run Quick Scan",
                    state.loading,
                    {
                        if (fullScan) viewModel.fullScan(scanType, input)
                        else viewModel.quickScan(scanType, input, useAi)
                    },
                )
            }
            if (state.loading) {
                Text(
                    if (fullScan) {
                        "Running extended local checks, scan-history correlation, and incident review…"
                    } else {
                        "Running quick security checks…"
                    },
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        state.securityReport?.let { report ->
            if (state.result == null) {
                item { SecurityAssessmentCard(report) }
            }
        }
        if (scanOutputOnly && !state.loading && state.result == null) {
            item {
                OutlinedButton(
                    onClick = viewModel::clearResult,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("New scan")
                }
            }
        }
        state.result?.let { result ->
            item {
                AnalysisCard(result)
            }
            item {
                OutlinedButton(
                    onClick = {
                        val scanId = result.scanId
                        if (scanId != null) {
                            viewModel.openResult(scanId)
                            onOpenResult(scanId)
                        }
                    },
                    enabled = result.scanId != null,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (result.scanId == null) "Result details unavailable" else "View saved result")
                }
            }
        }
        item { SectionRow("Recent full scans") }
        if (state.jobs.isEmpty()) {
            item {
                Text(
                    "No locally tracked queued jobs.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(state.jobs, key = { it.jobId }) { job ->
                Card(modifier = Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("${job.scanType} · ${job.status}", fontWeight = FontWeight.SemiBold)
                        Text("Job ${job.jobId}", style = MaterialTheme.typography.bodySmall)
                        if (job.scanId != null) {
                            TextButton(
                                onClick = {
                                    viewModel.openResult(job.scanId)
                                    onOpenResult(job.scanId)
                                },
                            ) { Text("Open result") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { viewModel.refreshJob(job.jobId) }) {
                                Text("Refresh")
                            }
                            if (job.status.lowercase() in setOf("queued", "pending")) {
                                OutlinedButton(onClick = { viewModel.cancelJob(job.jobId) }) {
                                    Text("Cancel")
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            OutlinedButton(onClick = { onOpenResult(null) }, modifier = Modifier.fillMaxWidth()) {
                Text("Open scan history")
            }
        }
    }
    if (state.appInventoryConsentRequired && !permissionSetupInProgress) {
        AlertDialog(
            onDismissRequest = {
                viewModel.continueFullScanWithoutAppReview(scanType, input)
            },
            title = { Text("Review protection permissions") },
            text = {
                val permissionRows = buildList {
                    add("• Installed-app permission signals (in-app opt-in)")
                    add(
                        if (state.notificationAccessEnabled) {
                            "• New notification scanning (already allowed)"
                        } else {
                            "• New notification scanning (Notification Access)"
                        },
                    )
                    if (state.callScreeningSupported) {
                        add(
                            if (state.callScreeningEnabled) {
                                "• Incoming caller screening (already allowed)"
                            } else {
                                "• Incoming caller screening (Android role)"
                            },
                        )
                    }
                    add(
                        if (state.contactsPermissionGranted) {
                            "• Local contact matching (already allowed)"
                        } else {
                            "• Local contact matching (Contacts permission)"
                        },
                    )
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        add(
                            if (
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS,
                                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                            ) {
                                "• Cyvora security-alert notifications (already allowed)"
                            } else {
                                "• Cyvora security-alert notifications"
                            },
                        )
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Text(
                            "Choose what Cyvora is allowed to check. Android will ask for each permission separately.",
                            modifier = Modifier.padding(12.dp),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        permissionRows.forEach { permission ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(
                                    Icons.Filled.Security,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Text(permission.removePrefix("• "), style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    Text(
                        "Android will still show separate system approvals and may open Settings; " +
                            "you can deny any of them. App names and package IDs are not saved " +
                            "or sent to AI. Cyvora cannot inspect inboxes, browser history, call " +
                            "audio, or app code.",
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = beginPermissionSetup,
                ) {
                    Text("Review permissions")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        viewModel.continueFullScanWithoutAppReview(scanType, input)
                    },
                ) {
                    Text("Not now")
                }
            },
        )
    }
}

@Composable
fun ScanHistoryScreen(
    onOpenResult: (String) -> Unit,
    viewModel: ScannerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var selectedType by rememberSaveable { mutableStateOf("All") }
    var selectedStatus by rememberSaveable { mutableStateOf("All") }
    var typeMenuExpanded by rememberSaveable { mutableStateOf(false) }
    var statusMenuExpanded by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { viewModel.loadHistory() }
    val filteredHistory = state.history.filter { scan ->
        (selectedType == "All" || scan.scanType.equals(selectedType, ignoreCase = true)) &&
            (selectedStatus == "All" || scan.riskLevel.equals(selectedStatus, ignoreCase = true)) &&
            listOf(scan.scanType, scan.riskLevel, scan.createdAt)
                .plus(scan.indicators)
                .any { it.contains(query, ignoreCase = true) }
    }
    val filteredSecurityHistory = state.securityHistory.filter { record ->
        (selectedType == "All" || record.mode.equals(selectedType, ignoreCase = true)) &&
            (selectedStatus == "All" || record.riskLevel.equals(selectedStatus, ignoreCase = true)) &&
            listOf(record.mode, record.riskLevel, record.completedAt)
                .plus(record.checks.flatMap { check ->
                    listOf(check.title, check.status.name, check.details, check.recommendation.orEmpty())
                })
                .any { it.contains(query, ignoreCase = true) }
    }
    LazyColumn(
        modifier = Modifier.padding(horizontal = 20.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PageTitle("Scan history", "Quick, full, message, and URL scan reports.")
                TextButton(onClick = viewModel::loadHistory) { Text("Refresh") }
            }
        }
        item {
            FormField(
                value = query,
                onValueChange = { query = it },
                label = "Search activity",
            )
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        "Filter activity",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { typeMenuExpanded = true },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Type: $selectedType")
                            }
                            DropdownMenu(
                                expanded = typeMenuExpanded,
                                onDismissRequest = { typeMenuExpanded = false },
                            ) {
                                listOf("All", "Quick scan", "Full scan", "Message", "URL", "Photo").forEach { type ->
                                    DropdownMenuItem(
                                        text = { Text(type) },
                                        onClick = {
                                            selectedType = type
                                            typeMenuExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                        androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f)) {
                            OutlinedButton(
                                onClick = { statusMenuExpanded = true },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("Status: $selectedStatus")
                            }
                            DropdownMenu(
                                expanded = statusMenuExpanded,
                                onDismissRequest = { statusMenuExpanded = false },
                            ) {
                                listOf("All", "SAFE", "LOW", "REVIEW", "HIGH", "UNKNOWN", "MALICIOUS").forEach { status ->
                                    DropdownMenuItem(
                                        text = { Text(status) },
                                        onClick = {
                                            selectedStatus = status
                                            statusMenuExpanded = false
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        if (state.historyLoading) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) { CyvoraLoadingIndicator() }
            }
        }
        if (state.error != null) item { AuthMessage(state.error, null) }
        if (!state.historyLoading && filteredHistory.isEmpty() && state.error == null) {
            if (filteredSecurityHistory.isEmpty()) item {
                Text(
                    if (state.history.isEmpty() && state.securityHistory.isEmpty()) {
                        "No scan records are available yet."
                    } else {
                        "No activity matches your search."
                    },
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (filteredSecurityHistory.isNotEmpty()) {
            item {
                SectionRow("Security scan reports")
            }
            items(filteredSecurityHistory, key = { "security-${it.id}" }) { record ->
                SecurityAssessmentCard(record.toReport())
            }
        }
        items(filteredHistory, key = { it.id }) { scan ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                onClick = {
                    viewModel.openResult(scan.id)
                    onOpenResult(scan.id)
                },
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(
                        "${scan.scanType} · ${scan.riskLevel}",
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(scan.createdAt, style = MaterialTheme.typography.bodySmall)
                    if (scan.indicators.isNotEmpty()) {
                        Text(
                            scan.indicators.take(3).joinToString(" · "),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ScanResultScreen(
    scanId: String?,
    viewModel: ScannerViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(scanId) {
        if (scanId != null) viewModel.openResult(scanId)
    }
    val result = state.openedResult
    LazyColumn(
        modifier = Modifier.padding(horizontal = 20.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { PageTitle("Scan report", "Assessment fields returned by the existing analysis backend.") }
        if (result == null && state.loading) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) { CyvoraLoadingIndicator() }
            }
        } else if (result == null) {
            item { AuthMessage(state.error ?: "Open a scan from history to view its report.", null) }
        } else {
            item { AnalysisCard(result) }
        }
    }
}

@Composable
internal fun AnalysisCard(result: AnalysisResult) {
    val ai = result.aiAnalysis
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                result.toolName,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            if (ai?.status == "available") {
                ai.summary?.takeIf(String::isNotBlank)?.let {
                    EmphasizedAiText(
                        cleanAiDisplayText(it),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                if (ai.recommendedActions.isNotEmpty()) {
                    AnalysisListSection(
                        "What to do next",
                        ai.recommendedActions,
                        MaterialTheme.colorScheme.primary,
                    )
                }
            } else {
                val fallbackText = ai?.summary?.takeIf(String::isNotBlank)
                    ?: result.summary.takeIf(String::isNotBlank)
                    ?: "The AI service is temporarily unavailable. The quick scan has finished, but a readable AI explanation could not be generated."
                EmphasizedAiText(
                    cleanAiDisplayText(fallbackText),
                    style = MaterialTheme.typography.bodyLarge,
                )
                val actions = ai?.recommendedActions?.takeIf(List<String>::isNotEmpty)
                    ?: result.recommendations
                if (actions.isNotEmpty()) {
                    AnalysisListSection(
                        "What to do next",
                        actions,
                        MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun AnalysisListSection(
    title: String,
    items: List<String>,
    accent: androidx.compose.ui.graphics.Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleSmall)
        items.forEach { item ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    Modifier.padding(top = 6.dp)
                        .size(7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(accent),
                )
                Text(
                    cleanAiDisplayText(item),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

internal fun cleanAiDisplayText(value: String): String = value
    .replace(Regex("""\[([^\]]+)]\([^)]+\)"""), "$1")
    .replace(Regex("""\*\*(.+?)\*\*"""), "$1")
    .replace(Regex("""(?<!\*)\*([^*]+)\*"""), "$1")
    .replace(Regex("""`([^`]+)`"""), "$1")
    .lines()
    .map { line ->
        line.trim()
            .replace(Regex("""^#{1,6}\s*"""), "")
            .replace(Regex("""^(?:[-*•]|\d+[.)])\s+"""), "")
    }
    .filter(String::isNotBlank)
    .joinToString("\n")

@Composable
internal fun EmphasizedAiText(
    value: String,
    style: androidx.compose.ui.text.TextStyle,
) {
    val emphasized = buildAnnotatedString {
        val boldPattern = Regex(
            """\*\*([^*]+)\*\*|\b(scam|scams|suspicious|urgent|verify|verification|password|one-time code|payment|money|official|phishing|malicious|risk|danger|never share|do not)\b""",
            RegexOption.IGNORE_CASE,
        )
        var cursor = 0
        boldPattern.findAll(value).forEach { match ->
            append(value.substring(cursor, match.range.first))
            withStyle(
                SpanStyle(
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                ),
            ) {
                append(match.value.replace(Regex("""^\*\*|\*\*$"""), ""))
            }
            cursor = match.range.last + 1
        }
        append(value.substring(cursor))
    }
    androidx.compose.material3.Text(emphasized, style = style)
}

@Composable
private fun AnalysisNotice(message: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Text(
            message,
            modifier = Modifier.padding(14.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun BackgroundMonitoringCard(
    notificationAccessEnabled: Boolean,
    callScreeningSupported: Boolean,
    callScreeningEnabled: Boolean,
    contactsPermissionGranted: Boolean,
    onEnableNotifications: () -> Unit,
    onEnableCallerScreening: () -> Unit,
    onEnableContacts: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "Background protection",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        "Choose which device permissions Cyvora may use",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (notificationAccessEnabled && callScreeningEnabled && contactsPermissionGranted)
                        MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        if (notificationAccessEnabled && callScreeningEnabled && contactsPermissionGranted)
                            "Protected"
                        else "Review",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                PermissionStatusRow(
                    title = "Notification scanning",
                    detail = "Check new notifications locally for scam signals.",
                    enabled = notificationAccessEnabled,
                    actionLabel = "Enable",
                    onAction = onEnableNotifications,
                )
                if (callScreeningSupported) {
                    PermissionStatusRow(
                        title = "Caller screening",
                        detail = "Screen incoming cellular calls as the system default.",
                        enabled = callScreeningEnabled,
                        actionLabel = "Enable",
                        onAction = onEnableCallerScreening,
                    )
                }
                PermissionStatusRow(
                    title = "Contact matching",
                    detail = "Match caller numbers against your local contacts.",
                    enabled = contactsPermissionGranted,
                    actionLabel = "Allow",
                    onAction = onEnableContacts,
                )
            }

            Text(
                "Cyvora cannot inspect private inboxes, browser history, call audio, VoIP calls, other apps' code, or ads displayed inside them.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun PermissionStatusRow(
    title: String,
    detail: String,
    enabled: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            modifier = Modifier.size(38.dp),
            shape = RoundedCornerShape(12.dp),
            color = if (enabled) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Filled.Security,
                    contentDescription = null,
                    tint = if (enabled) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp),
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(detail, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
        }
        if (enabled) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    "On",
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    fontWeight = FontWeight.Bold,
                )
            }
        } else {
            OutlinedButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}

@Composable
internal fun SecurityAssessmentCard(report: SecurityScanReport) {
    val aiExplanation = report.checks.firstOrNull {
        it.id == "ai-explanation" || it.title.contains("AI", ignoreCase = true)
    }?.details
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                report.mode,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
            EmphasizedAiText(
                aiExplanation?.takeIf(String::isNotBlank)?.let(::cleanAiDisplayText)
                    ?: "${report.mode} analysis is not available.",
                style = MaterialTheme.typography.bodyLarge,
            )
        }
    }
}
