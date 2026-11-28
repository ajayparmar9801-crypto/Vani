package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.VoiceOrb
import com.example.viewmodel.AssistantScreenState
import com.example.viewmodel.ChatMessage
import com.example.viewmodel.VoicePhase
import kotlinx.coroutines.launch

@Composable
fun AssistantScreen(
    uiState: AssistantScreenState,
    snackbarHostState: SnackbarHostState,
    onMicClick: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onSendPrompt: (String) -> Unit,
    onToggleVoiceOutput: () -> Unit,
    onReplayMessage: (String) -> Unit,
    onClearConversation: () -> Unit,
    onDismissError: () -> Unit,
    onNavigateToSecurity: () -> Unit,
    onEnableDeviceAdmin: () -> Unit,
    onDismissDeviceAdminPrompt: () -> Unit,
    onSubmitPinForPendingAction: (String) -> Boolean,
    onDismissPinChallenge: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val copiedLabel = stringResource(id = R.string.copied_feedback)

    var isTextComposerOpen by rememberSaveable { mutableStateOf(false) }
    var typedPrompt by rememberSaveable { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        AssistantTopBar(
            isVoiceOutputEnabled = uiState.isVoiceOutputEnabled,
            hasMessages = uiState.messages.isNotEmpty(),
            onToggleVoiceOutput = onToggleVoiceOutput,
            onClearConversation = onClearConversation
        )

        SecurityChipsRow(
            isVoiceEnrolled = uiState.isVoiceEnrolled,
            isVoiceGuardEnabled = uiState.isVoiceGuardEnabled,
            isDeviceAdminActive = uiState.isDeviceAdminActive,
            onClickSecurity = onNavigateToSecurity,
            onClickSystemLock = {
                if (uiState.isDeviceAdminActive) {
                    onNavigateToSecurity()
                } else {
                    onEnableDeviceAdmin()
                }
            }
        )

        StatusStrip(
            voicePhase = uiState.voicePhase,
            partialTranscript = uiState.partialTranscript
        )

        AnimatedVisibility(
            visible = !uiState.hasMicPermission,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            PermissionBanner(
                onGrantPermission = onRequestMicPermission,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            )
        }

        AnimatedVisibility(
            visible = uiState.errorBanner != null,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            uiState.errorBanner?.let { errorMsg ->
                ErrorBanner(
                    message = errorMsg,
                    onDismiss = onDismissError,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (uiState.messages.isEmpty()) {
                WelcomeEmptyState(
                    voicePhase = uiState.voicePhase,
                    rmsLevel = uiState.rmsLevel,
                    onSuggestionClick = onSendPrompt
                )
            } else {
                ConversationList(
                    messages = uiState.messages,
                    onReplayMessage = onReplayMessage,
                    onCopyMessage = { text ->
                        clipboardManager.setText(AnnotatedString(text))
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(copiedLabel)
                        }
                    }
                )
            }
        }

        VoiceCommandDock(
            voicePhase = uiState.voicePhase,
            rmsLevel = uiState.rmsLevel,
            isTextComposerOpen = isTextComposerOpen,
            typedPrompt = typedPrompt,
            onTypedPromptChange = { typedPrompt = it },
            onToggleComposer = { isTextComposerOpen = !isTextComposerOpen },
            onSendTyped = {
                val trimmed = typedPrompt.trim()
                if (trimmed.isNotEmpty()) {
                    onSendPrompt(trimmed)
                    typedPrompt = ""
                    keyboardController?.hide()
                }
            },
            onMicClick = onMicClick
        )
    }

    if (uiState.pendingDeviceAdminPrompt) {
        AlertDialog(
            onDismissRequest = onDismissDeviceAdminPrompt,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = stringResource(id = R.string.device_admin_card_title),
                    style = MaterialTheme.typography.titleMedium
                )
            },
            text = {
                Text(
                    text = stringResource(id = R.string.device_admin_explanation),
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDismissDeviceAdminPrompt()
                        onEnableDeviceAdmin()
                    },
                    modifier = Modifier.testTag("activate_admin_dialog_button")
                ) {
                    Text(stringResource(id = R.string.action_enable_device_admin))
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDeviceAdminPrompt) {
                    Text(stringResource(id = R.string.action_cancel))
                }
            }
        )
    }

    uiState.pendingPinChallenge?.let {
        OwnerPinDialog(
            title = "સિસ્ટમ કમાન્ડ માટે માલિક પિન દાખલ કરો",
            confirmLabel = stringResource(id = R.string.pin_confirm_button),
            onDismiss = onDismissPinChallenge,
            onSubmit = { pin ->
                if (onSubmitPinForPendingAction(pin)) {
                    null
                } else {
                    R.string.pin_mismatch_error
                }
            }
        )
    }
}

@Composable
private fun AssistantTopBar(
    isVoiceOutputEnabled: Boolean,
    hasMessages: Boolean,
    onToggleVoiceOutput: () -> Unit,
    onClearConversation: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(id = R.string.app_name),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = stringResource(id = R.string.brand_subtitle),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 28.dp)
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onToggleVoiceOutput,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("voice_toggle_button")
            ) {
                Icon(
                    imageVector = if (isVoiceOutputEnabled) {
                        Icons.AutoMirrored.Rounded.VolumeUp
                    } else {
                        Icons.AutoMirrored.Rounded.VolumeOff
                    },
                    contentDescription = stringResource(id = R.string.cd_voice_toggle),
                    tint = if (isVoiceOutputEnabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            if (hasMessages) {
                IconButton(
                    onClick = onClearConversation,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("clear_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(id = R.string.cd_clear_chat),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SecurityChipsRow(
    isVoiceEnrolled: Boolean,
    isVoiceGuardEnabled: Boolean,
    isDeviceAdminActive: Boolean,
    onClickSecurity: () -> Unit,
    onClickSystemLock: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
    ) {
        Surface(
            onClick = onClickSecurity,
            shape = RoundedCornerShape(50),
            color = if (isVoiceGuardEnabled) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
            },
            border = BorderStroke(
                1.dp,
                if (isVoiceGuardEnabled) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                } else {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                }
            ),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("guard_status_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (isVoiceGuardEnabled) Icons.Rounded.VerifiedUser else Icons.Rounded.Shield,
                    contentDescription = null,
                    tint = if (isVoiceGuardEnabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when {
                        isVoiceGuardEnabled -> stringResource(id = R.string.guard_active_badge)
                        isVoiceEnrolled -> stringResource(id = R.string.guard_paused_badge)
                        else -> stringResource(id = R.string.guard_unenrolled_badge)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isVoiceGuardEnabled) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }

        Surface(
            onClick = onClickSystemLock,
            shape = RoundedCornerShape(50),
            color = if (isDeviceAdminActive) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
            },
            border = BorderStroke(
                1.dp,
                if (isDeviceAdminActive) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
                }
            ),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .testTag("system_lock_status_pill")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (isDeviceAdminActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isDeviceAdminActive) {
                        stringResource(id = R.string.system_lock_ready)
                    } else {
                        stringResource(id = R.string.system_lock_needed)
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isDeviceAdminActive) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

@Composable
private fun StatusStrip(
    voicePhase: VoicePhase,
    partialTranscript: String
) {
    val statusText = when (voicePhase) {
        VoicePhase.READY -> stringResource(id = R.string.status_ready)
        VoicePhase.LISTENING -> stringResource(id = R.string.status_listening)
        VoicePhase.THINKING -> stringResource(id = R.string.status_verifying)
        VoicePhase.SPEAKING -> stringResource(id = R.string.status_speaking)
    }

    val indicatorColor by animateColorAsState(
        targetValue = when (voicePhase) {
            VoicePhase.READY -> MaterialTheme.colorScheme.secondary
            VoicePhase.LISTENING -> MaterialTheme.colorScheme.primary
            VoicePhase.THINKING -> MaterialTheme.colorScheme.tertiary
            VoicePhase.SPEAKING -> MaterialTheme.colorScheme.primary
        },
        label = "status_dot_color"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
            shape = RoundedCornerShape(50),
            border = BorderStroke(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
            )
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (voicePhase == VoicePhase.THINKING) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(indicatorColor)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("status_label")
                )
            }
        }

        AnimatedVisibility(visible = partialTranscript.isNotBlank()) {
            Text(
                text = "“$partialTranscript”",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(top = 8.dp, start = 16.dp, end = 16.dp)
                    .testTag("partial_transcript_text")
            )
        }
    }
}

@Composable
private fun PermissionBanner(
    onGrantPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("permission_banner"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = stringResource(id = R.string.status_permission_needed),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            )
            FilledTonalButton(
                onClick = onGrantPermission,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("grant_permission_button")
            ) {
                Text(
                    text = stringResource(id = R.string.action_grant_permission),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun ErrorBanner(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .testTag("error_banner"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("dismiss_error_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(id = R.string.action_stop_listening),
                    tint = MaterialTheme.colorScheme.onErrorContainer
                )
            }
        }
    }
}

@Composable
private fun WelcomeEmptyState(
    voicePhase: VoicePhase,
    rmsLevel: Float,
    onSuggestionClick: (String) -> Unit
) {
    val suggestions = listOf(
        stringResource(id = R.string.prompt_chip_lock),
        stringResource(id = R.string.prompt_chip_torch),
        stringResource(id = R.string.prompt_chip_wifi),
        stringResource(id = R.string.prompt_chip_battery)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        VoiceOrb(
            voicePhase = voicePhase,
            rmsLevel = rmsLevel,
            size = 148.dp
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(id = R.string.empty_title),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = stringResource(id = R.string.empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 8.dp)
        )

        Spacer(modifier = Modifier.height(18.dp))

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            suggestions.forEachIndexed { index, prompt ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    border = BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable { onSuggestionClick(prompt) }
                        .testTag("suggestion_chip_$index")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (index == 0) Icons.Rounded.Lock else Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = prompt,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ConversationList(
    messages: List<ChatMessage>,
    onReplayMessage: (String) -> Unit,
    onCopyMessage: (String) -> Unit
) {
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, messages.lastOrNull()?.text?.length) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(messages, key = { it.id }) { message ->
            MessageCard(
                message = message,
                onReplay = { onReplayMessage(message.text) },
                onCopy = { onCopyMessage(message.text) }
            )
        }
    }
}

@Composable
private fun MessageCard(
    message: ChatMessage,
    onReplay: () -> Unit,
    onCopy: () -> Unit
) {
    val alignment = if (message.isUser) Alignment.End else Alignment.Start

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            Text(
                text = if (message.isUser) {
                    stringResource(id = R.string.label_you)
                } else {
                    stringResource(id = R.string.label_assistant)
                },
                style = MaterialTheme.typography.labelMedium,
                color = if (message.isUser) {
                    MaterialTheme.colorScheme.tertiary
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )
            message.badgeText?.let { badge ->
                Surface(
                    color = if (message.isBlocked) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                    },
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (message.isBlocked) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }

        if (message.isUser) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(
                    topStart = 20.dp,
                    topEnd = 4.dp,
                    bottomStart = 20.dp,
                    bottomEnd = 20.dp
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                ),
                modifier = Modifier.widthIn(max = 460.dp)
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        } else {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (message.isBlocked) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                ),
                shape = RoundedCornerShape(
                    topStart = 4.dp,
                    topEnd = 20.dp,
                    bottomStart = 20.dp,
                    bottomEnd = 20.dp
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (message.isBlocked) {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.7f)
                    }
                ),
                modifier = Modifier.widthIn(max = 520.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (!message.isStreaming && message.text.isNotBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(
                                onClick = onReplay,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("replay_button_${message.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(id = R.string.cd_replay_message),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = onCopy,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("copy_button_${message.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = stringResource(id = R.string.cd_copy_message),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceCommandDock(
    voicePhase: VoicePhase,
    rmsLevel: Float,
    isTextComposerOpen: Boolean,
    typedPrompt: String,
    onTypedPromptChange: (String) -> Unit,
    onToggleComposer: () -> Unit,
    onSendTyped: () -> Unit,
    onMicClick: () -> Unit
) {
    val micScale by animateFloatAsState(
        targetValue = when (voicePhase) {
            VoicePhase.LISTENING -> 1.06f + (rmsLevel * 0.14f)
            VoicePhase.SPEAKING -> 1.04f
            else -> 1.0f
        },
        animationSpec = spring(stiffness = 420f, dampingRatio = 0.65f),
        label = "mic_scale"
    )

    val buttonContainerColor by animateColorAsState(
        targetValue = when (voicePhase) {
            VoicePhase.LISTENING -> MaterialTheme.colorScheme.primary
            VoicePhase.SPEAKING -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.secondary
        },
        label = "mic_bg_color"
    )

    val buttonContentColor by animateColorAsState(
        targetValue = when (voicePhase) {
            VoicePhase.LISTENING -> MaterialTheme.colorScheme.onPrimary
            VoicePhase.SPEAKING -> MaterialTheme.colorScheme.onError
            else -> MaterialTheme.colorScheme.onSecondary
        },
        label = "mic_fg_color"
    )

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        tonalElevation = 6.dp,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        border = BorderStroke(
            width = 1.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AnimatedVisibility(
                visible = isTextComposerOpen,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = typedPrompt,
                        onValueChange = onTypedPromptChange,
                        placeholder = {
                            Text(
                                text = stringResource(id = R.string.hint_type_gujarati),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { onSendTyped() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                            focusedTextColor = MaterialTheme.colorScheme.onSurface,
                            unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                        ),
                        shape = RoundedCornerShape(24.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("text_prompt_input")
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = onSendTyped,
                        enabled = typedPrompt.isNotBlank(),
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(
                                if (typedPrompt.isNotBlank()) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            )
                            .testTag("send_prompt_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = stringResource(id = R.string.cd_send_message),
                            tint = if (typedPrompt.isNotBlank()) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = onToggleComposer,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(
                            if (isTextComposerOpen) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        )
                        .testTag("keyboard_toggle_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Keyboard,
                        contentDescription = stringResource(id = R.string.cd_keyboard_toggle),
                        tint = if (isTextComposerOpen) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                Surface(
                    onClick = onMicClick,
                    shape = CircleShape,
                    color = buttonContainerColor,
                    contentColor = buttonContentColor,
                    shadowElevation = 8.dp,
                    modifier = Modifier
                        .size(80.dp)
                        .scale(micScale)
                        .border(
                            width = 2.dp,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                            shape = CircleShape
                        )
                        .testTag("mic_button")
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = when (voicePhase) {
                                VoicePhase.LISTENING,
                                VoicePhase.SPEAKING -> Icons.Rounded.Stop
                                else -> Icons.Rounded.Mic
                            },
                            contentDescription = stringResource(id = R.string.cd_mic_button),
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = when (voicePhase) {
                                VoicePhase.LISTENING -> stringResource(id = R.string.action_stop_listening)
                                VoicePhase.SPEAKING -> stringResource(id = R.string.action_stop_speaking)
                                else -> stringResource(id = R.string.action_speak)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }

                Spacer(modifier = Modifier.size(48.dp))
            }
        }
    }
}
