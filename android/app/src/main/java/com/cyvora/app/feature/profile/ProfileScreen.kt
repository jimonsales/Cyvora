package com.cyvora.app.feature.profile

import android.graphics.BitmapFactory
import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cyvora.app.core.localization.CyvoraText as Text
import com.cyvora.app.R
import coil3.compose.AsyncImage
import com.cyvora.app.BuildConfig
import com.cyvora.app.core.designsystem.AuthMessage
import com.cyvora.app.core.designsystem.CyvoraLoadingIndicator
import com.cyvora.app.core.designsystem.PageTitle
import com.cyvora.app.feature.dashboard.DashboardViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream

@Composable
fun ProfileScreen(
    onOpenSettings: () -> Unit,
    accountSettingsVersion: Int,
    dashboardViewModel: DashboardViewModel = hiltViewModel(),
    profileViewModel: ProfileViewModel = hiltViewModel(),
) {
    val dashboardState by dashboardViewModel.state.collectAsStateWithLifecycle()
    val profileState by profileViewModel.state.collectAsStateWithLifecycle()
    val profile = dashboardState.dashboard?.profile
    val avatarUploadAvailable = BuildConfig.SUPABASE_URL.startsWith("https://") &&
        BuildConfig.SUPABASE_ANON_KEY.isNotBlank()
    val displayEmail = profileState.email ?: dashboardState.userEmail.orEmpty()
    val displayName = listOf(profile?.firstName, profile?.lastName)
        .filterNotNull()
        .filter(String::isNotBlank)
        .joinToString(" ")
        .ifBlank { displayEmail.substringBefore('@').ifBlank { "Cyvora member" } }
    val initials = listOfNotNull(
        profile?.firstName?.firstOrNull(),
        profile?.lastName?.firstOrNull(),
    ).joinToString("").uppercase().ifBlank {
        displayEmail.firstOrNull()?.uppercase() ?: "C"
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var observedAccountSettingsVersion by rememberSaveable {
        mutableStateOf(accountSettingsVersion)
    }
    LaunchedEffect(Unit) { profileViewModel.refresh() }
    LaunchedEffect(accountSettingsVersion) {
        if (observedAccountSettingsVersion != accountSettingsVersion) {
            dashboardViewModel.refresh()
            profileViewModel.refresh()
            observedAccountSettingsVersion = accountSettingsVersion
        }
    }
    val avatarPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            val contentType = context.contentResolver.getType(uri).orEmpty()
            if (contentType !in setOf("image/jpeg", "image/png", "image/webp")) {
                profileViewModel.rejectAvatar()
                return@rememberLauncherForActivityResult
            }
            scope.launch {
                val prepared = try {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            input.readLimited(MAX_AVATAR_BYTES)?.let(::prepareAvatar)
                        }
                    }
                } catch (_: Exception) {
                    null
                }
                if (prepared == null) profileViewModel.rejectAvatar()
                else profileViewModel.uploadAvatar(prepared, "image/jpeg")
            }
        }
    }

    LazyColumn(
        modifier = Modifier.padding(horizontal = 20.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item { PageTitle("Your profile", "Your account and security at a glance.") }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (profileState.avatarUrl != null) {
                            AsyncImage(
                                model = profileState.avatarUrl,
                                contentDescription = stringResource(R.string.accessibility_profile_photo),
                                modifier = Modifier.size(64.dp).clip(CircleShape),
                                contentScale = ContentScale.Crop,
                            )
                        } else {
                            Text(
                                initials,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            displayName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            displayEmail.ifBlank { "Account email unavailable" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (avatarUploadAvailable) {
                            Button(
                                onClick = { avatarPicker.launch("image/*") },
                                enabled = !profileState.loading,
                            ) { Text("Change photo") }
                        } else {
                            Text(
                                "Photo storage requires a connected cloud account.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                        }
                    }
                }
            }
        }
        item {
            Card(
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Account security", style = MaterialTheme.typography.titleMedium)
                    ProfileStatusRow(
                        label = "Account status",
                        value = profileState.accountStatus ?: "Unavailable",
                    )
                    HorizontalDivider()
                    ProfileStatusRow(
                        label = "Multi-factor authentication",
                        value = if (profileState.mfaEnabled) "Enabled" else "Not enabled",
                    )
                    Text(
                        "Security information for your signed-in account.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        item {
            OutlinedButton(
                onClick = onOpenSettings,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Filled.Settings, contentDescription = null)
                Text("Account settings", modifier = Modifier.padding(start = 8.dp))
            }
        }
        item {
            AuthMessage(profileState.error ?: dashboardState.error, profileState.notice)
            if (profileState.loading) CyvoraLoadingIndicator()
        }
    }
}

@Composable
private fun ProfileStatusRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.SemiBold)
    }
}

private fun java.io.InputStream.readLimited(maxBytes: Int): ByteArray? {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(8 * 1024)
    var total = 0
    while (true) {
        val count = read(buffer)
        if (count < 0) break
        if (count == 0) continue
        total += count
        if (total > maxBytes) return null
        output.write(buffer, 0, count)
    }
    return output.toByteArray()
}

private fun prepareAvatar(input: ByteArray): ByteArray? {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(input, 0, input.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0 ||
        bounds.outWidth > MAX_IMAGE_DIMENSION || bounds.outHeight > MAX_IMAGE_DIMENSION ||
        bounds.outWidth.toLong() * bounds.outHeight > MAX_IMAGE_PIXELS
    ) {
        return null
    }
    val longest = maxOf(bounds.outWidth, bounds.outHeight)
    var sampleSize = 1
    while (longest / sampleSize > MAX_AVATAR_DIMENSION) sampleSize *= 2
    val bitmap = BitmapFactory.decodeByteArray(
        input,
        0,
        input.size,
        BitmapFactory.Options().apply { inSampleSize = sampleSize },
    ) ?: return null
    return try {
        ByteArrayOutputStream().use { output ->
            if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 85, output)) return null
            output.toByteArray()
        }
    } finally {
        bitmap.recycle()
    }
}

private const val MAX_AVATAR_BYTES = 5 * 1024 * 1024
private const val MAX_IMAGE_DIMENSION = 20_000
private const val MAX_IMAGE_PIXELS = 100_000_000L
private const val MAX_AVATAR_DIMENSION = 1024
