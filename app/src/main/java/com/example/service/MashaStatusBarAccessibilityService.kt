package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.PixelFormat
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.ImageView
import com.example.data.BatteryMonitor
import com.example.data.BatteryPreferences
import com.example.model.AppPrefsState
import com.example.model.BatterySnapshot
import com.example.model.StatusBarAvatarMode
import com.example.render.MashaBitmapRenderer

/**
 * Draws the solid, opaque Masha status bar using TYPE_ACCESSIBILITY_OVERLAY — the ONLY
 * standard Android window layer positioned cleanly ABOVE the system status bar on Android 12–15+
 * (ColorOS/Realme, OneUI, HyperOS, Pixel). Does NOT read or access any screen content.
 */
class MashaStatusBarAccessibilityService : AccessibilityService() {

    private lateinit var prefsStore: BatteryPreferences
    private lateinit var windowManager: WindowManager
    private lateinit var powerManager: PowerManager
    private val mainHandler = Handler(Looper.getMainLooper())

    private var overlayView: ImageView? = null
    private var overlayBitmap: Bitmap? = null
    private var overlayCanvas: Canvas? = null
    private var cachedAvatarBitmap: Bitmap? = null
    private var cachedAvatarKey: String = ""

    private var lastSnapshot = BatterySnapshot()
    private var isReceiverRegistered = false
    private var animPhase = 0f
    private var isAnimating = false

    private val animTickRunnable = object : Runnable {
        override fun run() {
            if (!isAnimating) return
            val prefs = prefsStore.load()
            if (prefs.overlayEnabled && prefs.overlayAnimationEnabled && powerManager.isInteractive) {
                animPhase = (animPhase + 0.22f) % (Math.PI.toFloat() * 4f)
                renderFrame(prefs, lastSnapshot)
                mainHandler.postDelayed(this, 180L)
            } else {
                isAnimating = false
            }
        }
    }

    private val updateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED,
                Intent.ACTION_POWER_CONNECTED,
                Intent.ACTION_POWER_DISCONNECTED -> {
                    lastSnapshot = BatteryMonitor.readCurrent(this@MashaStatusBarAccessibilityService)
                    refreshBar()
                }
                Intent.ACTION_TIME_TICK,
                ACTION_REFRESH_BAR -> {
                    refreshBar()
                }
                Intent.ACTION_SCREEN_ON -> {
                    refreshBar()
                    startAnimationIfNeeded(prefsStore.load())
                }
                Intent.ACTION_SCREEN_OFF -> {
                    stopAnimation()
                }
            }
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        isServiceConnected = true
        prefsStore = BatteryPreferences(this)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        lastSnapshot = BatteryMonitor.readCurrent(this)
        registerReceivers()
        refreshBar()
        // Tell BatteryMonitorService to remove its lower-layer fallback bar so no double bar appears!
        BatteryMonitorService.sync(this, prefsStore.load())
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally unused — we never read screen content or user interactions.
    }

    override fun onInterrupt() {
        stopAnimation()
    }

    override fun onDestroy() {
        isServiceConnected = false
        stopAnimation()
        removeBar()
        cachedAvatarBitmap?.recycle()
        cachedAvatarBitmap = null
        if (isReceiverRegistered) {
            try {
                unregisterReceiver(updateReceiver)
            } catch (_: IllegalArgumentException) {
            }
            isReceiverRegistered = false
        }
        super.onDestroy()
    }

    private fun registerReceivers() {
        if (isReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(ACTION_REFRESH_BAR)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(updateReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(updateReceiver, filter)
        }
        isReceiverRegistered = true
    }

    private fun refreshBar() {
        val prefs = prefsStore.load()
        if (!prefs.overlayEnabled) {
            stopAnimation()
            removeBar()
            return
        }

        val dm = resources.displayMetrics
        val screenWidth = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            windowManager.currentWindowMetrics.bounds.width().coerceAtLeast(dm.widthPixels)
        } else {
            dm.widthPixels
        }

        val systemBarPx = getSystemStatusBarHeightPx()
        val widthPx = if (prefs.fullCoverStatusBar) {
            screenWidth
        } else {
            (screenWidth - dpToPx(12f)).coerceAtLeast(240)
        }
        val heightPx = dpToPx(prefs.barHeightDp.coerceIn(28f, 68f))
        val topOffsetPx = dpToPx(prefs.barTopOffsetDp.coerceIn(0f, 32f))

        if (overlayBitmap == null || overlayBitmap?.width != widthPx || overlayBitmap?.height != heightPx) {
            overlayBitmap?.recycle()
            overlayBitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
            overlayCanvas = Canvas(overlayBitmap!!)
        }

        renderFrame(prefs, lastSnapshot)

        val params = WindowManager.LayoutParams(
            widthPx,
            heightPx,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = 0
            y = topOffsetPx
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                fitInsetsTypes = 0
            }
        }

        val existing = overlayView
        try {
            if (existing == null) {
                val view = ImageView(this).apply {
                    scaleType = ImageView.ScaleType.FIT_XY
                    setImageBitmap(overlayBitmap)
                }
                windowManager.addView(view, params)
                overlayView = view
            } else {
                existing.setImageBitmap(overlayBitmap)
                windowManager.updateViewLayout(existing, params)
                existing.invalidate()
            }
        } catch (_: Exception) {
            removeBar()
        }

        startAnimationIfNeeded(prefs)
    }

    private fun renderFrame(prefs: AppPrefsState, snapshot: BatterySnapshot) {
        val canvas = overlayCanvas ?: return
        val bmp = overlayBitmap ?: return
        val (hasWifi, hasCell) = readNetworkFlags()
        val avatar = ensureAvatarLoaded(prefs)

        MashaBitmapRenderer.drawOpaqueStatusBar(
            canvas = canvas,
            widthPx = bmp.width,
            heightPx = bmp.height,
            snapshot = snapshot,
            style = prefs.selectedStyle,
            barTheme = prefs.barTheme,
            avatarMode = prefs.barAvatarMode,
            cachedAvatar = avatar,
            cornerRadiusPx = dpToPx(prefs.barCornerRadiusDp).toFloat(),
            opacity = prefs.barOpacity,
            fullCover = prefs.fullCoverStatusBar,
            showClock = prefs.showClock,
            showSignal = prefs.showSignal,
            showWifi = prefs.showWifi,
            showPercent = prefs.showPercentage,
            hasWifi = hasWifi,
            hasCellular = hasCell,
            animPhase = animPhase
        )
        overlayView?.invalidate()
    }

    private fun startAnimationIfNeeded(prefs: AppPrefsState) {
        if (prefs.overlayEnabled && prefs.overlayAnimationEnabled && powerManager.isInteractive) {
            if (!isAnimating) {
                isAnimating = true
                mainHandler.removeCallbacks(animTickRunnable)
                mainHandler.postDelayed(animTickRunnable, 180L)
            }
        } else {
            stopAnimation()
        }
    }

    private fun stopAnimation() {
        isAnimating = false
        mainHandler.removeCallbacks(animTickRunnable)
    }

    private fun removeBar() {
        val view = overlayView
        if (view != null) {
            try {
                windowManager.removeView(view)
            } catch (_: Exception) {
            }
            overlayView = null
        }
        overlayCanvas = null
        overlayBitmap?.recycle()
        overlayBitmap = null
    }

    private fun ensureAvatarLoaded(prefs: AppPrefsState): Bitmap {
        val key = "${prefs.barAvatarMode.id}_${prefs.customPhotoUri ?: "builtin"}"
        val existing = cachedAvatarBitmap
        if (existing != null && !existing.isRecycled && cachedAvatarKey == key) {
            return existing
        }
        val loaded = MashaBitmapRenderer.loadPoseSprite(
            context = this,
            avatarMode = prefs.barAvatarMode,
            customPhotoUri = prefs.customPhotoUri
        )
        cachedAvatarBitmap?.recycle()
        cachedAvatarBitmap = loaded
        cachedAvatarKey = key
        return loaded
    }

    private fun getSystemStatusBarHeightPx(): Int {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                val insets = windowManager.currentWindowMetrics.windowInsets
                    .getInsetsIgnoringVisibility(WindowInsets.Type.statusBars() or WindowInsets.Type.displayCutout())
                if (insets.top > 0) return insets.top
            } catch (_: Exception) {
            }
        }
        val resId = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resId > 0) resources.getDimensionPixelSize(resId) else dpToPx(36f)
    }

    private fun readNetworkFlags(): Pair<Boolean, Boolean> {
        return try {
            val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = cm.activeNetwork ?: return Pair(false, false)
            val caps = cm.getNetworkCapabilities(network) ?: return Pair(false, false)
            Pair(
                caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI),
                caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
            )
        } catch (_: Exception) {
            Pair(true, true)
        }
    }

    private fun dpToPx(dp: Float): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        dp,
        resources.displayMetrics
    ).toInt()

    companion object {
        const val ACTION_REFRESH_BAR = "com.example.ACTION_REFRESH_ACCESSIBILITY_BAR"

        @Volatile
        var isServiceConnected: Boolean = false
            private set

        fun isEnabled(context: Context): Boolean {
            if (isServiceConnected) return true
            return try {
                val expected = ComponentName(context, MashaStatusBarAccessibilityService::class.java)
                val enabledServices = Settings.Secure.getString(
                    context.contentResolver,
                    Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
                ) ?: return false
                val splitter = TextUtils.SimpleStringSplitter(':')
                splitter.setString(enabledServices)
                while (splitter.hasNext()) {
                    val component = ComponentName.unflattenFromString(splitter.next())
                    if (component == expected) return true
                }
                false
            } catch (_: Exception) {
                false
            }
        }

        fun requestRefresh(context: Context) {
            try {
                context.sendBroadcast(
                    Intent(ACTION_REFRESH_BAR).setPackage(context.packageName)
                )
            } catch (_: Exception) {
            }
        }
    }
}
