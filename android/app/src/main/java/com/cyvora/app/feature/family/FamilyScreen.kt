package com.cyvora.app.feature.family

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cyvora.app.core.designsystem.AuthMessage
import com.cyvora.app.core.designsystem.CyvoraLoadingIndicator
import com.cyvora.app.core.designsystem.FormField
import com.cyvora.app.core.designsystem.PageTitle
import com.cyvora.app.core.designsystem.PrimaryAction
import com.cyvora.app.core.designsystem.SectionRow
import com.cyvora.app.core.localization.CyvoraText as Text
import com.cyvora.app.data.repository.FamilyOverview

@Composable
fun FamilyScreen(viewModel: FamilyViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var familyName by rememberSaveable { mutableStateOf("") }
    var inviteEmail by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf("ADULT_MEMBER") }
    var token by rememberSaveable { mutableStateOf("") }
    var selectedSection by rememberSaveable { mutableStateOf("Members") }
    val clipboard = LocalClipboardManager.current

    LazyColumn(
        modifier = Modifier.padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            PageTitle(
                "Family protection",
                "Manage your family and invitations.",
            )
        }
        item { AuthMessage(state.error, state.notice) }
        val overview = state.family
        if (state.loading && overview == null) {
            item {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                ) {
                    CyvoraLoadingIndicator()
                    Text("Checking your family membership…")
                }
            }
        }
        if (!state.loading && state.error != null && overview?.family == null) {
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                ) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            "Family membership could not be confirmed. Retry before creating or joining a group.",
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        OutlinedButton(onClick = viewModel::refresh) { Text("Retry") }
                    }
                }
            }
        }
        if (!state.loading && state.error == null && overview?.family == null) {
            item {
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                ) {
                    Column(
                        Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                modifier = Modifier.size(44.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Filled.Security,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                            Column {
                                Text("Start a family circle", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "Create a trusted group",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Text(
                            "Create a group to share the protection details your account allows.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        FormField(familyName, { familyName = it }, "Family name")
                        PrimaryAction(
                            "Create family",
                            state.loading,
                            { viewModel.createFamily(familyName) },
                        )
                    }
                }
            }
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.Filled.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text("Join with an invitation", style = MaterialTheme.typography.titleMedium)
                        }
                        FormField(token, { token = it }, "64-character invitation code")
                        OutlinedButton(
                            onClick = { viewModel.accept(token) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Join family") }
                    }
                }
            }
        } else if (overview?.family != null) {
            item {
                FamilySummary(
                    overview = overview,
                    onRefresh = viewModel::refresh,
                    onReportSharingChange = viewModel::setReportSharing,
                )
            }
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            modifier = Modifier.size(10.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                        ) {}
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Family monitoring active",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "Protected sharing is limited to approved family activity.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            item {
                FamilyCountRow(
                    memberCount = overview.members.size,
                    invitationCount = overview.invitations.size,
                )
            }
            item {
                FamilySectionTabs(
                    selected = selectedSection,
                    hasInvitePermission = overview.role.equals("owner", ignoreCase = true) ||
                        overview.role.equals("guardian", ignoreCase = true),
                    onSelected = { selectedSection = it },
                )
            }
            when (selectedSection) {
                "Members" -> {
                    items(overview.members, key = { it.userId }) { member ->
                        FamilyMemberCard(
                            role = member.role,
                            isOwner = member.userId == overview.family?.ownerId,
                            canRemove = overview.role.equals("owner", ignoreCase = true) &&
                                member.userId != overview.family?.ownerId,
                            onRemove = { viewModel.removeMember(member.userId) },
                        )
                    }
                }
                "Invitations" -> {
                    if (overview.invitations.isEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                            ) {
                                Text(
                                    "No pending invitations",
                                    modifier = Modifier.padding(16.dp),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        items(overview.invitations, key = { it.id }) { invitation ->
                            InvitationCard(
                                email = invitation.invitedEmail,
                                expiresAt = invitation.expiresAt,
                                canRevoke = overview.role.equals("owner", ignoreCase = true) ||
                                    overview.role.equals("guardian", ignoreCase = true),
                                onRevoke = {
                                    overview.family?.id?.let { id ->
                                        viewModel.revokeInvitation(id, invitation.invitedEmail)
                                    }
                                },
                            )
                        }
                    }
                }
            }
            if (overview.role.equals("owner", ignoreCase = true) ||
                overview.role.equals("guardian", ignoreCase = true)
            ) {
                if (selectedSection == "Add member") {
                    item {
                        val inviteRoles = if (overview.role.equals("owner", ignoreCase = true)) {
                            listOf("ADULT_MEMBER", "CHILD_MEMBER", "GUARDIAN")
                        } else {
                            listOf("ADULT_MEMBER", "CHILD_MEMBER")
                        }
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                            ),
                        ) {
                            Column(
                                Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text("Invite a member", style = MaterialTheme.typography.titleMedium)
                                FormField(inviteEmail, { inviteEmail = it }, "Member email")
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    inviteRoles.forEach { option ->
                                        if (role == option) {
                                            Button(
                                                onClick = { role = option },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(14.dp),
                                            ) {
                                                Text(option.removeSuffix("_MEMBER"))
                                            }
                                        } else {
                                            OutlinedButton(
                                                onClick = { role = option },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(14.dp),
                                            ) {
                                                Text(option.removeSuffix("_MEMBER"))
                                            }
                                        }
                                    }
                                }
                                PrimaryAction(
                                    "Create invitation",
                                    state.loading,
                                    {
                                        overview.family?.id?.let { id ->
                                            viewModel.invite(id, inviteEmail, role)
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
        state.invitationCode?.let { code ->
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                    ),
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Ready to share",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            "Share this invitation securely with the invited person.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Surface(
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                        ) {
                            Text(
                                code,
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { clipboard.setText(AnnotatedString(code)) },
                            ) { Text("Copy code") }
                            TextButton(onClick = viewModel::clearCode) { Text("Dismiss") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FamilySummary(
    overview: FamilyOverview,
    onRefresh: () -> Unit,
    onReportSharingChange: (Boolean) -> Unit,
) {
    val family = overview.family ?: return
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    modifier = Modifier.size(48.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Filled.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(25.dp),
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        "FAMILY CIRCLE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f),
                    )
                    Text(
                        family.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
                OutlinedButton(
                    onClick = onRefresh,
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                ) {
                    Text("Refresh")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FamilyStat(
                    value = overview.members.size.toString(),
                    label = if (overview.members.size == 1) "member" else "members",
                    modifier = Modifier.weight(1f),
                )
                FamilyStat(
                    value = overview.invitations.size.toString(),
                    label = "pending",
                    modifier = Modifier.weight(1f),
                )
                FamilyStat(
                    value = if (family.shareReports) "On" else "Off",
                    label = "reports",
                    modifier = Modifier.weight(1f),
                )
            }
            if (overview.role.equals("owner", ignoreCase = true)) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.12f),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Family report sharing",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                            Text(
                                if (family.shareReports) "On" else "Off",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f),
                            )
                        }
                        Switch(
                            checked = family.shareReports,
                            onCheckedChange = onReportSharingChange,
                        )
                    }
                }
            }
            Text(
                "Your role · ${overview.role?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "Member"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.84f),
            )
        }
    }
}

@Composable
private fun FamilyStat(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.12f),
    ) {
        Column(
            Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimary,
                fontWeight = FontWeight.Bold,
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f),
            )
        }
    }
}

@Composable
private fun FamilyCountRow(
    memberCount: Int,
    invitationCount: Int,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        FamilyStatusCount(
            value = memberCount.toString(),
            label = if (memberCount == 1) "Member" else "Members",
            modifier = Modifier.weight(1f),
        )
        FamilyStatusCount(
            value = invitationCount.toString(),
            label = "Pending",
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun FamilySectionTabs(
    selected: String,
    hasInvitePermission: Boolean,
    onSelected: (String) -> Unit,
) {
    val tabs = buildList {
        add("Members")
        add("Invitations")
        if (hasInvitePermission) add("Add member")
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier
                .horizontalScroll(rememberScrollState())
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            tabs.forEach { tab ->
                if (selected == tab) {
                    Button(
                        onClick = { onSelected(tab) },
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 14.dp,
                            vertical = 8.dp,
                        ),
                    ) {
                        Text(tab)
                    }
                } else {
                    TextButton(
                        onClick = { onSelected(tab) },
                        shape = MaterialTheme.shapes.medium,
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(
                            horizontal = 14.dp,
                            vertical = 8.dp,
                        ),
                    ) {
                        Text(tab)
                    }
                }
            }
        }
    }
}

@Composable
private fun FamilyStatusCount(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun FamilyMemberCard(
    role: String,
    isOwner: Boolean,
    canRemove: Boolean,
    onRemove: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        role.firstOrNull()?.uppercase() ?: "M",
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(if (isOwner) "Family owner" else "Family member", style = MaterialTheme.typography.titleSmall)
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = if (isOwner)
                        MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Text(
                        role.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isOwner)
                            MaterialTheme.colorScheme.onPrimaryContainer
                        else MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
            if (canRemove) {
                TextButton(onClick = onRemove) { Text("Remove") }
            }
        }
    }
}

@Composable
private fun InvitationCard(
    email: String,
    expiresAt: String,
    canRevoke: Boolean,
    onRevoke: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.tertiaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        "@",
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(email, style = MaterialTheme.typography.titleSmall)
                Text(
                    "Pending · expires $expiresAt",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (canRevoke) {
                TextButton(onClick = onRevoke) { Text("Revoke") }
            }
        }
    }
}
