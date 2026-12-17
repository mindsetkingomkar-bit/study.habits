package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.util.TypedValue
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import com.example.MainActivity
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

class AppBlockerAccessibilityService : AccessibilityService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var repository: FocusRepository
    private var windowManager: WindowManager? = null

    private var lockOverlayView: View? = null
    private var lockTargetPackage: String = ""
    private var lastBlockedLogTime = 0L

    private var passPillView: View? = null
    private var passPillText: TextView? = null
    private var passWatchdogJob: Job? = null
    private var currentForegroundPkg: String = ""

    override fun onServiceConnected() {
        super.onServiceConnected()
        val app = application as SankalpFocusApp
        repository = app.container.focusRepository
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null || !::repository.isInitialized) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) {
            removeLockOverlay()
            removePassPill()
            return
        }
        currentForegroundPkg = pkg

        serviceScope.launch {
            val prefs = repository.prefs.getSnapshot()
            val timer = repository.prefs.getTimerState()

            // 1. Anti-Bypass Shield for Settings / Package Installer
            val shieldActive = prefs.spendableWalletCoins <= 0 || timer.isRunning
            if (shieldActive && isSystemSettingsPackage(pkg)) {
                val root = rootInActiveWindow
                if (root != null && containsOwnAppBypassAttempt(root)) {
                    performGlobalAction(GLOBAL_ACTION_HOME)
                    removePassPill()
                    return@launch
                }
            }

            // 2. Coin-Gated Enforcement for Instagram & YouTube
            if (pkg == FocusRepository.PACKAGE_INSTAGRAM || pkg == FocusRepository.PACKAGE_YOUTUBE) {
                // YouTube (or any app) is completely free if whitelisted and Study Timer is actively running
                if (timer.isRunning && prefs.whitelistedApps.contains(pkg)) {
                    removeLockOverlay()
                    removePassPill()
                    return@launch
                }

                val now = System.currentTimeMillis()
                val hasValidPass =
                    prefs.activePassPackage == pkg && prefs.activePassExpiresAtMillis > now

                if (hasValidPass) {
                    removeLockOverlay()
                    showOrUpdatePassPill(pkg, prefs.activePassExpiresAtMillis)
                    startPassWatchdog()
                } else {
                    if (prefs.activePassPackage == pkg && prefs.activePassExpiresAtMillis in 1..now) {
                        repository.clearExpiredPass()
                    }
                    removePassPill()
                    showLockOverlay(pkg, prefs.spendableWalletCoins)
                    if (now - lastBlockedLogTime > 10_000L) {
                        lastBlockedLogTime = now
                        repository.recordBlockedAttempt(estimatedSavedMinutes = 5)
                    }
                }
            } else if (!isSystemTransientOverlay(pkg)) {
                removeLockOverlay()
                removePassPill()
            }
        }
    }

    override fun onInterrupt() {
        removeLockOverlay()
        removePassPill()
    }

    private fun isSystemSettingsPackage(pkg: String): Boolean {
        return pkg == "com.android.settings" ||
            pkg == "com.google.android.packageinstaller" ||
            pkg == "com.android.packageinstaller" ||
            pkg == "com.miui.securitycenter" ||
            pkg == "com.samsung.android.lool"
    }

    private fun isSystemTransientOverlay(pkg: String): Boolean {
        return pkg == "com.android.systemui" || pkg == "android"
    }

    private fun containsOwnAppBypassAttempt(root: AccessibilityNodeInfo): Boolean {
        var matchedOwnApp = false
        var matchedDangerKeyword = false
        var visited = 0

        fun walk(node: AccessibilityNodeInfo?, depth: Int) {
            if (node == null || depth > 12 || visited > 180) return
            visited++
            val text = node.text?.toString()?.lowercase().orEmpty()
            val desc = node.contentDescription?.toString()?.lowercase().orEmpty()
            val combined = "$text $desc"

            if (combined.contains("sankalp focus") ||
                combined.contains("com.aistudio.sankalpfocus") ||
                combined.contains("sankalp anti-uninstall")
            ) {
                matchedOwnApp = true
            }
            if (combined.contains("force stop") ||
                combined.contains("uninstall") ||
                combined.contains("deactivate") ||
                combined.contains("use sankalp focus blocker") ||
                combined.contains("accessibility")
            ) {
                matchedDangerKeyword = true
            }
            if (matchedOwnApp && matchedDangerKeyword) return

            for (i in 0 until node.childCount) {
                walk(node.getChild(i), depth + 1)
                if (matchedOwnApp && matchedDangerKeyword) return
            }
        }

        walk(root, 0)
        return matchedOwnApp && matchedDangerKeyword
    }

    private fun startPassWatchdog() {
        if (passWatchdogJob?.isActive == true) return
        passWatchdogJob = serviceScope.launch {
            while (isActive) {
                delay(1000L)
                val prefs = repository.prefs.getSnapshot()
                val now = System.currentTimeMillis()
                val pkg = prefs.activePassPackage
                if (pkg.isEmpty() || prefs.activePassExpiresAtMillis <= 0L) {
                    removePassPill()
                    break
                }
                if (now >= prefs.activePassExpiresAtMillis) {
                    repository.clearExpiredPass()
                    removePassPill()
                    if (currentForegroundPkg == pkg) {
                        performGlobalAction(GLOBAL_ACTION_HOME)
                        delay(250L)
                        showLockOverlay(pkg, prefs.spendableWalletCoins)
                    }
                    break
                } else if (currentForegroundPkg == pkg) {
                    showOrUpdatePassPill(pkg, prefs.activePassExpiresAtMillis)
                } else {
                    removePassPill()
                }
            }
        }
    }

    private fun showOrUpdatePassPill(pkg: String, expiresAtMillis: Long) {
        val remainingSecs = ((expiresAtMillis - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
        val appTag = if (pkg == FocusRepository.PACKAGE_INSTAGRAM) "IG PASS" else "YT PASS"
        val label = "$appTag • ${DateUtils.formatMmSs(remainingSecs)}"

        if (passPillView == null) {
            val wm = windowManager ?: return
            val bg = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dpToPx(20).toFloat()
                setColor(Color.parseColor("#E6EF4444"))
                setStroke(dpToPx(1), Color.parseColor("#FCA5A5"))
            }
            val tv = TextView(this).apply {
                background = bg
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                typeface = Typeface.MONOSPACE
                setPadding(dpToPx(14), dpToPx(6), dpToPx(14), dpToPx(6))
                text = label
            }
            val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_SYSTEM_ALERT
            }
            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                overlayType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                y = dpToPx(36)
            }
            try {
                wm.addView(tv, params)
                passPillView = tv
                passPillText = tv
            } catch (_: Exception) {
            }
        } else {
            passPillText?.text = label
        }
    }

    private fun removePassPill() {
        val view = passPillView ?: return
        try {
            windowManager?.removeView(view)
        } catch (_: Exception) {
        }
        passPillView = null
        passPillText = null
    }

    private fun showLockOverlay(pkg: String, spendableCoins: Int) {
        if (lockOverlayView != null && lockTargetPackage == pkg) return
        removeLockOverlay()
        lockTargetPackage = pkg

        val wm = windowManager ?: return
        val isInsta = pkg == FocusRepository.PACKAGE_INSTAGRAM
        val appName = if (isInsta) "Instagram" else "YouTube"
        val passMinutes = if (isInsta) 5 else 10

        val root = object : LinearLayout(this) {
            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                    performGlobalAction(GLOBAL_ACTION_HOME)
                    removeLockOverlay()
                    return true
                }
                return super.dispatchKeyEvent(event)
            }
        }.apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.parseColor("#F7090D16"))
            setPadding(dpToPx(28), dpToPx(48), dpToPx(28), dpToPx(48))
            isFocusableInTouchMode = true
            requestFocus()
        }

        val cardBg = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dpToPx(24).toFloat()
            setColor(Color.parseColor("#131B2E"))
            setStroke(dpToPx(2), Color.parseColor(if (spendableCoins <= 0) "#EF4444" else "#F5C542"))
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            background = cardBg
            setPadding(dpToPx(24), dpToPx(28), dpToPx(24), dpToPx(28))
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val badgeText = TextView(this).apply {
            text = if (spendableCoins <= 0) "ZERO-COIN HARD LOCK" else "COIN-GATED ACCESS • $appName".uppercase()
            setTextColor(Color.parseColor(if (spendableCoins <= 0) "#EF4444" else "#F5C542"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        val titleText = TextView(this).apply {
            text = if (spendableCoins <= 0) {
                "0 Coins Available — Study 10 mins to unlock"
            } else {
                "Unlock $appName ($passMinutes mins)"
            }
            setTextColor(Color.parseColor("#F8FAFC"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            setPadding(0, dpToPx(14), 0, dpToPx(10))
        }

        val subtitleText = TextView(this).apply {
            text = if (spendableCoins <= 0) {
                "Your Spendable Wallet has $spendableCoins Coins. Start a 10-minute focus block to earn +1 Coin."
            } else {
                "Spendable Wallet: $spendableCoins Coins\nRate: 1 Coin = $passMinutes mins of $appName access."
            }
            setTextColor(Color.parseColor("#94A3B8"))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, dpToPx(22))
        }

        card.addView(badgeText)
        card.addView(titleText)
        card.addView(subtitleText)

        if (spendableCoins > 0) {
            val unlockBtnBg = GradientDrawable().apply {
                cornerRadius = dpToPx(14).toFloat()
                setColor(Color.parseColor("#F5C542"))
            }
            val unlockBtn = Button(this).apply {
                text = "Spend 1 Coin • $passMinutes min Pass"
                setTextColor(Color.parseColor("#090D16"))
                background = unlockBtnBg
                isAllCaps = false
                setPadding(dpToPx(16), dpToPx(12), dpToPx(16), dpToPx(12))
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dpToPx(12) }
                setOnClickListener {
                    serviceScope.launch {
                        val granted = repository.spendCoinForAppPass(pkg)
                        if (granted) {
                            removeLockOverlay()
                            val updated = repository.prefs.getSnapshot()
                            showOrUpdatePassPill(pkg, updated.activePassExpiresAtMillis)
                            startPassWatchdog()
                        }
                    }
                }
            }
            card.addView(unlockBtn)
        }

        val studyBtnBg = GradientDrawable().apply {
            cornerRadius = dpToPx(14).toFloat()
            setColor(Color.parseColor("#10B981"))
        }
        val startStudyBtn = Button(this).apply {
            text = "Start Study"
            setTextColor(Color.parseColor("#090D16"))
            background = studyBtnBg
            isAllCaps = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = dpToPx(10) }
            setOnClickListener {
                removeLockOverlay()
                val launch = Intent(this@AppBlockerAccessibilityService, MainActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                }
                startActivity(launch)
            }
        }
        card.addView(startStudyBtn)

        val homeBtnBg = GradientDrawable().apply {
            cornerRadius = dpToPx(14).toFloat()
            setColor(Color.parseColor("#1E293B"))
            setStroke(dpToPx(1), Color.parseColor("#2A3958"))
        }
        val homeBtn = Button(this).apply {
            text = "Return Home"
            setTextColor(Color.parseColor("#F8FAFC"))
            background = homeBtnBg
            isAllCaps = false
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
            setOnClickListener {
                performGlobalAction(GLOBAL_ACTION_HOME)
                removeLockOverlay()
            }
        }
        card.addView(homeBtn)
        root.addView(card)

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_SYSTEM_ALERT
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or WindowManager.LayoutParams.FLAG_FULLSCREEN,
            PixelFormat.TRANSLUCENT
        )

        try {
            wm.addView(root, params)
            lockOverlayView = root
        } catch (_: Exception) {
            lockOverlayView = null
        }
    }

    private fun removeLockOverlay() {
        val view = lockOverlayView ?: return
        try {
            windowManager?.removeView(view)
        } catch (_: Exception) {
        }
        lockOverlayView = null
        lockTargetPackage = ""
    }

    private fun dpToPx(dp: Int): Int {
        return TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            dp.toFloat(),
            resources.displayMetrics
        ).toInt()
    }

    override fun onDestroy() {
        passWatchdogJob?.cancel()
        removeLockOverlay()
        removePassPill()
        serviceScope.cancel()
        super.onDestroy()
    }
}
