package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.PixelFormat
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.ImageView
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.graphics.drawable.IconCompat
import com.example.MainActivity
import com.example.R
import com.example.data.BatteryMonitor
import com.example.data.BatteryPreferences
import com.example.model.AppPrefsState
import com.example.model.BatterySnapshot
import com.example.model.StatusBarAvatarMode
import com.example.render.MashaBitmapRenderer
import com.example.widget.MashaBatteryWidgetProvider

class BatteryMonitorService : Service() {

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
            if (prefs.overlayEnabled && prefs.overlayAnimationEnabled && canDrawOverlay(this@BatteryMonitorService) && powerManager.isInteractive) {
                animPhase = (animPhase + 0.22f) % (Math.PI.toFloat() * 4f)
                renderOverlayFrame(prefs, lastSnapshot)
                mainHandler.postDelayed(this, 180L)
            } else {
                isAnimating = false
            }
        }
    }

    private val batteryAndTimeReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED,
                Intent.ACTION_POWER_CONNECTED,
                Intent.ACTION_POWER_DISCONNECTED -> {
                    lastSnapshot = BatteryMonitor.readCurrent(this@BatteryMonitorService)
                    MashaBatteryWidgetProvider.updateAll(this@BatteryMonitorService)
                    refreshOutputs()
                }
                Intent.ACTION_TIME_TICK -> {
                    refreshOutputs()
                }
                Intent.ACTION_SCREEN_ON -> {
                    startAnimationIfNeeded(prefsStore.load())
                    refreshOutputs()
                }
                Intent.ACTION_SCREEN_OFF -> {
                    stopAnimation()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        prefsStore = BatteryPreferences(this)
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        createChannel()
        lastSnapshot = BatteryMonitor.readCurrent(this)
        registerReceivers()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopAnimation()
            removeOverlay()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val prefs = prefsStore.load()
        if (!prefs.notificationEnabled && !prefs.overlayEnabled) {
            stopAnimation()
            removeOverlay()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildNotification(prefs, lastSnapshot)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }

        refreshOverlay(prefs, lastSnapshot)
        startAnimationIfNeeded(prefs)
        MashaBatteryWidgetProvider.updateAll(this)
        return START_STICKY
    }

    override fun onDestroy() {
        stopAnimation()
        removeOverlay()
        cachedAvatarBitmap?.recycle()
        cachedAvatarBitmap = null
        if (isReceiverRegistered) {
            try {
                unregisterReceiver(batteryAndTimeReceiver)
            } catch (_: IllegalArgumentException) {
            }
            isReceiverRegistered = false
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun registerReceivers() {
        if (isReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        registerReceiver(batteryAndTimeReceiver, filter)
        isReceiverRegistered = true
    }

    private fun startAnimationIfNeeded(prefs: AppPrefsState) {
        if (prefs.overlayEnabled && prefs.overlayAnimationEnabled && canDrawOverlay(this) && powerManager.isInteractive) {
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

    private fun refreshOutputs() {
        val prefs = prefsStore.load()
        if (!prefs.notificationEnabled && !prefs.overlayEnabled) {
            stopAnimation()
            removeOverlay()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(NOTIFICATION_ID, buildNotification(prefs, lastSnapshot))
        refreshOverlay(prefs, lastSnapshot)
        startAnimationIfNeeded(prefs)
    }

    private fun buildNotification(prefs: AppPrefsState, snapshot: BatterySnapshot): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingOpen = PendingIntent.getActivity(
            this,
            0,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val smallIconBmp = MashaBitmapRenderer.renderStatusBarSmallIcon(
            level = snapshot.level,
            isCharging = snapshot.isCharging
        )
        val bannerBmp = MashaBitmapRenderer.renderBannerBitmap(
            context = this,
            snapshot = snapshot,
            style = prefs.selectedStyle,
            customPhotoUri = prefs.customPhotoUri,
            widthPx = 720,
            heightPx = 210
        )

        val remoteViews = RemoteViews(packageName, R.layout.notification_masha_battery).apply {
            setImageViewBitmap(R.id.notif_banner_image, bannerBmp)
        }

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(IconCompat.createWithBitmap(smallIconBmp))
            .setContentTitle("${snapshot.level}% • ${snapshot.mood.title}")
            .setContentText("${prefs.selectedStyle.displayName} • ${snapshot.powerSource}")
            .setCustomContentView(remoteViews)
            .setCustomBigContentView(remoteViews)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(pendingOpen)
            .build()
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
        return if (resId > 0) resources.getDimensionPixelSize(resId) else dpToPx(34f)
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

    private fun refreshOverlay(prefs: AppPrefsState, snapshot: BatterySnapshot) {
        // When the Accessibility bar is active, it draws ABOVE the real system status bar —
        // always hide our lower-layer fallback overlay so two bars never overlap!
        if (MashaStatusBarAccessibilityService.isServiceConnected || MashaStatusBarAccessibilityService.isEnabled(this)) {
            stopAnimation()
            removeOverlay()
            return
        }
        if (!prefs.overlayEnabled || !canDrawOverlay(this)) {
            stopAnimation()
            removeOverlay()
            return
        }

        val dm = resources.displayMetrics
        val screenWidth = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            windowManager.currentWindowMetrics.bounds.width().coerceAtLeast(dm.widthPixels)
        } else {
            dm.widthPixels
        }

        val widthPx = if (prefs.fullCoverStatusBar) {
            screenWidth
        } else {
            (screenWidth - dpToPx(16f)).coerceAtLeast(240)
        }

        val heightPx = dpToPx(prefs.barHeightDp.coerceIn(28f, 68f))
        val topOffsetPx = dpToPx(prefs.barTopOffsetDp.coerceIn(0f, 32f))

        if (overlayBitmap == null || overlayBitmap?.width != widthPx || overlayBitmap?.height != heightPx) {
            overlayBitmap?.recycle()
            overlayBitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
            overlayCanvas = Canvas(overlayBitmap!!)
        }

        renderOverlayFrame(prefs, snapshot)

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val params = WindowManager.LayoutParams(
            widthPx,
            heightPx,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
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
            removeOverlay()
        }
    }

    private fun renderOverlayFrame(prefs: AppPrefsState, snapshot: BatterySnapshot) {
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

    private fun removeOverlay() {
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

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_desc)
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    private fun dpToPx(dp: Float): Int = TypedValue.applyDimension(
        TypedValue.COMPLEX_UNIT_DIP,
        dp,
        resources.displayMetrics
    ).toInt()

    companion object {
        const val CHANNEL_ID = "masha_battery_live_channel"
        const val NOTIFICATION_ID = 2026
        const val ACTION_UPDATE = "com.example.ACTION_UPDATE_BATTERY_SERVICE"
        const val ACTION_STOP = "com.example.ACTION_STOP_BATTERY_SERVICE"

        fun canDrawOverlay(context: Context): Boolean =
            Settings.canDrawOverlays(context)

        fun sync(context: Context, prefs: AppPrefsState) {
            // Always notify the Accessibility bar to repaint immediately with latest settings
            MashaStatusBarAccessibilityService.requestRefresh(context)

            val intent = Intent(context, BatteryMonitorService::class.java)
            if (prefs.notificationEnabled || (prefs.overlayEnabled && !MashaStatusBarAccessibilityService.isEnabled(context))) {
                intent.action = ACTION_UPDATE
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(intent)
                    } else {
                        context.startService(intent)
                    }
                } catch (_: Exception) {
                }
            } else {
                intent.action = ACTION_STOP
                try {
                    context.stopService(intent)
                } catch (_: Exception) {
                }
            }
        }
    }
}
