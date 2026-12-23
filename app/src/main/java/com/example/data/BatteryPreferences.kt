package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.model.AppPrefsState
import com.example.model.MashaIconStyle
import com.example.model.StatusBarAvatarMode
import com.example.model.StatusBarTheme

class BatteryPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): AppPrefsState = AppPrefsState(
        selectedStyle = MashaIconStyle.fromId(prefs.getString(KEY_STYLE, null)),
        customPhotoUri = prefs.getString(KEY_CUSTOM_PHOTO_URI, null),
        notificationEnabled = prefs.getBoolean(KEY_NOTIF_ENABLED, false),
        overlayEnabled = prefs.getBoolean(KEY_OVERLAY_ENABLED, false),
        setupCompleted = prefs.getBoolean(KEY_SETUP_COMPLETED, false),
        fullCoverStatusBar = prefs.getBoolean(KEY_FULL_COVER, true),
        overlayAnimationEnabled = prefs.getBoolean(KEY_OVERLAY_ANIM, true),
        barTheme = StatusBarTheme.fromId(prefs.getString(KEY_BAR_THEME, null)),
        barAvatarMode = StatusBarAvatarMode.fromId(prefs.getString(KEY_BAR_AVATAR_MODE, null)),
        barHeightDp = prefs.getFloat(KEY_BAR_HEIGHT, 44f).coerceIn(28f, 68f),
        barOpacity = prefs.getFloat(KEY_BAR_OPACITY, 1.0f).coerceIn(0.30f, 1.0f),
        barTopOffsetDp = prefs.getFloat(KEY_BAR_TOP_OFFSET, 0f).coerceIn(0f, 32f),
        barCornerRadiusDp = prefs.getFloat(KEY_BAR_RADIUS, 0f).coerceIn(0f, 28f),
        showClock = prefs.getBoolean(KEY_SHOW_CLOCK, true),
        showSignal = prefs.getBoolean(KEY_SHOW_SIGNAL, true),
        showWifi = prefs.getBoolean(KEY_SHOW_WIFI, true),
        showPercentage = prefs.getBoolean(KEY_SHOW_PERCENT, true)
    )

    fun save(state: AppPrefsState) {
        prefs.edit()
            .putString(KEY_STYLE, state.selectedStyle.id)
            .putString(KEY_CUSTOM_PHOTO_URI, state.customPhotoUri)
            .putBoolean(KEY_NOTIF_ENABLED, state.notificationEnabled)
            .putBoolean(KEY_OVERLAY_ENABLED, state.overlayEnabled)
            .putBoolean(KEY_SETUP_COMPLETED, state.setupCompleted)
            .putBoolean(KEY_FULL_COVER, state.fullCoverStatusBar)
            .putBoolean(KEY_OVERLAY_ANIM, state.overlayAnimationEnabled)
            .putString(KEY_BAR_THEME, state.barTheme.id)
            .putString(KEY_BAR_AVATAR_MODE, state.barAvatarMode.id)
            .putFloat(KEY_BAR_HEIGHT, state.barHeightDp)
            .putFloat(KEY_BAR_OPACITY, state.barOpacity)
            .putFloat(KEY_BAR_TOP_OFFSET, state.barTopOffsetDp)
            .putFloat(KEY_BAR_RADIUS, state.barCornerRadiusDp)
            .putBoolean(KEY_SHOW_CLOCK, state.showClock)
            .putBoolean(KEY_SHOW_SIGNAL, state.showSignal)
            .putBoolean(KEY_SHOW_WIFI, state.showWifi)
            .putBoolean(KEY_SHOW_PERCENT, state.showPercentage)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "masha_battery_prefs"
        private const val KEY_STYLE = "selected_style"
        private const val KEY_CUSTOM_PHOTO_URI = "custom_photo_uri"
        private const val KEY_NOTIF_ENABLED = "notif_enabled"
        private const val KEY_OVERLAY_ENABLED = "overlay_enabled"
        private const val KEY_SETUP_COMPLETED = "setup_completed"
        private const val KEY_FULL_COVER = "full_cover_status_bar"
        private const val KEY_OVERLAY_ANIM = "overlay_anim_enabled"
        private const val KEY_BAR_THEME = "bar_theme"
        private const val KEY_BAR_AVATAR_MODE = "bar_avatar_mode"
        private const val KEY_BAR_HEIGHT = "bar_height"
        private const val KEY_BAR_OPACITY = "bar_opacity"
        private const val KEY_BAR_TOP_OFFSET = "bar_top_offset"
        private const val KEY_BAR_RADIUS = "bar_radius"
        private const val KEY_SHOW_CLOCK = "show_clock"
        private const val KEY_SHOW_SIGNAL = "show_signal"
        private const val KEY_SHOW_WIFI = "show_wifi"
        private const val KEY_SHOW_PERCENT = "show_percent"
    }
}
