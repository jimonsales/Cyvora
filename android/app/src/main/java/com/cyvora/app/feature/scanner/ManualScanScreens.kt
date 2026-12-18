package com.cyvora.app.feature.scanner

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.cyvora.app.core.designsystem.FormField
import com.cyvora.app.core.designsystem.PageTitle
import com.cyvora.app.core.localization.CyvoraText as LocalizedText
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

@Composable
fun ManualToolsScreen(
    onSelectScan: (String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            PageTitle("Tools", "Choose what you want to check manually.")
        }
        item {
            ManualToolCard(
                title = "Message scan",
                description = "Check suspicious texts, emails, or chat messages.",
                icon = Icons.AutoMirrored.Filled.Message,
                onClick = { onSelectScan("message") },
            )
        }
        item {
            ManualToolCard(
                title = "URL scan",
                description = "Check a website link before you open it.",
                icon = Icons.Filled.Link,
                onClick = { onSelectScan("url") },
            )
        }
        item {
            ManualToolCard(
                title = "Photo or screenshot scan",
                description = "Extract visible text on-device, then review and scan it.",
                icon = Icons.Filled.Image,
                onClick = { onSelectScan("photo") },
            )
        }
    }
}

@Composable
private fun ManualToolCard(
    title: String,
    description: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.material3.Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                LocalizedText(title, fontWeight = FontWeight.SemiBold)
                LocalizedText(
                    description,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
fun ManualScanScreen(
    scanType: String,
    onOpenResult: (String) -> Unit,
    viewModel: ScannerViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isPhotoScan = scanType == "photo"
    val isUrlScan = scanType == "url"
    val analysisType = if (isUrlScan) "url" else "message"
    var useAi by rememberSaveable(scanType) { mutableStateOf(true) }
    val title = when {
        isPhotoScan -> "Photo or screenshot scan"
        isUrlScan -> "URL scan"
        else -> "Message scan"
    }
    var input by rememberSaveable(scanType) { mutableStateOf("") }
    var selectedImage by remember(scanType) { mutableStateOf<Uri?>(null) }
    var isRecognizing by rememberSaveable(scanType) { mutableStateOf(false) }
    var imageError by rememberSaveable(scanType) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            selectedImage = uri
            input = ""
            imageError = null
            isRecognizing = true
            scope.launch {
                try {
                    input = withContext(Dispatchers.IO) {
                        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                        try {
                            recognizer.process(InputImage.fromFilePath(context, uri)).await().text
                        } finally {
                            recognizer.close()
                        }
                    }
                    if (input.isBlank()) {
                        imageError = "No readable text was found. Try a clearer image or use message or URL scan."
                    }
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    imageError = "The selected image could not be read. Choose another image and try again."
                } finally {
                    isRecognizing = false
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.padding(horizontal = 20.dp),
        contentPadding = PaddingValues(top = 20.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            PageTitle(title, "Review the content yourself and start the scan when ready.")
        }
        if (isPhotoScan) {
            item {
                OutlinedButton(
                    onClick = { imagePicker.launch("image/*") },
                    enabled = !isRecognizing && !state.loading,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    LocalizedText(if (selectedImage == null) "Choose a photo or screenshot" else "Choose another image")
                }
            }
            selectedImage?.let { uri ->
                item {
                    AsyncImage(
                        model = uri,
                        contentDescription = "Selected photo or screenshot",
                        modifier = Modifier.fillMaxWidth()
                            .heightIn(max = 240.dp)
                            .clip(MaterialTheme.shapes.large),
                        contentScale = ContentScale.Fit,
                    )
                }
            }
            if (isRecognizing) {
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CircularProgressIndicator()
                        LocalizedText("Reading text on your device…")
                    }
                }
            }
            imageError?.let { error ->
                item {
                    LocalizedText(error, color = MaterialTheme.colorScheme.error)
                }
            }
            item {
                LocalizedText(
                    "Text recognition runs on this device. The image is not uploaded; when you tap Scan, extracted text is sent to Cyvora. If optional AI is enabled, minimized text may also be sent to configured AI providers. Image-only visual details are not analyzed.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        } else {
            item {
                LocalizedText(
                    "The content is sent to Cyvora only when you tap Scan. Optional AI analysis may share minimized text with configured providers.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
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
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        LocalizedText("Optional AI analysis", fontWeight = FontWeight.SemiBold)
                        LocalizedText(
                            "Enabled by default: minimized scan text may be shared with configured AI providers for an explanation. Turn this off to use deterministic analysis only. Never include passwords, one-time codes, or payment details.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
        item {
            FormField(
                value = input,
                onValueChange = {
                    input = it
                    imageError = null
                    if (state.result != null || state.securityReport != null) viewModel.clearResult()
                },
                label = when {
                    isPhotoScan -> "Review extracted text"
                    isUrlScan -> "Website URL"
                    else -> "Message text"
                },
                singleLine = isUrlScan,
                minLines = if (isUrlScan) 1 else 4,
                keyboardOptions = if (isUrlScan) {
                    KeyboardOptions(keyboardType = KeyboardType.Uri)
                } else {
                    KeyboardOptions.Default
                },
            )
        }
        item {
            Button(
                onClick = { viewModel.manualScan(analysisType, input, useAi) },
                enabled = input.isNotBlank() && !state.loading && !isRecognizing,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
            ) {
                LocalizedText(if (state.loading) "Scanning…" else "Scan")
            }
        }
        state.error?.let { error ->
            item { LocalizedText(error, color = MaterialTheme.colorScheme.error) }
        }
        state.result?.let { result ->
            item { AnalysisCard(result) }
            result.scanId?.let { scanId ->
                item {
                    OutlinedButton(
                        onClick = { onOpenResult(scanId) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        LocalizedText("Open saved scan")
                    }
                }
            }
        }
    }
}
