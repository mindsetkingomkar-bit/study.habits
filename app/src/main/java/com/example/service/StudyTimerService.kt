package com.example.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.SankalpFocusApp
import com.example.domain.DateUtils
import com.example.domain.FocusRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs

class StudyTimerService : Service() {

    companion object {
        const val ACTION_START = "com.example.action.TIMER_START"
        const val ACTION_PAUSE = "com.example.action.TIMER_PAUSE"
        const val ACTION_RESUME = "com.example.action.TIMER_RESUME"
        const val ACTION_RESET = "com.example.action.TIMER_RESET"
        const val ACTION_TOGGLE_MODE = "com.example.action.TIMER_TOGGLE_MODE"
        const val ACTION_SET_TARGET = "com.example.action.TIMER_SET_TARGET"
        const val ACTION_APP_FOREGROUND = "com.example.action.APP_FOREGROUND"

        const val EXTRA_TARGET_MINUTES = "extra_target_minutes"
        const val EXTRA_IS_FOREGROUND = "extra_is_foreground"
        const val NOTIFICATION_ID = 1001

        @Volatile
        var isAppInForeground: Boolean = true
            private set

        fun startOrResume(context: Context) {
            val intent = Intent(context, StudyTimerService::class.java).apply { action = ACTION_START }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun sendAction(context: Context, action: String, targetMinutes: Int? = null) {
            val intent = Intent(context, StudyTimerService::class.java).apply {
                this.action = action
                if (targetMinutes != null) putExtra(EXTRA_TARGET_MINUTES, targetMinutes)
            }
            context.startService(intent)
        }

        fun updateForegroundState(context: Context, inForeground: Boolean) {
            isAppInForeground = inForeground
            val intent = Intent(context, StudyTimerService::class.java).apply {
                action = ACTION_APP_FOREGROUND
                putExtra(EXTRA_IS_FOREGROUND, inForeground)
            }
            try {
                context.startService(intent)
            } catch (_: Exception) {
                // Service may not be running yet; static flag already updated
            }
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var tickerJob: Job? = null
    private lateinit var repository: FocusRepository
    private var windowManager: WindowManager? = null
    private var floatingBubbleView: View? = null
    private var bubbleTimeText: TextView? = null
    private var bubbleRingView: CoinProgressRingView? = null
    private var bubbleContainerBg: GradientDrawable? = null
    private var bubbleParams: WindowManager.LayoutParams? = null
    private var isGlowActive = false

    override fun onCreate() {
        super.onCreate()
        val app = application as SankalpFocusApp
        repository = app.container.focusRepository
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START, ACTION_RESUME -> handleStartOrResume()
            ACTION_PAUSE -> handlePause()
            ACTION_RESET -> handleReset()
            ACTION_TOGGLE_MODE -> handleToggleMode()
            ACTION_SET_TARGET -> {
                val mins = intent.getIntExtra(EXTRA_TARGET_MINUTES, 25).coerceIn(5, 180)
                serviceScope.launch {
                    repository.prefs.updateTimerState {
                        it.copy(targetSeconds = mins * 60L, elapsedSeconds = 0L, currentBlockSeconds = 0L)
                    }
                    updateNotificationNow()
                }
            }
            ACTION_APP_FOREGROUND -> {
                isAppInForeground = intent.getBooleanExtra(EXTRA_IS_FOREGROUND, true)
                serviceScope.launch {
                    val state = repository.prefs.getTimerState()
                    if (state.isRunning && !isAppInForeground) {
                        showOrUpdateFloatingBubble(state.elapsedSeconds, state.currentBlockSeconds, state.mode, state.targetSeconds)
                    } else {
                        removeFloatingBubble()
                    }
                }
            }
        }
        return START_STICKY
    }

    private fun handleStartOrResume() {
        serviceScope.launch {
            repository.ensureTodayState()
            val current = repository.prefs.getTimerState()
            val startMillis = if (current.sessionStartTimeMillis == 0L) System.currentTimeMillis() else current.sessionStartTimeMillis
            repository.prefs.updateTimerState {
                it.copy(
                    isRunning = true,
                    sessionStartTimeMillis = startMillis
                )
            }
            startForeground(NOTIFICATION_ID, buildNotification(current.elapsedSeconds, current.mode, current.targetSeconds, true, repository.prefs.getSnapshot().todayEarnedMissionCoins))
            startTickerLoop()
        }
    }

    private fun handlePause() {
        tickerJob?.cancel()
        tickerJob = null
        serviceScope.launch {
            repository.prefs.updateTimerState {
                it.copy(
                    isRunning = false,
                    continuousNoPauseSeconds = 0L // Pausing resets the 30m zero-pause streak
                )
            }
            removeFloatingBubble()
            updateNotificationNow()
        }
    }

    private fun handleReset() {
        tickerJob?.cancel()
        tickerJob = null
        serviceScope.launch {
            val state = repository.prefs.getTimerState()
            if (state.elapsedSeconds >= 5L && state.sessionStartTimeMillis > 0L) {
                repository.recordCompletedStudySession(
                    startTimeMillis = state.sessionStartTimeMillis,
                    endTimeMillis = System.currentTimeMillis(),
                    durationSeconds = state.elapsedSeconds,
                    coinsEarned = state.sessionCoinsEarned,
                    mode = state.mode,
                    wasZeroPauseCombo = state.continuousNoPauseSeconds >= FocusRepository.ZERO_PAUSE_COMBO_SECONDS
                )
            }
            repository.prefs.updateTimerState {
                it.copy(
                    isRunning = false,
                    elapsedSeconds = 0L,
                    currentBlockSeconds = 0L,
                    continuousNoPauseSeconds = 0L,
                    sessionCoinsEarned = 0,
                    sessionStartTimeMillis = 0L
                )
            }
            removeFloatingBubble()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun handleToggleMode() {
        serviceScope.launch {
            val state = repository.prefs.getTimerState()
            if (state.isRunning) return@launch
            val nextMode = if (state.mode == "STOPWATCH") "TIMER" else "STOPWATCH"
            repository.prefs.updateTimerState {
                it.copy(mode = nextMode, elapsedSeconds = 0L, currentBlockSeconds = 0L)
            }
        }
    }

    private fun startTickerLoop() {
        if (tickerJob?.isActive == true) return
        tickerJob = serviceScope.launch {
            while (isActive) {
                delay(1000L)
                val state = repository.prefs.getTimerState()
                if (!state.isRunning) break

                val newElapsed = state.elapsedSeconds + 1L
                var newBlock = state.currentBlockSeconds + 1L
                var newNoPause = state.continuousNoPauseSeconds + 1L
                var sessionCoins = state.sessionCoinsEarned
                var lastBurst = state.lastCoinBurstMillis
                var earnedThisTick = 0

                if (newBlock >= FocusRepository.COIN_INTERVAL_SECONDS) {
                    newBlock = 0L
                    val comboTriggered = newNoPause >= FocusRepository.ZERO_PAUSE_COMBO_SECONDS
                    if (comboTriggered) {
                        newNoPause = 0L
                    }
                    earnedThisTick = repository.awardTenMinuteStudyCoin(wasZeroPauseCombo = comboTriggered)
                    sessionCoins += earnedThisTick
                    lastBurst = System.currentTimeMillis()
                    triggerCoinEarnedFeedback()
                }

                val timerCompleted = state.mode == "TIMER" && newElapsed >= state.targetSeconds
                repository.prefs.updateTimerState {
                    it.copy(
                        isRunning = !timerCompleted,
                        elapsedSeconds = newElapsed,
                        currentBlockSeconds = newBlock,
                        continuousNoPauseSeconds = newNoPause,
                        sessionCoinsEarned = sessionCoins,
                        lastCoinBurstMillis = lastBurst
                    )
                }

                if (timerCompleted) {
                    repository.recordCompletedStudySession(
                        startTimeMillis = state.sessionStartTimeMillis.takeIf { it > 0L } ?: System.currentTimeMillis(),
                        endTimeMillis = System.currentTimeMillis(),
                        durationSeconds = newElapsed,
                        coinsEarned = sessionCoins,
                        mode = state.mode,
                        wasZeroPauseCombo = newNoPause >= FocusRepository.ZERO_PAUSE_COMBO_SECONDS
                    )
                    triggerCoinEarnedFeedback()
                    removeFloatingBubble()
                    updateNotificationNow()
                    break
                } else {
                    val prefs = repository.prefs.getSnapshot()
                    val notification = buildNotification(
                        elapsedSeconds = newElapsed,
                        mode = state.mode,
                        targetSeconds = state.targetSeconds,
                        isRunning = true,
                        todayCoins = prefs.todayEarnedMissionCoins
                    )
                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
                    nm.notify(NOTIFICATION_ID, notification)

                    if (!isAppInForeground) {
                        showOrUpdateFloatingBubble(newElapsed, newBlock, state.mode, state.targetSeconds)
                    } else {
                        removeFloatingBubble()
                    }
                }
            }
        }
    }

    private suspend fun updateNotificationNow() {
        val state = repository.prefs.getTimerState()
        val prefs = repository.prefs.getSnapshot()
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as android.app.NotificationManager
        nm.notify(
            NOTIFICATION_ID,
            buildNotification(
                elapsedSeconds = state.elapsedSeconds,
                mode = state.mode,
                targetSeconds = state.targetSeconds,
                isRunning = state.isRunning,
                todayCoins = prefs.todayEarnedMissionCoins
            )
        )
    }

    private fun buildNotification(
        elapsedSeconds: Long,
        mode: String,
        targetSeconds: Long,
        isRunning: Boolean,
        todayCoins: Int
    ): Notification {
        val displaySecs = if (mode == "TIMER") (targetSeconds - elapsedSeconds).coerceAtLeast(0L) else elapsedSeconds
        val formatted = DateUtils.formatMmSs(displaySecs)

        val openAppIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleActionIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, StudyTimerService::class.java).apply {
                action = if (isRunning) ACTION_PAUSE else ACTION_RESUME
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val resetActionIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, StudyTimerService::class.java).apply { action = ACTION_RESET },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, SankalpFocusApp.CHANNEL_TIMER)
            .setSmallIcon(R.drawable.ic_stat_sankalp)
            .setContentTitle(if (isRunning) "Deep Focus Active • $formatted" else "Focus Paused • $formatted")
            .setContentText("Today's Coins: $todayCoins • 10m = +1 Coin")
            .setContentIntent(openAppIntent)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(isRunning)
            .setOnlyAlertOnce(true)
            .addAction(
                0,
                if (isRunning) "Pause" else "Resume",
                toggleActionIntent
            )
            .addAction(0, "End Session", resetActionIntent)
            .build()
    }

    private fun triggerCoinEarnedFeedback() {
        // Vibrate gently
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(180, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(180)
            }
        } catch (_: Exception) {
        }

        // Glow floating bubble Royal Gold briefly
        isGlowActive = true
        bubbleContainerBg?.setStroke(dpToPx(2), Color.parseColor("#F5C542"))
        bubbleContainerBg?.setColor(Color.parseColor("#EE1E1A0C"))
        serviceScope.launch {
            delay(2000L)
            isGlowActive = false
            bubbleContainerBg?.setStroke(dpToPx(1), Color.parseColor("#D4AF37"))
            bubbleContainerBg?.setColor(Color.parseColor("#E6090D16"))
        }
    }

    private fun showOrUpdateFloatingBubble(
        elapsedSeconds: Long,
        currentBlockSeconds: Long,
        mode: String,
        targetSeconds: Long
    ) {
        if (!Settings.canDrawOverlays(this)) return

        val displaySecs = if (mode == "TIMER") (targetSeconds - elapsedSeconds).coerceAtLeast(0L) else elapsedSeconds
        val timeLabel = DateUtils.formatMmSs(displaySecs)
        val progress = (currentBlockSeconds.toFloat() / FocusRepository.COIN_INTERVAL_SECONDS.toFloat()).coerceIn(0f, 1f)

        if (floatingBubbleView == null) {
            createFloatingBubble()
        }
        bubbleTimeText?.text = timeLabel
        bubbleRingView?.setProgress(progress)
    }

    private fun createFloatingBubble() {
        val wm = windowManager ?: return
        val bg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dpToPx(28).toFloat()
            setColor(Color.parseColor("#E6090D16"))
            setStroke(dpToPx(1), Color.parseColor("#D4AF37"))
        }
        bubbleContainerBg = bg

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            background = bg
            setPadding(dpToPx(10), dpToPx(6), dpToPx(14), dpToPx(6))
            elevation = dpToPx(8).toFloat()
        }

        val ringView = CoinProgressRingView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dpToPx(24), dpToPx(24)).apply {
                marginEnd = dpToPx(8)
            }
        }
        bubbleRingView = ringView

        val timeText = TextView(this).apply {
            setTextColor(Color.parseColor("#F8FAFC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            typeface = Typeface.MONOSPACE
            text = "00:00"
        }
        bubbleTimeText = timeText

        container.addView(ringView)
        container.addView(timeText)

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
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = dpToPx(16)
            y = dpToPx(120)
        }
        bubbleParams = params

        var initialX = 0
        var initialY = 0
        var initialTouchX = 0f
        var initialTouchY = 0f
        var moved = false

        container.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    if (abs(dx) > 6 || abs(dy) > 6) moved = true
                    params.x = initialX + dx
                    params.y = initialY + dy
                    try {
                        wm.updateViewLayout(container, params)
                    } catch (_: Exception) {
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        val openIntent = Intent(this, MainActivity::class.java).apply {
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        }
                        startActivity(openIntent)
                    }
                    true
                }
                else -> false
            }
        }

        try {
            wm.addView(container, params)
            floatingBubbleView = container
        } catch (_: Exception) {
            floatingBubbleView = null
        }
    }

    private fun removeFloatingBubble() {
        val view = floatingBubbleView ?: return
        try {
            windowManager?.removeView(view)
        } catch (_: Exception) {
        }
        floatingBubbleView = null
        bubbleTimeText = null
        bubbleRingView = null
    }

    private fun dpToPx(dp: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    override fun onDestroy() {
        tickerJob?.cancel()
        removeFloatingBubble()
        serviceScope.cancel()
        super.onDestroy()
    }
}

private class CoinProgressRingView(context: Context) : View(context) {
    private var progress: Float = 0f

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 5f
        color = Color.parseColor("#2A3958")
    }

    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = 5.5f
        color = Color.parseColor("#10B981")
    }

    private val coinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#F5C542")
    }

    private val oval = RectF()

    fun setProgress(value: Float) {
        progress = value.coerceIn(0f, 1f)
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val pad = 6f
        oval.set(pad, pad, width - pad, height - pad)
        canvas.drawOval(oval, trackPaint)
        canvas.drawArc(oval, -90f, progress * 360f, false, progressPaint)
        canvas.drawCircle(width / 2f, height / 2f, width * 0.17f, coinPaint)
    }
}
