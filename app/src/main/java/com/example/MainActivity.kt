package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.example.audio.RealtimeAudioManager
import com.example.ui.NeoBrutalButton
import com.example.ui.VoiceChangerScreen
import com.example.ui.neoBrutalBox
import com.example.ui.theme.ArchivoBlackFontFamily
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.NeoBlack
import com.example.ui.theme.NeoCream
import com.example.ui.theme.NeoNeonGreen
import com.example.ui.theme.NeoPink
import com.example.ui.theme.NeoWhite
import com.example.ui.theme.NeoYellow
import com.example.ui.theme.SpaceGroteskFontFamily

class MainActivity : ComponentActivity() {

    private var pendingActionAfterMicPermission: (() -> Unit)? = null
    private var showSplitScreenDialog by mutableStateOf(false)
    private var showPermissionRationale by mutableStateOf(false)

    private val startupPermissionsLauncher =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
            val micGranted = RealtimeAudioManager.refreshPermissionState(this)
            if (!micGranted && results.containsKey(Manifest.permission.RECORD_AUDIO)) {
                RealtimeAudioManager.engineErrorMessage =
                    "Izin mikrofon ditolak. Tekan START atau buka Pengaturan untuk mengaktifkan mic."
            } else if (micGranted) {
                RealtimeAudioManager.engineErrorMessage = null
            }
        }

    private val micPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            RealtimeAudioManager.refreshPermissionState(this)
            if (isGranted) {
                RealtimeAudioManager.engineErrorMessage = null
                RealtimeAudioManager.startStreaming(this)
                pendingActionAfterMicPermission?.invoke()
                pendingActionAfterMicPermission = null
            } else {
                pendingActionAfterMicPermission = null
                RealtimeAudioManager.engineErrorMessage =
                    "Izin mikrofon ditolak. Aplikasi tidak dapat mengubah suara tanpa izin RECORD_AUDIO."
                showPermissionRationale = true
            }
        }

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { _ ->
            launchSystemOverlayIfPermitted()
        }

    private val overlayPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
            if (Settings.canDrawOverlays(this)) {
                FloatingVoiceService.start(this)
            } else {
                Toast.makeText(
                    this,
                    "Izin 'Tampilkan di atas aplikasi lain' diperlukan untuk Mode Melayang Sistem.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        RealtimeAudioManager.refreshPermissionState(this)
        RealtimeAudioManager.registerHeadsetMonitor(this)

        // Request RECORD_AUDIO and POST_NOTIFICATIONS cleanly on first app launch
        if (savedInstanceState == null) {
            requestStartupPermissionsIfNeeded()
        }

        setContent {
            MyApplicationTheme {
                VoiceChangerScreen(
                    onRequestMicAndStart = { requestMicAndStartEngine() },
                    onStopEngine = {
                        RealtimeAudioManager.stopStreaming()
                        FloatingVoiceService.stop(this)
                    },
                    onToggleSystemOverlay = { toggleSystemOverlay() },
                    onStartRecording = {
                        ensureMicThen { RealtimeAudioManager.startRecording(this) }
                    },
                    onStopRecording = {
                        val file = RealtimeAudioManager.stopRecording(this)
                        if (file != null) {
                            Toast.makeText(this, "Rekaman tersimpan! Siap dikirim ke WA.", Toast.LENGTH_SHORT).show()
                        }
                    },
                    onShareWhatsApp = { RealtimeAudioManager.shareRecordingToWhatsApp(this) },
                    onOpenSplitScreenHelp = { showSplitScreenDialog = true }
                )

                if (showSplitScreenDialog) {
                    NeoBrutalDialog(
                        title = "SPLIT-SCREEN & OVERLAY WA",
                        body = "1. Untuk Overlay Sistem asli: tekan tombol 'OVERLAY SISTEM' dan aktifkan izin Tampilkan di Atas Aplikasi Lain.\n\n" +
                            "2. Untuk Split-Screen HP: buka Recent Apps, tahan ikon Voice Changer Pro, pilih 'Layar Belah / Split Screen', lalu buka WhatsApp di bawah.\n\n" +
                            "3. Paling jernih tanpa feedback: tekan REKAM lalu KIRIM KE WA.",
                        confirmText = "BUKA WHATSAPP",
                        dismissText = "TUTUP",
                        onDismiss = { showSplitScreenDialog = false },
                        onConfirm = {
                            showSplitScreenDialog = false
                            openWhatsAppIfInstalled()
                        }
                    )
                }

                if (showPermissionRationale) {
                    NeoBrutalDialog(
                        title = "IZIN MIKROFON DITOLAK",
                        body = "Voice Changer Pro wajib memakai izin mikrofon (RECORD_AUDIO) agar suara asli bisa diproses real-time. Buka Pengaturan Aplikasi untuk mengaktifkannya.",
                        confirmText = "PENGATURAN",
                        dismissText = "BATAL",
                        onDismiss = { showPermissionRationale = false },
                        onConfirm = {
                            showPermissionRationale = false
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", packageName, null)
                            )
                            startActivity(intent)
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (RealtimeAudioManager.refreshPermissionState(this)) {
            if (RealtimeAudioManager.engineErrorMessage?.contains("izin", ignoreCase = true) == true) {
                RealtimeAudioManager.engineErrorMessage = null
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        RealtimeAudioManager.unregisterHeadsetMonitor()
        // Keep audio running across screen rotations and while system overlay is active
        if (!isChangingConfigurations && !RealtimeAudioManager.isOverlayRunning) {
            RealtimeAudioManager.stopStreaming()
        }
    }

    private fun requestStartupPermissionsIfNeeded() {
        val needed = mutableListOf<String>()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            needed.add(Manifest.permission.RECORD_AUDIO)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            needed.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (needed.isNotEmpty()) {
            startupPermissionsLauncher.launch(needed.toTypedArray())
        }
    }

    private fun ensureMicThen(action: () -> Unit) {
        if (RealtimeAudioManager.refreshPermissionState(this)) {
            if (!RealtimeAudioManager.isRunning) {
                RealtimeAudioManager.startStreaming(this)
            }
            action()
        } else {
            pendingActionAfterMicPermission = action
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun requestMicAndStartEngine() {
        ensureMicThen { }
    }

    private fun toggleSystemOverlay() {
        if (RealtimeAudioManager.isOverlayRunning) {
            FloatingVoiceService.stop(this)
            return
        }

        ensureMicThen {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                launchSystemOverlayIfPermitted()
            }
        }
    }

    private fun launchSystemOverlayIfPermitted() {
        if (Settings.canDrawOverlays(this)) {
            FloatingVoiceService.start(this)
        } else {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            overlayPermissionLauncher.launch(intent)
        }
    }

    private fun openWhatsAppIfInstalled() {
        val launchIntent = packageManager.getLaunchIntentForPackage("com.whatsapp")
            ?: packageManager.getLaunchIntentForPackage("com.whatsapp.w4b")
        if (launchIntent != null) {
            startActivity(launchIntent)
        } else {
            Toast.makeText(this, "WhatsApp belum terpasang di perangkat ini.", Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
private fun NeoBrutalDialog(
    title: String,
    body: String,
    confirmText: String,
    dismissText: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 6.dp, bottom = 6.dp)
                .neoBrutalBox(
                    backgroundColor = NeoCream,
                    borderWidth = 4.dp,
                    shadowOffset = 6.dp,
                    cornerRadius = 6.dp
                )
        ) {
            Column {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(NeoYellow)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = title,
                        fontFamily = ArchivoBlackFontFamily,
                        color = NeoBlack,
                        fontSize = 14.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(NeoBlack)
                )
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = body,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = NeoBlack,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NeoBrutalButton(
                            onClick = onDismiss,
                            backgroundColor = NeoWhite,
                            borderWidth = 3.dp,
                            shadowOffset = 4.dp,
                            cornerRadius = 4.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Text(dismissText, fontFamily = ArchivoBlackFontFamily, fontSize = 11.sp, color = NeoBlack)
                        }
                        NeoBrutalButton(
                            onClick = onConfirm,
                            backgroundColor = NeoNeonGreen,
                            borderWidth = 3.dp,
                            shadowOffset = 4.dp,
                            cornerRadius = 4.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Text(confirmText, fontFamily = ArchivoBlackFontFamily, fontSize = 11.sp, color = NeoBlack)
                        }
                    }
                }
            }
        }
    }
}
