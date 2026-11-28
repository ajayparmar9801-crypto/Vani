package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Password
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.security.AuditStatus
import com.example.security.SecurityAuditEntry
import com.example.security.VoiceSensitivity
import com.example.ui.components.VoiceOrb
import com.example.viewmodel.AssistantScreenState
import com.example.viewmodel.VoicePhase

private val ENROLLMENT_PHRASES = listOf(
    "હેલો વાણી, હું આ મોબાઇલનો માલિક છું",
    "વાણી, મારો મોબાઇલ ઓપરેટ અને લોક કરો",
    "મારા અવાજથી સિસ્ટમ સુરક્ષિત રાખો"
)

@Composable
fun SecurityCenterScreen(
    uiState: AssistantScreenState,
    onRequestMicPermission: () -> Unit,
    onStartEnrollment: () -> Unit,
    onRecordEnrollmentSample: () -> Unit,
    onCancelEnrollment: () -> Unit,
    onTestVoice: () -> Unit,
    onDeleteVoiceprint: () -> Unit,
    onToggleVoiceGuard: (Boolean) -> Unit,
    onVerifyPin: (String) -> Boolean,
    onSelectSensitivity: (VoiceSensitivity) -> Unit,
    onEnableDeviceAdmin: () -> Unit,
    onDisableDeviceAdmin: () -> Unit,
    onLockScreenNow: () -> Unit,
    onSaveOwnerPin: (String) -> Boolean
) {
    var showSetPinDialog by remember { mutableStateOf(false) }
    var showDisableGuardPinDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                Text(
                    text = stringResource(id = R.string.security_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(id = R.string.security_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 1. Owner Voiceprint Enrollment & Voice Guard Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    1.dp,
                    if (uiState.isVoiceGuardEnabled) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                    }
                ),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(id = R.string.voiceprint_card_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (uiState.isVoiceEnrolled) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "નોંધાયેલ ✓",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (uiState.isVoiceEnrolled) {
                            stringResource(id = R.string.voiceprint_enrolled_desc)
                        } else {
                            stringResource(id = R.string.voiceprint_not_enrolled_desc)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!uiState.hasMicPermission) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onRequestMicPermission,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("security_grant_mic_button")
                        ) {
                            Text(stringResource(id = R.string.action_grant_permission))
                        }
                    } else if (uiState.enrollment.isEnrolling) {
                        Spacer(modifier = Modifier.height(14.dp))
                        EnrollmentFlowPanel(
                            step = uiState.enrollment.currentStep,
                            isRecording = uiState.enrollment.isRecordingSample,
                            rmsLevel = uiState.rmsLevel,
                            statusMessage = uiState.enrollment.sampleStatusMessage,
                            onRecordSample = onRecordEnrollmentSample,
                            onCancel = onCancelEnrollment
                        )
                    } else {
                        uiState.enrollment.sampleStatusMessage?.let { msg ->
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = msg,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        if (!uiState.isVoiceEnrolled) {
                            Button(
                                onClick = onStartEnrollment,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .testTag("start_enrollment_button")
                            ) {
                                Icon(Icons.Rounded.Mic, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(stringResource(id = R.string.action_start_enrollment))
                            }
                        } else {
                            // Voice Test live feedback
                            AnimatedVisibility(visible = uiState.isTestingVoice) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(bottom = 12.dp)
                                ) {
                                    VoiceOrb(
                                        voicePhase = VoicePhase.LISTENING,
                                        rmsLevel = uiState.rmsLevel,
                                        size = 64.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "માઇકમાં બોલો… તમારો અવાજ મેચ ચેક થઈ રહ્યો છે",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            uiState.lastVoiceTestResult?.let { res ->
                                Surface(
                                    color = if (res.matched) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                    } else {
                                        MaterialTheme.colorScheme.errorContainer
                                    },
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 12.dp)
                                ) {
                                    Text(
                                        text = if (res.matched) {
                                            "માલિક અવાજ ચકાસાયો ✓ (મેચ સ્કોર: ${res.confidencePercent}%)"
                                        } else {
                                            "અવાજ મેચ થયો નથી ✕ (મેચ સ્કોર: ${res.confidencePercent}%)"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (res.matched) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onErrorContainer
                                        },
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = onTestVoice,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("test_voice_button")
                                ) {
                                    Icon(
                                        imageVector = if (uiState.isTestingVoice) Icons.Rounded.Stop else Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (uiState.isTestingVoice) {
                                            stringResource(id = R.string.action_stop_sample)
                                        } else {
                                            stringResource(id = R.string.action_test_voice)
                                        },
                                        maxLines = 1
                                    )
                                }
                                OutlinedButton(
                                    onClick = onStartEnrollment,
                                    modifier = Modifier
                                        .weight(1f)
                                        .minimumInteractiveComponentSize()
                                        .testTag("reenroll_button")
                                ) {
                                    Text(
                                        text = stringResource(id = R.string.action_reenroll),
                                        maxLines = 1
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(14.dp))

                            // Voice Guard toggle
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                    Text(
                                        text = stringResource(id = R.string.toggle_voice_guard_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = stringResource(id = R.string.toggle_voice_guard_desc),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = uiState.isVoiceGuardEnabled,
                                    onCheckedChange = { wantEnable ->
                                        if (!wantEnable && uiState.hasOwnerPin) {
                                            showDisableGuardPinDialog = true
                                        } else {
                                            onToggleVoiceGuard(wantEnable)
                                        }
                                    },
                                    modifier = Modifier.testTag("voice_guard_switch")
                                )
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = stringResource(id = R.string.sensitivity_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val options = listOf(
                                    VoiceSensitivity.FLEXIBLE to R.string.sensitivity_flexible,
                                    VoiceSensitivity.BALANCED to R.string.sensitivity_balanced,
                                    VoiceSensitivity.STRICT to R.string.sensitivity_strict
                                )
                                options.forEach { (mode, labelRes) ->
                                    FilterChip(
                                        selected = uiState.sensitivity == mode,
                                        onClick = { onSelectSensitivity(mode) },
                                        label = { Text(stringResource(id = labelRes)) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                            selectedLabelColor = MaterialTheme.colorScheme.primary
                                        ),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .testTag("sensitivity_${mode.name.lowercase()}")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(
                                onClick = onDeleteVoiceprint,
                                colors = ButtonDefaults.textButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("delete_voiceprint_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteForever,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(id = R.string.action_delete_voiceprint))
                            }
                        }
                    }
                }
            }
        }

        // 2. Android System Lock (Device Admin) Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(
                    1.dp,
                    if (uiState.isDeviceAdminActive) {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                    } else {
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)
                    }
                ),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Lock,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(id = R.string.device_admin_card_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Surface(
                            color = if (uiState.isDeviceAdminActive) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = if (uiState.isDeviceAdminActive) {
                                    stringResource(id = R.string.system_lock_ready)
                                } else {
                                    stringResource(id = R.string.system_lock_needed)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = if (uiState.isDeviceAdminActive) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (uiState.isDeviceAdminActive) {
                            stringResource(id = R.string.device_admin_active_desc)
                        } else {
                            stringResource(id = R.string.device_admin_inactive_desc)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))
                    if (!uiState.isDeviceAdminActive) {
                        Button(
                            onClick = onEnableDeviceAdmin,
                            modifier = Modifier
                                .fillMaxWidth()
                                .minimumInteractiveComponentSize()
                                .testTag("enable_device_admin_button")
                        ) {
                            Icon(Icons.Rounded.PhoneAndroid, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(id = R.string.action_enable_device_admin))
                        }
                    } else {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = onLockScreenNow,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("lock_now_button")
                            ) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(id = R.string.action_lock_now_test), maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onDisableDeviceAdmin,
                                modifier = Modifier
                                    .weight(1f)
                                    .minimumInteractiveComponentSize()
                                    .testTag("disable_device_admin_button")
                            ) {
                                Text(stringResource(id = R.string.action_disable_device_admin), maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // 3. Backup Owner PIN Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                shape = MaterialTheme.shapes.medium
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Password,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(id = R.string.pin_card_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = if (uiState.hasOwnerPin) {
                            stringResource(id = R.string.pin_set_desc)
                        } else {
                            stringResource(id = R.string.pin_unset_desc)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { showSetPinDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("set_pin_button")
                    ) {
                        Text(stringResource(id = R.string.action_set_pin))
                    }
                }
            }
        }

        // 4. Security & Command Audit Log
        item {
            Text(
                text = stringResource(id = R.string.audit_log_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(top = 4.dp, start = 4.dp)
            )
        }

        if (uiState.auditLogs.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                    ),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        text = stringResource(id = R.string.audit_log_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(uiState.auditLogs) { entry ->
                AuditLogRow(entry = entry)
            }
        }
    }

    if (showSetPinDialog) {
        OwnerPinDialog(
            title = stringResource(id = R.string.pin_dialog_title),
            confirmLabel = stringResource(id = R.string.pin_save_button),
            onDismiss = { showSetPinDialog = false },
            onSubmit = { pin ->
                if (onSaveOwnerPin(pin)) {
                    showSetPinDialog = false
                    null
                } else {
                    R.string.pin_invalid_error
                }
            }
        )
    }

    if (showDisableGuardPinDialog) {
        OwnerPinDialog(
            title = "વૉઇસ ગાર્ડ બંધ કરવા પિન દાખલ કરો",
            confirmLabel = stringResource(id = R.string.pin_confirm_button),
            onDismiss = { showDisableGuardPinDialog = false },
            onSubmit = { pin ->
                if (onVerifyPin(pin)) {
                    onToggleVoiceGuard(false)
                    showDisableGuardPinDialog = false
                    null
                } else {
                    R.string.pin_mismatch_error
                }
            }
        )
    }
}

@Composable
private fun EnrollmentFlowPanel(
    step: Int,
    isRecording: Boolean,
    rmsLevel: Float,
    statusMessage: String?,
    onRecordSample: () -> Unit,
    onCancel: () -> Unit
) {
    val phrase = ENROLLMENT_PHRASES[step.coerceIn(0, ENROLLMENT_PHRASES.lastIndex)]
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "નમૂનો ${step + 1} / 3 બોલો:",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "“$phrase”",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(14.dp))

            if (isRecording) {
                VoiceOrb(
                    voicePhase = VoicePhase.LISTENING,
                    rmsLevel = rmsLevel,
                    size = 96.dp
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            statusMessage?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.tertiary
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onRecordSample,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRecording) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("record_enrollment_button")
                ) {
                    Icon(
                        imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isRecording) {
                            stringResource(id = R.string.action_stop_sample)
                        } else {
                            stringResource(id = R.string.action_record_sample)
                        },
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = onCancel,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("cancel_enrollment_button")
                ) {
                    Text(stringResource(id = R.string.action_cancel))
                }
            }
        }
    }
}

@Composable
private fun AuditLogRow(entry: SecurityAuditEntry) {
    val icon = when (entry.status) {
        AuditStatus.VERIFIED -> Icons.Rounded.CheckCircle
        AuditStatus.BLOCKED -> Icons.Rounded.Block
        AuditStatus.SYSTEM -> Icons.Rounded.Shield
    }
    val tint = when (entry.status) {
        AuditStatus.VERIFIED -> MaterialTheme.colorScheme.primary
        AuditStatus.BLOCKED -> MaterialTheme.colorScheme.error
        AuditStatus.SYSTEM -> MaterialTheme.colorScheme.tertiary
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        shape = MaterialTheme.shapes.small
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = entry.detail,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = entry.timestampLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                )
            }
        }
    }
}

@Composable
fun OwnerPinDialog(
    title: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onSubmit: (String) -> Int?
) {
    var pinValue by remember { mutableStateOf("") }
    var errorRes by remember { mutableStateOf<Int?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Security,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
        },
        text = {
            Column {
                OutlinedTextField(
                    value = pinValue,
                    onValueChange = { input ->
                        if (input.length <= 6 && input.all { it.isDigit() }) {
                            pinValue = input
                            errorRes = null
                        }
                    },
                    label = { Text(stringResource(id = R.string.pin_dialog_hint)) },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pin_input")
                )
                errorRes?.let { resId ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(id = resId),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    errorRes = onSubmit(pinValue)
                },
                modifier = Modifier.testTag("pin_confirm_button")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(id = R.string.action_cancel))
            }
        }
    )
}
