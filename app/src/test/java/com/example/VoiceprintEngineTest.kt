package com.example

import com.example.security.VoiceSensitivity
import com.example.security.VoiceprintEngine
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

class VoiceprintEngineTest {

    private fun synthesizeVoice(baseFreqHz: Double, harmonicWeight: Double, durationSec: Double = 1.0): ShortArray {
        val sampleCount = (VoiceprintEngine.SAMPLE_RATE * durationSec).toInt()
        return ShortArray(sampleCount) { i ->
            val t = i.toDouble() / VoiceprintEngine.SAMPLE_RATE
            val wave = 0.55 * sin(2.0 * PI * baseFreqHz * t) +
                harmonicWeight * sin(2.0 * PI * baseFreqHz * 2.0 * t) +
                (0.25 * (1.0 - harmonicWeight)) * sin(2.0 * PI * baseFreqHz * 3.0 * t)
            (wave * 14000.0).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    @Test
    fun silenceIsRejectedAsInsufficientSpeech() {
        val silence = ShortArray(VoiceprintEngine.SAMPLE_RATE) { 0 }
        assertFalse(VoiceprintEngine.hasEnoughSpeech(silence))
    }

    @Test
    fun sameSpeakerMatchesAndDifferentSpeakerHasLowerSimilarity() {
        val ownerSample1 = synthesizeVoice(baseFreqHz = 135.0, harmonicWeight = 0.45)
        val ownerSample2 = synthesizeVoice(baseFreqHz = 137.0, harmonicWeight = 0.43)
        val otherSpeaker = synthesizeVoice(baseFreqHz = 265.0, harmonicWeight = 0.10)

        val emb1 = VoiceprintEngine.extractEmbedding(ownerSample1)
        val emb2 = VoiceprintEngine.extractEmbedding(ownerSample2)
        val otherEmb = VoiceprintEngine.extractEmbedding(otherSpeaker)

        assertNotNull(emb1)
        assertNotNull(emb2)
        assertNotNull(otherEmb)

        val ownerMatch = VoiceprintEngine.verifySpeaker(emb1!!, emb2!!, VoiceSensitivity.BALANCED)
        val otherMatch = VoiceprintEngine.verifySpeaker(emb1, otherEmb!!, VoiceSensitivity.BALANCED)

        assertTrue("Expected owner voice match, got ${ownerMatch.confidencePercent}%", ownerMatch.matched)
        assertTrue(
            "Expected owner similarity (${ownerMatch.similarity}) > other (${otherMatch.similarity})",
            ownerMatch.similarity > otherMatch.similarity
        )
        assertFalse("Expected different speaker to be rejected", otherMatch.matched)
    }
}
