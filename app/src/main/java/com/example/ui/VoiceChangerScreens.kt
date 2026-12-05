package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Headset
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Minimize
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.PrankSound
import com.example.audio.RealtimeAudioManager
import com.example.audio.VoiceEffect
import com.example.audio.VoiceEffectsPreset
import com.example.ui.theme.ArchivoBlackFontFamily
import com.example.ui.theme.NeoBlack
import com.example.ui.theme.NeoBlue
import com.example.ui.theme.NeoCream
import com.example.ui.theme.NeoGreen
import com.example.ui.theme.NeoLime
import com.example.ui.theme.NeoNeonGreen
import com.example.ui.theme.NeoOrange
import com.example.ui.theme.NeoPink
import com.example.ui.theme.NeoPurple
import com.example.ui.theme.NeoRed
import com.example.ui.theme.NeoWhite
import com.example.ui.theme.NeoYellow
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.roundToInt
import kotlin.math.sin

private fun effectColor(effectId: String): Color = when (effectId) {
    "girl" -> NeoPink
    "robot" -> NeoBlue
    "ghost" -> NeoPurple
    "chipmunk" -> NeoGreen
    "deep" -> NeoOrange
    "alien" -> NeoLime
    "radio" -> NeoYellow
    else -> NeoWhite
}

@Composable
fun VoiceChangerScreen(
    onRequestMicAndStart: () -> Unit,
    onStopEngine: () -> Unit,
    onToggleSystemOverlay: () -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onShareWhatsApp: () -> Unit,
    onOpenSplitScreenHelp: () -> Unit
) {
    var isInAppFloating by rememberSaveable { mutableStateOf(false) }
    var activeTab by rememberSaveable { mutableIntStateOf(0) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NeoCream)
    ) {
        if (isInAppFloating) {
            BackHandler { isInAppFloating = false }
            FloatingWindowOverlay(
                onCloseFloating = { isInAppFloating = false },
                onStartRecording = onStartRecording,
                onStopRecording = onStopRecording,
                onShareWhatsApp = onShareWhatsApp
            )
        } else {
            Scaffold(
                containerColor = NeoCream,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    NeoBrutalHeaderBar(
                        onOpenKeystore = { activeTab = 3 },
                        onOpenFloating = { isInAppFloating = true }
                    )
                }
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(horizontal = 14.dp)
                        .widthIn(max = 600.dp)
                        .align(Alignment.TopCenter),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Spacer(modifier = Modifier.height(6.dp))

                    RealtimeAudioManager.engineErrorMessage?.let { errMsg ->
                        MicErrorBanner(
                            message = errMsg,
                            onRetry = onRequestMicAndStart
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    HeadsetFeedbackBanner()

                    Spacer(modifier = Modifier.height(6.dp))

                    EngineAndVisualizerCard(
                        onRequestMicAndStart = onRequestMicAndStart,
                        onStopEngine = onStopEngine
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    TalkButtonSection(onRequestMicAndStart = onRequestMicAndStart)

                    Spacer(modifier = Modifier.height(6.dp))

                    QuickRecordAndShareBar(
                        onStartRecording = onStartRecording,
                        onStopRecording = onStopRecording,
                        onShareWhatsApp = onShareWhatsApp
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    NeoTabBar(
                        activeTab = activeTab,
                        onSelectTab = { activeTab = it }
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Box(modifier = Modifier.weight(1f)) {
                        when (activeTab) {
                            0 -> EffectsAndSoundboardTab()
                            1 -> ControlsDspTab()
                            2 -> FloatingAndWhatsAppTab(
                                onOpenInAppFloating = { isInAppFloating = true },
                                onToggleSystemOverlay = onToggleSystemOverlay,
                                onOpenSplitScreenHelp = onOpenSplitScreenHelp,
                                onStartRecording = onStartRecording,
                                onStopRecording = onStopRecording,
                                onShareWhatsApp = onShareWhatsApp
                            )
                            3 -> KeystoreGeneratorTab()
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NeoBrutalHeaderBar(
    onOpenKeystore: () -> Unit,
    onOpenFloating: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(NeoYellow)
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Highlighted title blocks
                    Box(
                        modifier = Modifier
                            .background(NeoPink)
                            .border(2.5.dp, NeoBlack)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "VOICE",
                            fontFamily = ArchivoBlackFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp,
                            color = NeoBlack
                        )
                    }
                    Spacer(modifier = Modifier.width(4.dp))
                    Box(
                        modifier = Modifier
                            .background(NeoBlue)
                            .border(2.5.dp, NeoBlack)
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "CHANGER PRO",
                            fontFamily = ArchivoBlackFontFamily,
                            fontWeight = FontWeight.Black,
                            fontSize = 18.sp,
                            color = NeoBlack,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    NeoPrankBurstBadge()
                    NeoTiltedLabel(
                        text = "100% REAL",
                        backgroundColor = NeoNeonGreen,
                        rotationDegrees = 4f
                    )
                    NeoStarSticker(color = NeoPink, size = 20.dp)
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NeoBrutalButton(
                    onClick = onOpenKeystore,
                    backgroundColor = NeoNeonGreen,
                    borderWidth = 3.dp,
                    shadowOffset = 4.dp,
                    cornerRadius = 4.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("top_keystore_button")
                ) {
                    Icon(
                        Icons.Default.Key,
                        contentDescription = "Keystore Generator",
                        tint = NeoBlack,
                        modifier = Modifier.size(22.dp)
                    )
                }
                NeoBrutalButton(
                    onClick = onOpenFloating,
                    backgroundColor = NeoPink,
                    borderWidth = 3.dp,
                    shadowOffset = 4.dp,
                    cornerRadius = 4.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("in_app_floating_button")
                ) {
                    Icon(
                        Icons.Default.Layers,
                        contentDescription = "Mode Melayang",
                        tint = NeoBlack,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .background(NeoBlack)
        )
    }
}

@Composable
private fun NeoTabBar(activeTab: Int, onSelectTab: (Int) -> Unit) {
    val tabs = listOf(
        Triple("EFEK", 0, NeoPink),
        Triple("DSP", 1, NeoBlue),
        Triple("WA", 2, NeoOrange),
        Triple("KEYSTORE", 3, NeoNeonGreen)
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        tabs.forEach { (label, idx, activeColor) ->
            val selected = activeTab == idx
            val tag = when (idx) {
                0 -> "tab_effects"
                1 -> "tab_controls"
                2 -> "tab_floating_wa"
                else -> "tab_keystore"
            }
            NeoBrutalButton(
                onClick = { onSelectTab(idx) },
                backgroundColor = if (selected) activeColor else NeoWhite,
                borderWidth = 3.dp,
                shadowOffset = if (selected) 2.dp else 4.dp,
                cornerRadius = 4.dp,
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .testTag(tag)
            ) {
                Text(
                    text = label,
                    fontFamily = ArchivoBlackFontFamily,
                    fontWeight = FontWeight.Black,
                    fontSize = 11.sp,
                    color = NeoBlack,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun MicErrorBanner(message: String, onRetry: () -> Unit) {
    NeoBrutalCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("mic_error_banner"),
        backgroundColor = NeoRed,
        borderWidth = 3.dp,
        shadowOffset = 4.dp,
        cornerRadius = 4.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.Warning, contentDescription = null, tint = NeoYellow, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = message,
                    fontFamily = SpaceGroteskFontFamily,
                    color = NeoWhite,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 14.sp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            NeoBrutalButton(
                onClick = onRetry,
                backgroundColor = NeoYellow,
                borderWidth = 2.dp,
                shadowOffset = 2.dp,
                cornerRadius = 4.dp,
                modifier = Modifier.height(34.dp)
            ) {
                Text(
                    "IZINKAN",
                    fontFamily = ArchivoBlackFontFamily,
                    color = NeoBlack,
                    fontSize = 10.sp,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    }
}

@Composable
fun HeadsetFeedbackBanner() {
    val isHeadset = RealtimeAudioManager.isHeadsetConnected
    val monitoring = RealtimeAudioManager.liveMonitoringEnabled
    val showWarning = monitoring && !isHeadset

    val bgColor = if (showWarning) NeoRed else NeoNeonGreen
    val textColor = if (showWarning) NeoWhite else NeoBlack

    NeoBrutalCard(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = bgColor,
        borderWidth = 3.dp,
        shadowOffset = 4.dp,
        cornerRadius = 4.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (showWarning) Icons.Default.Warning else Icons.Default.Headset,
                contentDescription = null,
                tint = textColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (showWarning) {
                    "PAKAI HEADSET / EARPHONE SAAT LIVE MONITORING AGAR TIDAK FEEDBACK!"
                } else if (isHeadset) {
                    "HEADSET TERHUBUNG • AMAN DARI FEEDBACK"
                } else {
                    "LIVE MONITORING OFF • AMAN DARI FEEDBACK"
                },
                fontFamily = SpaceGroteskFontFamily,
                color = textColor,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                lineHeight = 14.sp
            )
        }
    }
}

@Composable
fun EngineAndVisualizerCard(
    onRequestMicAndStart: () -> Unit,
    onStopEngine: () -> Unit
) {
    val isRunning = RealtimeAudioManager.isRunning
    val hasPerm = RealtimeAudioManager.hasMicPermission
    val isToggleMode = RealtimeAudioManager.micModeToggle
    val amp = RealtimeAudioManager.amplitude
    val gateClosed = RealtimeAudioManager.isNoiseGateClosed

    NeoBrutalCard(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = NeoWhite,
        borderWidth = 3.dp,
        shadowOffset = 6.dp,
        cornerRadius = 6.dp
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .background(if (isRunning) NeoGreen else NeoRed)
                            .border(2.dp, NeoBlack)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = when {
                                !hasPerm -> "IZIN MIC DIPERLUKAN"
                                isRunning -> "ENGINE ON • ${RealtimeAudioManager.currentEffect.name.uppercase()}"
                                else -> "STANDBY (TEKAN START)"
                            },
                            fontFamily = ArchivoBlackFontFamily,
                            color = NeoBlack,
                            fontWeight = FontWeight.Black,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isRunning && gateClosed) "NOISE GATE: MUTED" else if (isRunning) "NOISE GATE: TERBUKA" else "MIC BELUM AKTIF",
                            fontFamily = SpaceGroteskFontFamily,
                            color = NeoBlack,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                }

                if (!isRunning) {
                    NeoBrutalButton(
                        onClick = onRequestMicAndStart,
                        backgroundColor = NeoNeonGreen,
                        borderWidth = 3.dp,
                        shadowOffset = 4.dp,
                        cornerRadius = 4.dp,
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("start_engine_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        ) {
                            Icon(Icons.Default.PowerSettingsNew, contentDescription = null, tint = NeoBlack, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("START", fontFamily = ArchivoBlackFontFamily, color = NeoBlack, fontSize = 12.sp)
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (isToggleMode) "TOGGLE" else "HOLD",
                            fontFamily = ArchivoBlackFontFamily,
                            fontSize = 10.sp,
                            color = NeoBlack
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Switch(
                            checked = isToggleMode,
                            onCheckedChange = { RealtimeAudioManager.micModeToggle = it },
                            modifier = Modifier.testTag("mic_mode_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = NeoYellow,
                                checkedTrackColor = NeoPink,
                                checkedBorderColor = NeoBlack,
                                uncheckedThumbColor = NeoWhite,
                                uncheckedTrackColor = NeoCream,
                                uncheckedBorderColor = NeoBlack
                            )
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        NeoBrutalButton(
                            onClick = onStopEngine,
                            backgroundColor = NeoRed,
                            borderWidth = 2.5.dp,
                            shadowOffset = 3.dp,
                            cornerRadius = 4.dp,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("stop_engine_button")
                        ) {
                            Icon(Icons.Default.PowerSettingsNew, contentDescription = "Stop Engine", tint = NeoWhite, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Flat Neobrutalism Bar Visualizer
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .background(NeoCream)
                    .border(2.5.dp, NeoBlack)
                    .padding(horizontal = 4.dp, vertical = 3.dp)
            ) {
                val barCount = 20
                val gap = 3.dp.toPx()
                val totalGap = gap * (barCount - 1)
                val barWidth = ((size.width - totalGap) / barCount).coerceAtLeast(3f)
                val palette = listOf(NeoPink, NeoBlue, NeoGreen, NeoOrange, NeoPurple)

                for (i in 0 until barCount) {
                    val wave = abs(sin(i * 0.65 + amp * 12.0)).toFloat()
                    val normHeight = if (isRunning && RealtimeAudioManager.isLiveAudioActive) {
                        (amp * 0.85f + wave * amp * 0.35f).coerceIn(0.15f, 1.0f)
                    } else {
                        0.15f
                    }
                    val barHeight = size.height * normHeight
                    val topY = size.height - barHeight
                    val x = i * (barWidth + gap)
                    drawRect(
                        color = palette[i % palette.size],
                        topLeft = Offset(x, topY),
                        size = Size(barWidth, barHeight)
                    )
                    drawRect(
                        color = NeoBlack,
                        topLeft = Offset(x, topY),
                        size = Size(barWidth, barHeight),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
fun TalkButtonSection(onRequestMicAndStart: () -> Unit) {
    val isRunning = RealtimeAudioManager.isRunning
    val isToggle = RealtimeAudioManager.micModeToggle
    val isActive = RealtimeAudioManager.isLiveAudioActive
    val interactionSource = remember { MutableInteractionSource() }
    val isButtonPressed by interactionSource.collectIsPressedAsState()
    val sunken = isButtonPressed || (isRunning && !isToggle && isActive)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(end = 8.dp, bottom = 8.dp)
            .height(84.dp)
            .testTag("talk_button")
            .neoBrutalBox(
                backgroundColor = NeoRed,
                borderWidth = 4.dp,
                shadowOffset = 8.dp,
                cornerRadius = 6.dp,
                isPressed = sunken
            )
            .pointerInput(isRunning, isToggle) {
                if (!isRunning) return@pointerInput
                if (!isToggle) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        RealtimeAudioManager.setHoldTalk(true)
                        waitForUpOrCancellation()
                        RealtimeAudioManager.setHoldTalk(false)
                    }
                }
            }
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                if (!isRunning) {
                    onRequestMicAndStart()
                } else if (isToggle) {
                    RealtimeAudioManager.toggleMuteInToggleMode()
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(if (isRunning && isActive) NeoYellow else NeoWhite)
                    .border(3.dp, NeoBlack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isRunning && isActive) Icons.Default.Mic else Icons.Default.MicOff,
                    contentDescription = "Tombol Bicara",
                    tint = NeoBlack,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = if (isRunning && isActive) "TALK • LIVE!" else "TALK",
                    fontFamily = ArchivoBlackFontFamily,
                    color = NeoWhite,
                    fontWeight = FontWeight.Black,
                    fontSize = 26.sp,
                    lineHeight = 28.sp
                )
                Text(
                    text = when {
                        !isRunning -> "TAP UNTUK IZINKAN MIC & START"
                        isToggle && isActive -> "MIC ON • TAP UNTUK MUTE"
                        isToggle && !isActive -> "MUTED • TAP UNTUK UNMUTE"
                        isActive -> "SEDANG BICARA • LEPAS MUTE"
                        else -> "TAHAN UNTUK BICARA • ${RealtimeAudioManager.currentEffect.name.uppercase()}"
                    },
                    fontFamily = SpaceGroteskFontFamily,
                    color = NeoYellow,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun QuickRecordAndShareBar(
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onShareWhatsApp: () -> Unit
) {
    val isRec = RealtimeAudioManager.isRecording
    val hasFile = RealtimeAudioManager.lastRecordedFile != null
    val isPlaying = RealtimeAudioManager.isPlayingRecording

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        NeoBrutalButton(
            onClick = { if (isRec) onStopRecording() else onStartRecording() },
            backgroundColor = if (isRec) NeoRed else NeoWhite,
            borderWidth = 3.dp,
            shadowOffset = 4.dp,
            cornerRadius = 4.dp,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("quick_record_button")
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isRec) Icons.Default.Stop else Icons.Default.FiberManualRecord,
                    contentDescription = "Rekam Suara",
                    tint = if (isRec) NeoWhite else NeoRed,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = if (isRec) "STOP (${RealtimeAudioManager.recordingDurationMs / 1000}s)" else "REKAM",
                    fontFamily = ArchivoBlackFontFamily,
                    fontSize = 11.sp,
                    color = if (isRec) NeoWhite else NeoBlack
                )
            }
        }

        NeoBrutalButton(
            onClick = { RealtimeAudioManager.playLastRecording() },
            enabled = hasFile && !isRec,
            backgroundColor = NeoBlue,
            borderWidth = 3.dp,
            shadowOffset = 4.dp,
            cornerRadius = 4.dp,
            modifier = Modifier
                .size(width = 56.dp, height = 48.dp)
                .testTag("play_recording_button")
        ) {
            Icon(
                imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                contentDescription = "Putar Rekaman",
                tint = NeoBlack
            )
        }

        NeoBrutalButton(
            onClick = onShareWhatsApp,
            enabled = hasFile && !isRec,
            backgroundColor = NeoNeonGreen,
            borderWidth = 3.dp,
            shadowOffset = 4.dp,
            cornerRadius = 4.dp,
            modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("share_wa_button")
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Kirim ke WhatsApp",
                    tint = NeoBlack,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    "KIRIM WA",
                    fontFamily = ArchivoBlackFontFamily,
                    fontSize = 11.sp,
                    color = NeoBlack
                )
            }
        }
    }
}

@Composable
fun EffectsAndSoundboardTab() {
    val effects = VoiceEffectsPreset.ALL

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(bottom = 6.dp)
        ) {
            NeoStarSticker(color = NeoYellow, size = 18.dp)
            Text(
                "SOUNDBOARD PRANK INSTAN",
                fontFamily = ArchivoBlackFontFamily,
                color = NeoBlack,
                fontSize = 12.sp
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val sbColors = listOf(NeoYellow, NeoRed, NeoNeonGreen, NeoBlue)
            PrankSound.entries.forEachIndexed { idx, sound ->
                NeoBrutalButton(
                    onClick = { RealtimeAudioManager.triggerSoundboard(sound) },
                    backgroundColor = sbColors[idx % sbColors.size],
                    borderWidth = 3.dp,
                    shadowOffset = 4.dp,
                    cornerRadius = 4.dp,
                    modifier = Modifier
                        .weight(1f)
                        .height(58.dp)
                        .testTag("soundboard_${sound.id}")
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(sound.icon, fontSize = 17.sp)
                        Text(
                            sound.label.uppercase(),
                            fontFamily = ArchivoBlackFontFamily,
                            color = if (sbColors[idx % sbColors.size] == NeoRed) NeoWhite else NeoBlack,
                            fontSize = 9.sp
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 6.dp)
        ) {
            Text(
                "PILIH EFEK SUARA (1 KLIK)",
                fontFamily = ArchivoBlackFontFamily,
                color = NeoBlack,
                fontSize = 12.sp
            )
            NeoTiltedLabel(text = "TAP!", backgroundColor = NeoPink, rotationDegrees = -4f)
        }

        for (i in effects.indices step 2) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EffectCard(
                    effect = effects[i],
                    isSelected = RealtimeAudioManager.currentEffect.id == effects[i].id,
                    modifier = Modifier.weight(1f),
                    onClick = { RealtimeAudioManager.applyEffect(effects[i]) }
                )
                if (i + 1 < effects.size) {
                    EffectCard(
                        effect = effects[i + 1],
                        isSelected = RealtimeAudioManager.currentEffect.id == effects[i + 1].id,
                        modifier = Modifier.weight(1f),
                        onClick = { RealtimeAudioManager.applyEffect(effects[i + 1]) }
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
fun EffectCard(
    effect: VoiceEffect,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val cardColor = effectColor(effect.id)

    Box(
        modifier = modifier
            .padding(end = 6.dp, bottom = 6.dp)
            .height(96.dp)
            .testTag("effect_card_${effect.id}")
            .neoBrutalBox(
                backgroundColor = cardColor,
                borderWidth = if (isSelected) 4.dp else 3.dp,
                shadowOffset = 6.dp,
                cornerRadius = 6.dp,
                isPressed = isPressed
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(effect.icon, fontSize = 20.sp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = effect.name.uppercase(),
                        fontFamily = ArchivoBlackFontFamily,
                        color = NeoBlack,
                        fontWeight = FontWeight.Black,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .background(NeoBlack)
                            .padding(horizontal = 5.dp, vertical = 2.dp)
                    ) {
                        Text(
                            "AKTIF",
                            fontFamily = ArchivoBlackFontFamily,
                            color = NeoYellow,
                            fontSize = 8.sp
                        )
                    }
                }
            }
            Text(
                text = effect.description,
                fontFamily = SpaceGroteskFontFamily,
                color = NeoBlack,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun ControlsDspTab() {
    val context = LocalContext.current
    val pitch = RealtimeAudioManager.pitchMultiplier
    val semitones = (12.0 * ln(pitch.toDouble()) / ln(2.0)).roundToInt()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            "KONTROL DSP REAL-TIME",
            fontFamily = ArchivoBlackFontFamily,
            color = NeoBlack,
            fontSize = 13.sp
        )

        ControlSliderItem(
            title = "PITCH (NADA SUARA)",
            valueLabel = "${"%.2f".format(pitch)}x (${if (semitones >= 0) "+$semitones" else "$semitones"} st)",
            value = pitch,
            range = 0.5f..2.0f,
            fillColor = NeoPink,
            testTag = "slider_pitch",
            onValueChange = { RealtimeAudioManager.pitchMultiplier = it }
        )

        ControlSliderItem(
            title = "SPEED (KECEPATAN)",
            valueLabel = "${"%.2f".format(RealtimeAudioManager.speedMultiplier)}x",
            value = RealtimeAudioManager.speedMultiplier,
            range = 0.7f..1.5f,
            fillColor = NeoBlue,
            testTag = "slider_speed",
            onValueChange = { RealtimeAudioManager.speedMultiplier = it }
        )

        ControlSliderItem(
            title = "ECHO / DELAY",
            valueLabel = "${(RealtimeAudioManager.echoLevel * 100).roundToInt()}%",
            value = RealtimeAudioManager.echoLevel,
            range = 0.0f..0.9f,
            fillColor = NeoPurple,
            testTag = "slider_echo",
            onValueChange = { RealtimeAudioManager.echoLevel = it }
        )

        ControlSliderItem(
            title = "REVERB RUANGAN",
            valueLabel = "${(RealtimeAudioManager.reverbLevel * 100).roundToInt()}%",
            value = RealtimeAudioManager.reverbLevel,
            range = 0.0f..0.9f,
            fillColor = NeoOrange,
            testTag = "slider_reverb",
            onValueChange = { RealtimeAudioManager.reverbLevel = it }
        )

        ControlSliderItem(
            title = "VOLUME OUTPUT",
            valueLabel = "${"%.2f".format(RealtimeAudioManager.volumeLevel)}x",
            value = RealtimeAudioManager.volumeLevel,
            range = 0.1f..2.0f,
            fillColor = NeoGreen,
            testTag = "slider_volume",
            onValueChange = { RealtimeAudioManager.volumeLevel = it }
        )

        ControlSliderItem(
            title = "NOISE GATE",
            valueLabel = if (RealtimeAudioManager.noiseGateThreshold <= 0.002f) "OFF" else "${"%.3f".format(RealtimeAudioManager.noiseGateThreshold)}",
            value = RealtimeAudioManager.noiseGateThreshold,
            range = 0.0f..0.08f,
            fillColor = NeoYellow,
            testTag = "slider_noise_gate",
            onValueChange = { RealtimeAudioManager.noiseGateThreshold = it }
        )

        NeoBrutalCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = NeoWhite,
            borderWidth = 3.dp,
            shadowOffset = 6.dp,
            cornerRadius = 6.dp
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "ACOUSTIC ECHO CANCELLATION",
                            fontFamily = ArchivoBlackFontFamily,
                            color = NeoBlack,
                            fontSize = 12.sp
                        )
                        Text(
                            "Kurangi feedback speaker ke mic",
                            fontFamily = SpaceGroteskFontFamily,
                            color = NeoBlack,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = RealtimeAudioManager.echoCancellationEnabled,
                        onCheckedChange = { RealtimeAudioManager.setEchoCancellation(it, context) },
                        modifier = Modifier.testTag("switch_aec"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = NeoYellow,
                            checkedTrackColor = NeoNeonGreen,
                            checkedBorderColor = NeoBlack,
                            uncheckedThumbColor = NeoWhite,
                            uncheckedTrackColor = NeoCream,
                            uncheckedBorderColor = NeoBlack
                        )
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 8.dp),
                    thickness = 2.dp,
                    color = NeoBlack
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = NeoBlack, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "LIVE MONITORING",
                                fontFamily = ArchivoBlackFontFamily,
                                color = NeoBlack,
                                fontSize = 12.sp
                            )
                        }
                        Text(
                            "Matikan jika hanya ingin rekam & kirim WA",
                            fontFamily = SpaceGroteskFontFamily,
                            color = NeoBlack,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = RealtimeAudioManager.liveMonitoringEnabled,
                        onCheckedChange = { RealtimeAudioManager.liveMonitoringEnabled = it },
                        modifier = Modifier.testTag("switch_live_monitoring"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = NeoYellow,
                            checkedTrackColor = NeoPink,
                            checkedBorderColor = NeoBlack,
                            uncheckedThumbColor = NeoWhite,
                            uncheckedTrackColor = NeoCream,
                            uncheckedBorderColor = NeoBlack
                        )
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(20.dp))
    }
}

@Composable
fun ControlSliderItem(
    title: String,
    valueLabel: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    fillColor: Color,
    testTag: String,
    onValueChange: (Float) -> Unit
) {
    NeoBrutalCard(
        modifier = Modifier.fillMaxWidth(),
        backgroundColor = NeoWhite,
        borderWidth = 3.dp,
        shadowOffset = 5.dp,
        cornerRadius = 6.dp
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    title,
                    fontFamily = ArchivoBlackFontFamily,
                    color = NeoBlack,
                    fontSize = 12.sp
                )
                Box(
                    modifier = Modifier
                        .background(fillColor)
                        .border(2.dp, NeoBlack)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        valueLabel,
                        fontFamily = ArchivoBlackFontFamily,
                        color = NeoBlack,
                        fontSize = 11.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            NeoBrutalSlider(
                value = value,
                onValueChange = onValueChange,
                valueRange = range,
                fillColor = fillColor,
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}

@Composable
fun FloatingAndWhatsAppTab(
    onOpenInAppFloating: () -> Unit,
    onToggleSystemOverlay: () -> Unit,
    onOpenSplitScreenHelp: () -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onShareWhatsApp: () -> Unit
) {
    val overlayActive = RealtimeAudioManager.isOverlayRunning
    val isRec = RealtimeAudioManager.isRecording

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        NeoBrutalCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = NeoYellow,
            borderWidth = 3.dp,
            shadowOffset = 6.dp,
            cornerRadius = 6.dp
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    "MODE MELAYANG ASLI (DI ATAS WA)",
                    fontFamily = ArchivoBlackFontFamily,
                    color = NeoBlack,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Pakai Foreground Service + SYSTEM_ALERT_WINDOW agar jendela tetap muncul di atas WhatsApp.",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = NeoBlack,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeoBrutalButton(
                        onClick = onToggleSystemOverlay,
                        backgroundColor = if (overlayActive) NeoRed else NeoPink,
                        borderWidth = 3.dp,
                        shadowOffset = 5.dp,
                        cornerRadius = 4.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("system_overlay_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.Layers,
                                contentDescription = null,
                                tint = if (overlayActive) NeoWhite else NeoBlack,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(
                                text = if (overlayActive) "TUTUP OVERLAY" else "OVERLAY SISTEM",
                                fontFamily = ArchivoBlackFontFamily,
                                color = if (overlayActive) NeoWhite else NeoBlack,
                                fontSize = 11.sp
                            )
                        }
                    }

                    NeoBrutalButton(
                        onClick = onOpenInAppFloating,
                        backgroundColor = NeoWhite,
                        borderWidth = 3.dp,
                        shadowOffset = 5.dp,
                        cornerRadius = 4.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("preview_floating_button")
                    ) {
                        Text(
                            "PREVIEW LAYAR",
                            fontFamily = ArchivoBlackFontFamily,
                            color = NeoBlack,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        NeoBrutalCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = NeoBlue,
            borderWidth = 3.dp,
            shadowOffset = 6.dp,
            cornerRadius = 6.dp
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    "REKAM & KIRIM KE WHATSAPP",
                    fontFamily = ArchivoBlackFontFamily,
                    color = NeoBlack,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Rekam suara efek (.wav) lalu kirim langsung ke chat WA agar super jernih tanpa feedback speaker.",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    color = NeoBlack,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NeoBrutalButton(
                        onClick = { if (isRec) onStopRecording() else onStartRecording() },
                        backgroundColor = if (isRec) NeoRed else NeoWhite,
                        borderWidth = 3.dp,
                        shadowOffset = 5.dp,
                        cornerRadius = 4.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(
                            if (isRec) "STOP REKAM" else "MULAI REKAM",
                            fontFamily = ArchivoBlackFontFamily,
                            color = if (isRec) NeoWhite else NeoBlack,
                            fontSize = 11.sp
                        )
                    }

                    NeoBrutalButton(
                        onClick = onShareWhatsApp,
                        enabled = RealtimeAudioManager.lastRecordedFile != null && !isRec,
                        backgroundColor = NeoNeonGreen,
                        borderWidth = 3.dp,
                        shadowOffset = 5.dp,
                        cornerRadius = 4.dp,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(
                            "KIRIM KE WA",
                            fontFamily = ArchivoBlackFontFamily,
                            color = NeoBlack,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        NeoBrutalCard(
            modifier = Modifier.fillMaxWidth(),
            backgroundColor = NeoWhite,
            borderWidth = 3.dp,
            shadowOffset = 6.dp,
            cornerRadius = 6.dp
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    "CARA PRANK WA & SPLIT-SCREEN",
                    fontFamily = ArchivoBlackFontFamily,
                    color = NeoBlack,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                val steps = listOf(
                    "1. Tekan START dan izinkan microphone.",
                    "2. Pilih efek suara (misal: Cewek Pink +7 semitone).",
                    "3. Tekan OVERLAY SISTEM atau pakai Split-Screen Android.",
                    "4. Buka WhatsApp: tahan Voice Note sambil tahan TALK, atau pakai tombol REKAM -> KIRIM WA!"
                )
                steps.forEach { step ->
                    Text(
                        step,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = NeoBlack,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(vertical = 2.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                NeoBrutalButton(
                    onClick = onOpenSplitScreenHelp,
                    backgroundColor = NeoOrange,
                    borderWidth = 3.dp,
                    shadowOffset = 4.dp,
                    cornerRadius = 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Text(
                        "TIPS SPLIT-SCREEN & BUKA WA",
                        fontFamily = ArchivoBlackFontFamily,
                        color = NeoBlack,
                        fontSize = 11.sp
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
fun FloatingWindowOverlay(
    onCloseFloating: () -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onShareWhatsApp: () -> Unit
) {
    var offsetX by remember { mutableFloatStateOf(30f) }
    var offsetY by remember { mutableFloatStateOf(150f) }
    var isMinimized by remember { mutableStateOf(false) }

    val effect = RealtimeAudioManager.currentEffect
    val isToggle = RealtimeAudioManager.micModeToggle
    val isActive = RealtimeAudioManager.isLiveAudioActive
    val isRec = RealtimeAudioManager.isRecording

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(NeoCream)
    ) {
        // Background helper banner
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(20.dp)
                .neoBrutalBox(
                    backgroundColor = NeoYellow,
                    borderWidth = 3.dp,
                    shadowOffset = 5.dp,
                    cornerRadius = 4.dp
                )
                .padding(12.dp)
        ) {
            Text(
                "DRAG JENDELA MELAYANG DI ATAS • KLIK X HITAM UNTUK KEMBALI",
                fontFamily = ArchivoBlackFontFamily,
                color = NeoBlack,
                fontSize = 11.sp,
                textAlign = TextAlign.Center
            )
        }

        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.toInt(), offsetY.toInt()) }
                .width(if (isMinimized) 68.dp else 308.dp)
                .padding(end = 6.dp, bottom = 6.dp)
                .neoBrutalBox(
                    backgroundColor = if (isMinimized) NeoYellow else NeoCream,
                    borderWidth = 4.dp,
                    shadowOffset = 6.dp,
                    cornerRadius = 6.dp
                )
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        offsetX += dragAmount.x
                        offsetY += dragAmount.y
                    }
                }
        ) {
            if (isMinimized) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clickable { isMinimized = false },
                    contentAlignment = Alignment.Center
                ) {
                    Text("🎙️", fontSize = 24.sp)
                }
            } else {
                Column {
                    // Yellow Header with black square X button
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(NeoYellow)
                            .border(0.dp, Color.Transparent)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NeoStarSticker(color = NeoPink, size = 18.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                "FLOATING PRO",
                                fontFamily = ArchivoBlackFontFamily,
                                color = NeoBlack,
                                fontSize = 12.sp
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(NeoWhite)
                                    .border(2.5.dp, NeoBlack)
                                    .clickable { isMinimized = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Minimize, contentDescription = "Minimize", tint = NeoBlack, modifier = Modifier.size(16.dp))
                            }
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .background(NeoBlack)
                                    .border(2.5.dp, NeoBlack)
                                    .clickable { onCloseFloating() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Tutup", tint = NeoWhite, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(NeoBlack)
                    )

                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            "EFEK: ${effect.icon} ${effect.name.uppercase()}",
                            fontFamily = ArchivoBlackFontFamily,
                            color = NeoBlack,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            VoiceEffectsPreset.ALL.forEach { eff ->
                                val selected = eff.id == effect.id
                                Box(
                                    modifier = Modifier
                                        .neoBrutalBox(
                                            backgroundColor = effectColor(eff.id),
                                            borderWidth = if (selected) 3.dp else 2.dp,
                                            shadowOffset = if (selected) 0.dp else 3.dp,
                                            cornerRadius = 4.dp,
                                            isPressed = selected
                                        )
                                        .clickable { RealtimeAudioManager.applyEffect(eff) }
                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        "${eff.icon} ${eff.name.uppercase()}",
                                        fontFamily = ArchivoBlackFontFamily,
                                        color = NeoBlack,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            PrankSound.entries.forEach { sound ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .background(NeoWhite)
                                        .border(2.5.dp, NeoBlack)
                                        .clickable { RealtimeAudioManager.triggerSoundboard(sound) }
                                        .padding(vertical = 5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(sound.icon, fontSize = 15.sp)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(end = 5.dp, bottom = 5.dp)
                                .height(56.dp)
                                .neoBrutalBox(
                                    backgroundColor = NeoRed,
                                    borderWidth = 3.5.dp,
                                    shadowOffset = 5.dp,
                                    cornerRadius = 4.dp,
                                    isPressed = isActive
                                )
                                .pointerInput(isToggle) {
                                    if (!isToggle) {
                                        awaitEachGesture {
                                            awaitFirstDown(requireUnconsumed = false)
                                            RealtimeAudioManager.setHoldTalk(true)
                                            waitForUpOrCancellation()
                                            RealtimeAudioManager.setHoldTalk(false)
                                        }
                                    }
                                }
                                .clickable {
                                    if (isToggle) RealtimeAudioManager.toggleMuteInToggleMode()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isToggle) {
                                    if (isActive) "TALK ON (TAP MUTE)" else "MUTED (TAP TALK)"
                                } else {
                                    if (isActive) "TALK • LIVE!" else "TAHAN TALK"
                                },
                                fontFamily = ArchivoBlackFontFamily,
                                color = NeoWhite,
                                fontSize = 14.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            NeoBrutalButton(
                                onClick = { if (isRec) onStopRecording() else onStartRecording() },
                                backgroundColor = if (isRec) NeoRed else NeoWhite,
                                borderWidth = 2.5.dp,
                                shadowOffset = 3.dp,
                                cornerRadius = 4.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                            ) {
                                Text(
                                    if (isRec) "STOP" else "REKAM",
                                    fontFamily = ArchivoBlackFontFamily,
                                    fontSize = 10.sp,
                                    color = if (isRec) NeoWhite else NeoBlack
                                )
                            }
                            NeoBrutalButton(
                                onClick = onShareWhatsApp,
                                enabled = RealtimeAudioManager.lastRecordedFile != null && !isRec,
                                backgroundColor = NeoNeonGreen,
                                borderWidth = 2.5.dp,
                                shadowOffset = 3.dp,
                                cornerRadius = 4.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                            ) {
                                Text(
                                    "KIRIM WA",
                                    fontFamily = ArchivoBlackFontFamily,
                                    fontSize = 10.sp,
                                    color = NeoBlack
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
