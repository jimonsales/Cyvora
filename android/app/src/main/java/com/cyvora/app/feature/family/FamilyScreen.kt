package com.cyvora.app.feature.family

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cyvora.app.core.designsystem.AuthMessage
import com.cyvora.app.core.designsystem.CyvoraLoadingIndicator
import com.cyvora.app.core.designsystem.FormField
import com.cyvora.app.core.designsystem.PageTitle
import com.cyvora.app.core.designsystem.PrimaryAction
import com.cyvora.app.core.localization.CyvoraText as Text
import com.cyvora.app.data.repository.FamilyOverview

@Composable
fun FamilyScreen(viewModel: FamilyViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var familyName by rememberSaveable { mutableStateOf("") }
    var inviteEmail by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf("ADULT_MEMBER") }
    var token by rememberSaveable { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current

    LazyColumn(
        modifier = Modifier.padding(horizontal = 20.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { PageTitle("Family protection", "Manage the family features supported by the backend.") }
        item {
            Card(
                shape = MaterialTheme.shapes.medium,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            ) {
                Text(
                    "Privacy first. Family sharing follows your account permissions; location monitoring is not available.",
                    modifier = Modifier.padding(14.dp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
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
        if (!state.loading && state.error != null && overview == null) {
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
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                ) {
                    Column(
                        Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Start your family circle", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Create a group to share the protection details your account allows.",
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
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
                Card(shape = MaterialTheme.shapes.large) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Accept an invitation", style = MaterialTheme.typography.titleMedium)
                        FormField(token, { token = it }, "64-character invitation code")
                        OutlinedButton(
                            onClick = { viewModel.accept(token) },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Accept invitation") }
                    }
                }
            }
        } else if (overview?.family != null) {
            item { FamilySummary(overview) }
            item {
                Text("Your circle", style = MaterialTheme.typography.titleLarge)
            }
            items(overview.members, key = { it.userId }) { member ->
                Card(shape = MaterialTheme.shapes.large) {
                    Column(Modifier.padding(16.dp)) {
                        Text("Family member", style = MaterialTheme.typography.titleMedium)
                        Text("Role: ${member.role}")
                        if (overview.role.equals("owner", ignoreCase = true) &&
                            member.userId != overview.family?.ownerId
                        ) {
                            TextButton(onClick = { viewModel.removeMember(member.userId) }) {
                                Text("Remove member")
                            }
                        }
                    }
                }
            }
            item { Text("Pending invitations", style = MaterialTheme.typography.titleLarge) }
            if (overview.invitations.isEmpty()) {
                item { Text("No pending invitations.") }
            } else {
                items(overview.invitations, key = { it.id }) { invitation ->
                    Card(shape = MaterialTheme.shapes.large) {
                        Column(Modifier.padding(16.dp)) {
                            Text(invitation.invitedEmail)
                            Text("Expires ${invitation.expiresAt}", style = MaterialTheme.typography.bodySmall)
                            if (overview.role.equals("owner", ignoreCase = true) ||
                                overview.role.equals("guardian", ignoreCase = true)
                            ) {
                                TextButton(
                                    onClick = {
                                        overview.family?.id?.let { id ->
                                            viewModel.revokeInvitation(id, invitation.invitedEmail)
                                        }
                                    },
                                ) { Text("Revoke invitation") }
                            }
                        }
                    }
                }
            }
            if (overview.role.equals("owner", ignoreCase = true) ||
                overview.role.equals("guardian", ignoreCase = true)
            ) {
                item {
                    val inviteRoles = if (overview.role.equals("owner", ignoreCase = true)) {
                        listOf("ADULT_MEMBER", "CHILD_MEMBER", "GUARDIAN")
                    } else {
                        listOf("ADULT_MEMBER", "CHILD_MEMBER")
                    }
                    Card(shape = MaterialTheme.shapes.large) {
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
                            Text(
                                "Email delivery is disabled by the backend. The invitation code must be shared securely.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            item {
                TextButton(onClick = viewModel::refresh) { Text("Refresh family") }
            }
        }
        state.invitationCode?.let { code ->
            item {
                Card(shape = MaterialTheme.shapes.large) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Invitation code", style = MaterialTheme.typography.titleMedium)
                        Text(code, style = MaterialTheme.typography.bodySmall)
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
private fun FamilySummary(overview: FamilyOverview) {
    val family = overview.family ?: return
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
    ) {
        Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(family.name, style = MaterialTheme.typography.titleLarge)
            Text("Your role · ${overview.role ?: "member"}")
            Text("Report sharing · ${if (family.shareReports) "On" else "Off"}")
            Text(
                "Family data is returned only for the signed-in membership.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
