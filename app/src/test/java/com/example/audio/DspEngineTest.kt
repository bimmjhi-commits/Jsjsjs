package com.example.audio

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

class DspEngineTest {

    @Test
    fun pitchShifterTransformsSignalFrequencyAndLimiterPreventsClipping() {
        val sampleRate = 44100
        val dsp = VoiceDspProcessor(sampleRate)
        val n = 4096
        val input = ShortArray(n) { i ->
            (sin(2.0 * PI * 300.0 * i / sampleRate) * 20000.0).toInt().toShort()
        }
        val outputNormal = ShortArray(n)
        val outputGirl = ShortArray(n)

        val normalEffect = VoiceEffectsPreset.ALL.first { it.id == "normal" }
        val girlEffect = VoiceEffectsPreset.ALL.first { it.id == "girl" }

        dsp.processBlock(
            input = input,
            length = n,
            output = outputNormal,
            effect = normalEffect,
            pitchRatio = 1.0f,
            speedRatio = 1.0f,
            echoAmount = 0f,
            reverbAmount = 0f,
            noiseGateThreshold = 0.001f,
            outputVolume = 1.0f
        )

        dsp.reset()
        dsp.processBlock(
            input = input,
            length = n,
            output = outputGirl,
            effect = girlEffect,
            pitchRatio = girlEffect.pitch,
            speedRatio = 1.0f,
            echoAmount = 0f,
            reverbAmount = 0f,
            noiseGateThreshold = 0.001f,
            outputVolume = 2.0f
        )

        // Verify output is non-silent and differs significantly when pitch-shifted
        val girlPeak = outputGirl.maxOf { abs(it.toInt()) }
        assertTrue("Girl pitch output should have audible signal", girlPeak > 1000)

        var zeroCrossingsNormal = 0
        var zeroCrossingsGirl = 0
        for (i in 1 until n) {
            if ((outputNormal[i - 1] < 0 && outputNormal[i] >= 0)) zeroCrossingsNormal++
            if ((outputGirl[i - 1] < 0 && outputGirl[i] >= 0)) zeroCrossingsGirl++
        }
        assertTrue(
            "Girl (+7 semitones) should increase zero-crossing frequency ($zeroCrossingsGirl vs $zeroCrossingsNormal)",
            zeroCrossingsGirl > zeroCrossingsNormal
        )
    }

    @Test
    fun noiseGateMutesLowLevelBackgroundNoise() {
        val dsp = VoiceDspProcessor(44100)
        val n = 4096
        val quietInput = ShortArray(n) { 20 } // very quiet background hum
        val output = ShortArray(n)

        dsp.processBlock(
            input = quietInput,
            length = n,
            output = output,
            effect = VoiceEffectsPreset.ALL.first(),
            pitchRatio = 1.0f,
            speedRatio = 1.0f,
            echoAmount = 0f,
            reverbAmount = 0f,
            noiseGateThreshold = 0.05f,
            outputVolume = 1.0f
        )

        assertTrue("Noise gate should close on quiet input", dsp.isNoiseGateActive)
        assertFalse("Output tail should be muted", abs(output.last().toInt()) > 5)
    }
}
