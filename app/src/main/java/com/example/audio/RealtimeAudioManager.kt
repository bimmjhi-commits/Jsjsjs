package com.example.audio

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.os.Build
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

object RealtimeAudioManager {
    private const val SAMPLE_RATE = 44100

    var hasMicPermission by mutableStateOf(false)
    var isRunning by mutableStateOf(false)
        private set

    var currentEffect by mutableStateOf(VoiceEffectsPreset.ALL.first())
        private set

    var pitchMultiplier by mutableFloatStateOf(1.0f)
    var speedMultiplier by mutableFloatStateOf(1.0f)
    var echoLevel by mutableFloatStateOf(0.0f)
    var reverbLevel by mutableFloatStateOf(0.0f)
    var volumeLevel by mutableFloatStateOf(1.0f)
    var noiseGateThreshold by mutableFloatStateOf(0.015f)
    var echoCancellationEnabled by mutableStateOf(true)
    var liveMonitoringEnabled by mutableStateOf(true)

    // Hold mode vs Toggle mode
    var micModeToggle by mutableStateOf(false) // false = Hold to Talk, true = Toggle Mute/Unmute
    var isTalkPressed by mutableStateOf(false)
    var isToggleUnmuted by mutableStateOf(true)

    // Diagnostics & feedback
    var amplitude by mutableFloatStateOf(0f)
        private set
    var isNoiseGateClosed by mutableStateOf(false)
        private set
    var isHeadsetConnected by mutableStateOf(false)
        private set
    var isOverlayRunning by mutableStateOf(false)
    var engineErrorMessage by mutableStateOf<String?>(null)

    // Recording & playback state
    var isRecording by mutableStateOf(false)
        private set
    var recordingDurationMs by mutableLongStateOf(0L)
        private set
    var lastRecordedFile by mutableStateOf<File?>(null)
        private set
    var isPlayingRecording by mutableStateOf(false)
        private set

    val isLiveAudioActive: Boolean
        get() = if (micModeToggle) isToggleUnmuted else isTalkPressed

    private val dspProcessor = VoiceDspProcessor(SAMPLE_RATE)
    private var audioJob: Job? = null
    private var playbackJob: Job? = null

    private val recordingLock = Any()
    private var recordingStream: ByteArrayOutputStream? = null
    private var recordingStartTimeMs = 0L

    private var deviceCallback: AudioDeviceCallback? = null
    private var registeredAudioManager: AudioManager? = null

    private val stateListeners = mutableSetOf<() -> Unit>()

    fun addStateListener(listener: () -> Unit) {
        synchronized(stateListeners) { stateListeners.add(listener) }
    }

    fun removeStateListener(listener: () -> Unit) {
        synchronized(stateListeners) { stateListeners.remove(listener) }
    }

    private fun notifyListeners() {
        synchronized(stateListeners) {
            stateListeners.forEach { it.invoke() }
        }
    }

    fun refreshPermissionState(context: Context): Boolean {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        hasMicPermission = granted
        notifyListeners()
        return granted
    }

    fun applyEffect(effect: VoiceEffect) {
        currentEffect = effect
        pitchMultiplier = effect.pitch
        echoLevel = effect.echo
        reverbLevel = effect.reverb
        notifyListeners()
    }

    fun toggleMuteInToggleMode() {
        isToggleUnmuted = !isToggleUnmuted
        notifyListeners()
    }

    fun setHoldTalk(pressed: Boolean) {
        isTalkPressed = pressed
        notifyListeners()
    }

    fun setEchoCancellation(enabled: Boolean, context: Context) {
        echoCancellationEnabled = enabled
        if (isRunning) {
            restartStreaming(context)
        } else {
            notifyListeners()
        }
    }

    fun registerHeadsetMonitor(context: Context) {
        if (deviceCallback != null) return
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        registeredAudioManager = am
        updateHeadsetState(am)

        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                updateHeadsetState(am)
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                updateHeadsetState(am)
            }
        }
        deviceCallback = callback
        am.registerAudioDeviceCallback(callback, null)
    }

    fun unregisterHeadsetMonitor() {
        val cb = deviceCallback ?: return
        registeredAudioManager?.unregisterAudioDeviceCallback(cb)
        deviceCallback = null
        registeredAudioManager = null
    }

    private fun updateHeadsetState(am: AudioManager) {
        val outputs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        val connected = outputs.any { dev ->
            dev.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                dev.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                dev.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                dev.type == AudioDeviceInfo.TYPE_USB_HEADSET ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    (dev.type == AudioDeviceInfo.TYPE_BLE_HEADSET || dev.type == AudioDeviceInfo.TYPE_BLE_SPEAKER))
        }
        isHeadsetConnected = connected
        notifyListeners()
    }

    fun startStreaming(context: Context) {
        if (!refreshPermissionState(context)) {
            engineErrorMessage = "Izin mikrofon (RECORD_AUDIO) ditolak. Aktifkan izin mic untuk mulai."
            notifyListeners()
            return
        }
        if (isRunning) return

        engineErrorMessage = null
        dspProcessor.reset()
        isRunning = true
        notifyListeners()

        audioJob = CoroutineScope(Dispatchers.IO).launch {
            val channelConfig = AudioFormat.CHANNEL_IN_MONO
            val audioFormat = AudioFormat.ENCODING_PCM_16BIT
            val minBufferSize = AudioRecord.getMinBufferSize(SAMPLE_RATE, channelConfig, audioFormat)
            val bufferBytes = maxOf(minBufferSize, 2048)
            val frameShorts = bufferBytes / 2

            var recorder: AudioRecord? = null
            var track: AudioTrack? = null
            var aec: AcousticEchoCanceler? = null

            try {
                val audioSource = if (echoCancellationEnabled) {
                    MediaRecorder.AudioSource.VOICE_COMMUNICATION
                } else {
                    MediaRecorder.AudioSource.MIC
                }

                recorder = AudioRecord(
                    audioSource,
                    SAMPLE_RATE,
                    channelConfig,
                    audioFormat,
                    bufferBytes * 2
                )

                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    // Fallback to standard MIC source if VOICE_COMMUNICATION is unsupported
                    recorder.release()
                    recorder = AudioRecord(
                        MediaRecorder.AudioSource.MIC,
                        SAMPLE_RATE,
                        channelConfig,
                        audioFormat,
                        bufferBytes * 2
                    )
                }

                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    engineErrorMessage = "Gagal membuka hardware mikrofon. Pastikan tidak dipakai aplikasi lain."
                    return@launch
                }

                if (echoCancellationEnabled && AcousticEchoCanceler.isAvailable()) {
                    aec = AcousticEchoCanceler.create(recorder.audioSessionId)?.apply {
                        enabled = true
                    }
                }

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(audioFormat)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferBytes * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                recorder.startRecording()
                track.play()

                val inputBuffer = ShortArray(frameShorts)
                val outputBuffer = ShortArray(frameShorts)
                val silentBuffer = ShortArray(frameShorts)
                val recordByteScratch = ByteArray(frameShorts * 2)
                var wasOutputActive = false

                while (isRunning && isActive) {
                    val readCount = recorder.read(inputBuffer, 0, frameShorts)
                    if (readCount <= 0) continue

                    // Compute input RMS for visualizer
                    var sumSq = 0.0
                    for (i in 0 until readCount) {
                        val s = inputBuffer[i].toDouble()
                        sumSq += s * s
                    }
                    val rms = sqrt(sumSq / readCount).toFloat() / 32768f

                    val micOutputEnabled = if (micModeToggle) {
                        isToggleUnmuted
                    } else {
                        isTalkPressed || isRecording
                    }

                    if (!micOutputEnabled) {
                        if (wasOutputActive) {
                            dspProcessor.muteFlush()
                            wasOutputActive = false
                        }
                        amplitude = 0f
                        isNoiseGateClosed = true
                        // Disconnect output completely (gain = 0)
                        track.write(silentBuffer, 0, readCount)
                        if (isRecording) {
                            synchronized(recordingLock) {
                                recordingStream?.let { stream ->
                                    val silenceBytes = ByteArray(readCount * 2)
                                    stream.write(silenceBytes)
                                    recordingDurationMs = System.currentTimeMillis() - recordingStartTimeMs
                                }
                            }
                        }
                        continue
                    }
                    wasOutputActive = true

                    amplitude = (rms * 3.2f).coerceIn(0f, 1f)

                    dspProcessor.processBlock(
                        input = inputBuffer,
                        length = readCount,
                        output = outputBuffer,
                        effect = currentEffect,
                        pitchRatio = pitchMultiplier,
                        speedRatio = speedMultiplier,
                        echoAmount = echoLevel,
                        reverbAmount = reverbLevel,
                        noiseGateThreshold = noiseGateThreshold,
                        outputVolume = volumeLevel
                    )
                    isNoiseGateClosed = dspProcessor.isNoiseGateActive

                    if (liveMonitoringEnabled) {
                        track.write(outputBuffer, 0, readCount)
                    } else {
                        track.write(silentBuffer, 0, readCount)
                    }

                    if (isRecording) {
                        for (i in 0 until readCount) {
                            val v = outputBuffer[i].toInt()
                            recordByteScratch[i * 2] = (v and 0xFF).toByte()
                            recordByteScratch[i * 2 + 1] = ((v ushr 8) and 0xFF).toByte()
                        }
                        synchronized(recordingLock) {
                            recordingStream?.write(recordByteScratch, 0, readCount * 2)
                            recordingDurationMs = System.currentTimeMillis() - recordingStartTimeMs
                        }
                    }
                }
            } catch (e: SecurityException) {
                hasMicPermission = false
                engineErrorMessage = "Izin mikrofon dicabut atau ditolak."
            } catch (e: Exception) {
                engineErrorMessage = "Error audio engine: ${e.localizedMessage ?: "Tidak diketahui"}"
            } finally {
                isRunning = false
                amplitude = 0f
                notifyListeners()
                try {
                    aec?.release()
                } catch (_: Exception) {}
                try {
                    recorder?.stop()
                    recorder?.release()
                } catch (_: Exception) {}
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Exception) {}
            }
        }
    }

    fun stopStreaming() {
        isRunning = false
        audioJob?.cancel()
        audioJob = null
        amplitude = 0f
        notifyListeners()
    }

    fun restartStreaming(context: Context) {
        stopStreaming()
        startStreaming(context)
    }

    fun triggerSoundboard(sound: PrankSound) {
        SoundboardPlayer.play(sound) { pcm ->
            if (isRecording) {
                val bytes = ByteArray(pcm.size * 2)
                for (i in pcm.indices) {
                    val v = pcm[i].toInt()
                    bytes[i * 2] = (v and 0xFF).toByte()
                    bytes[i * 2 + 1] = ((v ushr 8) and 0xFF).toByte()
                }
                synchronized(recordingLock) {
                    recordingStream?.write(bytes)
                }
            }
        }
    }

    fun startRecording(context: Context) {
        if (!refreshPermissionState(context)) return
        if (!isRunning) {
            startStreaming(context)
        }
        synchronized(recordingLock) {
            recordingStream = ByteArrayOutputStream()
            recordingStartTimeMs = System.currentTimeMillis()
            recordingDurationMs = 0L
            isRecording = true
        }
        notifyListeners()
    }

    fun stopRecording(context: Context): File? {
        val pcmBytes: ByteArray
        synchronized(recordingLock) {
            isRecording = false
            pcmBytes = recordingStream?.toByteArray() ?: ByteArray(0)
            recordingStream = null
        }
        notifyListeners()

        if (pcmBytes.isEmpty()) return null

        val dir = File(context.cacheDir, "recordings").apply { mkdirs() }
        val outFile = File(dir, "voice_prank_${System.currentTimeMillis()}.wav")
        writeWavFile(outFile, pcmBytes, SAMPLE_RATE)
        lastRecordedFile = outFile
        notifyListeners()
        return outFile
    }

    fun playLastRecording() {
        val file = lastRecordedFile ?: return
        if (!file.exists()) return
        if (isPlayingRecording) {
            stopPlayback()
            return
        }

        isPlayingRecording = true
        playbackJob = CoroutineScope(Dispatchers.IO).launch {
            var track: AudioTrack? = null
            try {
                val allBytes = file.readBytes()
                if (allBytes.size <= 44) return@launch
                val pcmBytes = allBytes.copyOfRange(44, allBytes.size)

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcmBytes.size.coerceAtLeast(4096))
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(pcmBytes, 0, pcmBytes.size)
                track.play()
                val durationMs = (pcmBytes.size.toLong() * 1000L) / (SAMPLE_RATE * 2L) + 120L
                kotlinx.coroutines.delay(durationMs)
            } catch (_: Exception) {
            } finally {
                isPlayingRecording = false
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Exception) {}
            }
        }
    }

    fun stopPlayback() {
        playbackJob?.cancel()
        playbackJob = null
        isPlayingRecording = false
    }

    fun shareRecordingToWhatsApp(context: Context) {
        val file = lastRecordedFile
        if (file == null || !file.exists()) {
            Toast.makeText(context, "Rekam suara dulu sebelum kirim ke WhatsApp!", Toast.LENGTH_SHORT).show()
            return
        }

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )

        val baseIntent = Intent(Intent.ACTION_SEND).apply {
            type = "audio/wav"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val pm = context.packageManager
        val waIntent = Intent(baseIntent).apply { setPackage("com.whatsapp") }
        val waBizIntent = Intent(baseIntent).apply { setPackage("com.whatsapp.w4b") }

        val target = when {
            waIntent.resolveActivity(pm) != null -> waIntent
            waBizIntent.resolveActivity(pm) != null -> waBizIntent
            else -> Intent.createChooser(baseIntent, "Kirim Audio Prank ke WhatsApp").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
        try {
            context.startActivity(target)
        } catch (_: Exception) {
            Toast.makeText(context, "Tidak ada aplikasi penerima audio ditemukan.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun writeWavFile(file: File, pcmData: ByteArray, sampleRate: Int) {
        val channels = 1
        val bitsPerSample = 16
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val dataSize = pcmData.size
        val chunkSize = 36 + dataSize

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(chunkSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM subchunk size
            putShort(1.toShort()) // AudioFormat = PCM
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort((channels * bitsPerSample / 8).toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        FileOutputStream(file).use { fos ->
            fos.write(header)
            fos.write(pcmData)
        }
    }
}
