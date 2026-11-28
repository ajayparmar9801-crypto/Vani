package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.system.DeviceActionType
import com.example.system.VaniMode
import com.example.ui.components.ActionExecutedToast
import com.example.ui.components.EmergencyContactDialog
import com.example.ui.components.EmergencySosAlertCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.GlassWelcomeSubtitleCard
import com.example.ui.components.GlobalLanguagePickerDialog
import com.example.ui.components.HudStatusAndLanguageRow
import com.example.ui.components.MedicineReminderDialog
import com.example.ui.components.ModeQuickActionStrip
import com.example.ui.components.ModeSwitcherHeader
import com.example.ui.components.PermissionBanner
import com.example.ui.components.QuickActionKind
import com.example.ui.components.QuickActionSpec
import com.example.ui.components.QuickTargetDialog
import com.example.ui.components.SciFiTopHudBar
import com.example.ui.components.StatusPill
import com.example.ui.components.StudentFocusTimerCard
import com.example.ui.components.StudyPhotoActionDialog
import com.example.ui.components.StudyTopicSummaryDialog
import com.example.ui.components.TriggeredReminderBanner
import com.example.ui.components.VoiceOrb
import com.example.viewmodel.AssistantScreenState
import com.example.viewmodel.ChatMessage
import com.example.viewmodel.VoicePhase
import com.example.voice.AssistantLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun AssistantScreen(
    uiState: AssistantScreenState,
    snackbarHostState: SnackbarHostState,
    onMicClick: () -> Unit,
    onRequestMicPermission: () -> Unit,
    onSendPrompt: (String) -> Unit,
    onQuickAction: (DeviceActionType, String, String, String) -> Unit,
    onSelectMode: (VaniMode) -> Unit,
    onSelectLanguage: (AssistantLanguage) -> Unit,
    onAnalyzeStudyImage: (Bitmap, String) -> Unit,
    onAddMedicineReminder: (String, Int) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onDismissTriggeredReminder: () -> Unit,
    onSaveEmergencyContact: (String, String) -> Unit,
    onSendSosWhatsApp: () -> Unit,
    onSendSosSms: () -> Unit,
    onCallEmergencyContact: () -> Unit,
    onDismissEmergencySos: () -> Unit,
    onToggleFocusPause: () -> Unit,
    onStopFocusMode: () -> Unit,
    onToggleVoiceOutput: () -> Unit,
    onReplayMessage: (String) -> Unit,
    onClearConversation: () -> Unit,
    onDismissError: () -> Unit,
    onDismissActionToast: () -> Unit,
    onNavigateToSecurity: () -> Unit,
    onEnableDeviceAdmin: () -> Unit,
    onDismissDeviceAdminPrompt: () -> Unit,
    onGrantRuntimePermissions: (List<String>) -> Unit,
    onDismissPermissionRequest: () -> Unit,
    onSubmitPinForPendingAction: (String) -> Boolean,
    onDismissPinChallenge: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val copiedLabel = stringResource(id = R.string.copied_feedback)

    var isTextComposerOpen by rememberSaveable { mutableStateOf(false) }
    var typedPrompt by rememberSaveable { mutableStateOf("") }
    var pendingContactDialogSpec by remember { mutableStateOf<QuickActionSpec?>(null) }
    var showLanguagePicker by remember { mutableStateOf(false) }
    var showMedicineDialog by remember { mutableStateOf(false) }
    var showEmergencyContactDialog by remember { mutableStateOf(false) }
    var showStudyPhotoDialog by remember { mutableStateOf(false) }
    var studyTopicSummaryMode by remember { mutableStateOf<Boolean?>(null) }
    var pendingPhotoPrompt by remember { mutableStateOf("") }

    val cameraPreviewLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview()
    ) { bitmap ->
        if (bitmap != null) {
            onAnalyzeStudyImage(bitmap, pendingPhotoPrompt)
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            coroutineScope.launch {
                val bitmap = decodeBitmapFromUri(context, uri)
                if (bitmap != null) {
                    onAnalyzeStudyImage(bitmap, pendingPhotoPrompt)
                }
            }
        }
    }

    LaunchedEffect(uiState.lastExecutedJsonToast) {
        if (uiState.lastExecutedJsonToast != null) {
            delay(4_500L)
            onDismissActionToast()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            SciFiTopHudBar(
                batteryPercent = uiState.batteryPercent,
                isVoiceOutputEnabled = uiState.isVoiceOutputEnabled,
                hasMessages = uiState.messages.isNotEmpty(),
                onToggleVoiceOutput = onToggleVoiceOutput,
                onClearConversation = onClearConversation
            )

            ModeSwitcherHeader(
                selectedMode = uiState.selectedMode,
                onSelectMode = onSelectMode
            )

            HudStatusAndLanguageRow(
                selectedLanguage = uiState.selectedLanguage,
                isVoiceGuardEnabled = uiState.isVoiceGuardEnabled,
                isVoiceEnrolled = uiState.isVoiceEnrolled,
                onOpenLanguagePicker = { showLanguagePicker = true },
                onClickSecurity = onNavigateToSecurity
            )

            AnimatedVisibility(visible = uiState.isEmergencySosActive) {
                EmergencySosAlertCard(
                    contact = uiState.emergencyContact,
                    onWhatsAppSos = onSendSosWhatsApp,
                    onSmsSos = onSendSosSms,
                    onCallSos = onCallEmergencyContact,
                    onEditContact = { showEmergencyContactDialog = true },
                    onDismiss = onDismissEmergencySos
                )
            }

            uiState.activeTriggeredReminder?.let { reminder ->
                TriggeredReminderBanner(
                    reminder = reminder,
                    onDismiss = onDismissTriggeredReminder
                )
            }

            AnimatedVisibility(visible = uiState.isFocusModeActive) {
                StudentFocusTimerCard(
                    secondsRemaining = uiState.focusSecondsRemaining,
                    isPaused = uiState.isFocusPaused,
                    onTogglePause = onToggleFocusPause,
                    onStop = onStopFocusMode
                )
            }

            AnimatedVisibility(
                visible = !uiState.hasMicPermission,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                PermissionBanner(
                    onGrantPermission = onRequestMicPermission,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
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
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }
            }

            val hasConversation = uiState.messages.isNotEmpty()
            val hasAlertBanner = uiState.isEmergencySosActive ||
                uiState.activeTriggeredReminder != null ||
                uiState.isFocusModeActive
            val orbSize = when {
                hasConversation || hasAlertBanner -> 114.dp
                else -> 178.dp
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (hasConversation || hasAlertBanner) 2.dp else 8.dp, bottom = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                VoiceOrb(
                    voicePhase = uiState.voicePhase,
                    rmsLevel = uiState.rmsLevel,
                    size = orbSize
                )
                Spacer(modifier = Modifier.height(6.dp))
                StatusPill(
                    voicePhase = uiState.voicePhase,
                    partialTranscript = uiState.partialTranscript
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (!hasConversation) {
                    GlassWelcomeSubtitleCard(
                        selectedMode = uiState.selectedMode,
                        selectedLanguage = uiState.selectedLanguage,
                        onNavigateToSecurity = onNavigateToSecurity,
                        isVoiceEnrolled = uiState.isVoiceEnrolled
                    )
                } else {
                    ConversationList(
                        messages = uiState.messages,
                        userLabel = uiState.selectedLanguage.userLabel,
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

            ModeQuickActionStrip(
                selectedMode = uiState.selectedMode,
                onActionClick = { spec ->
                    when (spec.kind) {
                        QuickActionKind.DIRECT ->
                            onQuickAction(spec.action, spec.defaultTarget, "", spec.label)
                        QuickActionKind.CONTACT_TARGET ->
                            pendingContactDialogSpec = spec
                        QuickActionKind.MEDICINE_REMINDER ->
                            showMedicineDialog = true
                        QuickActionKind.STUDY_PHOTO ->
                            showStudyPhotoDialog = true
                        QuickActionKind.STUDY_TOPIC ->
                            studyTopicSummaryMode = false
                        QuickActionKind.STUDY_SUMMARY ->
                            studyTopicSummaryMode = true
                    }
                }
            )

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

        AnimatedVisibility(
            visible = uiState.lastExecutedJsonToast != null,
            enter = fadeIn() + slideInVertically { -it },
            exit = fadeOut() + slideOutVertically { -it },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 64.dp, start = 16.dp, end = 16.dp)
        ) {
            uiState.lastExecutedJsonToast?.let { jsonPayload ->
                ActionExecutedToast(
                    jsonPayload = jsonPayload,
                    onDismiss = onDismissActionToast
                )
            }
        }
    }

    if (showLanguagePicker) {
        GlobalLanguagePickerDialog(
            selectedLanguage = uiState.selectedLanguage,
            onSelect = { lang ->
                onSelectLanguage(lang)
                showLanguagePicker = false
            },
            onDismiss = { showLanguagePicker = false }
        )
    }

    if (showMedicineDialog) {
        MedicineReminderDialog(
            existingReminders = uiState.reminders,
            onAddReminder = onAddMedicineReminder,
            onDeleteReminder = onDeleteReminder,
            onDismiss = { showMedicineDialog = false }
        )
    }

    if (showEmergencyContactDialog) {
        EmergencyContactDialog(
            current = uiState.emergencyContact,
            onSave = onSaveEmergencyContact,
            onDismiss = { showEmergencyContactDialog = false }
        )
    }

    if (showStudyPhotoDialog) {
        StudyPhotoActionDialog(
            onCaptureCamera = { prompt ->
                pendingPhotoPrompt = prompt
                showStudyPhotoDialog = false
                cameraPreviewLauncher.launch(null)
            },
            onPickGallery = { prompt ->
                pendingPhotoPrompt = prompt
                showStudyPhotoDialog = false
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onDismiss = { showStudyPhotoDialog = false }
        )
    }

    studyTopicSummaryMode?.let { isSummary ->
        StudyTopicSummaryDialog(
            isSummaryMode = isSummary,
            onSubmit = onSendPrompt,
            onDismiss = { studyTopicSummaryMode = null }
        )
    }

    pendingContactDialogSpec?.let { spec ->
        QuickTargetDialog(
            spec = spec,
            onDismiss = { pendingContactDialogSpec = null },
            onConfirm = { target, message ->
                pendingContactDialogSpec = null
                onQuickAction(spec.action, target, message, "${spec.label}: $target")
            }
        )
    }

    uiState.pendingPermissionRequest?.let { req ->
        AlertDialog(
            onDismissRequest = onDismissPermissionRequest,
            icon = {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = { Text("જરૂરી Android પરવાનગી", style = MaterialTheme.typography.titleMedium) },
            text = { Text(req.explanationGujarati, style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                Button(
                    onClick = { onGrantRuntimePermissions(req.permissions) },
                    modifier = Modifier.testTag("grant_action_permissions_button")
                ) {
                    Text("પરવાનગી આપો")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissPermissionRequest) {
                    Text(stringResource(id = R.string.action_cancel))
                }
            }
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

private suspend fun decodeBitmapFromUri(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, _, _ ->
                decoder.isMutableRequired = false
            }
        } else {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        }
    }.getOrNull()
}

@Composable
private fun ConversationList(
    messages: List<ChatMessage>,
    userLabel: String,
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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(messages, key = { it.id }) { message ->
            GlassMessageCard(
                message = message,
                userLabel = userLabel,
                onReplay = { onReplayMessage(message.text) },
                onCopy = { onCopyMessage(message.text) }
            )
        }
    }
}

@Composable
private fun GlassMessageCard(
    message: ChatMessage,
    userLabel: String,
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
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
        ) {
            Text(
                text = if (message.isUser) userLabel else "VANI",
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
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                    },
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp
                        ),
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
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                shape = RoundedCornerShape(
                    topStart = 20.dp,
                    topEnd = 4.dp,
                    bottomStart = 20.dp,
                    bottomEnd = 20.dp
                ),
                border = BorderStroke(
                    width = 1.dp,
                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                ),
                modifier = Modifier.widthIn(max = 460.dp)
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)
                )
            }
        } else {
            Surface(
                color = if (message.isBlocked) {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
                },
                shape = RoundedCornerShape(
                    topStart = 4.dp,
                    topEnd = 20.dp,
                    bottomStart = 20.dp,
                    bottomEnd = 20.dp
                ),
                border = BorderStroke(
                    width = 1.dp,
                    brush = Brush.linearGradient(
                        colors = if (message.isBlocked) {
                            listOf(
                                MaterialTheme.colorScheme.error,
                                MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
                            )
                        } else {
                            listOf(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)
                            )
                        }
                    )
                ),
                modifier = Modifier.widthIn(max = 520.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp)) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (!message.isStreaming && message.text.isNotBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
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
            VoicePhase.LISTENING -> 1.07f + (rmsLevel * 0.14f)
            VoicePhase.SPEAKING -> 1.04f
            else -> 1.0f
        },
        animationSpec = spring(stiffness = 420f, dampingRatio = 0.65f),
        label = "mic_scale"
    )

    val buttonContainerColor by animateColorAsState(
        targetValue = when (voicePhase) {
            VoicePhase.LISTENING -> MaterialTheme.colorScheme.tertiary
            VoicePhase.SPEAKING -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.primaryContainer
        },
        label = "mic_bg_color"
    )

    val buttonContentColor by animateColorAsState(
        targetValue = when (voicePhase) {
            VoicePhase.LISTENING -> Color.White
            VoicePhase.SPEAKING -> MaterialTheme.colorScheme.onError
            else -> MaterialTheme.colorScheme.primary
        },
        label = "mic_fg_color"
    )

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        tonalElevation = 6.dp,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f),
                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                )
            )
        ),
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 10.dp),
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
                        .padding(bottom = 10.dp),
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
                    shadowElevation = 12.dp,
                    modifier = Modifier
                        .size(78.dp)
                        .scale(micScale)
                        .border(
                            width = 2.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.tertiary
                                )
                            ),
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
