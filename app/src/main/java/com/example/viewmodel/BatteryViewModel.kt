package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BatteryMonitor
import com.example.data.BatteryPreferences
import com.example.model.AppPrefsState
import com.example.model.BatterySnapshot
import com.example.model.MashaIconStyle
import com.example.model.StatusBarAvatarMode
import com.example.model.StatusBarTheme
import com.example.model.StyleCategory
import com.example.service.BatteryMonitorService
import com.example.widget.MashaBatteryWidgetProvider
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab { HOME, STYLES, STATUS_BAR }

data class BatteryUiState(
    val activeTab: AppTab = AppTab.HOME,
    val realBattery: BatterySnapshot = BatterySnapshot(),
    val prefs: AppPrefsState = AppPrefsState(),
    val selectedCategory: StyleCategory = StyleCategory.ALL,
    val isPreviewMode: Boolean = false,
    val previewLevel: Int = 78,
    val previewCharging: Boolean = false,
    val hasOverlayPermission: Boolean = false,
    val hasAccessibilityPermission: Boolean = false,
    val snackbarMessage: String? = null
) {
    val displayedBattery: BatterySnapshot
        get() = if (isPreviewMode) {
            realBattery.copy(
                level = previewLevel,
                isCharging = previewCharging,
                statusLabel = if (previewCharging) "Preview Charging" else "Preview Mode"
            )
        } else {
            realBattery
        }
}

class BatteryViewModel(application: Application) : AndroidViewModel(application) {

    private val context = application.applicationContext
    private val prefsStore = BatteryPreferences(context)
    private var serviceSyncJob: Job? = null

    private val _uiState = MutableStateFlow(
        BatteryUiState(
            realBattery = BatteryMonitor.readCurrent(context),
            prefs = prefsStore.load(),
            hasOverlayPermission = BatteryMonitorService.canDrawOverlay(context),
            hasAccessibilityPermission = com.example.service.MashaStatusBarAccessibilityService.isEnabled(context)
        )
    )
    val uiState: StateFlow<BatteryUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            BatteryMonitor.observe(context).collect { snapshot ->
                _uiState.update { state ->
                    state.copy(
                        realBattery = snapshot,
                        previewLevel = if (state.isPreviewMode) state.previewLevel else snapshot.level
                    )
                }
            }
        }
        // Keep service synced on cold launch if user previously enabled it
        val initial = _uiState.value.prefs
        if (initial.notificationEnabled || initial.overlayEnabled) {
            BatteryMonitorService.sync(context, initial)
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun selectCategory(category: StyleCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun setPreviewLevel(level: Int) {
        _uiState.update {
            it.copy(
                isPreviewMode = true,
                previewLevel = level.coerceIn(0, 100)
            )
        }
    }

    fun togglePreviewCharging() {
        _uiState.update {
            it.copy(
                isPreviewMode = true,
                previewCharging = !it.previewCharging
            )
        }
    }

    fun returnToLiveBattery() {
        _uiState.update {
            it.copy(
                isPreviewMode = false,
                previewLevel = it.realBattery.level,
                previewCharging = it.realBattery.isCharging
            )
        }
    }

    fun selectStyle(style: MashaIconStyle) {
        updatePrefs(toast = "${style.displayName} style applied") {
            it.copy(selectedStyle = style)
        }
    }

    fun setCustomPhotoUri(uri: Uri?) {
        val uriString = uri?.toString()
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Non-persistable URI from picker is still valid while granted
            }
        }
        updatePrefs(toast = if (uri != null) "Custom photo updated" else "Masha doll restored") {
            it.copy(customPhotoUri = uriString)
        }
    }

    fun setNotificationEnabled(enabled: Boolean) {
        updatePrefs(toast = if (enabled) "Live battery notification ON" else "Live notification OFF") {
            it.copy(notificationEnabled = enabled)
        }
    }

    fun setOverlayEnabled(enabled: Boolean) {
        val overlayGranted = BatteryMonitorService.canDrawOverlay(context)
        val a11yGranted = com.example.service.MashaStatusBarAccessibilityService.isEnabled(context)
        _uiState.update {
            it.copy(
                hasOverlayPermission = overlayGranted,
                hasAccessibilityPermission = a11yGranted
            )
        }
        if (enabled && !a11yGranted && !overlayGranted) {
            _uiState.update {
                it.copy(snackbarMessage = "Please turn ON Sabita&Misha in Accessibility settings")
            }
            return
        }
        updatePrefs(
            toast = if (enabled) {
                if (a11yGranted) "Top bar replaced cleanly ✓" else "Overlay enabled (turn ON Accessibility to hide old bar)"
            } else {
                "Custom status bar OFF"
            }
        ) {
            it.copy(overlayEnabled = enabled)
        }
    }

    fun completeMandatorySetup() {
        val overlayGranted = BatteryMonitorService.canDrawOverlay(context)
        val a11yGranted = com.example.service.MashaStatusBarAccessibilityService.isEnabled(context)
        _uiState.update {
            it.copy(
                hasOverlayPermission = overlayGranted,
                hasAccessibilityPermission = a11yGranted
            )
        }
        updatePrefs(toast = "Sabita&Misha Status Bar is now LIVE!") {
            it.copy(
                setupCompleted = true,
                notificationEnabled = true,
                overlayEnabled = a11yGranted || overlayGranted,
                fullCoverStatusBar = true,
                barHeightDp = 44f,
                barOpacity = 1.0f,
                barTopOffsetDp = 0f,
                barCornerRadiusDp = 0f,
                overlayAnimationEnabled = true
            )
        }
    }

    fun toggleFullCover(enabled: Boolean) {
        updatePrefs(
            toast = if (enabled) "Full solid cover hides old icons" else "Floating pill mode"
        ) {
            it.copy(
                fullCoverStatusBar = enabled,
                barOpacity = if (enabled) 1.0f else it.barOpacity,
                barTopOffsetDp = if (enabled) 0f else it.barTopOffsetDp,
                barCornerRadiusDp = if (enabled) 0f else 18f
            )
        }
    }

    fun toggleOverlayAnimation(enabled: Boolean) {
        updatePrefs { it.copy(overlayAnimationEnabled = enabled) }
    }

    fun refreshPermissions() {
        val overlayGranted = BatteryMonitorService.canDrawOverlay(context)
        val a11yGranted = com.example.service.MashaStatusBarAccessibilityService.isEnabled(context)
        _uiState.update { state ->
            val updated = state.copy(
                hasOverlayPermission = overlayGranted,
                hasAccessibilityPermission = a11yGranted
            )
            BatteryMonitorService.sync(context, state.prefs)
            updated
        }
    }

    fun selectBarTheme(theme: StatusBarTheme) {
        updatePrefs { it.copy(barTheme = theme) }
    }

    fun selectBarAvatarMode(mode: StatusBarAvatarMode) {
        updatePrefs { it.copy(barAvatarMode = mode) }
    }

    fun updateBarHeight(heightDp: Float) {
        updateBarSlider { it.copy(barHeightDp = heightDp.coerceIn(28f, 68f)) }
    }

    fun updateBarOpacity(opacity: Float) {
        updateBarSlider { it.copy(barOpacity = opacity.coerceIn(0.30f, 1f)) }
    }

    fun updateBarTopOffset(offsetDp: Float) {
        updateBarSlider { it.copy(barTopOffsetDp = offsetDp.coerceIn(0f, 32f)) }
    }

    fun updateBarCornerRadius(radiusDp: Float) {
        updateBarSlider { it.copy(barCornerRadiusDp = radiusDp.coerceIn(0f, 28f)) }
    }

    fun toggleShowClock(show: Boolean) = updatePrefs { it.copy(showClock = show) }
    fun toggleShowSignal(show: Boolean) = updatePrefs { it.copy(showSignal = show) }
    fun toggleShowWifi(show: Boolean) = updatePrefs { it.copy(showWifi = show) }
    fun toggleShowPercentage(show: Boolean) = updatePrefs { it.copy(showPercentage = show) }

    fun resetStatusBarDefaults() {
        updatePrefs(toast = "Status bar reset to solid full cover") {
            it.copy(
                barTheme = StatusBarTheme.BERRY,
                barAvatarMode = StatusBarAvatarMode.PEEK,
                fullCoverStatusBar = true,
                overlayAnimationEnabled = true,
                barHeightDp = 44f,
                barOpacity = 1.0f,
                barTopOffsetDp = 0f,
                barCornerRadiusDp = 0f,
                showClock = true,
                showSignal = true,
                showWifi = true,
                showPercentage = true
            )
        }
    }

    fun requestPinWidget() {
        val manager = android.appwidget.AppWidgetManager.getInstance(context)
        val component = android.content.ComponentName(context, MashaBatteryWidgetProvider::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
            manager.requestPinAppWidget(component, null, null)
            _uiState.update { it.copy(snackbarMessage = "Confirm to pin Sabita&Misha widget to home screen") }
        } else {
            _uiState.update {
                it.copy(snackbarMessage = "Long-press your home screen → Widgets → Sabita&Misha")
            }
        }
    }

    fun openOverlaySettingsIntent(): Intent = Intent(
        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
        Uri.parse("package:${context.packageName}")
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun openAccessibilitySettingsIntent(): Intent = Intent(
        Settings.ACTION_ACCESSIBILITY_SETTINGS
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(snackbarMessage = msg) }
    }

    private fun updateBarSlider(transform: (AppPrefsState) -> AppPrefsState) {
        val newPrefs = transform(_uiState.value.prefs)
        prefsStore.save(newPrefs)
        _uiState.update { it.copy(prefs = newPrefs) }
        // Immediate lightweight repaint for the live Accessibility status bar
        com.example.service.MashaStatusBarAccessibilityService.requestRefresh(context)
        // Debounce heavier foreground service / widget sync while user drags smoothly
        serviceSyncJob?.cancel()
        serviceSyncJob = viewModelScope.launch {
            delay(180L)
            BatteryMonitorService.sync(context, newPrefs)
        }
    }

    private fun updatePrefs(toast: String? = null, transform: (AppPrefsState) -> AppPrefsState) {
        val newPrefs = transform(_uiState.value.prefs)
        prefsStore.save(newPrefs)
        _uiState.update {
            it.copy(
                prefs = newPrefs,
                snackbarMessage = toast ?: it.snackbarMessage
            )
        }
        BatteryMonitorService.sync(context, newPrefs)
        MashaBatteryWidgetProvider.updateAll(context)
    }
}
