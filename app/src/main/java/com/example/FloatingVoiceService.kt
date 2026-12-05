package com.example

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.example.audio.PrankSound
import com.example.audio.RealtimeAudioManager
import com.example.audio.VoiceEffectsPreset

/**
 * Foreground Service + SYSTEM_ALERT_WINDOW Overlay asli untuk Android (Neobrutalism Theme).
 * Memungkinkan jendela Voice Changer Pro tetap melayang di atas aplikasi lain seperti WhatsApp.
 */
class FloatingVoiceService : Service() {

    companion object {
        private const val CHANNEL_ID = "voice_changer_floating_channel"
        private const val NOTIFICATION_ID = 1001
        const val ACTION_STOP = "com.example.ACTION_STOP_FLOATING"

        fun start(context: Context) {
            val intent = Intent(context, FloatingVoiceService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, FloatingVoiceService::class.java)
            context.stopService(intent)
        }
    }

    private lateinit var windowManager: WindowManager
    private var rootView: View? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private var isMinimized = false
    private var expandedPanel: LinearLayout? = null
    private var bubbleView: TextView? = null
    private var talkButton: TextView? = null
    private var statusText: TextView? = null
    private var recordButton: TextView? = null
    private var effectButtons = mutableMapOf<String, TextView>()

    private val stateObserver: () -> Unit = {
        mainHandler.post { refreshOverlayUi() }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        RealtimeAudioManager.isOverlayRunning = true
        RealtimeAudioManager.addStateListener(stateObserver)

        if (!RealtimeAudioManager.isRunning && RealtimeAudioManager.hasMicPermission) {
            RealtimeAudioManager.startStreaming(this)
        }

        createOverlayWindow()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        RealtimeAudioManager.removeStateListener(stateObserver)
        RealtimeAudioManager.isOverlayRunning = false
        rootView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) {}
        }
        rootView = null
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun neoDrawable(
        fillHex: String,
        borderDp: Int = 3,
        shadowDp: Int = 5,
        radiusDp: Int = 4
    ): Drawable {
        val shadow = GradientDrawable().apply {
            cornerRadius = dp(radiusDp).toFloat()
            setColor(Color.BLACK)
        }
        val body = GradientDrawable().apply {
            cornerRadius = dp(radiusDp).toFloat()
            setColor(Color.parseColor(fillHex))
            setStroke(dp(borderDp), Color.BLACK)
        }
        return LayerDrawable(arrayOf(shadow, body)).apply {
            val s = dp(shadowDp)
            setLayerInset(0, s, s, 0, 0)
            setLayerInset(1, 0, 0, s, s)
        }
    }

    private fun effectFillHex(id: String): String = when (id) {
        "girl" -> "#FF90E8"
        "robot" -> "#87CEEB"
        "ghost" -> "#A388FF"
        "chipmunk" -> "#00E436"
        "deep" -> "#FF6B35"
        "alien" -> "#D4FF00"
        "radio" -> "#FFDE00"
        else -> "#FFFFFF"
    }

    private fun createOverlayWindow() {
        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dp(16)
            y = dp(110)
        }
        layoutParams = params

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        // Mini Bubble View (Neobrutalism Yellow Box)
        val bubble = TextView(this).apply {
            text = "🎙️"
            textSize = 22f
            gravity = Gravity.CENTER
            visibility = View.GONE
            background = neoDrawable("#FFDE00", borderDp = 3, shadowDp = 4, radiusDp = 4)
            setPadding(dp(12), dp(12), dp(16), dp(16))
            setOnClickListener {
                isMinimized = false
                updateMinimizeState()
            }
        }
        attachDragTouch(bubble)
        bubbleView = bubble
        container.addView(bubble, LinearLayout.LayoutParams(dp(62), dp(62)))

        // Expanded Floating Panel (Neobrutalism Cream + Hard Shadow)
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = neoDrawable("#FFF4E0", borderDp = 4, shadowDp = 6, radiusDp = 6)
            setPadding(dp(4), dp(4), dp(10), dp(10))
        }

        // Yellow Header with black bottom border & square black X button
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setBackgroundColor(Color.parseColor("#FFDE00"))
            setPadding(dp(10), dp(8), dp(8), dp(8))
        }
        val title = TextView(this).apply {
            text = "★ VOICE PRO"
            setTextColor(Color.BLACK)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val minBtn = TextView(this).apply {
            text = "—"
            setTextColor(Color.BLACK)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.WHITE)
                setStroke(dp(2), Color.BLACK)
            }
            val lp = LinearLayout.LayoutParams(dp(28), dp(28)).apply { marginEnd = dp(6) }
            layoutParams = lp
            setOnClickListener {
                isMinimized = true
                updateMinimizeState()
            }
        }
        val closeBtn = TextView(this).apply {
            text = "X"
            setTextColor(Color.WHITE)
            textSize = 12f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                setColor(Color.BLACK)
                setStroke(dp(2), Color.BLACK)
            }
            layoutParams = LinearLayout.LayoutParams(dp(28), dp(28))
            setOnClickListener { stopSelf() }
        }
        header.addView(title)
        header.addView(minBtn)
        header.addView(closeBtn)
        attachDragTouch(header)
        panel.addView(header)

        // Header bottom divider
        val headerDivider = View(this).apply {
            setBackgroundColor(Color.BLACK)
            layoutParams = LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, dp(3))
        }
        panel.addView(headerDivider)

        // Inner body
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(4))
        }

        val status = TextView(this).apply {
            text = "EFEK: NORMAL"
            setTextColor(Color.BLACK)
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, dp(6))
        }
        statusText = status
        body.addView(status)

        // Quick Effect Chips
        val effectScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
        }
        val effectRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        val quickIds = listOf("girl", "robot", "ghost", "chipmunk", "deep", "radio", "normal")
        VoiceEffectsPreset.ALL.filter { it.id in quickIds }.forEach { effect ->
            val chip = TextView(this).apply {
                text = "${effect.icon} ${effect.name.uppercase()}"
                textSize = 10f
                typeface = Typeface.DEFAULT_BOLD
                setTextColor(Color.BLACK)
                setPadding(dp(8), dp(6), dp(10), dp(8))
                val lp = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = dp(6) }
                layoutParams = lp
                setOnClickListener {
                    RealtimeAudioManager.applyEffect(effect)
                }
            }
            effectButtons[effect.id] = chip
            effectRow.addView(chip)
        }
        effectScroll.addView(effectRow)
        body.addView(effectScroll)

        // Soundboard Prank Row
        val sbRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
            layoutParams = lp
        }
        PrankSound.entries.forEach { sound ->
            val btn = TextView(this).apply {
                text = sound.icon
                textSize = 14f
                gravity = Gravity.CENTER
                background = GradientDrawable().apply {
                    setColor(Color.WHITE)
                    setStroke(dp(2), Color.BLACK)
                }
                setPadding(dp(4), dp(5), dp(4), dp(5))
                val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginEnd = dp(4)
                }
                layoutParams = lp
                setOnClickListener { RealtimeAudioManager.triggerSoundboard(sound) }
            }
            sbRow.addView(btn)
        }
        body.addView(sbRow)

        // Big Red #FF4911 TALK Button
        val talkBtn = TextView(this).apply {
            text = "TALK"
            textSize = 16f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(12), dp(16), dp(16))
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(10) }
            layoutParams = lp
            setOnTouchListener { _, event ->
                if (RealtimeAudioManager.micModeToggle) {
                    if (event.action == MotionEvent.ACTION_UP) {
                        RealtimeAudioManager.toggleMuteInToggleMode()
                    }
                    true
                } else {
                    when (event.action) {
                        MotionEvent.ACTION_DOWN -> {
                            RealtimeAudioManager.setHoldTalk(true)
                            true
                        }
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                            RealtimeAudioManager.setHoldTalk(false)
                            true
                        }
                        else -> false
                    }
                }
            }
        }
        talkButton = talkBtn
        body.addView(talkBtn)

        // Quick Record & Share row
        val actionRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = dp(8) }
            layoutParams = lp
        }
        val recBtn = TextView(this).apply {
            text = "REKAM WA"
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(8), dp(10), dp(10))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = dp(6)
            }
            setOnClickListener {
                if (RealtimeAudioManager.isRecording) {
                    RealtimeAudioManager.stopRecording(this@FloatingVoiceService)
                } else {
                    RealtimeAudioManager.startRecording(this@FloatingVoiceService)
                }
            }
        }
        recordButton = recBtn
        val shareBtn = TextView(this).apply {
            text = "KIRIM WA"
            textSize = 10f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER
            background = neoDrawable("#00FF88", borderDp = 2, shadowDp = 3, radiusDp = 4)
            setPadding(dp(8), dp(8), dp(10), dp(10))
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            setOnClickListener {
                RealtimeAudioManager.shareRecordingToWhatsApp(this@FloatingVoiceService)
            }
        }
        actionRow.addView(recBtn)
        actionRow.addView(shareBtn)
        body.addView(actionRow)

        panel.addView(body)
        expandedPanel = panel
        container.addView(panel, LinearLayout.LayoutParams(dp(302), LinearLayout.LayoutParams.WRAP_CONTENT))

        rootView = container
        windowManager.addView(container, params)
        refreshOverlayUi()
    }

    private fun updateMinimizeState() {
        if (isMinimized) {
            expandedPanel?.visibility = View.GONE
            bubbleView?.visibility = View.VISIBLE
        } else {
            expandedPanel?.visibility = View.VISIBLE
            bubbleView?.visibility = View.GONE
        }
    }

    private fun refreshOverlayUi() {
        val effect = RealtimeAudioManager.currentEffect
        val isActive = RealtimeAudioManager.isLiveAudioActive
        val isToggle = RealtimeAudioManager.micModeToggle

        statusText?.text = "EFEK: ${effect.icon} ${effect.name.uppercase()} • ${"%.2f".format(RealtimeAudioManager.pitchMultiplier)}x"

        effectButtons.forEach { (id, view) ->
            val selected = id == effect.id
            val fill = effectFillHex(id)
            view.background = neoDrawable(
                fillHex = fill,
                borderDp = if (selected) 3 else 2,
                shadowDp = if (selected) 0 else 3,
                radiusDp = 4
            )
        }

        talkButton?.apply {
            text = if (isToggle) {
                if (isActive) "TALK ON (TAP MUTE)" else "MUTED (TAP TALK)"
            } else {
                if (isActive) "TALK • LIVE!" else "TALK"
            }
            background = neoDrawable(
                fillHex = "#FF4911",
                borderDp = 3,
                shadowDp = if (isActive) 0 else 5,
                radiusDp = 4
            )
        }

        recordButton?.apply {
            val rec = RealtimeAudioManager.isRecording
            text = if (rec) "STOP (${RealtimeAudioManager.recordingDurationMs / 1000}s)" else "REKAM WA"
            setTextColor(if (rec) Color.WHITE else Color.BLACK)
            background = neoDrawable(
                fillHex = if (rec) "#FF4911" else "#FFFFFF",
                borderDp = 2,
                shadowDp = 3,
                radiusDp = 4
            )
        }
    }

    private fun attachDragTouch(view: View) {
        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var moved = false

        view.setOnTouchListener { v, event ->
            val params = layoutParams ?: return@setOnTouchListener false
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    moved = false
                    false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (kotlin.math.abs(dx) > 6 || kotlin.math.abs(dy) > 6) {
                        moved = true
                        params.x = initialX + dx
                        params.y = initialY + dy
                        rootView?.let {
                            try {
                                windowManager.updateViewLayout(it, params)
                            } catch (_: Exception) {}
                        }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        v.performClick()
                    }
                    moved
                }
                else -> false
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Voice Changer Floating",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Menjaga Voice Changer aktif di atas aplikasi lain"
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, FloatingVoiceService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Voice Changer Pro Aktif")
            .setContentText("Mode Melayang siap digunakan di atas WhatsApp")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentIntent(openAppIntent)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, "Tutup Overlay", stopIntent)
            .setOngoing(true)
            .build()
    }
}
