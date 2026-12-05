package com.example.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh
import kotlin.random.Random

data class VoiceEffect(
    val id: String,
    val name: String,
    val icon: String,
    val semitones: Float,
    val pitch: Float,
    val echo: Float,
    val reverb: Float,
    val robotic: Boolean,
    val alien: Boolean,
    val radio: Boolean,
    val brightenFormant: Boolean,
    val deepBass: Boolean,
    val description: String
)

object VoiceEffectsPreset {
    fun semitonesToRatio(semitones: Float): Float = 2.0.pow(semitones / 12.0).toFloat()

    val ALL = listOf(
        VoiceEffect(
            id = "normal",
            name = "Normal",
            icon = "🎙️",
            semitones = 0f,
            pitch = 1.0f,
            echo = 0.0f,
            reverb = 0.0f,
            robotic = false,
            alien = false,
            radio = false,
            brightenFormant = false,
            deepBass = false,
            description = "Suara asli bersih + limiter"
        ),
        VoiceEffect(
            id = "girl",
            name = "Cewek",
            icon = "👧",
            semitones = 7f,
            pitch = semitonesToRatio(7f), // ~1.498x (+7 semitones)
            echo = 0.08f,
            reverb = 0.12f,
            robotic = false,
            alien = false,
            radio = false,
            brightenFormant = true,
            deepBass = false,
            description = "+7 semitone, formant cerah"
        ),
        VoiceEffect(
            id = "deep",
            name = "Cowok Berat",
            icon = "🧔",
            semitones = -6f,
            pitch = semitonesToRatio(-6f), // ~0.707x (-6 semitones)
            echo = 0.10f,
            reverb = 0.15f,
            robotic = false,
            alien = false,
            radio = false,
            brightenFormant = false,
            deepBass = true,
            description = "-6 semitone, bass tebal"
        ),
        VoiceEffect(
            id = "robot",
            name = "Robot",
            icon = "🤖",
            semitones = 0f,
            pitch = 1.0f,
            echo = 0.25f,
            reverb = 0.18f,
            robotic = true,
            alien = false,
            radio = false,
            brightenFormant = false,
            deepBass = false,
            description = "Ring mod + metallic bitcrush"
        ),
        VoiceEffect(
            id = "ghost",
            name = "Hantu",
            icon = "👻",
            semitones = -4f,
            pitch = semitonesToRatio(-4f), // ~0.794x (-4 semitones)
            echo = 0.65f,
            reverb = 0.78f,
            robotic = false,
            alien = false,
            radio = false,
            brightenFormant = false,
            deepBass = false,
            description = "-4 semitone + reverb & delay"
        ),
        VoiceEffect(
            id = "chipmunk",
            name = "Chipmunk",
            icon = "🐿️",
            semitones = 12f,
            pitch = semitonesToRatio(12f), // 2.0x (+12 semitones)
            echo = 0.0f,
            reverb = 0.05f,
            robotic = false,
            alien = false,
            radio = false,
            brightenFormant = true,
            deepBass = false,
            description = "+12 semitone super tinggi"
        ),
        VoiceEffect(
            id = "alien",
            name = "Alien",
            icon = "👽",
            semitones = 3f,
            pitch = semitonesToRatio(3f), // ~1.189x
            echo = 0.35f,
            reverb = 0.30f,
            robotic = false,
            alien = true,
            radio = false,
            brightenFormant = false,
            deepBass = false,
            description = "Modulasi LFO luar angkasa"
        ),
        VoiceEffect(
            id = "radio",
            name = "Walkie Talkie",
            icon = "📻",
            semitones = 0f,
            pitch = 1.0f,
            echo = 0.05f,
            reverb = 0.05f,
            robotic = false,
            alien = false,
            radio = true,
            brightenFormant = false,
            deepBass = false,
            description = "Band-pass 300Hz-3.4kHz + grit"
        )
    )
}

/**
 * 2nd-order IIR Biquad Filter (Audio EQ Cookbook).
 */
class BiquadFilter {
    enum class Type { HIGH_PASS, LOW_PASS, HIGH_SHELF, LOW_SHELF, PEAKING }

    private var b0 = 1f
    private var b1 = 0f
    private var b2 = 0f
    private var a1 = 0f
    private var a2 = 0f

    private var z1 = 0f
    private var z2 = 0f

    fun configure(type: Type, sampleRate: Float, freqHz: Float, q: Float = 0.707f, gainDb: Float = 0f) {
        val omega = 2.0 * PI * freqHz / sampleRate
        val sinW = sin(omega)
        val cosW = cos(omega)
        val alpha = sinW / (2.0 * q)
        val a = 10.0.pow(gainDb / 40.0)

        var rb0 = 1.0
        var rb1 = 0.0
        var rb2 = 0.0
        var ra0 = 1.0
        var ra1 = 0.0
        var ra2 = 0.0

        when (type) {
            Type.HIGH_PASS -> {
                rb0 = (1.0 + cosW) / 2.0
                rb1 = -(1.0 + cosW)
                rb2 = (1.0 + cosW) / 2.0
                ra0 = 1.0 + alpha
                ra1 = -2.0 * cosW
                ra2 = 1.0 - alpha
            }
            Type.LOW_PASS -> {
                rb0 = (1.0 - cosW) / 2.0
                rb1 = 1.0 - cosW
                rb2 = (1.0 - cosW) / 2.0
                ra0 = 1.0 + alpha
                ra1 = -2.0 * cosW
                ra2 = 1.0 - alpha
            }
            Type.HIGH_SHELF -> {
                val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                rb0 = a * ((a + 1.0) + (a - 1.0) * cosW + twoSqrtAAlpha)
                rb1 = -2.0 * a * ((a - 1.0) + (a + 1.0) * cosW)
                rb2 = a * ((a + 1.0) + (a - 1.0) * cosW - twoSqrtAAlpha)
                ra0 = (a + 1.0) - (a - 1.0) * cosW + twoSqrtAAlpha
                ra1 = 2.0 * ((a - 1.0) - (a + 1.0) * cosW)
                ra2 = (a + 1.0) - (a - 1.0) * cosW - twoSqrtAAlpha
            }
            Type.LOW_SHELF -> {
                val twoSqrtAAlpha = 2.0 * sqrt(a) * alpha
                rb0 = a * ((a + 1.0) - (a - 1.0) * cosW + twoSqrtAAlpha)
                rb1 = 2.0 * a * ((a - 1.0) - (a + 1.0) * cosW)
                rb2 = a * ((a + 1.0) - (a - 1.0) * cosW - twoSqrtAAlpha)
                ra0 = (a + 1.0) + (a - 1.0) * cosW + twoSqrtAAlpha
                ra1 = -2.0 * ((a - 1.0) + (a + 1.0) * cosW)
                ra2 = (a + 1.0) + (a - 1.0) * cosW - twoSqrtAAlpha
            }
            Type.PEAKING -> {
                rb0 = 1.0 + alpha * a
                rb1 = -2.0 * cosW
                rb2 = 1.0 - alpha * a
                ra0 = 1.0 + alpha / a
                ra1 = -2.0 * cosW
                ra2 = 1.0 - alpha / a
            }
        }

        b0 = (rb0 / ra0).toFloat()
        b1 = (rb1 / ra0).toFloat()
        b2 = (rb2 / ra0).toFloat()
        a1 = (ra1 / ra0).toFloat()
        a2 = (ra2 / ra0).toFloat()
    }

    fun process(input: Float): Float {
        val out = b0 * input + z1
        z1 = b1 * input - a1 * out + z2
        z2 = b2 * input - a2 * out
        return out
    }

    fun reset() {
        z1 = 0f
        z2 = 0f
    }
}

/**
 * Real-time Ring-Buffer + Dual-Tap Hann-Windowed Overlap-Add Pitch Shifter.
 * Shifts frequency of PCM audio in real-time without changing playback duration.
 */
class RingBufferPitchShifter(
    private val windowSize: Int = 2048
) {
    private val bufferSize = windowSize * 2
    private val bufferMask = bufferSize - 1
    private val ringBuffer = FloatArray(bufferSize)
    private var writePos = 0
    private var phase = 0f

    fun process(input: Float, pitchRatio: Float): Float {
        ringBuffer[writePos] = input
        writePos = (writePos + 1) and bufferMask

        if (abs(pitchRatio - 1.0f) < 0.01f) {
            return input
        }

        // Dual 180-degree out-of-phase taps with Hann crossfade (wA + wB = 1.0)
        val phaseA = phase
        val phaseB = (phase + 0.5f).let { if (it >= 1.0f) it - 1.0f else it }

        val delayA = phaseA * windowSize
        val delayB = phaseB * windowSize

        val sampleA = readInterpolated(delayA)
        val sampleB = readInterpolated(delayB)

        val weightA = 0.5f * (1.0f - cos((2.0 * PI * phaseA)).toFloat())
        val weightB = 1.0f - weightA

        val phaseStep = (1.0f - pitchRatio) / windowSize
        phase += phaseStep
        while (phase < 0f) phase += 1.0f
        while (phase >= 1.0f) phase -= 1.0f

        return sampleA * weightA + sampleB * weightB
    }

    private fun readInterpolated(delaySamples: Float): Float {
        val readPos = writePos - 1 - delaySamples
        val idx0 = readPos.toInt().let {
            val m = it and bufferMask
            if (m < 0) m + bufferSize else m
        }
        val idx1 = (idx0 + 1) and bufferMask
        val frac = readPos - kotlin.math.floor(readPos)
        return ringBuffer[idx0] * (1f - frac) + ringBuffer[idx1] * frac
    }

    fun reset() {
        ringBuffer.fill(0f)
        writePos = 0
        phase = 0f
    }
}

/**
 * Real-time Granular Overlap-Add Time-Scale (Speed) Processor.
 * Modulates speech cadence in real-time using local circular grain stepping.
 */
class TimeScaleSpeedProcessor(
    private val grainSize: Int = 1024
) {
    private val bufferSize = 8192
    private val bufferMask = bufferSize - 1
    private val ringBuffer = FloatArray(bufferSize)
    private var writePos = 0
    private var readPosA = 0f
    private var readPosB = 0f
    private var grainPhase = 0

    fun process(input: Float, speedRatio: Float): Float {
        ringBuffer[writePos] = input
        writePos = (writePos + 1) and bufferMask

        if (abs(speedRatio - 1.0f) < 0.02f) {
            readPosA = writePos.toFloat()
            readPosB = writePos.toFloat()
            return input
        }

        val halfGrain = grainSize / 2
        if (grainPhase == 0) {
            // Keep read pointers anchored smoothly near recent audio to prevent runaway drift
            val targetLag = (grainSize * 2).toFloat()
            readPosA = ((writePos - targetLag + bufferSize) % bufferSize)
        } else if (grainPhase == halfGrain) {
            val targetLag = (grainSize * 2).toFloat()
            readPosB = ((writePos - targetLag + bufferSize) % bufferSize)
        }

        val normA = grainPhase.toFloat() / grainSize
        val normB = ((grainPhase + halfGrain) % grainSize).toFloat() / grainSize

        val wA = 0.5f * (1f - cos(2.0 * PI * normA).toFloat())
        val wB = 1f - wA

        val outA = readFrac(readPosA)
        val outB = readFrac(readPosB)

        readPosA = (readPosA + speedRatio) % bufferSize
        readPosB = (readPosB + speedRatio) % bufferSize
        grainPhase = (grainPhase + 1) % grainSize

        return outA * wA + outB * wB
    }

    private fun readFrac(pos: Float): Float {
        val i0 = pos.toInt() and bufferMask
        val i1 = (i0 + 1) and bufferMask
        val frac = pos - pos.toInt()
        return ringBuffer[i0] * (1f - frac) + ringBuffer[i1] * frac
    }

    fun reset() {
        ringBuffer.fill(0f)
        writePos = 0
        readPosA = 0f
        readPosB = 0f
        grainPhase = 0
    }
}

/**
 * Lightweight Schroeder-style Reverb + Delay Line for Ghost / Hall ambiance.
 */
class ReverbAndDelayProcessor(sampleRate: Int) {
    private val delayMax = sampleRate * 2
    private val echoBuffer = FloatArray(delayMax)
    private var echoIdx = 0

    // 4 parallel comb filters for lush reverb
    private val combDelays = intArrayOf(
        (sampleRate * 0.0297f).toInt(),
        (sampleRate * 0.0371f).toInt(),
        (sampleRate * 0.0411f).toInt(),
        (sampleRate * 0.0437f).toInt()
    )
    private val combBuffers = Array(4) { i -> FloatArray(combDelays[i]) }
    private val combIndices = IntArray(4)
    private val combDamp = FloatArray(4)

    fun process(input: Float, echoAmount: Float, reverbAmount: Float, sampleRate: Int): Float {
        var signal = input

        // Schroeder comb reverb
        if (reverbAmount > 0.01f) {
            var revSum = 0f
            val feedback = (0.68f + reverbAmount * 0.22f).coerceAtMost(0.90f)
            for (c in 0 until 4) {
                val buf = combBuffers[c]
                val idx = combIndices[c]
                val delayed = buf[idx]
                combDamp[c] = delayed * 0.72f + combDamp[c] * 0.28f
                buf[idx] = input + combDamp[c] * feedback
                combIndices[c] = (idx + 1) % buf.size
                revSum += delayed
            }
            signal += (revSum * 0.25f) * reverbAmount
        }

        // Long echo delay
        if (echoAmount > 0.01f) {
            val delaySamples = (sampleRate * 0.36f).toInt().coerceIn(1, delayMax - 1)
            val readIdx = (echoIdx - delaySamples + delayMax) % delayMax
            val delayed = echoBuffer[readIdx]
            val out = signal + delayed * echoAmount
            echoBuffer[echoIdx] = (signal + delayed * (echoAmount * 0.55f)).coerceIn(-1.5f, 1.5f)
            echoIdx = (echoIdx + 1) % delayMax
            signal = out
        }

        return signal
    }

    fun reset() {
        echoBuffer.fill(0f)
        echoIdx = 0
        combBuffers.forEach { it.fill(0f) }
        combIndices.fill(0)
        combDamp.fill(0f)
    }
}

/**
 * Smooth Noise Gate + Soft-Knee Dynamics Limiter to prevent feedback & clipping.
 */
class NoiseGateAndLimiter(sampleRate: Float) {
    private var gateEnvelope = 0f
    private var gateGain = 1f
    private val attackCoeff = exp(-1.0 / (0.004 * sampleRate)).toFloat()
    private val releaseCoeff = exp(-1.0 / (0.085 * sampleRate)).toFloat()

    private var compEnvelope = 0f
    private val compAttack = exp(-1.0 / (0.002 * sampleRate)).toFloat()
    private val compRelease = exp(-1.0 / (0.060 * sampleRate)).toFloat()

    var isGateClosed: Boolean = false
        private set

    fun applyNoiseGate(sample: Float, threshold: Float): Float {
        val absVal = abs(sample)
        gateEnvelope = if (absVal > gateEnvelope) {
            attackCoeff * gateEnvelope + (1f - attackCoeff) * absVal
        } else {
            releaseCoeff * gateEnvelope + (1f - releaseCoeff) * absVal
        }

        val targetGain = if (threshold <= 0.001f || gateEnvelope >= threshold) 1f else 0f
        isGateClosed = targetGain == 0f
        gateGain = gateGain * 0.992f + targetGain * 0.008f
        return sample * gateGain
    }

    fun applyLimiter(sample: Float): Float {
        val absVal = abs(sample)
        compEnvelope = if (absVal > compEnvelope) {
            compAttack * compEnvelope + (1f - compAttack) * absVal
        } else {
            compRelease * compEnvelope + (1f - compRelease) * absVal
        }

        val threshold = 0.72f
        val gain = if (compEnvelope > threshold) {
            val over = compEnvelope / threshold
            1.0f / (1.0f + (over - 1.0f) * 0.85f)
        } else {
            1.0f
        }

        // Soft saturation limiter ensures zero harsh digital clipping
        return tanh((sample * gain * 1.1f).toDouble()).toFloat()
    }

    fun reset() {
        gateEnvelope = 0f
        gateGain = 1f
        compEnvelope = 0f
        isGateClosed = false
    }
}

/**
 * Full real-time DSP Chain integrating Gate -> Pitch Shift -> Speed -> Effect Modulators/Filters -> Reverb/Echo -> Limiter.
 */
class VoiceDspProcessor(private val sampleRate: Int = 44100) {
    private val pitchShifter = RingBufferPitchShifter(windowSize = 2048)
    private val speedProcessor = TimeScaleSpeedProcessor(grainSize = 1024)
    private val reverbDelay = ReverbAndDelayProcessor(sampleRate)
    private val gateLimiter = NoiseGateAndLimiter(sampleRate.toFloat())

    private val girlHighPass = BiquadFilter().apply {
        configure(BiquadFilter.Type.HIGH_PASS, sampleRate.toFloat(), 210f, 0.707f)
    }
    private val girlPresence = BiquadFilter().apply {
        configure(BiquadFilter.Type.PEAKING, sampleRate.toFloat(), 1900f, 0.9f, 4.5f)
    }
    private val girlBrightShelf = BiquadFilter().apply {
        configure(BiquadFilter.Type.HIGH_SHELF, sampleRate.toFloat(), 2800f, 0.707f, 6.0f)
    }

    private val deepLowPass = BiquadFilter().apply {
        configure(BiquadFilter.Type.LOW_PASS, sampleRate.toFloat(), 1100f, 0.707f)
    }
    private val deepBassShelf = BiquadFilter().apply {
        configure(BiquadFilter.Type.LOW_SHELF, sampleRate.toFloat(), 170f, 0.707f, 7.5f)
    }

    private val radioHighPass = BiquadFilter().apply {
        configure(BiquadFilter.Type.HIGH_PASS, sampleRate.toFloat(), 300f, 0.9f)
    }
    private val radioLowPass = BiquadFilter().apply {
        configure(BiquadFilter.Type.LOW_PASS, sampleRate.toFloat(), 3400f, 0.9f)
    }

    private val robotCombBuffer = FloatArray((sampleRate * 0.014f).toInt().coerceAtLeast(16))
    private var robotCombIdx = 0
    private var robotPhase = 0.0
    private var alienPhase = 0.0

    val isNoiseGateActive: Boolean
        get() = gateLimiter.isGateClosed

    fun processBlock(
        input: ShortArray,
        length: Int,
        output: ShortArray,
        effect: VoiceEffect,
        pitchRatio: Float,
        speedRatio: Float,
        echoAmount: Float,
        reverbAmount: Float,
        noiseGateThreshold: Float,
        outputVolume: Float
    ) {
        val robotStep = 2.0 * PI * 68.0 / sampleRate // 68 Hz metallic carrier
        val alienStep = 2.0 * PI * 6.5 / sampleRate  // 6.5 Hz LFO sweep

        for (i in 0 until length) {
            // Normalize 16-bit PCM to [-1, 1]
            var sample = input[i] / 32768f

            // 1. Noise Gate
            sample = gateLimiter.applyNoiseGate(sample, noiseGateThreshold)

            // 2. Real-time Ring-Buffer Overlap-Add Pitch Shift
            sample = pitchShifter.process(sample, pitchRatio.coerceIn(0.5f, 2.0f))

            // 3. Real-time Granular Overlap-Add Speed Processor
            sample = speedProcessor.process(sample, speedRatio.coerceIn(0.7f, 1.5f))

            // 4. Formant / EQ shaping
            if (effect.brightenFormant) {
                sample = girlHighPass.process(sample)
                sample = girlPresence.process(sample)
                sample = girlBrightShelf.process(sample)
            }
            if (effect.deepBass) {
                sample = deepBassShelf.process(sample)
                sample = deepLowPass.process(sample)
            }

            // 5. Creative Modulators
            if (effect.robotic) {
                val carrier = sin(robotPhase).toFloat()
                robotPhase += robotStep
                if (robotPhase > 2.0 * PI) robotPhase -= 2.0 * PI
                // Ring modulation + subtle bitcrush + metallic comb feedback
                var robo = sample * (0.45f + 0.55f * carrier)
                val levels = 28f
                robo = kotlin.math.round(robo * levels) / levels
                val combVal = robotCombBuffer[robotCombIdx]
                robotCombBuffer[robotCombIdx] = (robo + combVal * 0.45f).coerceIn(-1f, 1f)
                robotCombIdx = (robotCombIdx + 1) % robotCombBuffer.size
                sample = robo * 0.7f + combVal * 0.45f
            }

            if (effect.alien) {
                val lfo = sin(alienPhase).toFloat()
                alienPhase += alienStep
                if (alienPhase > 2.0 * PI) alienPhase -= 2.0 * PI
                val carrier = sin(alienPhase * 11.0).toFloat()
                sample = sample * (0.65f + 0.35f * lfo) + (sample * carrier * 0.25f)
            }

            if (effect.radio) {
                sample = radioHighPass.process(sample)
                sample = radioLowPass.process(sample)
                sample = tanh((sample * 2.4f).toDouble()).toFloat() * 0.85f
                if (!gateLimiter.isGateClosed && i % 5 == 0) {
                    sample += (Random.nextFloat() * 2f - 1f) * 0.025f
                }
            }

            // 6. Reverb + Echo
            sample = reverbDelay.process(sample, echoAmount, reverbAmount, sampleRate)

            // 7. Volume + Soft-knee Limiter
            sample *= outputVolume
            sample = gateLimiter.applyLimiter(sample)

            output[i] = (sample * 32767f).coerceIn(-32768f, 32767f).toInt().toShort()
        }
    }

    fun muteFlush() {
        reverbDelay.reset()
        gateLimiter.reset()
    }

    fun reset() {
        pitchShifter.reset()
        speedProcessor.reset()
        reverbDelay.reset()
        gateLimiter.reset()
        girlHighPass.reset()
        girlPresence.reset()
        girlBrightShelf.reset()
        deepLowPass.reset()
        deepBassShelf.reset()
        radioHighPass.reset()
        radioLowPass.reset()
        robotCombBuffer.fill(0f)
        robotCombIdx = 0
    }
}
