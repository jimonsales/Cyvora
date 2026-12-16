package com.cyvora.app.feature.scanner

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.cyvora.app.core.designsystem.AuthMessage
import com.cyvora.app.core.designsystem.FormField
import com.cyvora.app.core.designsystem.PageTitle
import com.cyvora.app.core.designsystem.PrimaryAction
import com.cyvora.app.core.network.CyvoraApi
import com.cyvora.app.core.localization.CyvoraText as Text
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import javax.inject.Inject

data class AssistantChatMessage(
    val role: String,
    val content: String,
)

data class AssistantChatUiState(
    val messages: List<AssistantChatMessage> = emptyList(),
    val draft: String = "",
    val sending: Boolean = false,
    val error: String? = null,
)

@HiltViewModel
class AssistantChatViewModel @Inject constructor(
    private val api: CyvoraApi,
) : ViewModel() {
    private val _state = MutableStateFlow(AssistantChatUiState())
    val state = _state.asStateFlow()

    fun updateDraft(value: String) {
        _state.value = _state.value.copy(draft = value, error = null)
    }

    fun send() {
        val current = _state.value
        val message = current.draft.trim()
        if (current.sending || message.isEmpty()) return
        if (message.length > 5000) {
            _state.value = current.copy(error = "Keep each message under 5,000 characters.")
            return
        }

        val priorMessages = current.messages
        val requestMessages = fitConversation(priorMessages.takeLast(6), message)
        val visibleMessages = requestMessages
        _state.value = current.copy(
            messages = visibleMessages,
            draft = "",
            sending = true,
            error = null,
        )

        viewModelScope.launch {
            try {
                val response = api.assistantChat(requestMessages.toJsonArray())
                val reply = response["reply"]?.jsonPrimitive?.contentOrNull
                    ?.trim()
                    ?.takeIf(String::isNotEmpty)
                    ?: error("The assistant returned an empty response.")
                _state.value = _state.value.copy(
                    messages = visibleMessages + AssistantChatMessage("assistant", reply),
                    sending = false,
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                _state.value = _state.value.copy(
                    messages = priorMessages,
                    draft = message,
                    sending = false,
                    error = failure.message?.takeIf(String::isNotBlank)
                        ?: "The assistant could not respond. Try again later.",
                )
            }
        }
    }
}

@Composable
fun AssistantChatScreen(
    viewModel: AssistantChatViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    LaunchedEffect(state.messages.size, state.sending) {
        val lastIndex = state.messages.size +
            if (state.sending) 2 else 1
        if (lastIndex > 0) listState.animateScrollToItem(lastIndex)
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp).padding(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        LazyColumn(
            modifier = Modifier.weight(1f),
            state = listState,
            contentPadding = PaddingValues(top = 20.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                PageTitle(
                    "Chat with Cyvora AI",
                    "Ask for help understanding suspicious messages, links, or online safety concerns.",
                )
            }
            item {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Text(
                        "Do not share passwords, verification codes, or private account details. Your message is sent to the configured AI service.",
                        modifier = Modifier.padding(14.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
            if (state.messages.isEmpty()) {
                item {
                    ChatBubble(
                        AssistantChatMessage(
                            "assistant",
                            "Hi! Describe what seems suspicious, and I’ll help you think through safe next steps.",
                        ),
                    )
                }
            }
            itemsIndexed(state.messages) { _, message ->
                ChatBubble(message)
            }
            if (state.sending) {
                item {
                    Text(
                        "Cyvora is thinking…",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        AuthMessage(state.error, null)
        FormField(
            value = state.draft,
            onValueChange = viewModel::updateDraft,
            label = "Message",
            singleLine = false,
            minLines = 2,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        )
        PrimaryAction(
            label = "Send",
            loading = state.sending,
            enabled = state.draft.isNotBlank(),
            onClick = viewModel::send,
        )
    }
}

@Composable
private fun ChatBubble(message: AssistantChatMessage) {
    val isUser = message.role == "user"
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
    ) {
        Card(
            modifier = Modifier.widthIn(max = 340.dp),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (isUser) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
            ),
        ) {
            Text(
                message.content,
                modifier = Modifier.padding(14.dp),
                color = if (isUser) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

private fun fitConversation(
    history: List<AssistantChatMessage>,
    newMessage: String,
): List<AssistantChatMessage> {
    var context = history
    while (
        context.isNotEmpty() &&
        context.sumOf { it.content.length } + newMessage.length > 12_000
    ) {
        context = context.drop(2)
    }
    return context + AssistantChatMessage("user", newMessage)
}

private fun List<AssistantChatMessage>.toJsonArray(): JsonArray = buildJsonArray {
    forEach { message ->
        add(
            buildJsonObject {
                put("role", message.role)
                put("content", message.content)
            },
        )
    }
}
