package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.RingtoneManager
import android.os.BatteryManager
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.security.AuditStatus
import com.example.security.OwnerSecurityStore
import com.example.security.SecurityAuditEntry
import com.example.security.VoiceSensitivity
import com.example.security.VoiceVerificationResult
import com.example.security.VoiceprintEngine
import com.example.system.DeviceActionOutcome
import com.example.system.DeviceActionType
import com.example.system.DeviceController
import com.example.system.EmergencyContact
import com.example.system.MedicineReminder
import com.example.system.StructuredCommand
import com.example.system.VaniCareStore
import com.example.system.VaniMode
import com.example.ui.i18n.stringsForLanguage
import com.example.voice.AssistantLanguage
import com.example.voice.AudioCaptureEngine
import com.example.voice.VoiceCallbacks
import com.example.voice.VoiceController
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val TAG = "AssistantViewModel"
private const val AI_TIMEOUT_MS = 60_000L

sealed interface GeminiUiState {
    data object Idle : GeminiUiState
    data object Loading : GeminiUiState
    data class Streaming(val text: String) : GeminiUiState
    data class Success(val text: String) : GeminiUiState
    data class Error(val message: String) : GeminiUiState
}

enum class VoicePhase {
    IDLE,
    READY,
    LISTENING,
    THINKING,
    SPEAKING
}

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val isStreaming: Boolean = false,
    val badgeText: String? = null,
    val isBlocked: Boolean = false
)

data class EnrollmentUiState(
    val isEnrolling: Boolean = false,
    val currentStep: Int = 0,
    val totalSteps: Int = 3,
    val isRecordingSample: Boolean = false,
    val sampleStatusMessage: String? = null
)

data class PendingProtectedAction(
    val command: StructuredCommand
)

data class PendingPermissionRequest(
    val command: StructuredCommand,
    val permissions: List<String>,
    val explanationGujarati: String
)

data class AssistantScreenState(
    val messages: List<ChatMessage> = emptyList(),
    val geminiState: GeminiUiState = GeminiUiState.Idle,
    val voicePhase: VoicePhase = VoicePhase.READY,
    val selectedMode: VaniMode = VaniMode.ELDER,
    val selectedLanguage: AssistantLanguage = AssistantLanguage.GUJARATI,
    val batteryPercent: Int = 100,
    val lastExecutedJsonToast: String? = null,
    val partialTranscript: String = "",
    val rmsLevel: Float = 0f,
    val isVoiceOutputEnabled: Boolean = true,
    val isTtsReady: Boolean = false,
    val isLanguageTtsSupported: Boolean = true,
    val isSpeechAvailable: Boolean = true,
    val hasMicPermission: Boolean = false,
    val errorBanner: String? = null,
    val reminders: List<MedicineReminder> = emptyList(),
    val activeTriggeredReminder: MedicineReminder? = null,
    val emergencyContact: EmergencyContact = EmergencyContact(),
    val isEmergencySosActive: Boolean = false,
    val emergencySosMessage: String = "",
    val isFocusModeActive: Boolean = false,
    val isFocusPaused: Boolean = false,
    val focusSecondsRemaining: Int = 0,
    val isVoiceEnrolled: Boolean = false,
    val isVoiceGuardEnabled: Boolean = false,
    val sensitivity: VoiceSensitivity = VoiceSensitivity.BALANCED,
    val isDeviceAdminActive: Boolean = false,
    val hasOwnerPin: Boolean = false,
    val lastVerificationResult: VoiceVerificationResult? = null,
    val enrollment: EnrollmentUiState = EnrollmentUiState(),
    val lastVoiceTestResult: VoiceVerificationResult? = null,
    val isTestingVoice: Boolean = false,
    val auditLogs: List<SecurityAuditEntry> = emptyList(),
    val pendingPinChallenge: PendingProtectedAction? = null,
    val pendingPermissionRequest: PendingPermissionRequest? = null,
    val pendingDeviceAdminPrompt: Boolean = false
)

class AssistantViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val securityStore = OwnerSecurityStore(appContext)
    private val careStore = VaniCareStore(appContext)
    private val deviceController = DeviceController(appContext)
    private val audioCaptureEngine = AudioCaptureEngine()

    private val _uiState = MutableStateFlow(AssistantScreenState())
    val uiState: StateFlow<AssistantScreenState> = _uiState.asStateFlow()

    private val commandSchema = Schema.obj(
        properties = mapOf(
            "transcript" to Schema.string(
                description = "Exact transcription of what the user said in their spoken language"
            ),
            "action" to Schema.enumeration(
                values = DeviceActionType.entries.map { it.wireName },
                description = "Device control or mode action, or 'chat' for general Q&A/tutoring"
            ),
            "target" to Schema.string(
                description = "Contact name/number, medicine name for set_reminder, duration (e.g. '60') for focus_mode, app name for open_app, or 'on'/'off' for flashlight"
            ),
            "targetEnglish" to Schema.string(
                description = "English/Latin phonetic spelling of contact name if target is in non-Latin script, else empty string"
            ),
            "message" to Schema.string(
                description = "Message body for whatsapp_message, delay minutes string (e.g. '30') for set_reminder, or emergency note for emergency_sos"
            ),
            "reply" to Schema.string(
                description = "Warm, concise reply in the user's selected language suitable for spoken TTS, without markdown symbols"
            )
        )
    )

    private val commandModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = commandSchema
            },
            systemInstruction = content {
                text(
                    "You are Vani (વાણી), a futuristic JARVIS-inspired personal voice assistant controlling an Android phone with global language support.\n" +
                        "Parse the user's audio, image, or text into strict JSON:\n" +
                        "- action='call': phone call to contact name or number in target.\n" +
                        "- action='whatsapp_message': send WhatsApp message; put contact name/number in target and message text in message.\n" +
                        "- action='whatsapp_video_call': start WhatsApp video call to contact in target.\n" +
                        "- action='set_reminder': set a medicine or daily reminder; put medicine/task in target and delay minutes integer as string in message (default '15').\n" +
                        "- action='emergency_sos': urgent medical or safety SOS help request.\n" +
                        "- action='focus_mode': start study Pomodoro focus timer (put minutes e.g. '60' in target).\n" +
                        "- action='flashlight': turn torch ON or OFF (set target to 'on' or 'off').\n" +
                        "- action='wifi' / 'bluetooth' / 'lock_screen' / 'battery' / 'volume_up' / 'volume_down' / 'mute' / 'system_settings' / 'camera' / 'alarm'.\n" +
                        "- action='open_app': open Facebook, YouTube, Instagram, WhatsApp, Chrome, or Maps.\n" +
                        "- action='chat': general Q&A, explanations, summaries, textbook/photo problem solving.\n" +
                        "Always respect the active Mode persona and Preferred Language specified in the prompt, and write 'reply' cleanly without markdown symbols."
                )
            }
        )
    }

    private var activeVoiceJob: Job? = null
    private var activeGenerationJob: Job? = null
    private var focusTimerJob: Job? = null
    private var reminderTickerJob: Job? = null
    private var enrollmentSamples = mutableListOf<FloatArray>()

    private val voiceCallbacks = object : VoiceCallbacks {
        override fun onListeningStarted() {}
        override fun onPartialTranscript(text: String) {}
        override fun onFinalTranscript(text: String) {}
        override fun onRmsChanged(normalizedLevel: Float) {}
        override fun onSpeechError(message: String) {}

        override fun onTtsReady(isLanguageSupported: Boolean) {
            _uiState.update {
                it.copy(
                    isTtsReady = true,
                    isLanguageTtsSupported = isLanguageSupported
                )
            }
        }

        override fun onSpeakingStateChanged(isSpeaking: Boolean) {
            _uiState.update { current ->
                val nextPhase = when {
                    isSpeaking -> VoicePhase.SPEAKING
                    current.voicePhase == VoicePhase.SPEAKING -> VoicePhase.READY
                    else -> current.voicePhase
                }
                current.copy(voicePhase = nextPhase)
            }
        }
    }

    private val voiceController = VoiceController(appContext, voiceCallbacks)

    init {
        val bm = appContext.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val initialBattery = bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            ?.takeIf { it in 0..100 } ?: 100

        val savedMode = careStore.getSelectedMode()
        val savedLanguage = AssistantLanguage.fromCode(careStore.getSelectedLanguageCode())
        voiceController.setLanguage(savedLanguage)
        voiceController.setSpeechRate(savedMode.speechRate)

        _uiState.update {
            it.copy(
                selectedMode = savedMode,
                selectedLanguage = savedLanguage,
                batteryPercent = initialBattery,
                reminders = careStore.getReminders(),
                emergencyContact = careStore.getEmergencyContact(),
                isSpeechAvailable = voiceController.isSpeechRecognitionAvailable,
                isVoiceEnrolled = securityStore.isVoiceEnrolled(),
                isVoiceGuardEnabled = securityStore.isVoiceGuardEnabled(),
                sensitivity = securityStore.getSensitivity(),
                isDeviceAdminActive = deviceController.isDeviceAdminActive(),
                hasOwnerPin = securityStore.hasOwnerPin(),
                auditLogs = securityStore.getAuditLogs()
            )
        }

        startReminderTicker()
    }

    private fun modePersonaPrompt(mode: VaniMode, lang: AssistantLanguage): String {
        return when (mode) {
            VaniMode.ELDER ->
                "Active Mode: ELDER CARE MODE. Act as a deeply respectful, warm, patient family helper " +
                    "(in Gujarati always address the elder respectfully as 'તમે', avoid technical jargon, speak calmly and reassuringly). " +
                    "Preferred Language: ${lang.fullLabel}."
            VaniMode.STUDENT ->
                "Active Mode: STUDENT MODE. Act as an encouraging, sharp study tutor who breaks down complex " +
                    "concepts, homework, math, or notes into clear step-by-step points with practical examples. " +
                    "Preferred Language: ${lang.fullLabel}."
        }
    }

    fun selectMode(mode: VaniMode) {
        careStore.setSelectedMode(mode)
        voiceController.setSpeechRate(mode.speechRate)
        _uiState.update { it.copy(selectedMode = mode) }
    }

    fun selectLanguage(language: AssistantLanguage) {
        careStore.setSelectedLanguageCode(language.code)
        voiceController.setLanguage(language)
        _uiState.update { it.copy(selectedLanguage = language) }
    }

    fun updateBatteryPercent(percent: Int) {
        if (percent in 0..100) {
            _uiState.update { it.copy(batteryPercent = percent) }
        }
    }

    fun dismissActionToast() {
        _uiState.update { it.copy(lastExecutedJsonToast = null) }
    }

    // --- Elder Care: Medicine Reminders ---

    private fun startReminderTicker() {
        reminderTickerJob?.cancel()
        reminderTickerJob = viewModelScope.launch {
            while (true) {
                val now = System.currentTimeMillis()
                val due = _uiState.value.reminders.firstOrNull { !it.isTriggered && it.triggerAtMillis <= now }
                if (due != null) {
                    val updated = careStore.markReminderTriggered(due.id)
                    _uiState.update {
                        it.copy(
                            reminders = updated,
                            activeTriggeredReminder = due
                        )
                    }
                    playReminderChime()
                    if (_uiState.value.isVoiceOutputEnabled) {
                        val s = stringsForLanguage(_uiState.value.selectedLanguage)
                        voiceController.speak(String.format(s.reminderDueSpeechFmt, due.medicineName))
                    }
                }
                delay(5_000L)
            }
        }
    }

    private fun playReminderChime() {
        runCatching {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            RingtoneManager.getRingtone(appContext, uri)?.play()
        }
    }

    fun addMedicineReminder(medicineName: String, delayMinutes: Int) {
        val s = stringsForLanguage(_uiState.value.selectedLanguage)
        val cleanName = medicineName.trim().ifBlank { s.medicineDefaultName }
        val mins = delayMinutes.coerceIn(1, 1440)
        val triggerAt = System.currentTimeMillis() + mins * 60_000L
        val timeFmt = SimpleDateFormat("hh:mm a", Locale.getDefault())
        val reminder = MedicineReminder(
            medicineName = cleanName,
            timeLabel = timeFmt.format(Date(triggerAt)),
            triggerAtMillis = triggerAt
        )
        val updated = careStore.addReminder(reminder)
        val reply = String.format(s.reminderSetFmt, cleanName, mins, reminder.timeLabel)

        emitActionToast("set_reminder", cleanName, "$mins min", reply)
        _uiState.update {
            it.copy(
                reminders = updated,
                messages = it.messages + ChatMessage(
                    isUser = false,
                    text = reply,
                    badgeText = "REMINDER • ${reminder.timeLabel}"
                )
            )
        }
        if (_uiState.value.isVoiceOutputEnabled) {
            voiceController.speak(reply)
        }
    }

    fun dismissTriggeredReminder() {
        _uiState.update { it.copy(activeTriggeredReminder = null) }
    }

    fun deleteReminder(id: String) {
        val updated = careStore.deleteReminder(id)
        _uiState.update {
            it.copy(
                reminders = updated,
                activeTriggeredReminder = if (it.activeTriggeredReminder?.id == id) null else it.activeTriggeredReminder
            )
        }
    }

    // --- Elder Care: Emergency SOS ---

    fun saveEmergencyContact(name: String, phone: String) {
        careStore.saveEmergencyContact(name, phone)
        _uiState.update { it.copy(emergencyContact = careStore.getEmergencyContact()) }
    }

    fun triggerEmergencySos(customNote: String = "") {
        val s = stringsForLanguage(_uiState.value.selectedLanguage)
        val contact = _uiState.value.emergencyContact
        val sosText = buildString {
            append("🚨 EMERGENCY SOS from Vani! ")
            if (customNote.isNotBlank()) append(customNote) else append("Please call me urgently / મને તાત્કાલિક મદદની જરૂર છે.")
        }
        val reply = if (contact.phone.isNotBlank()) {
            String.format(s.sosActivatedWithContactFmt, contact.name.ifBlank { contact.phone })
        } else {
            s.sosActivatedNoContact
        }

        emitActionToast("emergency_sos", contact.name.ifBlank { "Family" }, sosText, reply)
        _uiState.update {
            it.copy(
                isEmergencySosActive = true,
                emergencySosMessage = sosText,
                messages = it.messages + ChatMessage(
                    isUser = false,
                    text = reply,
                    badgeText = "EMERGENCY SOS",
                    isBlocked = true
                )
            )
        }
        playReminderChime()
        if (_uiState.value.isVoiceOutputEnabled) {
            voiceController.speak(reply)
        }
    }

    fun dismissEmergencySos() {
        _uiState.update { it.copy(isEmergencySosActive = false) }
    }

    fun sendSosViaWhatsApp() {
        val state = _uiState.value
        val outcome = deviceController.launchEmergencyWhatsApp(
            phone = state.emergencyContact.phone,
            sosMessage = state.emergencySosMessage.ifBlank { "🚨 EMERGENCY SOS! કૃપા કરીને તાત્કાલિક કોલ કરો." }
        )
        if (outcome is DeviceActionOutcome.Failed) {
            _uiState.update { it.copy(errorBanner = outcome.reasonGujarati) }
        }
    }

    fun sendSosViaSms() {
        val state = _uiState.value
        val outcome = deviceController.launchEmergencySms(
            phone = state.emergencyContact.phone,
            sosMessage = state.emergencySosMessage.ifBlank { "🚨 EMERGENCY SOS! કૃપા કરીને તાત્કાલિક કોલ કરો." }
        )
        if (outcome is DeviceActionOutcome.Failed) {
            _uiState.update { it.copy(errorBanner = outcome.reasonGujarati) }
        }
    }

    fun callEmergencyContact() {
        val contact = _uiState.value.emergencyContact
        val cmd = StructuredCommand(
            transcript = "Emergency SOS Call",
            action = DeviceActionType.CALL,
            target = contact.phone.ifBlank { contact.name },
            targetEnglish = contact.name,
            message = "",
            reply = "ઇમરજન્સી કોલ લગાવી રહ્યો છું."
        )
        executeAuthorizedCommand(userMsg = null, command = cmd, badge = "EMERGENCY CALL")
    }

    // --- Student Mode: Pomodoro Focus Timer ---

    fun startFocusMode(minutes: Int = 60) {
        val s = stringsForLanguage(_uiState.value.selectedLanguage)
        val totalSeconds = minutes.coerceIn(1, 180) * 60
        focusTimerJob?.cancel()
        val reply = String.format(s.focusStartedFmt, minutes)
        emitActionToast("focus_mode", "$minutes minutes", "block_distractions", reply)

        _uiState.update {
            it.copy(
                isFocusModeActive = true,
                isFocusPaused = false,
                focusSecondsRemaining = totalSeconds,
                messages = it.messages + ChatMessage(
                    isUser = false,
                    text = reply,
                    badgeText = "FOCUS MODE • ${minutes}M"
                )
            )
        }
        if (_uiState.value.isVoiceOutputEnabled) {
            voiceController.speak(reply)
        }

        focusTimerJob = viewModelScope.launch {
            while (_uiState.value.isFocusModeActive && _uiState.value.focusSecondsRemaining > 0) {
                delay(1_000L)
                if (!_uiState.value.isFocusPaused && _uiState.value.isFocusModeActive) {
                    val next = (_uiState.value.focusSecondsRemaining - 1).coerceAtLeast(0)
                    _uiState.update { it.copy(focusSecondsRemaining = next) }
                    if (next == 0) {
                        _uiState.update { it.copy(isFocusModeActive = false, isFocusPaused = false) }
                        playReminderChime()
                        val doneMsg = stringsForLanguage(_uiState.value.selectedLanguage).focusDoneSpeech
                        if (_uiState.value.isVoiceOutputEnabled) {
                            voiceController.speak(doneMsg)
                        }
                    }
                }
            }
        }
    }

    fun togglePauseFocusMode() {
        _uiState.update { it.copy(isFocusPaused = !it.isFocusPaused) }
    }

    fun stopFocusMode() {
        focusTimerJob?.cancel()
        _uiState.update {
            it.copy(isFocusModeActive = false, isFocusPaused = false, focusSecondsRemaining = 0)
        }
    }

    // --- Student Mode: Gemini Vision Study Photo Solver ---

    fun analyzeStudyImage(bitmap: Bitmap, questionPrompt: String) {
        val lang = _uiState.value.selectedLanguage
        val mode = _uiState.value.selectedMode
        val promptText = questionPrompt.trim().ifBlank {
            stringsForLanguage(lang).photoDefaultPrompt
        }
        val scaledBitmap = scaleBitmapForAi(bitmap, maxDim = 1280)

        activeGenerationJob?.cancel()
        voiceController.stopSpeaking()

        _uiState.update {
            it.copy(
                geminiState = GeminiUiState.Loading,
                voicePhase = VoicePhase.THINKING,
                errorBanner = null
            )
        }

        activeGenerationJob = viewModelScope.launch {
            try {
                val response = withTimeout(AI_TIMEOUT_MS) {
                    commandModel.generateContent(
                        content {
                            image(scaledBitmap)
                            text(
                                "${modePersonaPrompt(mode, lang)}\n" +
                                    "Student uploaded a study/textbook image and asked: \"$promptText\". " +
                                    "Respond in JSON with action='chat' and write a clear step-by-step explanation in 'reply' using ${lang.shortLabel}."
                            )
                        }
                    )
                }
                val command = parseStructuredCommand(
                    rawJson = response.text,
                    fallbackTranscript = "📸 $promptText"
                ).copy(transcript = "📸 $promptText", action = DeviceActionType.CHAT)

                handleClassifiedCommand(
                    command = command,
                    verificationResult = null,
                    isVoiceInput = false
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Vision Gemini call timed out", e)
                val msg = appContext.getString(R.string.error_timeout)
                _uiState.update {
                    it.copy(
                        geminiState = GeminiUiState.Error(msg),
                        voicePhase = VoicePhase.READY,
                        errorBanner = msg
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Vision Gemini call failed", e)
                val detail = e.localizedMessage ?: "Firebase AI vision request failed."
                val msg = appContext.getString(R.string.error_generic_prefix, detail)
                _uiState.update {
                    it.copy(
                        geminiState = GeminiUiState.Error(msg),
                        voicePhase = VoicePhase.READY,
                        errorBanner = msg
                    )
                }
            }
        }
    }

    private fun scaleBitmapForAi(source: Bitmap, maxDim: Int): Bitmap {
        val maxSide = maxOf(source.width, source.height)
        if (maxSide <= maxDim) return source
        val ratio = maxDim.toFloat() / maxSide.toFloat()
        val w = (source.width * ratio).toInt().coerceAtLeast(1)
        val h = (source.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, w, h, true)
    }

    private fun emitActionToast(action: String, target: String, message: String, reply: String) {
        val json = JSONObject().apply {
            put("action", action)
            put("target", target)
            put("message", message)
            put("reply", reply)
        }.toString(2)
        _uiState.update { it.copy(lastExecutedJsonToast = json) }
    }

    fun refreshDeviceAdminStatus() {
        _uiState.update { it.copy(isDeviceAdminActive = deviceController.isDeviceAdminActive()) }
    }

    fun buildDeviceAdminIntent(): Intent = deviceController.buildEnableDeviceAdminIntent()

    fun disableDeviceAdmin() {
        deviceController.disableDeviceAdmin()
        val updatedLogs = securityStore.appendAuditLog(
            title = "સિસ્ટમ લોક નિષ્ક્રિય",
            detail = "Android Device Admin પરવાનગી બંધ કરવામાં આવી",
            status = AuditStatus.SYSTEM
        )
        _uiState.update {
            it.copy(
                isDeviceAdminActive = deviceController.isDeviceAdminActive(),
                auditLogs = updatedLogs
            )
        }
    }

    fun dismissDeviceAdminPrompt() {
        _uiState.update { it.copy(pendingDeviceAdminPrompt = false) }
    }

    fun updateMicPermission(granted: Boolean) {
        _uiState.update {
            it.copy(
                hasMicPermission = granted,
                errorBanner = if (granted) null else it.errorBanner
            )
        }
    }

    fun onMicButtonTapped() {
        when (_uiState.value.voicePhase) {
            VoicePhase.LISTENING -> audioCaptureEngine.requestStop()
            VoicePhase.SPEAKING -> {
                voiceController.stopSpeaking()
                _uiState.update { it.copy(voicePhase = VoicePhase.READY) }
            }
            VoicePhase.THINKING -> {
                activeGenerationJob?.cancel()
                startVoiceCommandCapture()
            }
            VoicePhase.IDLE, VoicePhase.READY -> startVoiceCommandCapture()
        }
    }

    private fun startVoiceCommandCapture() {
        activeVoiceJob?.cancel()
        voiceController.stopSpeaking()

        activeVoiceJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    voicePhase = VoicePhase.LISTENING,
                    partialTranscript = "",
                    errorBanner = null
                )
            }

            val utterance = audioCaptureEngine.captureUtterance(
                maxDurationMs = 9_000L,
                autoStopOnSilence = true,
                onRmsLevel = { level -> _uiState.update { it.copy(rmsLevel = level) } }
            )

            if (utterance == null || !VoiceprintEngine.hasEnoughSpeech(utterance.pcmSamples)) {
                _uiState.update {
                    it.copy(
                        voicePhase = VoicePhase.READY,
                        rmsLevel = 0f,
                        errorBanner = stringsForLanguage(_uiState.value.selectedLanguage).voiceUnclearError
                    )
                }
                return@launch
            }

            val enrolled = if (_uiState.value.isVoiceGuardEnabled) {
                securityStore.getEnrolledVoiceprint()
            } else {
                null
            }

            val verificationResult: VoiceVerificationResult? = if (enrolled != null) {
                val probe = VoiceprintEngine.extractEmbedding(utterance.pcmSamples)
                if (probe != null) {
                    VoiceprintEngine.verifySpeaker(
                        enrolled = enrolled,
                        probe = probe,
                        sensitivity = _uiState.value.sensitivity
                    )
                } else {
                    VoiceVerificationResult(matched = false, similarity = 0f, confidencePercent = 0)
                }
            } else {
                null
            }

            _uiState.update {
                it.copy(
                    voicePhase = VoicePhase.THINKING,
                    rmsLevel = 0f,
                    lastVerificationResult = verificationResult
                )
            }

            processAudioCommandWithGemini(utterance.wavBytes, verificationResult)
        }
    }

    private fun processAudioCommandWithGemini(
        wavBytes: ByteArray,
        verificationResult: VoiceVerificationResult?
    ) {
        val lang = _uiState.value.selectedLanguage
        val mode = _uiState.value.selectedMode
        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            _uiState.update { it.copy(geminiState = GeminiUiState.Loading) }
            try {
                val response = withTimeout(AI_TIMEOUT_MS) {
                    commandModel.generateContent(
                        content {
                            inlineData(wavBytes, "audio/wav")
                            text(
                                "${modePersonaPrompt(mode, lang)}\n" +
                                    "Transcribe the audio, classify the action, and write 'reply' in natural ${lang.shortLabel}."
                            )
                        }
                    )
                }
                val command = parseStructuredCommand(
                    rawJson = response.text,
                    fallbackTranscript = "વૉઇસ કમાન્ડ"
                )
                handleClassifiedCommand(
                    command = command,
                    verificationResult = verificationResult,
                    isVoiceInput = true
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Audio Gemini call timed out", e)
                val msg = appContext.getString(R.string.error_timeout)
                _uiState.update {
                    it.copy(
                        geminiState = GeminiUiState.Error(msg),
                        voicePhase = VoicePhase.READY,
                        errorBanner = msg
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Audio Gemini call failed", e)
                val detail = e.localizedMessage ?: "Firebase AI request failed."
                val msg = appContext.getString(R.string.error_generic_prefix, detail)
                _uiState.update {
                    it.copy(
                        geminiState = GeminiUiState.Error(msg),
                        voicePhase = VoicePhase.READY,
                        errorBanner = msg
                    )
                }
            }
        }
    }

    fun sendPrompt(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty()) return

        val lang = _uiState.value.selectedLanguage
        val mode = _uiState.value.selectedMode
        activeGenerationJob?.cancel()
        voiceController.stopSpeaking()

        _uiState.update {
            it.copy(
                geminiState = GeminiUiState.Loading,
                voicePhase = VoicePhase.THINKING,
                errorBanner = null
            )
        }

        activeGenerationJob = viewModelScope.launch {
            try {
                val response = withTimeout(AI_TIMEOUT_MS) {
                    commandModel.generateContent(
                        "${modePersonaPrompt(mode, lang)}\n" +
                            "User typed: \"$prompt\". " +
                            "Parse into JSON with transcript, action, target, targetEnglish, message, and reply in ${lang.shortLabel}."
                    )
                }
                val command = parseStructuredCommand(
                    rawJson = response.text,
                    fallbackTranscript = prompt
                ).copy(transcript = prompt)

                handleClassifiedCommand(
                    command = command,
                    verificationResult = null,
                    isVoiceInput = false
                )
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Text Gemini call timed out", e)
                val msg = appContext.getString(R.string.error_timeout)
                _uiState.update {
                    it.copy(
                        geminiState = GeminiUiState.Error(msg),
                        voicePhase = VoicePhase.READY,
                        errorBanner = msg
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Text Gemini call failed", e)
                val detail = e.localizedMessage ?: "Firebase AI request failed."
                val msg = appContext.getString(R.string.error_generic_prefix, detail)
                _uiState.update {
                    it.copy(
                        geminiState = GeminiUiState.Error(msg),
                        voicePhase = VoicePhase.READY,
                        errorBanner = msg
                    )
                }
            }
        }
    }

    fun triggerQuickAction(
        action: DeviceActionType,
        target: String = "",
        message: String = "",
        displayLabel: String
    ) {
        when (action) {
            DeviceActionType.EMERGENCY_SOS -> {
                triggerEmergencySos(message)
                return
            }
            DeviceActionType.FOCUS_MODE -> {
                val mins = target.toIntOrNull() ?: 60
                startFocusMode(mins)
                return
            }
            DeviceActionType.SET_REMINDER -> {
                val mins = message.toIntOrNull() ?: 15
                addMedicineReminder(target, mins)
                return
            }
            else -> Unit
        }

        val s = stringsForLanguage(_uiState.value.selectedLanguage)
        val command = StructuredCommand(
            transcript = displayLabel,
            action = action,
            target = target,
            targetEnglish = target,
            message = message,
            reply = String.format(s.quickActionDoneFmt, displayLabel)
        )
        handleClassifiedCommand(
            command = command,
            verificationResult = null,
            isVoiceInput = false
        )
    }

    private fun parseStructuredCommand(rawJson: String?, fallbackTranscript: String): StructuredCommand {
        val jsonText = rawJson ?: throw IllegalStateException("Empty model response")
        val obj = JSONObject(jsonText)
        val transcript = obj.optString("transcript").ifBlank { fallbackTranscript }
        val action = DeviceActionType.fromWireName(obj.optString("action"))
        val target = obj.optString("target").trim()
        val targetEnglish = obj.optString("targetEnglish").trim()
        val message = obj.optString("message").trim()
        val reply = obj.optString("reply").ifBlank {
            appContext.getString(R.string.error_empty_response)
        }
        return StructuredCommand(
            transcript = transcript,
            action = action,
            target = target,
            targetEnglish = targetEnglish,
            message = message,
            reply = reply
        )
    }

    private fun handleClassifiedCommand(
        command: StructuredCommand,
        verificationResult: VoiceVerificationResult?,
        isVoiceInput: Boolean
    ) {
        val guardActive = _uiState.value.isVoiceGuardEnabled
        val voiceBadge = verificationResult?.let {
            if (it.matched) "OWNER VERIFIED • ${it.confidencePercent}%"
            else "VOICE MISMATCH • ${it.confidencePercent}%"
        }

        val userMsg = ChatMessage(
            isUser = true,
            text = command.transcript,
            badgeText = voiceBadge
        )

        if (command.action.isSystemControl && guardActive) {
            if (isVoiceInput && verificationResult?.matched != true) {
                val blockedReply =
                    "માફ કરશો, તમારો અવાજ માલિક સાથે મેચ થયો નથી (${verificationResult?.confidencePercent ?: 0}%). સુરક્ષા માટે આ કમાન્ડ અટકાવવામાં આવ્યો છે."
                val blockedMsg = ChatMessage(
                    isUser = false,
                    text = blockedReply,
                    badgeText = "BLOCKED",
                    isBlocked = true
                )
                val logs = securityStore.appendAuditLog(
                    title = "અજાણ્યો અવાજ બ્લોક (${command.action.wireName})",
                    detail = "મેચ સ્કોર: ${verificationResult?.confidencePercent ?: 0}% • કમાન્ડ: ${command.transcript}",
                    status = AuditStatus.BLOCKED
                )
                _uiState.update {
                    it.copy(
                        messages = it.messages + userMsg + blockedMsg,
                        geminiState = GeminiUiState.Success(blockedReply),
                        voicePhase = VoicePhase.READY,
                        auditLogs = logs
                    )
                }
                if (_uiState.value.isVoiceOutputEnabled) {
                    voiceController.speak(blockedReply)
                }
                return
            }

            if (!isVoiceInput) {
                if (_uiState.value.hasOwnerPin) {
                    _uiState.update {
                        it.copy(
                            messages = it.messages + userMsg,
                            voicePhase = VoicePhase.READY,
                            geminiState = GeminiUiState.Idle,
                            pendingPinChallenge = PendingProtectedAction(command = command)
                        )
                    }
                    return
                } else {
                    val voiceRequiredReply =
                        "માલિક વૉઇસ ગાર્ડ સક્રિય છે. ફોન ઓપરેટ કરવા માટે કૃપા કરીને માઇક વડે બોલીને કમાન્ડ આપો અથવા સુરક્ષા ટેબમાં પિન સેટ કરો."
                    val msg = ChatMessage(
                        isUser = false,
                        text = voiceRequiredReply,
                        badgeText = "VOICE GUARD",
                        isBlocked = true
                    )
                    _uiState.update {
                        it.copy(
                            messages = it.messages + userMsg + msg,
                            geminiState = GeminiUiState.Success(voiceRequiredReply),
                            voicePhase = VoicePhase.READY
                        )
                    }
                    if (_uiState.value.isVoiceOutputEnabled) {
                        voiceController.speak(voiceRequiredReply)
                    }
                    return
                }
            }
        }

        // Handle mode actions triggered via voice/text AI classification
        when (command.action) {
            DeviceActionType.SET_REMINDER -> {
                val mins = command.message.filter { it.isDigit() }.toIntOrNull() ?: 15
                _uiState.update { it.copy(messages = it.messages + userMsg, voicePhase = VoicePhase.READY) }
                addMedicineReminder(command.target.ifBlank { "દવા" }, mins)
                return
            }
            DeviceActionType.EMERGENCY_SOS -> {
                _uiState.update { it.copy(messages = it.messages + userMsg, voicePhase = VoicePhase.READY) }
                triggerEmergencySos(command.message)
                return
            }
            DeviceActionType.FOCUS_MODE -> {
                val mins = command.target.filter { it.isDigit() }.toIntOrNull() ?: 60
                _uiState.update { it.copy(messages = it.messages + userMsg, voicePhase = VoicePhase.READY) }
                startFocusMode(mins)
                return
            }
            else -> Unit
        }

        executeAuthorizedCommand(
            userMsg = userMsg,
            command = command,
            badge = if (command.action.isSystemControl) {
                command.action.wireName.uppercase()
            } else {
                null
            }
        )
    }

    private fun executeAuthorizedCommand(
        userMsg: ChatMessage?,
        command: StructuredCommand,
        badge: String?
    ) {
        val outcome = deviceController.execute(
            command = command,
            isFocusModeActive = _uiState.value.isFocusModeActive
        )
        if (outcome is DeviceActionOutcome.NeedsPermissions) {
            _uiState.update { current ->
                current.copy(
                    messages = if (userMsg != null) current.messages + userMsg else current.messages,
                    voicePhase = VoicePhase.READY,
                    geminiState = GeminiUiState.Idle,
                    pendingPermissionRequest = PendingPermissionRequest(
                        command = command,
                        permissions = outcome.permissions,
                        explanationGujarati = outcome.explanationGujarati
                    )
                )
            }
            return
        }

        var needAdminPrompt = false
        val finalReply = when (outcome) {
            is DeviceActionOutcome.Executed -> outcome.gujaratiNote ?: command.reply
            DeviceActionOutcome.NeedsDeviceAdmin -> {
                needAdminPrompt = true
                "ફોનની સ્ક્રીન લોક કરવા માટે Android Device Admin પરવાનગી ચાલુ કરવી જરૂરી છે. નીચેના બટનથી એક્ટિવેટ કરો."
            }
            is DeviceActionOutcome.Failed -> outcome.reasonGujarati
            is DeviceActionOutcome.NeedsPermissions -> ""
        }

        val logs = if (command.action != DeviceActionType.CHAT) {
            securityStore.appendAuditLog(
                title = "કમાન્ડ: ${command.action.wireName}",
                detail = finalReply,
                status = if (outcome is DeviceActionOutcome.Executed) AuditStatus.VERIFIED else AuditStatus.SYSTEM
            )
        } else {
            _uiState.value.auditLogs
        }

        val jsonToast = if (outcome is DeviceActionOutcome.Executed && command.action != DeviceActionType.CHAT) {
            JSONObject().apply {
                put("action", command.action.wireName)
                put("target", command.target)
                put("message", command.message)
                put("reply", finalReply)
            }.toString(2)
        } else {
            null
        }

        val assistantMsg = ChatMessage(
            isUser = false,
            text = finalReply,
            badgeText = badge
        )

        _uiState.update { current ->
            current.copy(
                messages = if (userMsg != null) {
                    current.messages + userMsg + assistantMsg
                } else {
                    current.messages + assistantMsg
                },
                geminiState = GeminiUiState.Success(finalReply),
                voicePhase = VoicePhase.READY,
                auditLogs = logs,
                lastExecutedJsonToast = jsonToast ?: current.lastExecutedJsonToast,
                pendingDeviceAdminPrompt = needAdminPrompt,
                isDeviceAdminActive = deviceController.isDeviceAdminActive()
            )
        }

        if (_uiState.value.isVoiceOutputEnabled && command.action != DeviceActionType.LOCK_SCREEN) {
            voiceController.speak(finalReply)
        }
    }

    fun onRuntimePermissionsResolved(grantedAny: Boolean) {
        val pending = _uiState.value.pendingPermissionRequest ?: return
        _uiState.update { it.copy(pendingPermissionRequest = null) }
        if (grantedAny) {
            executeAuthorizedCommand(
                userMsg = null,
                command = pending.command,
                badge = pending.command.action.wireName.uppercase()
            )
        } else {
            val deniedText = stringsForLanguage(_uiState.value.selectedLanguage).permissionDeniedError
            _uiState.update {
                it.copy(
                    messages = it.messages + ChatMessage(isUser = false, text = deniedText, isBlocked = true),
                    errorBanner = deniedText
                )
            }
        }
    }

    fun dismissPermissionRequest() {
        _uiState.update { it.copy(pendingPermissionRequest = null) }
    }

    fun startEnrollment() {
        enrollmentSamples.clear()
        _uiState.update {
            it.copy(
                enrollment = EnrollmentUiState(
                    isEnrolling = true,
                    currentStep = 0,
                    totalSteps = 3,
                    isRecordingSample = false,
                    sampleStatusMessage = null
                )
            )
        }
    }

    fun recordEnrollmentSample() {
        if (_uiState.value.enrollment.isRecordingSample) {
            audioCaptureEngine.requestStop()
            return
        }
        activeVoiceJob?.cancel()
        voiceController.stopSpeaking()

        activeVoiceJob = viewModelScope.launch {
            _uiState.update {
                it.copy(
                    enrollment = it.enrollment.copy(
                        isRecordingSample = true,
                        sampleStatusMessage = "બોલી રહ્યાં છો… સ્પષ્ટ અવાજમાં વાક્ય બોલો"
                    )
                )
            }

            val utterance = audioCaptureEngine.captureUtterance(
                maxDurationMs = 6_000L,
                autoStopOnSilence = true,
                onRmsLevel = { level -> _uiState.update { it.copy(rmsLevel = level) } }
            )

            val embedding = utterance?.let { VoiceprintEngine.extractEmbedding(it.pcmSamples) }
            if (embedding == null) {
                _uiState.update {
                    it.copy(
                        rmsLevel = 0f,
                        enrollment = it.enrollment.copy(
                            isRecordingSample = false,
                            sampleStatusMessage = "અવાજ પૂરતો સ્પષ્ટ નહોતો. ફરીથી રેકોર્ડ કરો."
                        )
                    )
                }
                return@launch
            }

            enrollmentSamples.add(embedding)
            val nextStep = enrollmentSamples.size
            if (nextStep >= 3) {
                val merged = VoiceprintEngine.mergeEmbeddings(enrollmentSamples)
                val saved = merged != null && securityStore.saveEnrolledVoiceprint(merged)
                val logs = if (saved) {
                    securityStore.appendAuditLog(
                        title = "માલિકનું વૉઇસપ્રિન્ટ નોંધાયું",
                        detail = "૩ અવાજ નમૂના Keystore વડે સુરક્ષિત રીતે સેવ થયા",
                        status = AuditStatus.VERIFIED
                    )
                } else {
                    _uiState.value.auditLogs
                }
                _uiState.update {
                    it.copy(
                        rmsLevel = 0f,
                        isVoiceEnrolled = securityStore.isVoiceEnrolled(),
                        isVoiceGuardEnabled = securityStore.isVoiceGuardEnabled(),
                        auditLogs = logs,
                        enrollment = EnrollmentUiState(
                            isEnrolling = false,
                            currentStep = 3,
                            sampleStatusMessage = if (saved) {
                                "તમારો અવાજ સફળતાપૂર્વક નોંધાઈ ગયો છે!"
                            } else {
                                "વૉઇસપ્રિન્ટ સેવ કરવામાં ભૂલ આવી."
                            }
                        )
                    )
                }
            } else {
                _uiState.update {
                    it.copy(
                        rmsLevel = 0f,
                        enrollment = it.enrollment.copy(
                            currentStep = nextStep,
                            isRecordingSample = false,
                            sampleStatusMessage = "નમૂનો $nextStep/3 સફળતાપૂર્વક લેવાયો!"
                        )
                    )
                }
            }
        }
    }

    fun cancelEnrollment() {
        audioCaptureEngine.requestStop()
        activeVoiceJob?.cancel()
        enrollmentSamples.clear()
        _uiState.update {
            it.copy(rmsLevel = 0f, enrollment = EnrollmentUiState())
        }
    }

    fun testOwnerVoice() {
        if (_uiState.value.isTestingVoice) {
            audioCaptureEngine.requestStop()
            return
        }
        val enrolled = securityStore.getEnrolledVoiceprint() ?: return
        activeVoiceJob?.cancel()
        voiceController.stopSpeaking()

        activeVoiceJob = viewModelScope.launch {
            _uiState.update { it.copy(isTestingVoice = true, lastVoiceTestResult = null) }
            val utterance = audioCaptureEngine.captureUtterance(
                maxDurationMs = 5_000L,
                autoStopOnSilence = true,
                onRmsLevel = { level -> _uiState.update { it.copy(rmsLevel = level) } }
            )
            val probe = utterance?.let { VoiceprintEngine.extractEmbedding(it.pcmSamples) }
            val result = if (probe != null) {
                VoiceprintEngine.verifySpeaker(enrolled, probe, _uiState.value.sensitivity)
            } else {
                VoiceVerificationResult(matched = false, similarity = 0f, confidencePercent = 0)
            }
            _uiState.update {
                it.copy(
                    isTestingVoice = false,
                    rmsLevel = 0f,
                    lastVoiceTestResult = result
                )
            }
        }
    }

    fun deleteVoiceprint() {
        securityStore.clearVoiceprint()
        val logs = securityStore.appendAuditLog(
            title = "વૉઇસપ્રિન્ટ કાઢી નાખ્યું",
            detail = "માલિકનું વૉઇસપ્રિન્ટ સુરક્ષિત સ્ટોરેજમાંથી દૂર થયું",
            status = AuditStatus.SYSTEM
        )
        _uiState.update {
            it.copy(
                isVoiceEnrolled = false,
                isVoiceGuardEnabled = false,
                lastVoiceTestResult = null,
                lastVerificationResult = null,
                auditLogs = logs
            )
        }
    }

    fun setVoiceGuardEnabled(enabled: Boolean) {
        securityStore.setVoiceGuardEnabled(enabled)
        _uiState.update { it.copy(isVoiceGuardEnabled = securityStore.isVoiceGuardEnabled()) }
    }

    fun setSensitivity(sensitivity: VoiceSensitivity) {
        securityStore.setSensitivity(sensitivity)
        _uiState.update { it.copy(sensitivity = sensitivity) }
    }

    fun saveOwnerPin(pin: String): Boolean {
        val ok = securityStore.saveOwnerPin(pin)
        if (ok) {
            val logs = securityStore.appendAuditLog(
                title = "માલિક સુરક્ષા પિન અપડેટ",
                detail = "બેકઅપ સુરક્ષા પિન સુરક્ષિત રીતે સેવ થયો",
                status = AuditStatus.SYSTEM
            )
            _uiState.update { it.copy(hasOwnerPin = true, auditLogs = logs) }
        }
        return ok
    }

    fun verifyPin(pin: String): Boolean = securityStore.verifyOwnerPin(pin)

    fun submitPinForPendingAction(pin: String): Boolean {
        val pending = _uiState.value.pendingPinChallenge ?: return false
        if (!securityStore.verifyOwnerPin(pin)) return false
        _uiState.update { it.copy(pendingPinChallenge = null) }
        executeAuthorizedCommand(
            userMsg = null,
            command = pending.command,
            badge = "OWNER PIN VERIFIED"
        )
        return true
    }

    fun dismissPinChallenge() {
        _uiState.update { it.copy(pendingPinChallenge = null) }
    }

    fun lockScreenDirectly() {
        val outcome = deviceController.execute(
            StructuredCommand(
                transcript = "મેન્યુઅલ લોક",
                action = DeviceActionType.LOCK_SCREEN,
                target = "",
                targetEnglish = "",
                message = "",
                reply = ""
            )
        )
        if (outcome is DeviceActionOutcome.NeedsDeviceAdmin) {
            _uiState.update { it.copy(pendingDeviceAdminPrompt = true) }
        } else if (outcome is DeviceActionOutcome.Executed) {
            val logs = securityStore.appendAuditLog(
                title = "મેન્યુઅલ સિસ્ટમ લોક",
                detail = "માલિક સુરક્ષા કેન્દ્રમાંથી સ્ક્રીન લોક કરવામાં આવી",
                status = AuditStatus.VERIFIED
            )
            _uiState.update { it.copy(auditLogs = logs) }
        }
    }

    fun toggleVoiceOutput() {
        val nextEnabled = !_uiState.value.isVoiceOutputEnabled
        if (!nextEnabled) voiceController.stopSpeaking()
        _uiState.update { it.copy(isVoiceOutputEnabled = nextEnabled) }
    }

    fun replayMessage(text: String) {
        if (text.isBlank()) return
        voiceController.speak(text)
    }

    fun dismissError() {
        _uiState.update { it.copy(errorBanner = null) }
    }

    fun clearConversation() {
        activeGenerationJob?.cancel()
        voiceController.stopSpeaking()
        _uiState.update {
            it.copy(
                messages = emptyList(),
                geminiState = GeminiUiState.Idle,
                voicePhase = VoicePhase.READY,
                partialTranscript = "",
                rmsLevel = 0f,
                errorBanner = null,
                lastVerificationResult = null,
                lastExecutedJsonToast = null
            )
        }
    }

    fun clearAllLocalUserData() {
        activeVoiceJob?.cancel()
        activeGenerationJob?.cancel()
        focusTimerJob?.cancel()
        audioCaptureEngine.requestStop()
        voiceController.stopSpeaking()
        careStore.clearAllUserData()
        securityStore.clearAllSecurityData()
        _uiState.update { current ->
            AssistantScreenState(
                selectedMode = current.selectedMode,
                selectedLanguage = current.selectedLanguage,
                batteryPercent = current.batteryPercent,
                isTtsReady = current.isTtsReady,
                isLanguageTtsSupported = current.isLanguageTtsSupported,
                isSpeechAvailable = current.isSpeechAvailable,
                hasMicPermission = current.hasMicPermission,
                isDeviceAdminActive = current.isDeviceAdminActive
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        activeVoiceJob?.cancel()
        activeGenerationJob?.cancel()
        focusTimerJob?.cancel()
        reminderTickerJob?.cancel()
        audioCaptureEngine.requestStop()
        voiceController.release()
    }
}
