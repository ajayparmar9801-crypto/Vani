package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Emergency
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Summarize
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.system.DeviceActionType
import com.example.system.EmergencyContact
import com.example.system.MedicineReminder
import com.example.system.VaniMode
import com.example.voice.AssistantLanguage

enum class QuickActionKind {
    DIRECT,
    CONTACT_TARGET,
    MEDICINE_REMINDER,
    STUDY_PHOTO,
    STUDY_TOPIC,
    STUDY_SUMMARY
}

data class QuickActionSpec(
    val tag: String,
    val label: String,
    val icon: ImageVector,
    val action: DeviceActionType,
    val kind: QuickActionKind = QuickActionKind.DIRECT,
    val defaultTarget: String = "",
    val isUrgent: Boolean = false
)

val ELDER_QUICK_ACTIONS = listOf(
    QuickActionSpec("quick_elder_call", "📞 દીકરા/પરિવારને કોલ", Icons.Rounded.Call, DeviceActionType.CALL, QuickActionKind.CONTACT_TARGET),
    QuickActionSpec("quick_elder_video", "📹 WhatsApp વિડીયો કોલ", Icons.Rounded.Videocam, DeviceActionType.WHATSAPP_VIDEO_CALL, QuickActionKind.CONTACT_TARGET),
    QuickActionSpec("quick_elder_med", "💊 દવાનું રિમાઇન્ડર", Icons.Rounded.Alarm, DeviceActionType.SET_REMINDER, QuickActionKind.MEDICINE_REMINDER),
    QuickActionSpec("quick_elder_sos", "🚨 ઇમરજન્સી SOS", Icons.Rounded.Emergency, DeviceActionType.EMERGENCY_SOS, QuickActionKind.DIRECT, isUrgent = true),
    QuickActionSpec("quick_elder_torch", "🔦 ટોર્ચ ચાલુ/બંધ", Icons.Rounded.FlashlightOn, DeviceActionType.FLASHLIGHT, defaultTarget = "toggle"),
    QuickActionSpec("quick_elder_battery", "🔋 બેટરી", Icons.Rounded.BatteryChargingFull, DeviceActionType.BATTERY)
)

val STUDENT_QUICK_ACTIONS = listOf(
    QuickActionSpec("quick_student_photo", "📸 પ્રશ્નનો ફોટો પાડો", Icons.Rounded.CameraAlt, DeviceActionType.CHAT, QuickActionKind.STUDY_PHOTO),
    QuickActionSpec("quick_student_topic", "📚 વિષય સમજાવો", Icons.Rounded.MenuBook, DeviceActionType.CHAT, QuickActionKind.STUDY_TOPIC),
    QuickActionSpec("quick_student_summary", "📝 પાઠનો સારાંશ", Icons.Rounded.Summarize, DeviceActionType.CHAT, QuickActionKind.STUDY_SUMMARY),
    QuickActionSpec("quick_student_focus", "⏱️ 1 કલાક ફોકસ મોડ", Icons.Rounded.Timer, DeviceActionType.FOCUS_MODE, defaultTarget = "60"),
    QuickActionSpec("quick_student_torch", "🔦 ટોર્ચ", Icons.Rounded.FlashlightOn, DeviceActionType.FLASHLIGHT, defaultTarget = "toggle")
)

@Composable
fun ModeQuickActionStrip(
    selectedMode: VaniMode,
    onActionClick: (QuickActionSpec) -> Unit
) {
    val specs = if (selectedMode == VaniMode.ELDER) ELDER_QUICK_ACTIONS else STUDENT_QUICK_ACTIONS
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 14.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        specs.forEach { spec ->
            val borderColor = if (spec.isUrgent) {
                Brush.horizontalGradient(listOf(Color(0xFFFF4D6D), Color(0xFFFF8FA3)))
            } else {
                Brush.horizontalGradient(
                    listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                        MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                    )
                )
            }
            Surface(
                onClick = { onActionClick(spec) },
                shape = RoundedCornerShape(50),
                color = if (spec.isUrgent) {
                    MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.92f)
                } else {
                    MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
                },
                border = BorderStroke(if (selectedMode == VaniMode.ELDER) 1.5.dp else 1.dp, borderColor),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag(spec.tag)
            ) {
                Text(
                    text = spec.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (spec.isUrgent) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    modifier = Modifier.padding(
                        horizontal = if (selectedMode == VaniMode.ELDER) 16.dp else 13.dp,
                        vertical = if (selectedMode == VaniMode.ELDER) 10.dp else 8.dp
                    )
                )
            }
        }
    }
}

@Composable
fun EmergencySosAlertCard(
    contact: EmergencyContact,
    onWhatsAppSos: () -> Unit,
    onSmsSos: () -> Unit,
    onCallSos: () -> Unit,
    onEditContact: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.95f),
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.error),
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .testTag("emergency_sos_card")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "🚨 ઇમરજન્સી SOS સક્રિય",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close SOS",
                        tint = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
            }
            Text(
                text = if (contact.phone.isNotBlank()) {
                    "પરિવાર: ${contact.name.ifBlank { "Family" }} (${contact.phone})"
                } else {
                    "પરિવારનો નંબર સેટ કરેલ નથી — નીચે સેટ કરો."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onWhatsAppSos,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF16A34A))
                ) {
                    Text("WhatsApp SOS")
                }
                Button(onClick = onSmsSos) {
                    Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("SMS SOS")
                }
                Button(
                    onClick = onCallSos,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Call")
                }
                OutlinedButton(onClick = onEditContact) {
                    Text("નંબર સેટ")
                }
            }
        }
    }
}

@Composable
fun TriggeredReminderBanner(
    reminder: MedicineReminder,
    onDismiss: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .testTag("medicine_alert_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "💊 દવાનો સમય થયો (${reminder.timeLabel})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = reminder.medicineName,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Button(onClick = onDismiss) {
                Text("લીધી ✓")
            }
        }
    }
}

@Composable
fun StudentFocusTimerCard(
    secondsRemaining: Int,
    isPaused: Boolean,
    onTogglePause: () -> Unit,
    onStop: () -> Unit
) {
    val mins = secondsRemaining / 60
    val secs = secondsRemaining % 60
    val formatted = String.format("%02d:%02d", mins, secs)

    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.8f)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp)
            .testTag("focus_timer_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "⏱️ FOCUS MODE • $formatted",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Instagram / YouTube / Facebook અટકાવેલ છે",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row {
                IconButton(onClick = onTogglePause, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(
                        imageVector = if (isPaused) Icons.Rounded.PlayArrow else Icons.Rounded.Pause,
                        contentDescription = "Pause focus timer",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                IconButton(onClick = onStop, modifier = Modifier.minimumInteractiveComponentSize()) {
                    Icon(
                        imageVector = Icons.Rounded.Stop,
                        contentDescription = "Stop focus timer",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
fun GlobalLanguagePickerDialog(
    selectedLanguage: AssistantLanguage,
    onSelect: (AssistantLanguage) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🌐 વૈશ્વિક ભાષા પસંદ કરો (Global Languages)") },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items(AssistantLanguage.entries) { lang ->
                    val active = lang == selectedLanguage
                    Surface(
                        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        border = if (active) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(lang) }
                            .testTag("pick_lang_${lang.code}")
                    ) {
                        Text(
                            text = "${lang.flag}  ${lang.fullLabel}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(id = R.string.action_cancel))
            }
        }
    )
}

@Composable
fun MedicineReminderDialog(
    existingReminders: List<MedicineReminder>,
    onAddReminder: (String, Int) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var medicineName by remember { mutableStateOf("") }
    var delayMinutes by remember { mutableIntStateOf(15) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("💊 દવાનું રિમાઇન્ડર") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = medicineName,
                    onValueChange = { medicineName = it },
                    label = { Text("દવાનું નામ (દા.ત. BP ની ગોળી)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("કેટલી મિનિટ પછી યાદ અપાવું?", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(1, 15, 30, 60).forEach { mins ->
                        FilterChip(
                            selected = delayMinutes == mins,
                            onClick = { delayMinutes = mins },
                            label = { Text("${mins}m") }
                        )
                    }
                }
                if (existingReminders.isNotEmpty()) {
                    Text("સેટ કરેલ રિમાઇન્ડર:", style = MaterialTheme.typography.labelLarge)
                    existingReminders.take(3).forEach { r ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${r.medicineName} (${r.timeLabel})",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { onDeleteReminder(r.id) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Delete reminder")
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onAddReminder(medicineName.ifBlank { "દવા" }, delayMinutes)
                    onDismiss()
                }
            ) {
                Text("સેટ કરો")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(id = R.string.action_cancel)) }
        }
    )
}

@Composable
fun EmergencyContactDialog(
    current: EmergencyContact,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf(current.name) }
    var phone by remember { mutableStateOf(current.phone) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("🚨 ઇમરજન્સી પરિવાર નંબર") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("પરિવારના સભ્યનું નામ") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("મોબાઇલ નંબર") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(name, phone)
                    onDismiss()
                },
                enabled = phone.isNotBlank()
            ) {
                Text("સેવ કરો")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(id = R.string.action_cancel)) }
        }
    )
}

@Composable
fun StudyPhotoActionDialog(
    onCaptureCamera: (String) -> Unit,
    onPickGallery: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var questionPrompt by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("📸 પ્રશ્નનો ફોટો સમજાવો") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = questionPrompt,
                    onValueChange = { questionPrompt = it },
                    label = { Text("શું પૂછવું છે? (વૈકલ્પિક)") },
                    placeholder = { Text("દા.ત. આ ગણિતનો દાખલો સ્ટેપ-બાય-સ્ટેપ સમજાવો") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onCaptureCamera(questionPrompt) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.CameraAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("કેમેરા")
                    }
                    OutlinedButton(
                        onClick = { onPickGallery(questionPrompt) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ગેલેરી")
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(id = R.string.action_cancel)) }
        }
    )
}

@Composable
fun StudyTopicSummaryDialog(
    isSummaryMode: Boolean,
    onSubmit: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (isSummaryMode) "📝 પાઠનો સારાંશ મેળવો" else "📚 વિષય સરળતાથી સમજો")
        },
        text = {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                label = {
                    Text(if (isSummaryMode) "લાંબો પાઠ કે નોટ્સ પેસ્ટ કરો" else "વિષયનું નામ લખો (દા.ત. પ્રકાશસંશ્લેષણ)")
                },
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(
                onClick = {
                    val prompt = if (isSummaryMode) {
                        "આ પાઠ કે નોટ્સનો સરળ અને મુદ્દાસર સારાંશ આપો:\n$inputText"
                    } else {
                        "મને '$inputText' વિષય ઉદાહરણ સાથે સરળ શબ્દોમાં સમજાવો."
                    }
                    onSubmit(prompt)
                    onDismiss()
                },
                enabled = inputText.isNotBlank()
            ) {
                Text("સમજાવો")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(id = R.string.action_cancel)) }
        }
    )
}

@Composable
fun QuickTargetDialog(
    spec: QuickActionSpec,
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit
) {
    var target by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = spec.icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text(text = spec.label, style = MaterialTheme.typography.titleMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = target,
                    onValueChange = { target = it },
                    label = { Text("કોન્ટેક્ટ નામ અથવા ફોન નંબર") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_target_input")
                )
                if (spec.action == DeviceActionType.WHATSAPP_MESSAGE) {
                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text("મેસેજ") },
                        maxLines = 3,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("quick_message_input")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(target.trim(), message.trim()) },
                enabled = target.isNotBlank(),
                modifier = Modifier.testTag("quick_action_confirm_button")
            ) {
                Text("ચલાવો")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(id = R.string.action_cancel))
            }
        }
    )
}
