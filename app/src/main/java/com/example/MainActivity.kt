package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.AppUpdateCard
import com.example.ui.components.UpdateAvailableDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PermissionSetupScreen
import com.example.ui.screens.StatusBarScreen
import com.example.ui.screens.StylesScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.AppTab
import com.example.viewmodel.BatteryViewModel
import com.example.viewmodel.UpdateViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: BatteryViewModel by viewModels()
    private val updateViewModel: UpdateViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            MyApplicationTheme {
                MashaBatteryApp(
                    viewModel = viewModel,
                    updateViewModel = updateViewModel
                )
            }
        }
    }
}

private fun checkNotificationPermission(context: android.content.Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        true
    }
}

@Composable
private fun MashaBatteryApp(
    viewModel: BatteryViewModel,
    updateViewModel: UpdateViewModel
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val updateState by updateViewModel.updateState.collectAsStateWithLifecycle()
    val updateRepoConfig by updateViewModel.repoConfig.collectAsStateWithLifecycle()
    val showUpdateDialog by updateViewModel.showDialog.collectAsStateWithLifecycle()
    val updateToast by updateViewModel.statusToast.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }
    var hasNotifPermission by remember { mutableStateOf(checkNotificationPermission(context)) }

    // Refresh permissions & resume pending APK install on every ON_RESUME
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotifPermission = checkNotificationPermission(context)
                viewModel.refreshPermissions()
                updateViewModel.onResumeFromSettings()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        updateViewModel.autoCheckOnLaunchIfNeeded()
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val msg = uiState.snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearSnackbar()
    }

    LaunchedEffect(updateToast) {
        val msg = updateToast ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        updateViewModel.clearStatusToast()
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        if (granted) {
            if (uiState.prefs.setupCompleted) {
                viewModel.setNotificationEnabled(true)
            } else {
                viewModel.showMessage("Notification permission enabled ✓")
            }
        } else {
            viewModel.showMessage("Please allow notification permission to continue")
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.setCustomPhotoUri(uri)
        }
    }

    val overlaySettingsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.refreshPermissions()
    }

    fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkNotificationPermission(context)) {
                hasNotifPermission = true
            } else {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            hasNotifPermission = true
        }
    }

    fun requestOrToggleNotification(enable: Boolean) {
        if (!enable) {
            viewModel.setNotificationEnabled(false)
            return
        }
        if (checkNotificationPermission(context)) {
            hasNotifPermission = true
            viewModel.setNotificationEnabled(true)
        } else {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    fun requestOrToggleOverlay(enable: Boolean) {
        if (!enable) {
            viewModel.setOverlayEnabled(false)
            return
        }
        if (uiState.hasAccessibilityPermission || uiState.hasOverlayPermission) {
            viewModel.setOverlayEnabled(true)
        } else {
            overlaySettingsLauncher.launch(viewModel.openAccessibilitySettingsIntent())
        }
    }

    // Mandatory onboarding gate until both Notification & Accessibility permissions are granted!
    val needsSetup = !uiState.prefs.setupCompleted || !hasNotifPermission || !uiState.hasAccessibilityPermission

    if (needsSetup) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        shape = RoundedCornerShape(18.dp),
                        containerColor = MaterialTheme.colorScheme.onBackground,
                        contentColor = MaterialTheme.colorScheme.background
                    )
                }
            }
        ) { innerPadding ->
            PermissionSetupScreen(
                uiState = uiState,
                hasNotificationPermission = hasNotifPermission,
                onRequestNotification = ::requestNotificationPermission,
                onRequestAccessibility = {
                    overlaySettingsLauncher.launch(viewModel.openAccessibilitySettingsIntent())
                },
                onCompleteSetup = viewModel::completeMandatorySetup,
                modifier = Modifier.padding(innerPadding)
            )
        }
        return
    }

    if (uiState.activeTab != AppTab.HOME) {
        BackHandler { viewModel.selectTab(AppTab.HOME) }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(18.dp),
                    containerColor = MaterialTheme.colorScheme.onBackground,
                    contentColor = MaterialTheme.colorScheme.background
                )
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                tonalElevation = 6.dp
            ) {
                NavigationBarItem(
                    selected = uiState.activeTab == AppTab.HOME,
                    onClick = { viewModel.selectTab(AppTab.HOME) },
                    icon = {
                        Icon(
                            imageVector = if (uiState.activeTab == AppTab.HOME) Icons.Filled.Home else Icons.Outlined.Home,
                            contentDescription = stringResource(R.string.nav_home)
                        )
                    },
                    label = { Text(stringResource(R.string.nav_home)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier.testTag("nav_tab_home")
                )
                NavigationBarItem(
                    selected = uiState.activeTab == AppTab.STYLES,
                    onClick = { viewModel.selectTab(AppTab.STYLES) },
                    icon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_palette),
                            contentDescription = stringResource(R.string.nav_styles),
                            modifier = Modifier.size(22.dp)
                        )
                    },
                    label = { Text(stringResource(R.string.nav_styles)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier.testTag("nav_tab_styles")
                )
                NavigationBarItem(
                    selected = uiState.activeTab == AppTab.STATUS_BAR,
                    onClick = { viewModel.selectTab(AppTab.STATUS_BAR) },
                    icon = {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_tune),
                            contentDescription = stringResource(R.string.nav_status_bar),
                            modifier = Modifier.size(22.dp)
                        )
                    },
                    label = { Text(stringResource(R.string.nav_status_bar)) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    modifier = Modifier.testTag("nav_tab_statusbar")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(top = 6.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                AnimatedContent(
                    targetState = uiState.activeTab,
                    transitionSpec = {
                        val forward = targetState.ordinal >= initialState.ordinal
                        val slideIn = slideInHorizontally(
                            animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow)
                        ) { width -> if (forward) width / 8 else -width / 8 }
                        val slideOut = slideOutHorizontally(
                            animationSpec = tween(durationMillis = 180)
                        ) { width -> if (forward) -width / 10 else width / 10 }
                        (slideIn + fadeIn(tween(220)) + scaleIn(initialScale = 0.98f, animationSpec = tween(220)))
                            .togetherWith(slideOut + fadeOut(tween(150)))
                    },
                    label = "tab_animated_content"
                ) { tab ->
                    when (tab) {
                        AppTab.HOME -> HomeScreen(
                            uiState = uiState,
                            onPreviewLevelChange = viewModel::setPreviewLevel,
                            onTogglePreviewCharging = viewModel::togglePreviewCharging,
                            onReturnToLive = viewModel::returnToLiveBattery,
                            onToggleNotification = ::requestOrToggleNotification,
                            onToggleOverlay = ::requestOrToggleOverlay,
                            onOpenStyles = { viewModel.selectTab(AppTab.STYLES) },
                            onOpenStatusBar = { viewModel.selectTab(AppTab.STATUS_BAR) },
                            onPinWidget = viewModel::requestPinWidget,
                            updateCard = {
                                AppUpdateCard(
                                    installedVersion = updateViewModel.installedVersion,
                                    repoConfig = updateRepoConfig,
                                    updateState = updateState,
                                    isBuiltInRepo = updateViewModel.isBuiltInRepo,
                                    onCheckNow = updateViewModel::checkNow,
                                    onSaveRepo = updateViewModel::saveAndCheckRepo,
                                    onClearRepo = updateViewModel::clearRepoConfig,
                                    onOpenUpdateDialog = updateViewModel::reopenAvailableDialog
                                )
                            }
                        )

                        AppTab.STYLES -> StylesScreen(
                            uiState = uiState,
                            onSelectCategory = viewModel::selectCategory,
                            onSelectStyle = viewModel::selectStyle,
                            onPickCustomPhoto = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            onResetToMasha = { viewModel.setCustomPhotoUri(null) }
                        )

                        AppTab.STATUS_BAR -> StatusBarScreen(
                            uiState = uiState,
                            onToggleOverlay = ::requestOrToggleOverlay,
                            onGrantOverlayPermission = {
                                overlaySettingsLauncher.launch(viewModel.openAccessibilitySettingsIntent())
                            },
                            onSelectTheme = viewModel::selectBarTheme,
                            onSelectAvatarMode = viewModel::selectBarAvatarMode,
                            onHeightChange = viewModel::updateBarHeight,
                            onOpacityChange = viewModel::updateBarOpacity,
                            onTopOffsetChange = viewModel::updateBarTopOffset,
                            onCornerRadiusChange = viewModel::updateBarCornerRadius,
                            onToggleClock = viewModel::toggleShowClock,
                            onToggleSignal = viewModel::toggleShowSignal,
                            onToggleWifi = viewModel::toggleShowWifi,
                            onTogglePercent = viewModel::toggleShowPercentage,
                            onToggleFullCover = viewModel::toggleFullCover,
                            onToggleOverlayAnimation = viewModel::toggleOverlayAnimation,
                            onReset = viewModel::resetStatusBarDefaults
                        )
                    }
                }
            }
        }
    }

    if (showUpdateDialog) {
        UpdateAvailableDialog(
            state = updateState,
            installedVersion = updateViewModel.installedVersion,
            onStartDownload = updateViewModel::startDownloadAndInstall,
            onCancelDownload = updateViewModel::cancelDownload,
            onOpenInstallPermission = {
                overlaySettingsLauncher.launch(updateViewModel.openInstallPermissionIntent())
            },
            onInstallReadyApk = updateViewModel::proceedToInstall,
            onDismiss = updateViewModel::dismissOptionalDialog
        )
    }
}
