package com.example.security

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

enum class VoiceSensitivity(val threshold: Float) {
    FLEXIBLE(0.82f),
    BALANCED(0.88f),
    STRICT(0.93f)
}

data class VoiceVerificationResult(
    val matched: Boolean,
    val similarity: Float,
    val confidencePercent: Int
)

object VoiceprintEngine {
    const val SAMPLE_RATE = 16_000
    private const val FRAME_SIZE = 512
    private const val HOP_SIZE = 256
    private const val MEL_BANDS = 24
    private const val MFCC_COUNT = 16
    private const val MIN_VOICED_FRAMES = 10

    private val hannWindow: FloatArray by lazy {
        FloatArray(FRAME_SIZE) { i ->
            (0.5 - 0.5 * cos(2.0 * PI * i / (FRAME_SIZE - 1))).toFloat()
        }
    }

    private val melFilterBank: Array<FloatArray> by lazy {
        buildMelFilterBank(
            numFilters = MEL_BANDS,
            fftSize = FRAME_SIZE,
            sampleRate = SAMPLE_RATE,
            minFreqHz = 80.0,
            maxFreqHz = 7600.0
        )
    }

    fun hasEnoughSpeech(samples: ShortArray): Boolean {
        if (samples.size < FRAME_SIZE * 4) return false
        val frameRms = computeFrameRms(samples)
        if (frameRms.isEmpty()) return false
        val voicedMask = computeVoicedMask(frameRms)
        return voicedMask.count { it } >= MIN_VOICED_FRAMES
    }

    fun extractEmbedding(samples: ShortArray): FloatArray? {
        if (samples.size < FRAME_SIZE * 4) return null

        val frameRms = computeFrameRms(samples)
        val voicedMask = computeVoicedMask(frameRms)
        val voicedCount = voicedMask.count { it }
        if (voicedCount < MIN_VOICED_FRAMES) return null

        val mfccFrames = ArrayList<FloatArray>(voicedCount)
        val pitches = ArrayList<Float>(voicedCount)
        val centroids = ArrayList<Float>(voicedCount)
        val zcrs = ArrayList<Float>(voicedCount)

        val real = FloatArray(FRAME_SIZE)
        val imag = FloatArray(FRAME_SIZE)
        val mag = FloatArray(FRAME_SIZE / 2 + 1)

        var frameIndex = 0
        var offset = 0
        while (offset + FRAME_SIZE <= samples.size && frameIndex < voicedMask.size) {
            if (voicedMask[frameIndex]) {
                var zeroCrossings = 0
                var prevSign = samples[offset] >= 0
                var frameEnergy = 0f
                for (i in 0 until FRAME_SIZE) {
                    val sampleNorm = samples[offset + i] / 32768f
                    real[i] = sampleNorm * hannWindow[i]
                    imag[i] = 0f
                    frameEnergy += real[i] * real[i]
                    val curSign = samples[offset + i] >= 0
                    if (curSign != prevSign) {
                        zeroCrossings++
                        prevSign = curSign
                    }
                }
                zcrs.add(zeroCrossings.toFloat() / FRAME_SIZE)

                // Normalize frame energy so quiet vs loud mic distance stays consistent
                val rmsScale = sqrt(frameEnergy / FRAME_SIZE).coerceAtLeast(1e-5f)
                for (i in 0 until FRAME_SIZE) {
                    real[i] /= rmsScale
                }

                fftInPlace(real, imag)

                var weightedFreqSum = 0f
                var totalMag = 0f
                for (k in 0..FRAME_SIZE / 2) {
                    val m = sqrt(real[k] * real[k] + imag[k] * imag[k])
                    mag[k] = m
                    val freq = k * SAMPLE_RATE.toFloat() / FRAME_SIZE
                    weightedFreqSum += freq * m
                    totalMag += m
                }
                centroids.add(if (totalMag > 1e-6f) (weightedFreqSum / totalMag) / 4000f else 0f)

                val logMel = FloatArray(MEL_BANDS)
                for (b in 0 until MEL_BANDS) {
                    var energy = 0f
                    val weights = melFilterBank[b]
                    for (k in weights.indices) {
                        energy += mag[k] * mag[k] * weights[k]
                    }
                    logMel[b] = ln(1.0f + energy)
                }

                // DCT-II (skip c0 overall energy, keep c1..c16 vocal tract shape)
                val mfcc = FloatArray(MFCC_COUNT)
                for (c in 1..MFCC_COUNT) {
                    var sum = 0.0
                    for (b in 0 until MEL_BANDS) {
                        sum += logMel[b] * cos(PI * c * (b + 0.5) / MEL_BANDS)
                    }
                    mfcc[c - 1] = sum.toFloat()
                }
                mfccFrames.add(mfcc)

                val f0 = estimatePitchHz(samples, offset)
                if (f0 > 0f) {
                    pitches.add((f0 / 320f).coerceIn(0f, 1.5f))
                }
            }
            offset += HOP_SIZE
            frameIndex++
        }

        if (mfccFrames.size < MIN_VOICED_FRAMES) return null

        val mfccMean = FloatArray(MFCC_COUNT)
        val mfccStd = FloatArray(MFCC_COUNT)
        for (c in 0 until MFCC_COUNT) {
            var sum = 0f
            for (frame in mfccFrames) sum += frame[c]
            val mean = sum / mfccFrames.size
            var varSum = 0f
            for (frame in mfccFrames) {
                val d = frame[c] - mean
                varSum += d * d
            }
            mfccMean[c] = mean
            mfccStd[c] = sqrt(varSum / mfccFrames.size)
        }
        val normMean = l2Normalize(mfccMean)
        val normStd = l2Normalize(mfccStd)

        val pitchMean = if (pitches.isNotEmpty()) pitches.average().toFloat() else 0.45f
        val pitchStd = if (pitches.size > 1) {
            var v = 0f
            for (p in pitches) {
                val d = p - pitchMean
                v += d * d
            }
            sqrt(v / pitches.size)
        } else {
            0.05f
        }
        val centroidMean = centroids.average().toFloat()
        val zcrMean = zcrs.average().toFloat()

        val dim = MFCC_COUNT * 2 + 4
        val embedding = FloatArray(dim)
        for (c in 0 until MFCC_COUNT) {
            embedding[c] = normMean[c] * 0.65f
            embedding[MFCC_COUNT + c] = normStd[c] * 0.25f
        }
        embedding[MFCC_COUNT * 2] = pitchMean * 0.65f
        embedding[MFCC_COUNT * 2 + 1] = pitchStd * 0.25f
        embedding[MFCC_COUNT * 2 + 2] = centroidMean * 0.45f
        embedding[MFCC_COUNT * 2 + 3] = zcrMean * 0.45f

        return l2Normalize(embedding)
    }

    fun mergeEmbeddings(embeddings: List<FloatArray>): FloatArray? {
        if (embeddings.isEmpty()) return null
        val dim = embeddings.first().size
        val avg = FloatArray(dim)
        for (emb in embeddings) {
            if (emb.size != dim) continue
            for (i in 0 until dim) {
                avg[i] += emb[i]
            }
        }
        return l2Normalize(avg)
    }

    fun verifySpeaker(
        enrolled: FloatArray,
        probe: FloatArray,
        sensitivity: VoiceSensitivity
    ): VoiceVerificationResult {
        if (enrolled.size != probe.size || enrolled.isEmpty()) {
            return VoiceVerificationResult(matched = false, similarity = 0f, confidencePercent = 0)
        }
        var dot = 0f
        for (i in enrolled.indices) {
            dot += enrolled[i] * probe[i]
        }
        val similarity = dot.coerceIn(0f, 1f)
        val percent = (similarity * 100f).toInt().coerceIn(0, 100)
        return VoiceVerificationResult(
            matched = similarity >= sensitivity.threshold,
            similarity = similarity,
            confidencePercent = percent
        )
    }

    private fun computeFrameRms(samples: ShortArray): FloatArray {
        val count = ((samples.size - FRAME_SIZE) / HOP_SIZE) + 1
        if (count <= 0) return FloatArray(0)
        val rms = FloatArray(count)
        var idx = 0
        var offset = 0
        while (offset + FRAME_SIZE <= samples.size && idx < count) {
            var sumSq = 0.0
            for (i in 0 until FRAME_SIZE) {
                val s = samples[offset + i] / 32768.0
                sumSq += s * s
            }
            rms[idx] = sqrt(sumSq / FRAME_SIZE).toFloat()
            idx++
            offset += HOP_SIZE
        }
        return rms
    }

    private fun computeVoicedMask(frameRms: FloatArray): BooleanArray {
        val sorted = frameRms.sortedArray()
        val lowPercentile = sorted[(sorted.size * 0.1f).toInt().coerceIn(0, sorted.lastIndex)]
        val maxEnergy = sorted.lastOrNull() ?: 0f
        val adaptiveNoiseGate = if (lowPercentile < maxEnergy * 0.25f) {
            lowPercentile * 2.0f
        } else {
            0f
        }
        val threshold = max(max(adaptiveNoiseGate, maxEnergy * 0.15f), 0.010f)
        return BooleanArray(frameRms.size) { i -> frameRms[i] >= threshold }
    }

    private fun estimatePitchHz(samples: ShortArray, offset: Int): Float {
        val minLag = SAMPLE_RATE / 380
        val maxLag = min(SAMPLE_RATE / 75, FRAME_SIZE - 1)
        var bestLag = -1
        var bestCorr = 0f

        var zeroLagEnergy = 0f
        for (i in 0 until FRAME_SIZE) {
            val s = samples[offset + i] / 32768f
            zeroLagEnergy += s * s
        }
        if (zeroLagEnergy < 1e-4f) return 0f

        for (lag in minLag..maxLag) {
            var corr = 0f
            val limit = FRAME_SIZE - lag
            for (i in 0 until limit) {
                val a = samples[offset + i] / 32768f
                val b = samples[offset + i + lag] / 32768f
                corr += a * b
            }
            val normCorr = corr / zeroLagEnergy
            if (normCorr > bestCorr) {
                bestCorr = normCorr
                bestLag = lag
            }
        }
        return if (bestLag > 0 && bestCorr > 0.25f) SAMPLE_RATE.toFloat() / bestLag else 0f
    }

    private fun l2Normalize(vec: FloatArray): FloatArray {
        var normSq = 0f
        for (v in vec) normSq += v * v
        val norm = sqrt(normSq)
        if (norm < 1e-8f) return vec
        return FloatArray(vec.size) { i -> vec[i] / norm }
    }

    private fun fftInPlace(real: FloatArray, imag: FloatArray) {
        val n = real.size
        var j = 0
        for (i in 1 until n) {
            var bit = n shr 1
            while (j and bit != 0) {
                j = j xor bit
                bit = bit shr 1
            }
            j = j xor bit
            if (i < j) {
                val tr = real[i]
                real[i] = real[j]
                real[j] = tr
                val ti = imag[i]
                imag[i] = imag[j]
                imag[j] = ti
            }
        }
        var len = 2
        while (len <= n) {
            val ang = -2.0 * PI / len
            val wLenRe = cos(ang).toFloat()
            val wLenIm = sin(ang).toFloat()
            var i = 0
            while (i < n) {
                var wRe = 1f
                var wIm = 0f
                val half = len / 2
                for (k in 0 until half) {
                    val uRe = real[i + k]
                    val uIm = imag[i + k]
                    val idx2 = i + k + half
                    val vRe = real[idx2] * wRe - imag[idx2] * wIm
                    val vIm = real[idx2] * wIm + imag[idx2] * wRe
                    real[i + k] = uRe + vRe
                    imag[i + k] = uIm + vIm
                    real[idx2] = uRe - vRe
                    imag[idx2] = uIm - vIm
                    val nextWRe = wRe * wLenRe - wIm * wLenIm
                    wIm = wRe * wLenIm + wIm * wLenRe
                    wRe = nextWRe
                }
                i += len
            }
            len = len shl 1
        }
    }

    private fun buildMelFilterBank(
        numFilters: Int,
        fftSize: Int,
        sampleRate: Int,
        minFreqHz: Double,
        maxFreqHz: Double
    ): Array<FloatArray> {
        fun hzToMel(hz: Double) = 2595.0 * log10(1.0 + hz / 700.0)
        fun melToHz(mel: Double) = 700.0 * (Math.pow(10.0, mel / 2595.0) - 1.0)

        val minMel = hzToMel(minFreqHz)
        val maxMel = hzToMel(maxFreqHz)
        val melPoints = DoubleArray(numFilters + 2) { i ->
            minMel + (maxMel - minMel) * i / (numFilters + 1)
        }
        val binPoints = IntArray(numFilters + 2) { i ->
            val hz = melToHz(melPoints[i])
            ((fftSize + 1) * hz / sampleRate).toInt().coerceIn(0, fftSize / 2)
        }

        val numBins = fftSize / 2 + 1
        return Array(numFilters) { m ->
            val filter = FloatArray(numBins)
            val left = binPoints[m]
            val center = binPoints[m + 1]
            val right = binPoints[m + 2]
            for (k in left until center) {
                if (center > left) {
                    filter[k] = (k - left).toFloat() / (center - left)
                }
            }
            for (k in center..right) {
                if (right > center) {
                    filter[k] = (right - k).toFloat() / (right - center)
                }
            }
            filter
        }
    }
}
