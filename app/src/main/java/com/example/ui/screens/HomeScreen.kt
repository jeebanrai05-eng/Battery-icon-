package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.BuildConfig
import com.example.R
import com.example.model.BatterySnapshot
import com.example.ui.components.BatteryDashboardCard
import com.example.ui.components.BatteryHeroTelemetryPill
import com.example.ui.components.BatteryInformationCard
import com.example.ui.components.BatteryPercentageDisplay
import com.example.ui.components.BatteryQuickActionButton
import com.example.ui.components.BatteryStatusIndicator
import com.example.ui.components.BatteryTemperatureCard
import com.example.ui.components.MashaStyledBatteryGraphic
import com.example.ui.components.ModernAnimatedSlider
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GlassFillBottom
import com.example.ui.theme.GlassFillTop
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonBerry
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonViolet
import com.example.viewmodel.BatteryUiState
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    uiState: BatteryUiState,
    onPreviewLevelChange: (Int) -> Unit,
    onTogglePreviewCharging: () -> Unit,
    onReturnToLive: () -> Unit,
    onToggleNotification: (Boolean) -> Unit,
    onToggleOverlay: (Boolean) -> Unit,
    onOpenStyles: () -> Unit,
    onOpenStatusBar: () -> Unit,
    onPinWidget: () -> Unit,
    updateCard: @Composable () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val displayed = uiState.displayedBattery
    val live = uiState.realBattery
    val style = uiState.prefs.selectedStyle
    val mood = displayed.mood
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val startCol by animateColorAsState(
        targetValue = Color(style.startColor),
        animationSpec = tween(320),
        label = "accent_start_anim"
    )
    val endCol by animateColorAsState(
        targetValue = Color(style.endColor),
        animationSpec = tween(320),
        label = "accent_end_anim"
    )

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                // Subtle ambient neon nebula backdrop (zero bitmap overhead)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(startCol.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.08f),
                        radius = size.width * 0.85f
                    ),
                    radius = size.width * 0.85f,
                    center = Offset(size.width * 0.15f, size.height * 0.08f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(NeonViolet.copy(alpha = 0.11f), Color.Transparent),
                        center = Offset(size.width * 0.92f, size.height * 0.28f),
                        radius = size.width * 0.72f
                    ),
                    radius = size.width * 0.72f,
                    center = Offset(size.width * 0.92f, size.height * 0.28f)
                )
            },
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Item 0: Brand Header with Sabita&Misha gradient + v2.0.1 badge + LIVE pill
        item {
            val brandTransition = rememberInfiniteTransition(label = "brand_gradient_shift")
            val gradShift by brandTransition.animateFloat(
                initialValue = 0f,
                targetValue = 320f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 4000, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "brand_grad"
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Sabita&Misha",
                            style = TextStyle(
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 27.sp,
                                brush = Brush.linearGradient(
                                    colors = listOf(NeonBerry, Color(0xFFFF8EC4), NeonViolet),
                                    start = Offset(gradShift * 0.35f, 0f),
                                    end = Offset(gradShift + 240f, 0f)
                                )
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = NeonCyan.copy(alpha = 0.14f),
                            modifier = Modifier.border(
                                0.8.dp,
                                NeonCyan.copy(alpha = 0.4f),
                                RoundedCornerShape(50)
                            )
                        ) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}",
                                style = MaterialTheme.typography.labelSmall,
                                color = NeonCyan,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        text = if (uiState.isPreviewMode) {
                            "Previewing mood animations"
                        } else {
                            "Live battery • ${live.statusLabel}"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                BatteryStatusIndicator(
                    statusLabel = if (uiState.isPreviewMode) "Tap Live" else "LIVE",
                    isCharging = !uiState.isPreviewMode && live.isCharging,
                    isPreview = uiState.isPreviewMode,
                    onClick = if (uiState.isPreviewMode) onReturnToLive else null,
                    modifier = Modifier.testTag("live_status_badge")
                )
            }
        }

        // Item 1: Central Main Battery Display Card (Gauge + Masha Graphic + Temp/Voltage Strip)
        item {
            BatteryDashboardCard(
                accentStart = startCol,
                accentEnd = endCol,
                cornerRadius = 30.dp,
                borderAlpha = 0.55f,
                ambientGlow = true,
                contentPadding = 18.dp,
                modifier = Modifier.testTag("hero_battery_card")
            ) {
                // Mood badge + Style switcher chip
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(mood.accentHex).copy(alpha = 0.18f),
                        modifier = Modifier.border(
                            0.8.dp,
                            Color(mood.accentHex).copy(alpha = 0.48f),
                            RoundedCornerShape(50)
                        )
                    ) {
                        Text(
                            text = "${mood.badgeSymbol} ${mood.title}",
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                        )
                    }

                    Surface(
                        onClick = onOpenStyles,
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.10f),
                        modifier = Modifier
                            .border(0.8.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(50))
                            .testTag("hero_change_style_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_palette),
                                contentDescription = "Change style",
                                tint = NeonBerry,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = style.displayName,
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Responsive Center Display: Live Circular Gauge + Existing 3D Masha & Bear Graphic
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val useStacked = maxWidth < 330.dp
                    if (useStacked) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            BatteryPercentageDisplay(
                                level = displayed.level,
                                levelAvailable = if (uiState.isPreviewMode) true else live.levelAvailable,
                                isCharging = displayed.isCharging,
                                statusLabel = displayed.statusLabel,
                                accentStart = startCol,
                                accentEnd = endCol,
                                size = 132.dp
                            )
                            MashaStyledBatteryGraphic(
                                snapshot = displayed,
                                style = style,
                                customPhotoUri = uiState.prefs.customPhotoUri,
                                compact = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(152.dp)
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BatteryPercentageDisplay(
                                level = displayed.level,
                                levelAvailable = if (uiState.isPreviewMode) true else live.levelAvailable,
                                isCharging = displayed.isCharging,
                                statusLabel = displayed.statusLabel,
                                accentStart = startCol,
                                accentEnd = endCol,
                                size = 130.dp
                            )
                            MashaStyledBatteryGraphic(
                                snapshot = displayed,
                                style = style,
                                customPhotoUri = uiState.prefs.customPhotoUri,
                                compact = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(166.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = mood.message,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
                Text(
                    text = style.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Real-time Temperature & Voltage Telemetry Strip inside Central Card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BatteryHeroTelemetryPill(
                        iconRes = R.drawable.ic_thermometer,
                        label = "Temp",
                        value = live.temperatureC?.let { "${"%.1f".format(it)} °C" } ?: "Not Available",
                        accent = temperatureAccent(live.temperatureC),
                        modifier = Modifier.weight(1f)
                    )
                    BatteryHeroTelemetryPill(
                        iconRes = R.drawable.ic_bolt,
                        label = "Voltage",
                        value = live.voltageVolts?.let { "${"%.2f".format(it)} V" } ?: "Not Available",
                        accent = NeonCyan,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Item 2: Quick Actions Section (connected directly to real existing tabs & dashboard sections)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Quick Actions",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    modifier = Modifier.padding(start = 2.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BatteryQuickActionButton(
                        iconRes = R.drawable.ic_palette,
                        label = "Battery Themes",
                        subtitle = style.displayName,
                        accent = NeonBerry,
                        tagText = "Styles",
                        onClick = onOpenStyles,
                        testTag = "quick_action_themes",
                        modifier = Modifier.weight(1f)
                    )
                    BatteryQuickActionButton(
                        iconRes = R.drawable.ic_battery_pill,
                        label = "Battery Info",
                        subtitle = "6 live metrics",
                        accent = NeonCyan,
                        tagText = "Live",
                        onClick = {
                            coroutineScope.launch { listState.animateScrollToItem(4) }
                        },
                        testTag = "quick_action_info",
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    BatteryQuickActionButton(
                        iconRes = R.drawable.ic_bolt,
                        label = "Charging Settings",
                        subtitle = "Status bar & overlay",
                        accent = NeonEmerald,
                        onClick = onOpenStatusBar,
                        testTag = "quick_action_charging",
                        modifier = Modifier.weight(1f)
                    )
                    BatteryQuickActionButton(
                        iconRes = R.drawable.ic_tune,
                        label = "App Settings",
                        subtitle = "Icons & updates",
                        accent = NeonViolet,
                        onClick = {
                            coroutineScope.launch { listState.animateScrollToItem(7) }
                        },
                        testTag = "quick_action_settings",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Item 3: Battery Information Section Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Battery Information",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = NeonEmerald.copy(alpha = 0.14f),
                    modifier = Modifier.border(
                        0.7.dp,
                        NeonEmerald.copy(alpha = 0.35f),
                        RoundedCornerShape(50)
                    )
                ) {
                    Text(
                        text = "Device API",
                        style = MaterialTheme.typography.labelSmall,
                        color = NeonEmerald,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                    )
                }
            }
        }

        // Item 4: 6 Real Android Battery Information Cards
        item {
            BatteryInfoDashboardGrid(snapshot = live)
        }

        // Item 5: Interactive Mood Preview Slider (preserved existing feature)
        item {
            BatteryDashboardCard(
                accentStart = startCol,
                accentEnd = NeonViolet,
                cornerRadius = 24.dp,
                borderAlpha = 0.36f,
                contentPadding = 16.dp
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_sparkle),
                            contentDescription = null,
                            tint = NeonBerry,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Test Battery Moods",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                    Surface(
                        onClick = onTogglePreviewCharging,
                        shape = RoundedCornerShape(50),
                        color = if (displayed.isCharging) NeonEmerald else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.testTag("simulate_charge_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_bolt),
                                contentDescription = "Simulate charging",
                                tint = if (displayed.isCharging) Color(0xFF062519) else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (displayed.isCharging) "Charging" else "Charge",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (displayed.isCharging) Color(0xFF062519) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
                ModernAnimatedSlider(
                    label = "Battery Level Preview",
                    valueLabel = "${displayed.level}%",
                    value = displayed.level.toFloat(),
                    valueRange = 0f..100f,
                    stepSize = 5f,
                    accentStart = startCol,
                    accentEnd = endCol,
                    onValueChange = { onPreviewLevelChange(it.toInt()) },
                    testTag = "preview_level_slider"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("0% Sleepy", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("50% Cozy", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("100% Happy", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        // Item 6: Activate Battery Icon & App Settings Header
        item {
            Text(
                text = "Activate Battery Icon",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                modifier = Modifier.padding(start = 2.dp)
            )
        }

        // Item 7: Existing Service Toggles & Home Screen Widget Pin Card
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ActivationToggleRow(
                    iconRes = R.drawable.ic_battery_pill,
                    iconTint = NeonBerry,
                    title = "Live Notification Icon",
                    subtitle = "Shows % badge in status bar & Masha banner",
                    checked = uiState.prefs.notificationEnabled,
                    onCheckedChange = onToggleNotification,
                    testTag = "toggle_notification_service"
                )

                ActivationToggleRow(
                    iconRes = R.drawable.ic_tune,
                    iconTint = NeonEmerald,
                    title = "Custom Top Status Bar",
                    subtitle = if (uiState.hasAccessibilityPermission) {
                        "Accessibility ON • Old top bar hidden"
                    } else {
                        "Tap to enable Accessibility top-bar cover"
                    },
                    checked = uiState.prefs.overlayEnabled && uiState.hasAccessibilityPermission,
                    onCheckedChange = onToggleOverlay,
                    onCardClick = onOpenStatusBar,
                    testTag = "toggle_overlay_service"
                )

                val widgetShape = RoundedCornerShape(22.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(widgetShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(GlassFillTop.copy(alpha = 0.88f), GlassFillBottom.copy(alpha = 0.94f))
                            )
                        )
                        .border(
                            1.dp,
                            Brush.linearGradient(listOf(NeonAmber.copy(alpha = 0.38f), Color.White.copy(alpha = 0.08f))),
                            widgetShape
                        )
                        .clickable { onPinWidget() }
                        .testTag("pin_widget_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(NeonAmber.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_widgets),
                                contentDescription = "Pin widget",
                                tint = NeonAmber,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Home Screen Widget",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = "Add live Masha battery to your launcher",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = onPinWidget,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NeonBerry,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("pin_widget_button")
                        ) {
                            Text("Add", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Item 8: Preserved GitHub Auto-Update Card
        item {
            updateCard()
        }

        item { Spacer(modifier = Modifier.height(14.dp)) }
    }
}

private fun temperatureAccent(tempC: Float?): Color = when {
    tempC == null -> Color(0xFFA79AB6)
    tempC >= 42f -> NeonCoral
    tempC >= 38f -> NeonAmber
    tempC <= 5f -> NeonCyan
    else -> NeonEmerald
}

@Composable
private fun BatteryInfoDashboardGrid(snapshot: BatterySnapshot) {
    val levelAccent = when {
        !snapshot.levelAvailable -> MaterialTheme.colorScheme.onSurfaceVariant
        snapshot.isCharging -> NeonEmerald
        snapshot.level <= 20 -> NeonCoral
        snapshot.level <= 45 -> NeonAmber
        else -> NeonBerry
    }
    val statusAccent = when (snapshot.statusLabel) {
        "Charging" -> NeonEmerald
        "Full" -> NeonCyan
        "Not charging" -> NeonAmber
        "Unknown" -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> NeonViolet
    }
    val healthAccent = when (snapshot.healthLabel) {
        "Good" -> NeonEmerald
        "Overheat", "Dead", "Failure", "Over Voltage" -> NeonCoral
        "Cold" -> NeonCyan
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Row 1: CARD 1 (Battery Level) + CARD 2 (Temperature)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BatteryInformationCard(
                iconRes = R.drawable.ic_battery_pill,
                title = "Battery Level",
                value = if (snapshot.levelAvailable) "${snapshot.level}%" else "Not Available",
                subtitle = if (snapshot.levelAvailable) snapshot.mood.title else "No level reported",
                accent = levelAccent,
                progressFraction = if (snapshot.levelAvailable) snapshot.level / 100f else null,
                modifier = Modifier
                    .weight(1f)
                    .testTag("card_battery_level")
            )
            BatteryTemperatureCard(
                temperatureC = snapshot.temperatureC,
                modifier = Modifier
                    .weight(1f)
                    .testTag("card_battery_temperature")
            )
        }

        // Row 2: CARD 3 (Voltage in Volts) + CARD 4 (Charging Status)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BatteryInformationCard(
                iconRes = R.drawable.ic_bolt,
                title = "Voltage",
                value = snapshot.voltageVolts?.let { "${"%.2f".format(it)} V" } ?: "Not Available",
                subtitle = snapshot.voltageMv?.let { "$it mV reported" } ?: "Sensor unavailable",
                accent = NeonCyan,
                modifier = Modifier
                    .weight(1f)
                    .testTag("card_battery_voltage")
            )
            BatteryInformationCard(
                iconRes = R.drawable.ic_sparkle,
                title = "Charging Status",
                value = snapshot.statusLabel,
                subtitle = "Source: ${snapshot.powerSource}",
                accent = statusAccent,
                badgeText = if (snapshot.isCharging) "Active" else null,
                badgeColor = NeonEmerald,
                modifier = Modifier
                    .weight(1f)
                    .testTag("card_charging_status")
            )
        }

        // Row 3: CARD 5 (Battery Technology) + CARD 6 (Battery Health)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            BatteryInformationCard(
                iconRes = R.drawable.ic_tune,
                title = "Technology",
                value = snapshot.technology ?: "Not Available",
                subtitle = if (snapshot.technology != null) "Device reported" else "Not provided by OS",
                accent = NeonViolet,
                modifier = Modifier
                    .weight(1f)
                    .testTag("card_battery_technology")
            )
            BatteryInformationCard(
                iconRes = R.drawable.ic_shield,
                title = "Battery Health",
                value = snapshot.healthLabel,
                subtitle = if (snapshot.healthAvailable) "Android status only" else "Not provided by device",
                accent = healthAccent,
                badgeText = if (snapshot.healthAvailable) "OS" else "N/A",
                badgeColor = healthAccent,
                modifier = Modifier
                    .weight(1f)
                    .testTag("card_battery_health")
            )
        }
    }
}

@Composable
private fun ActivationToggleRow(
    iconRes: Int,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    onCardClick: (() -> Unit)? = null,
    testTag: String
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(GlassFillTop.copy(alpha = 0.88f), GlassFillBottom.copy(alpha = 0.94f))
                )
            )
            .border(
                1.dp,
                Brush.linearGradient(
                    listOf(iconTint.copy(alpha = if (checked) 0.55f else 0.25f), Color.White.copy(alpha = 0.08f))
                ),
                shape
            )
            .then(
                if (onCardClick != null) Modifier.clickable { onCardClick() } else Modifier
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconTint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = iconTint,
                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    uncheckedTrackColor = Color.White.copy(alpha = 0.10f)
                ),
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}
