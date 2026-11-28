package com.example.viewmodel

import android.app.Application
import android.content.Intent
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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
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
    val action: DeviceActionType,
    val promptText: String,
    val suggestedReply: String
)

data class AssistantScreenState(
    val messages: List<ChatMessage> = emptyList(),
    val geminiState: GeminiUiState = GeminiUiState.Idle,
    val voicePhase: VoicePhase = VoicePhase.READY,
    val partialTranscript: String = "",
    val rmsLevel: Float = 0f,
    val isVoiceOutputEnabled: Boolean = true,
    val isTtsReady: Boolean = false,
    val isGujaratiTtsSupported: Boolean = true,
    val isSpeechAvailable: Boolean = true,
    val hasMicPermission: Boolean = false,
    val errorBanner: String? = null,
    // Owner voice security & device control state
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
    val pendingDeviceAdminPrompt: Boolean = false
)

class AssistantViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val securityStore = OwnerSecurityStore(appContext)
    private val deviceController = DeviceController(appContext)
    private val audioCaptureEngine = AudioCaptureEngine()

    private val _uiState = MutableStateFlow(AssistantScreenState())
    val uiState: StateFlow<AssistantScreenState> = _uiState.asStateFlow()

    private val commandSchema = Schema.obj(
        properties = mapOf(
            "transcript" to Schema.string(
                description = "Exact transcription of the user's spoken request in Gujarati or English"
            ),
            "action" to Schema.enumeration(
                values = DeviceActionType.entries.map { it.name },
                description = "Classified device action or CHAT_REPLY for general conversation"
            ),
            "replyGujarati" to Schema.string(
                description = "Concise, warm reply in natural Gujarati suitable for spoken voice output, without markdown symbols"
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
                    "You are Vaani (વાણી), a smart Gujarati voice personal assistant that can also operate Android mobile controls. " +
                        "Inspect the user's audio or text command carefully. Classify the intent into one of the allowed action values:\n" +
                        "- LOCK_SCREEN: user asks to lock the phone/screen (e.g. ફોન લોક કરો, સ્ક્રીન લોક કરો, lock phone)\n" +
                        "- FLASHLIGHT_ON / FLASHLIGHT_OFF: turn torch/flashlight on or off (ટોર્ચ ચાલુ/બંધ કરો)\n" +
                        "- VOLUME_UP / VOLUME_DOWN / MUTE_MEDIA: raise, lower, or mute volume (અવાજ વધારો/ઓછો કરો/મ્યૂટ)\n" +
                        "- OPEN_WIFI_SETTINGS / OPEN_BLUETOOTH_SETTINGS / OPEN_SYSTEM_SETTINGS: open Wi-Fi, Bluetooth, or Settings\n" +
                        "- OPEN_CAMERA / OPEN_DIALER / OPEN_ALARM: open Camera, Phone Dialer, or Alarms\n" +
                        "- CHECK_BATTERY: ask about battery percentage or charging\n" +
                        "- CHAT_REPLY: any general question, greeting, story, advice, or conversation.\n" +
                        "Always return clean JSON with transcript, action, and a natural concise Gujarati reply (no markdown asterisks)."
                )
            }
        )
    }

    private var activeVoiceJob: Job? = null
    private var activeGenerationJob: Job? = null
    private var enrollmentSamples = mutableListOf<FloatArray>()

    private val voiceCallbacks = object : VoiceCallbacks {
        override fun onListeningStarted() {}
        override fun onPartialTranscript(text: String) {}
        override fun onFinalTranscript(text: String) {}
        override fun onRmsChanged(normalizedLevel: Float) {}
        override fun onSpeechError(message: String) {}

        override fun onTtsReady(isGujaratiSupported: Boolean) {
            _uiState.update {
                it.copy(
                    isTtsReady = true,
                    isGujaratiTtsSupported = isGujaratiSupported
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
        _uiState.update {
            it.copy(
                isSpeechAvailable = voiceController.isSpeechRecognitionAvailable,
                isVoiceEnrolled = securityStore.isVoiceEnrolled(),
                isVoiceGuardEnabled = securityStore.isVoiceGuardEnabled(),
                sensitivity = securityStore.getSensitivity(),
                isDeviceAdminActive = deviceController.isDeviceAdminActive(),
                hasOwnerPin = securityStore.hasOwnerPin(),
                auditLogs = securityStore.getAuditLogs()
            )
        }
    }

    fun refreshDeviceAdminStatus() {
        val active = deviceController.isDeviceAdminActive()
        _uiState.update { it.copy(isDeviceAdminActive = active) }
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
            VoicePhase.LISTENING -> {
                audioCaptureEngine.requestStop()
            }
            VoicePhase.SPEAKING -> {
                voiceController.stopSpeaking()
                _uiState.update { it.copy(voicePhase = VoicePhase.READY) }
            }
            VoicePhase.THINKING -> {
                activeGenerationJob?.cancel()
                startVoiceCommandCapture()
            }
            VoicePhase.READY -> {
                startVoiceCommandCapture()
            }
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
                onRmsLevel = { level ->
                    _uiState.update { it.copy(rmsLevel = level) }
                }
            )

            if (utterance == null || !VoiceprintEngine.hasEnoughSpeech(utterance.pcmSamples)) {
                _uiState.update {
                    it.copy(
                        voicePhase = VoicePhase.READY,
                        rmsLevel = 0f,
                        errorBanner = "અવાજ સ્પષ્ટ સંભળાયો નહીં. કૃપા કરીને ફરી બોલો."
                    )
                }
                return@launch
            }

            // Perform real acoustic speaker verification if Owner Voice Guard is enabled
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
        activeGenerationJob?.cancel()
        activeGenerationJob = viewModelScope.launch {
            _uiState.update { it.copy(geminiState = GeminiUiState.Loading) }
            try {
                val response = withTimeout(AI_TIMEOUT_MS) {
                    commandModel.generateContent(
                        content {
                            inlineData(wavBytes, "audio/wav")
                            text("Transcribe the spoken command, classify the device action, and provide a concise Gujarati reply.")
                        }
                    )
                }
                val rawJson = response.text ?: throw IllegalStateException("Empty model response")
                val parsed = JSONObject(rawJson)
                val transcript = parsed.optString("transcript").ifBlank { "વૉઇસ કમાન્ડ" }
                val actionName = parsed.optString("action", DeviceActionType.CHAT_REPLY.name)
                val action = runCatching { DeviceActionType.valueOf(actionName) }
                    .getOrDefault(DeviceActionType.CHAT_REPLY)
                val replyGujarati = parsed.optString("replyGujarati")
                    .ifBlank { appContext.getString(R.string.error_empty_response) }

                handleClassifiedCommand(
                    userText = transcript,
                    action = action,
                    replyGujarati = replyGujarati,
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
                        "User typed command or question: \"$prompt\". Classify action and reply concisely in Gujarati."
                    )
                }
                val rawJson = response.text ?: throw IllegalStateException("Empty model response")
                val parsed = JSONObject(rawJson)
                val actionName = parsed.optString("action", DeviceActionType.CHAT_REPLY.name)
                val action = runCatching { DeviceActionType.valueOf(actionName) }
                    .getOrDefault(DeviceActionType.CHAT_REPLY)
                val replyGujarati = parsed.optString("replyGujarati")
                    .ifBlank { appContext.getString(R.string.error_empty_response) }

                handleClassifiedCommand(
                    userText = prompt,
                    action = action,
                    replyGujarati = replyGujarati,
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

    private fun handleClassifiedCommand(
        userText: String,
        action: DeviceActionType,
        replyGujarati: String,
        verificationResult: VoiceVerificationResult?,
        isVoiceInput: Boolean
    ) {
        val guardActive = _uiState.value.isVoiceGuardEnabled
        val voiceBadge = verificationResult?.let {
            if (it.matched) "માલિક ચકાસાયેલ • ${it.confidencePercent}%"
            else "અવાજ મેચ ન થયો • ${it.confidencePercent}%"
        }

        val userMsg = ChatMessage(
            isUser = true,
            text = userText,
            badgeText = voiceBadge
        )

        // Security gate for protected mobile operations & system lock
        if (action.isSystemControl && guardActive) {
            if (isVoiceInput && verificationResult?.matched != true) {
                val blockedReply =
                    "માફ કરશો, તમારો અવાજ માલિક સાથે મેચ થયો નથી (${verificationResult?.confidencePercent ?: 0}%). સુરક્ષા માટે આ સિસ્ટમ કમાન્ડ અટકાવવામાં આવ્યો છે."
                val blockedMsg = ChatMessage(
                    isUser = false,
                    text = blockedReply,
                    badgeText = "સુરક્ષા બ્લોક",
                    isBlocked = true
                )
                val logs = securityStore.appendAuditLog(
                    title = "અજાણ્યો અવાજ બ્લોક (${action.name})",
                    detail = "મેચ સ્કોર: ${verificationResult?.confidencePercent ?: 0}% • કમાન્ડ: $userText",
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

            // If user typed a system command while Voice Guard is ON, challenge with Owner PIN if set, or require voice
            if (!isVoiceInput) {
                if (_uiState.value.hasOwnerPin) {
                    _uiState.update {
                        it.copy(
                            messages = it.messages + userMsg,
                            voicePhase = VoicePhase.READY,
                            geminiState = GeminiUiState.Idle,
                            pendingPinChallenge = PendingProtectedAction(
                                action = action,
                                promptText = userText,
                                suggestedReply = replyGujarati
                            )
                        )
                    }
                    return
                } else {
                    val voiceRequiredReply =
                        "માલિક વૉઇસ ગાર્ડ સક્રિય છે. ફોન ઓપરેટ કે લોક કરવા માટે કૃપા કરીને માઇક બટન દબાવીને તમારા અવાજમાં કમાન્ડ આપો અથવા સુરક્ષા ટેબમાં પિન સેટ કરો."
                    val msg = ChatMessage(
                        isUser = false,
                        text = voiceRequiredReply,
                        badgeText = "અવાજ ચકાસણી જરૂરી",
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

        // Execute device operation (or general chat reply)
        executeAuthorizedAction(
            userMsg = userMsg,
            action = action,
            replyGujarati = replyGujarati,
            badge = if (action.isSystemControl) {
                if (guardActive) "માલિક અધિકૃત" else "સિસ્ટમ કમાન્ડ"
            } else {
                null
            }
        )
    }

    private fun executeAuthorizedAction(
        userMsg: ChatMessage?,
        action: DeviceActionType,
        replyGujarati: String,
        badge: String?
    ) {
        val outcome = deviceController.execute(action)
        var needAdminPrompt = false
        val finalReply = when (outcome) {
            is DeviceActionOutcome.Executed -> outcome.gujaratiNote ?: replyGujarati
            DeviceActionOutcome.NeedsDeviceAdmin -> {
                needAdminPrompt = true
                "ફોનની સ્ક્રીન લોક કરવા માટે Android Device Admin પરવાનગી ચાલુ કરવી જરૂરી છે. નીચેના બટનથી એક્ટિવેટ કરો."
            }
            is DeviceActionOutcome.Failed -> outcome.reasonGujarati
        }

        val logs = if (action != DeviceActionType.CHAT_REPLY) {
            securityStore.appendAuditLog(
                title = "કમાન્ડ: ${action.name}",
                detail = finalReply,
                status = if (outcome is DeviceActionOutcome.Executed) AuditStatus.VERIFIED else AuditStatus.SYSTEM
            )
        } else {
            _uiState.value.auditLogs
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
                pendingDeviceAdminPrompt = needAdminPrompt,
                isDeviceAdminActive = deviceController.isDeviceAdminActive()
            )
        }

        if (_uiState.value.isVoiceOutputEnabled && action != DeviceActionType.LOCK_SCREEN) {
            voiceController.speak(finalReply)
        }
    }

    // --- Owner Enrollment & Voice Testing ---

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
                onRmsLevel = { level ->
                    _uiState.update { it.copy(rmsLevel = level) }
                }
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
            it.copy(
                rmsLevel = 0f,
                enrollment = EnrollmentUiState()
            )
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
        _uiState.update {
            it.copy(isVoiceGuardEnabled = securityStore.isVoiceGuardEnabled())
        }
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
            _uiState.update {
                it.copy(
                    hasOwnerPin = true,
                    auditLogs = logs
                )
            }
        }
        return ok
    }

    fun verifyPin(pin: String): Boolean = securityStore.verifyOwnerPin(pin)

    fun submitPinForPendingAction(pin: String): Boolean {
        val pending = _uiState.value.pendingPinChallenge ?: return false
        if (!securityStore.verifyOwnerPin(pin)) {
            return false
        }
        _uiState.update { it.copy(pendingPinChallenge = null) }
        executeAuthorizedAction(
            userMsg = null,
            action = pending.action,
            replyGujarati = pending.suggestedReply,
            badge = "માલિક પિન ચકાસાયેલ"
        )
        return true
    }

    fun dismissPinChallenge() {
        _uiState.update { it.copy(pendingPinChallenge = null) }
    }

    fun lockScreenDirectly() {
        val outcome = deviceController.execute(DeviceActionType.LOCK_SCREEN)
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
        if (!nextEnabled) {
            voiceController.stopSpeaking()
        }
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
                lastVerificationResult = null
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        activeVoiceJob?.cancel()
        activeGenerationJob?.cancel()
        audioCaptureEngine.requestStop()
        voiceController.release()
    }
}
