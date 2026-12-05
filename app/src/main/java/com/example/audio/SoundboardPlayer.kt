package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

enum class PrankSound(val id: String, val label: String, val icon: String) {
    LAUGH("laugh", "Tawa", "😂"),
    SIREN("siren", "Sirine", "🚨"),
    WA_NOTIF("wa_notif", "Notif WA", "💬"),
    FART("fart", "Kentut", "💨")
}

object SoundboardPlayer {
    private const val SAMPLE_RATE = 44100

    fun play(sound: PrankSound, onSamplesGenerated: ((ShortArray) -> Unit)? = null) {
        CoroutineScope(Dispatchers.IO).launch {
            val pcm = synthesize(sound)
            onSamplesGenerated?.invoke(pcm)
            playPcm(pcm)
        }
    }

    private fun synthesize(sound: PrankSound): ShortArray {
        return when (sound) {
            PrankSound.LAUGH -> synthLaugh()
            PrankSound.SIREN -> synthSiren()
            PrankSound.WA_NOTIF -> synthWaNotif()
            PrankSound.FART -> synthFart()
        }
    }

    private fun synthLaugh(): ShortArray {
        val durationSec = 1.25f
        val total = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(total)
        val bursts = 5
        val burstLen = total / bursts
        for (i in 0 until total) {
            val local = i % burstLen
            val burstIdx = i / burstLen
            val env = sin(PI * local / burstLen).toFloat().coerceAtLeast(0f)
            val baseFreq = 290f - burstIdx * 18f + 45f * sin(2.0 * PI * 7.0 * local / SAMPLE_RATE).toFloat()
            val t = i.toDouble() / SAMPLE_RATE
            val voice = (sin(2.0 * PI * baseFreq * t) * 0.6 +
                    sin(2.0 * PI * baseFreq * 2.0 * t) * 0.25 +
                    sin(2.0 * PI * baseFreq * 3.0 * t) * 0.15).toFloat()
            val sample = tanh((voice * env * 1.4f).toDouble()).toFloat()
            out[i] = (sample * 24000f).toInt().toShort()
        }
        return out
    }

    private fun synthSiren(): ShortArray {
        val durationSec = 1.4f
        val total = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(total)
        var phase = 0.0
        for (i in 0 until total) {
            val t = i.toDouble() / SAMPLE_RATE
            val sweep = sin(2.0 * PI * 2.1 * t)
            val freq = 780.0 + 360.0 * sweep
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val fade = if (i > total - 2000) (total - i) / 2000f else 1f
            val sig = (sin(phase) * 0.7 + sin(phase * 2.0) * 0.25).toFloat() * fade
            out[i] = (sig * 24000f).toInt().toShort()
        }
        return out
    }

    private fun synthWaNotif(): ShortArray {
        val durationSec = 0.45f
        val total = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(total)
        val split = (SAMPLE_RATE * 0.14f).toInt()
        for (i in 0 until total) {
            val sig = if (i < split) {
                val t = i.toDouble() / SAMPLE_RATE
                val env = exp(-t * 14.0).toFloat()
                sin(2.0 * PI * 1046.5 * t).toFloat() * env
            } else {
                val t = (i - split).toDouble() / SAMPLE_RATE
                val env = exp(-t * 9.0).toFloat()
                (sin(2.0 * PI * 1567.98 * t) * 0.8 + sin(2.0 * PI * 3135.96 * t) * 0.2).toFloat() * env
            }
            out[i] = (sig * 26000f).toInt().toShort()
        }
        return out
    }

    private fun synthFart(): ShortArray {
        val durationSec = 0.75f
        val total = (SAMPLE_RATE * durationSec).toInt()
        val out = ShortArray(total)
        var phase = 0.0
        for (i in 0 until total) {
            val t = i.toDouble() / SAMPLE_RATE
            val env = sin(PI * i / total).toFloat() * (0.7f + 0.3f * sin(2.0 * PI * 28.0 * t).toFloat())
            val freq = 82.0 - 28.0 * (i.toDouble() / total) + 14.0 * sin(2.0 * PI * 19.0 * t)
            phase += (freq / SAMPLE_RATE)
            val saw = (2.0 * (phase - kotlin.math.floor(phase + 0.5))).toFloat()
            val noise = (Random.nextFloat() * 2f - 1f) * 0.22f
            val sig = tanh(((saw * 0.75f + noise) * env * 1.6f).toDouble()).toFloat()
            out[i] = (sig * 25000f).toInt().toShort()
        }
        return out
    }

    private fun playPcm(pcm: ShortArray) {
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(pcm.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        try {
            track.write(pcm, 0, pcm.size)
            track.play()
            val durationMs = (pcm.size * 1000L) / SAMPLE_RATE + 80L
            Thread.sleep(durationMs)
        } catch (_: Exception) {
        } finally {
            try {
                track.stop()
                track.release()
            } catch (_: Exception) {}
        }
    }
}
