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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.BatterySnapshot
import com.example.ui.components.MashaStyledBatteryGraphic
import com.example.ui.components.ModernAnimatedSlider
import com.example.ui.theme.FredokaFontFamily
import com.example.viewmodel.BatteryUiState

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
    val style = uiState.prefs.selectedStyle
    val mood = displayed.mood
    val cardBg by animateColorAsState(
        targetValue = Color(style.surfaceBg),
        label = "hero_bg"
    )
    val startCol = Color(style.startColor)
    val endCol = Color(style.endColor)
    val heroTextColor = if (style.isDarkCard) Color.White else Color(0xFF2B1221)
    val heroSubColor = if (style.isDarkCard) Color(0xFFE0CBE9) else Color(0xFF6B475C)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header Row with animated gradient Sabita&Misha brand title & pulsing LIVE indicator
        item {
            val brandTransition = rememberInfiniteTransition(label = "brand_pulse")
            val pulseScale by brandTransition.animateFloat(
                initialValue = 0.85f,
                targetValue = 1.25f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1000, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "live_dot_pulse"
            )
            val gradShift by brandTransition.animateFloat(
                initialValue = 0f,
                targetValue = 380f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 3600, easing = LinearEasing),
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
                    Text(
                        text = "Sabita&Misha",
                        style = TextStyle(
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 27.sp,
                            brush = Brush.linearGradient(
                                colors = listOf(Color(0xFFD81B60), Color(0xFFFF5FA2), Color(0xFF9C27B0)),
                                start = androidx.compose.ui.geometry.Offset(gradShift * 0.4f, 0f),
                                end = androidx.compose.ui.geometry.Offset(gradShift + 240f, 0f)
                            )
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (uiState.isPreviewMode) "Previewing mood changes" else "Live device battery • ${uiState.realBattery.statusLabel}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Live / Preview status badge
                Surface(
                    onClick = { if (uiState.isPreviewMode) onReturnToLive() },
                    shape = RoundedCornerShape(50),
                    color = if (uiState.isPreviewMode) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.testTag("live_status_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .scale(pulseScale)
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (uiState.isPreviewMode) MaterialTheme.colorScheme.tertiary
                                    else MaterialTheme.colorScheme.secondary
                                )
                        )
                        Text(
                            text = if (uiState.isPreviewMode) "Tap Live" else "LIVE",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (uiState.isPreviewMode) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }

        // Hero Masha Battery Showcase Card
        item {
            Card(
                shape = RoundedCornerShape(30.dp),
                colors = CardDefaults.cardColors(containerColor = cardBg),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.5.dp,
                        brush = Brush.linearGradient(listOf(startCol.copy(alpha = 0.55f), endCol.copy(alpha = 0.3f))),
                        shape = RoundedCornerShape(30.dp)
                    )
                    .testTag("hero_battery_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(mood.accentHex).copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "${mood.badgeSymbol} ${mood.title}",
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                                color = if (style.isDarkCard) Color.White else Color(mood.accentHex),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                        Surface(
                            onClick = onOpenStyles,
                            shape = RoundedCornerShape(50),
                            color = if (style.isDarkCard) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.testTag("hero_change_style_chip")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_palette),
                                    contentDescription = "Change style",
                                    tint = if (style.isDarkCard) Color.White else endCol,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = style.displayName,
                                    fontFamily = FredokaFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp,
                                    color = heroTextColor
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    MashaStyledBatteryGraphic(
                        snapshot = displayed,
                        style = style,
                        customPhotoUri = uiState.prefs.customPhotoUri,
                        compact = false,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(214.dp)
                    )

                    Text(
                        text = mood.message,
                        style = MaterialTheme.typography.titleMedium,
                        color = heroTextColor
                    )
                    Text(
                        text = style.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = heroSubColor
                    )
                }
            }
        }

        // Interactive Mood Preview Slider
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(24.dp))
            ) {
                Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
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
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Test Battery Moods",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Surface(
                            onClick = onTogglePreviewCharging,
                            shape = RoundedCornerShape(50),
                            color = if (displayed.isCharging) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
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
                                    tint = if (displayed.isCharging) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = if (displayed.isCharging) "Charging" else "Charge",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (displayed.isCharging) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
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
        }

        // Apply Anywhere Quick Controls
        item {
            Text(
                text = "Activate Battery Icon",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = 4.dp)
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ActivationToggleRow(
                    iconRes = R.drawable.ic_battery_pill,
                    iconTint = MaterialTheme.colorScheme.primary,
                    title = "Live Notification Icon",
                    subtitle = "Shows % badge in status bar & Masha banner",
                    checked = uiState.prefs.notificationEnabled,
                    onCheckedChange = onToggleNotification,
                    testTag = "toggle_notification_service"
                )

                ActivationToggleRow(
                    iconRes = R.drawable.ic_tune,
                    iconTint = MaterialTheme.colorScheme.secondary,
                    title = "Custom Top Status Bar",
                    subtitle = if (uiState.hasAccessibilityPermission) "Accessibility ON • Old top bar hidden" else "Tap to enable Accessibility top-bar cover",
                    checked = uiState.prefs.overlayEnabled && uiState.hasAccessibilityPermission,
                    onCheckedChange = onToggleOverlay,
                    onCardClick = onOpenStatusBar,
                    testTag = "toggle_overlay_service"
                )

                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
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
                                .background(MaterialTheme.colorScheme.tertiaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_widgets),
                                contentDescription = "Pin widget",
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Home Screen Widget",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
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
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("pin_widget_button")
                        ) {
                            Text("Add", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Live Battery Health Bento Grid
        item {
            Text(
                text = "Battery Health & Info",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(start = 4.dp)
            )
        }

        item {
            BatteryInfoGrid(snapshot = uiState.realBattery)
        }

        item {
            updateCard()
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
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
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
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
                    .background(iconTint.copy(alpha = 0.14f)),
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
                    color = MaterialTheme.colorScheme.onSurface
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
                    checkedTrackColor = iconTint
                ),
                modifier = Modifier.testTag(testTag)
            )
        }
    }
}

@Composable
private fun BatteryInfoGrid(snapshot: BatterySnapshot) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            InfoStatCard(
                iconRes = R.drawable.ic_thermometer,
                label = "Temperature",
                value = "${"%.1f".format(snapshot.temperatureC)} °C",
                accent = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.weight(1f)
            )
            InfoStatCard(
                iconRes = R.drawable.ic_bolt,
                label = "Voltage",
                value = "${snapshot.voltageMv} mV",
                accent = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            InfoStatCard(
                iconRes = R.drawable.ic_shield,
                label = "Health",
                value = snapshot.healthLabel,
                accent = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.weight(1f)
            )
            InfoStatCard(
                iconRes = R.drawable.ic_battery_pill,
                label = "Power Source",
                value = snapshot.powerSource,
                accent = Color(0xFF7B1FA2),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun InfoStatCard(
    iconRes: Int,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
