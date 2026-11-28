package com.example.voice

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import com.example.security.VoiceprintEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.sqrt

private const val TAG = "AudioCaptureEngine"

data class RecordedUtterance(
    val pcmSamples: ShortArray,
    val wavBytes: ByteArray
)

class AudioCaptureEngine {

    private val stopRequested = AtomicBoolean(false)

    fun requestStop() {
        stopRequested.set(true)
    }

    @SuppressLint("MissingPermission")
    suspend fun captureUtterance(
        maxDurationMs: Long = 9_000L,
        autoStopOnSilence: Boolean = true,
        onRmsLevel: (Float) -> Unit
    ): RecordedUtterance? = withContext(Dispatchers.IO) {
        stopRequested.set(false)
        val sampleRate = VoiceprintEngine.SAMPLE_RATE
        val minBufBytes = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBufBytes <= 0) {
            Log.e(TAG, "Invalid AudioRecord buffer size: $minBufBytes")
            return@withContext null
        }

        val bufferSize = maxOf(minBufBytes * 2, 4096)
        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to construct AudioRecord", e)
            return@withContext null
        }

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            Log.e(TAG, "AudioRecord failed to initialize (state=${recorder.state})")
            recorder.release()
            return@withContext null
        }

        val captured = ArrayList<Short>(sampleRate * 4)
        val chunk = ShortArray(1024)
        val startMs = System.currentTimeMillis()
        var speechDetectedAtMs = 0L
        var lastActiveSpeechMs = startMs

        try {
            recorder.startRecording()
            while (isActive && !stopRequested.get()) {
                val now = System.currentTimeMillis()
                if (now - startMs >= maxDurationMs) break

                val readCount = recorder.read(chunk, 0, chunk.size)
                if (readCount > 0) {
                    var sumSq = 0.0
                    for (i in 0 until readCount) {
                        val s = chunk[i]
                        captured.add(s)
                        val norm = s / 32768.0
                        sumSq += norm * norm
                    }
                    val rms = sqrt(sumSq / readCount).toFloat()
                    val visualLevel = (rms * 5.5f).coerceIn(0f, 1f)
                    onRmsLevel(visualLevel)

                    if (rms > 0.025f) {
                        if (speechDetectedAtMs == 0L) speechDetectedAtMs = now
                        lastActiveSpeechMs = now
                    }

                    if (autoStopOnSilence &&
                        speechDetectedAtMs > 0L &&
                        (now - speechDetectedAtMs) > 450L &&
                        (now - lastActiveSpeechMs) > 1_350L
                    ) {
                        break
                    }
                } else if (readCount < 0) {
                    Log.w(TAG, "AudioRecord read error: $readCount")
                    break
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error while recording audio", e)
        } finally {
            onRmsLevel(0f)
            runCatching { recorder.stop() }
            runCatching { recorder.release() }
        }

        if (captured.isEmpty()) return@withContext null
        val pcm = ShortArray(captured.size) { i -> captured[i] }
        val wav = encodeWav(pcm, sampleRate)
        RecordedUtterance(pcmSamples = pcm, wavBytes = wav)
    }

    private fun encodeWav(samples: ShortArray, sampleRate: Int): ByteArray {
        val dataSize = samples.size * 2
        val out = ByteArrayOutputStream(44 + dataSize)
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // AudioFormat = PCM
            putShort(1) // Channels = Mono
            putInt(sampleRate)
            putInt(sampleRate * 2) // ByteRate
            putShort(2) // BlockAlign
            putShort(16) // BitsPerSample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }
        out.write(header.array())
        val pcmBuffer = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (s in samples) {
            pcmBuffer.putShort(s)
        }
        out.write(pcmBuffer.array())
        return out.toByteArray()
    }
}
