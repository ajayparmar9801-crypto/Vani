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

interface VoiceCallbacks {
    fun onListeningStarted()
    fun onPartialTranscript(text: String)
    fun onFinalTranscript(text: String)
    fun onRmsChanged(normalizedLevel: Float)
    fun onSpeechError(message: String)
    fun onTtsReady(isGujaratiSupported: Boolean)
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

    val isSpeechRecognitionAvailable: Boolean
        get() = SpeechRecognizer.isRecognitionAvailable(context)

    init {
        initTextToSpeech()
    }

    private fun initTextToSpeech() {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val gujaratiLocale = Locale.Builder()
                    .setLanguage("gu")
                    .setRegion("IN")
                    .build()
                val langResult = tts?.setLanguage(gujaratiLocale) ?: TextToSpeech.LANG_NOT_SUPPORTED
                val supported = langResult != TextToSpeech.LANG_MISSING_DATA &&
                    langResult != TextToSpeech.LANG_NOT_SUPPORTED

                if (!supported) {
                    Log.w(TAG, "Gujarati TTS voice not fully supported on device (code=$langResult).")
                }

                tts?.setSpeechRate(1.0f)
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
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "gu-IN")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "gu-IN")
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
                    // Normalize typical SpeechRecognizer RMS (-2 dB .. 10 dB) into 0f .. 1f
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
                        SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                            "સ્પીચ રેકગ્નિશન વ્યસ્ત છે. થોડી વાર પછી પ્રયત્ન કરો."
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
