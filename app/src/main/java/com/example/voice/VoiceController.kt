package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import java.util.Locale
import java.util.UUID

private const val TAG = "VoiceController"

enum class AssistantLanguage(
    val code: String,
    val flag: String,
    val shortLabel: String,
    val fullLabel: String,
    val ttsLanguage: String,
    val ttsRegion: String,
    val userLabel: String
) {
    GUJARATI("gu-IN", "🇮🇳", "ગુજરાતી", "ગુજરાતી (gu-IN)", "gu", "IN", "તમે કહ્યું…"),
    HINDI("hi-IN", "🇮🇳", "हिन्दी", "हिन्दी (hi-IN)", "hi", "IN", "आपने कहा…"),
    ENGLISH_IN("en-IN", "🇮🇳", "English (IN)", "English (en-IN)", "en", "IN", "You said…"),
    ENGLISH_US("en-US", "🇺🇸", "English (US)", "English (en-US)", "en", "US", "You said…"),
    MARATHI("mr-IN", "🇮🇳", "मराठी", "मराठी (mr-IN)", "mr", "IN", "तुम्ही म्हणालात…"),
    TAMIL("ta-IN", "🇮🇳", "தமிழ்", "தமிழ் (ta-IN)", "ta", "IN", "நீங்கள் சொன்னது…"),
    TELUGU("te-IN", "🇮🇳", "తెలుగు", "తెలుగు (te-IN)", "te", "IN", "మీరు చెప్పింది…"),
    BENGALI("bn-IN", "🇮🇳", "বাংলা", "বাংলা (bn-IN)", "bn", "IN", "আপনি বলেছেন…"),
    SPANISH("es-ES", "🇪🇸", "Español", "Español (es-ES)", "es", "ES", "Dijiste…"),
    FRENCH("fr-FR", "🇫🇷", "Français", "Français (fr-FR)", "fr", "FR", "Vous avez dit…"),
    GERMAN("de-DE", "🇩🇪", "Deutsch", "Deutsch (de-DE)", "de", "DE", "Sie sagten…"),
    ARABIC("ar-SA", "🇸🇦", "العربية", "العربية (ar-SA)", "ar", "SA", "قلت…"),
    JAPANESE("ja-JP", "🇯🇵", "日本語", "日本語 (ja-JP)", "ja", "JP", "あなたの発言…"),
    KOREAN("ko-KR", "🇰🇷", "한국어", "한국어 (ko-KR)", "ko", "KR", "말씀하신 내용…"),
    PORTUGUESE("pt-BR", "🇧🇷", "Português", "Português (pt-BR)", "pt", "BR", "Você disse…"),
    ITALIAN("it-IT", "🇮🇹", "Italiano", "Italiano (it-IT)", "it", "IT", "Hai detto…");

    fun toLocale(): Locale = Locale.Builder()
        .setLanguage(ttsLanguage)
        .setRegion(ttsRegion)
        .build()

    companion object {
        fun fromCode(code: String?): AssistantLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: GUJARATI
    }
}

interface VoiceCallbacks {
    fun onListeningStarted()
    fun onPartialTranscript(text: String)
    fun onFinalTranscript(text: String)
    fun onRmsChanged(normalizedLevel: Float)
    fun onSpeechError(message: String)
    fun onTtsReady(isLanguageSupported: Boolean)
    fun onSpeakingStateChanged(isSpeaking: Boolean)
}

class VoiceController(
    private val context: Context,
    private val callbacks: VoiceCallbacks
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var isTtsInitialized = false
    private var currentLanguage: AssistantLanguage = AssistantLanguage.GUJARATI
    private var currentSpeechRate: Float = 1.0f

    val isSpeechRecognitionAvailable: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(context)

    init {
        initTextToSpeech()
    }

    fun setLanguage(language: AssistantLanguage) {
        currentLanguage = language
        if (isTtsInitialized) {
            mainHandler.post {
                val langResult = tts?.setLanguage(language.toLocale())
                    ?: TextToSpeech.LANG_NOT_SUPPORTED
                val supported = langResult != TextToSpeech.LANG_MISSING_DATA &&
                    langResult != TextToSpeech.LANG_NOT_SUPPORTED
                callbacks.onTtsReady(supported)
            }
        }
    }

    fun setSpeechRate(rate: Float) {
        currentSpeechRate = rate.coerceIn(0.6f, 1.5f)
        if (isTtsInitialized) {
            mainHandler.post {
                tts?.setSpeechRate(currentSpeechRate)
            }
        }
    }

    private fun initTextToSpeech() {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val langResult = tts?.setLanguage(currentLanguage.toLocale())
                    ?: TextToSpeech.LANG_NOT_SUPPORTED
                val supported = langResult != TextToSpeech.LANG_MISSING_DATA &&
                    langResult != TextToSpeech.LANG_NOT_SUPPORTED

                if (!supported) {
                    Log.w(TAG, "TTS voice for ${currentLanguage.code} not fully supported (code=$langResult).")
                }

                tts?.setSpeechRate(currentSpeechRate)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        mainHandler.post { callbacks.onSpeakingStateChanged(true) }
                    }

                    override fun onDone(utteranceId: String?) {
                        mainHandler.post { callbacks.onSpeakingStateChanged(false) }
                    }

                    @Deprecated("Deprecated in API 21")
                    override fun onError(utteranceId: String?) {
                        mainHandler.post { callbacks.onSpeakingStateChanged(false) }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        Log.e(TAG, "TTS utterance error: $errorCode")
                        mainHandler.post { callbacks.onSpeakingStateChanged(false) }
                    }
                })
                isTtsInitialized = true
                mainHandler.post { callbacks.onTtsReady(supported) }
            } else {
                Log.e(TAG, "TextToSpeech initialization failed with status=$status")
                isTtsInitialized = false
                mainHandler.post { callbacks.onTtsReady(false) }
            }
        }
    }

    fun startListening() {
        mainHandler.post {
            if (!isSpeechRecognitionAvailable) {
                callbacks.onSpeechError("આ ડિવાઇસ પર સ્પીચ રેકગ્નિશન ઉપલબ્ધ નથી.")
                return@post
            }

            stopSpeaking()
            ensureSpeechRecognizer()

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, currentLanguage.code)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, currentLanguage.code)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            }

            try {
                speechRecognizer?.startListening(intent)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to start listening", e)
                callbacks.onSpeechError("માઇક શરૂ કરવામાં ભૂલ આવી. ફરી પ્રયત્ન કરો.")
            }
        }
    }

    fun stopListening() {
        mainHandler.post {
            try {
                speechRecognizer?.stopListening()
            } catch (e: Exception) {
                Log.w(TAG, "stopListening ignored", e)
            }
        }
    }

    fun speak(text: String) {
        if (!isTtsInitialized || text.isBlank()) return
        mainHandler.post {
            val cleanText = text
                .replace("*", "")
                .replace("#", "")
                .replace("`", "")
                .trim()
            tts?.setSpeechRate(currentSpeechRate)
            val utteranceId = UUID.randomUUID().toString()
            tts?.speak(cleanText, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        }
    }

    fun stopSpeaking() {
        mainHandler.post {
            try {
                tts?.stop()
                callbacks.onSpeakingStateChanged(false)
            } catch (e: Exception) {
                Log.w(TAG, "stopSpeaking ignored", e)
            }
        }
    }

    private fun ensureSpeechRecognizer() {
        if (speechRecognizer != null) return
        speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    callbacks.onListeningStarted()
                }

                override fun onBeginningOfSpeech() {}

                override fun onRmsChanged(rmsdB: Float) {
                    val normalized = ((rmsdB + 2f) / 12f).coerceIn(0f, 1f)
                    callbacks.onRmsChanged(normalized)
                }

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {
                    callbacks.onRmsChanged(0f)
                }

                override fun onPartialResults(partialResults: Bundle?) {
                    val matches = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val partial = matches?.firstOrNull().orEmpty()
                    if (partial.isNotBlank()) {
                        callbacks.onPartialTranscript(partial)
                    }
                }

                override fun onResults(results: Bundle?) {
                    callbacks.onRmsChanged(0f)
                    val matches = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val spokenText = matches?.firstOrNull()?.trim().orEmpty()
                    if (spokenText.isNotEmpty()) {
                        callbacks.onFinalTranscript(spokenText)
                    } else {
                        callbacks.onSpeechError("કોઈ અવાજ સમજાયો નહીં. ફરીથી પ્રયત્ન કરો.")
                    }
                }

                override fun onError(error: Int) {
                    callbacks.onRmsChanged(0f)
                    val message = when (error) {
                        SpeechRecognizer.ERROR_AUDIO -> "ઓડિયો રેકોર્ડિંગમાં ભૂલ આવી."
                        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                            "માઇક્રોફોનની પરવાનગી આપો."
                        SpeechRecognizer.ERROR_NETWORK,
                        SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                            "ઇન્ટરનેટ કનેક્શન તપાસો અને ફરી પ્રયત્ન કરો."
                        SpeechRecognizer.ERROR_NO_MATCH,
                        SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                            "કંઈ સંભળાયું નહીં. ફરીથી પ્રયત્ન કરો…"
                        else -> "ફરીથી પ્રયત્ન કરો…"
                    }
                    callbacks.onSpeechError(message)
                }

                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
        }
    }

    fun release() {
        mainHandler.post {
            try {
                speechRecognizer?.destroy()
                speechRecognizer = null
            } catch (e: Exception) {
                Log.w(TAG, "Error destroying SpeechRecognizer", e)
            }
            try {
                tts?.stop()
                tts?.shutdown()
                tts = null
            } catch (e: Exception) {
                Log.w(TAG, "Error shutting down TTS", e)
            }
        }
    }
}
