package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.model.StatusBarAvatarMode
import com.example.model.StatusBarTheme
import com.example.ui.components.MashaAvatarPortrait
import com.example.ui.components.ModernAnimatedSlider
import com.example.ui.theme.FredokaFontFamily
import com.example.viewmodel.BatteryUiState
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StatusBarScreen(
    uiState: BatteryUiState,
    onToggleOverlay: (Boolean) -> Unit,
    onGrantOverlayPermission: () -> Unit,
    onSelectTheme: (StatusBarTheme) -> Unit,
    onSelectAvatarMode: (StatusBarAvatarMode) -> Unit,
    onHeightChange: (Float) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onTopOffsetChange: (Float) -> Unit,
    onCornerRadiusChange: (Float) -> Unit,
    onToggleClock: (Boolean) -> Unit,
    onToggleSignal: (Boolean) -> Unit,
    onToggleWifi: (Boolean) -> Unit,
    onTogglePercent: (Boolean) -> Unit,
    onToggleFullCover: (Boolean) -> Unit,
    onToggleOverlayAnimation: (Boolean) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val prefs = uiState.prefs
    val battery = uiState.displayedBattery
    val barTheme = prefs.barTheme
    val fgColor = if (barTheme.isLightContent) Color.White else Color(0xFF2B1221)
    val styleStart = Color(prefs.selectedStyle.startColor)
    val styleEnd = Color(prefs.selectedStyle.endColor)
    val currentTime = remember { SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date()) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Customize Status Bar",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Live Sabita&Misha top-screen overlay",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onReset,
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("reset_statusbar_button")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Reset", modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Reset", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        // Phone Top Bezel Live Preview Card (inspired by Screenshot 4!)
        item {
            Card(
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.7f), RoundedCornerShape(28.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Simulated top of phone screen
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(116.dp)
                            .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 14.dp, bottomEnd = 14.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(0xFF28192C),
                                        Color(0xFF43264A)
                                    )
                                )
                            )
                            .border(3.dp, Color(0xFF1A0F1D), RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 14.dp, bottomEnd = 14.dp))
                    ) {
                        // Subtle punch-hole camera
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 6.dp)
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(Color.Black)
                        )

                        // LIVE Custom Status Bar Pill inside bezel — smoothly animates EVERY slider!
                        val animTop by animateDpAsState(
                            targetValue = prefs.barTopOffsetDp.dp,
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
                            label = "preview_top"
                        )
                        val animHeight by animateDpAsState(
                            targetValue = prefs.barHeightDp.dp,
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
                            label = "preview_height"
                        )
                        val animRadius by animateDpAsState(
                            targetValue = prefs.barCornerRadiusDp.dp,
                            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMedium),
                            label = "preview_radius"
                        )
                        val animOpacity by animateFloatAsState(
                            targetValue = prefs.barOpacity.coerceIn(0.30f, 1f),
                            animationSpec = spring(stiffness = Spring.StiffnessMedium),
                            label = "preview_opacity"
                        )
                        val animStartColor by animateColorAsState(
                            targetValue = Color(barTheme.startColor),
                            label = "preview_start_color"
                        )
                        val animEndColor by animateColorAsState(
                            targetValue = Color(barTheme.endColor),
                            label = "preview_end_color"
                        )
                        val previewShape = if (prefs.fullCoverStatusBar) {
                            RoundedCornerShape(
                                bottomStart = animRadius,
                                bottomEnd = animRadius
                            )
                        } else {
                            RoundedCornerShape(animRadius)
                        }

                        Box(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(
                                    top = animTop,
                                    start = if (prefs.fullCoverStatusBar) 0.dp else 10.dp,
                                    end = if (prefs.fullCoverStatusBar) 0.dp else 10.dp
                                )
                                .fillMaxWidth()
                                .height(animHeight)
                                .alpha(animOpacity)
                                .clip(previewShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(animStartColor, animEndColor)
                                    )
                                )
                                .border(
                                    width = if (prefs.fullCoverStatusBar) 0.dp else 1.dp,
                                    color = Color.White.copy(alpha = 0.65f),
                                    shape = previewShape
                                )
                                .padding(horizontal = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Left Clock
                                Box(modifier = Modifier.width(56.dp)) {
                                    if (prefs.showClock) {
                                        Text(
                                            text = currentTime,
                                            fontFamily = FredokaFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = fgColor
                                        )
                                    }
                                }

                                // Right Signals + Viral Masha/Bear Cutout Battery Pill!
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(bottom = 3.dp)
                                ) {
                                    if (prefs.showSignal) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_signal),
                                            contentDescription = "Signal",
                                            tint = fgColor,
                                            modifier = Modifier
                                                .padding(bottom = 4.dp)
                                                .size(15.dp)
                                        )
                                    }
                                    if (prefs.showWifi) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_wifi),
                                            contentDescription = "Wi-Fi",
                                            tint = fgColor,
                                            modifier = Modifier
                                                .padding(bottom = 4.dp)
                                                .size(15.dp)
                                        )
                                    }

                                    // Viral Masha/Bear standing beside or sitting ON TOP of battery!
                                    Box(contentAlignment = Alignment.BottomCenter) {
                                        if (prefs.barAvatarMode == StatusBarAvatarMode.STICKER) {
                                            Row(verticalAlignment = Alignment.Bottom) {
                                                Image(
                                                    painter = painterResource(id = R.drawable.sprite_masha_stand),
                                                    contentDescription = "Masha holding battery",
                                                    contentScale = ContentScale.Fit,
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .offset(x = 6.dp)
                                                )
                                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                    Text(
                                                        text = if (battery.isCharging) "⚡" else "♡",
                                                        fontSize = 11.sp,
                                                        color = if (barTheme.isLightContent) Color.White else Color(0xFFD81B60)
                                                    )
                                                    MiniPreviewPill(battery.level, battery.isCharging, styleStart, styleEnd, prefs.showPercentage)
                                                }
                                            }
                                        } else {
                                            Box(contentAlignment = Alignment.BottomCenter) {
                                                // For HUG_FRAME / CHILL_FRAME draw cutout BEHIND the glossy battery pill!
                                                if (prefs.barAvatarMode == StatusBarAvatarMode.HUG_FRAME) {
                                                    Image(
                                                        painter = painterResource(id = R.drawable.sprite_masha_hug),
                                                        contentDescription = "Masha hug cutout",
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier
                                                            .size(width = 48.dp, height = 40.dp)
                                                            .offset(y = (-14).dp)
                                                    )
                                                } else if (prefs.barAvatarMode == StatusBarAvatarMode.CHILL_FRAME) {
                                                    Image(
                                                        painter = painterResource(id = R.drawable.sprite_masha_chill),
                                                        contentDescription = "Masha bestie cutout",
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier
                                                            .size(width = 48.dp, height = 40.dp)
                                                            .offset(y = (-14).dp)
                                                    )
                                                }
                                                MiniPreviewPill(battery.level, battery.isCharging, styleStart, styleEnd, prefs.showPercentage)
                                                when (prefs.barAvatarMode) {
                                                    StatusBarAvatarMode.PEEK -> Image(
                                                        painter = painterResource(id = R.drawable.sprite_masha_duo),
                                                        contentDescription = "Masha and Bear peeking",
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier
                                                            .size(width = 48.dp, height = 30.dp)
                                                            .offset(y = (-16).dp)
                                                    )
                                                    StatusBarAvatarMode.CIRCLE -> Image(
                                                        painter = painterResource(id = R.drawable.sprite_masha_sit),
                                                        contentDescription = "Masha sitting",
                                                        contentScale = ContentScale.Fit,
                                                        modifier = Modifier
                                                            .size(34.dp)
                                                            .offset(y = (-16).dp)
                                                    )
                                                    StatusBarAvatarMode.FULL -> MashaAvatarPortrait(
                                                        mood = battery.mood,
                                                        customPhotoUri = prefs.customPhotoUri,
                                                        useFullBody = false,
                                                        size = 24.dp,
                                                        borderColor = Color.White,
                                                        borderWidth = 1.5.dp,
                                                        showMoodBadge = false,
                                                        animateMotion = true,
                                                        modifier = Modifier.offset(y = (-16).dp)
                                                    )
                                                    else -> Unit
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Live Status Bar Preview",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.6f),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 8.dp)
                        )
                    }
                }
            }
        }

        // Accessibility Top Bar Replacement & Enable Card
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (uiState.hasAccessibilityPermission) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (uiState.hasAccessibilityPermission) "Old Top Bar Hidden (Live)" else "Enable Accessibility Top Bar",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (uiState.hasAccessibilityPermission) "Drawing solid Sabita&Misha bar cleanly above system icons"
                            else "Turn ON Sabita&Misha in Accessibility → Installed apps to completely hide the old top bar",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (uiState.hasAccessibilityPermission) {
                        Switch(
                            checked = prefs.overlayEnabled,
                            onCheckedChange = onToggleOverlay,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = MaterialTheme.colorScheme.secondary
                            ),
                            modifier = Modifier.testTag("statusbar_overlay_switch")
                        )
                    } else {
                        Button(
                            onClick = onGrantOverlayPermission,
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.testTag("grant_overlay_button")
                        ) {
                            Text("Enable", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }

        // Color Theme Swatches (just like Screenshot 4!)
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Color Theme",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        StatusBarTheme.entries.forEach { theme ->
                            val selected = theme == prefs.barTheme
                            val swatchScale by animateFloatAsState(
                                targetValue = if (selected) 1.08f else 0.96f,
                                animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium),
                                label = "swatch_scale"
                            )
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .scale(swatchScale)
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                listOf(Color(theme.startColor), Color(theme.endColor))
                                            )
                                        )
                                        .border(
                                            width = if (selected) 3.dp else 1.5.dp,
                                            color = if (selected) MaterialTheme.colorScheme.onSurface else Color.White,
                                            shape = CircleShape
                                        )
                                        .clickable { onSelectTheme(theme) }
                                        .testTag("theme_swatch_${theme.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "Selected ${theme.label}",
                                            tint = if (theme.isLightContent) Color.White else Color(0xFF2B1221),
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = theme.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Text(
                        text = "Masha Frame Style",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusBarAvatarMode.entries.forEach { mode ->
                            val selected = mode == prefs.barAvatarMode
                            Surface(
                                onClick = { onSelectAvatarMode(mode) },
                                shape = RoundedCornerShape(16.dp),
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier
                                    .width(74.dp)
                                    .testTag("avatar_mode_${mode.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    when (mode) {
                                        StatusBarAvatarMode.PEEK -> Image(
                                            painter = painterResource(id = R.drawable.sprite_masha_duo),
                                            contentDescription = mode.label,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(width = 48.dp, height = 34.dp)
                                        )
                                        StatusBarAvatarMode.CIRCLE -> Image(
                                            painter = painterResource(id = R.drawable.sprite_masha_sit),
                                            contentDescription = mode.label,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(34.dp)
                                        )
                                        StatusBarAvatarMode.STICKER -> Image(
                                            painter = painterResource(id = R.drawable.sprite_masha_stand),
                                            contentDescription = mode.label,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(34.dp)
                                        )
                                        StatusBarAvatarMode.HUG_FRAME -> Image(
                                            painter = painterResource(id = R.drawable.sprite_masha_hug),
                                            contentDescription = mode.label,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(width = 48.dp, height = 36.dp)
                                        )
                                        StatusBarAvatarMode.CHILL_FRAME -> Image(
                                            painter = painterResource(id = R.drawable.sprite_masha_chill),
                                            contentDescription = mode.label,
                                            contentScale = ContentScale.Fit,
                                            modifier = Modifier.size(width = 48.dp, height = 36.dp)
                                        )
                                        StatusBarAvatarMode.FULL -> MashaAvatarPortrait(
                                            mood = battery.mood,
                                            customPhotoUri = prefs.customPhotoUri,
                                            useFullBody = false,
                                            size = 32.dp,
                                            borderColor = Color.White,
                                            borderWidth = 1.5.dp,
                                            showMoodBadge = false,
                                            animateMotion = false
                                        )
                                    }
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Modern Animated Dimensions & Appearance Controls
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        width = 1.dp,
                        brush = Brush.linearGradient(
                            listOf(styleStart.copy(alpha = 0.35f), styleEnd.copy(alpha = 0.22f))
                        ),
                        shape = RoundedCornerShape(26.dp)
                    )
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "Size & Style Studio",
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 17.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Slide smoothly or tap − / + for exact fit",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    ModernAnimatedSlider(
                        label = "Bar Height",
                        subtitle = "Tall or compact top bar",
                        valueLabel = "${prefs.barHeightDp.toInt()} dp",
                        value = prefs.barHeightDp,
                        valueRange = 28f..68f,
                        stepSize = 1f,
                        accentStart = styleStart,
                        accentEnd = styleEnd,
                        onValueChange = onHeightChange,
                        testTag = "slider_bar_height"
                    )
                    ModernAnimatedSlider(
                        label = "Opacity",
                        subtitle = "See-through glass ↔ solid cover",
                        valueLabel = if (prefs.barOpacity >= 0.995f) "100% Solid" else "${(prefs.barOpacity * 100).toInt()}%",
                        value = prefs.barOpacity,
                        valueRange = 0.30f..1.0f,
                        stepSize = 0.05f,
                        accentStart = styleStart,
                        accentEnd = styleEnd,
                        onValueChange = onOpacityChange,
                        testTag = "slider_bar_opacity"
                    )
                    ModernAnimatedSlider(
                        label = "Top Notch Offset",
                        subtitle = "Push down around camera punch-hole",
                        valueLabel = if (prefs.barTopOffsetDp < 0.5f) "0 dp (Flush)" else "${prefs.barTopOffsetDp.toInt()} dp",
                        value = prefs.barTopOffsetDp,
                        valueRange = 0f..32f,
                        stepSize = 1f,
                        accentStart = styleStart,
                        accentEnd = styleEnd,
                        onValueChange = onTopOffsetChange,
                        testTag = "slider_top_offset"
                    )
                    ModernAnimatedSlider(
                        label = "Corner Roundness",
                        subtitle = "Sharp edge ↔ smooth pill corners",
                        valueLabel = "${prefs.barCornerRadiusDp.toInt()} dp",
                        value = prefs.barCornerRadiusDp,
                        valueRange = 0f..28f,
                        stepSize = 1f,
                        accentStart = styleStart,
                        accentEnd = styleEnd,
                        onValueChange = onCornerRadiusChange,
                        testTag = "slider_corner_roundness"
                    )
                }
            }
        }

        // Visible Items Toggles
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(22.dp))
            ) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                    BarSwitchRow("Full-Width Edge Cover", prefs.fullCoverStatusBar, onToggleFullCover)
                    BarSwitchRow("Animate Character in Bar", prefs.overlayAnimationEnabled, onToggleOverlayAnimation)
                    BarSwitchRow("Show Clock", prefs.showClock, onToggleClock)
                    BarSwitchRow("Show Signal Icon", prefs.showSignal, onToggleSignal)
                    BarSwitchRow("Show Wi-Fi Icon", prefs.showWifi, onToggleWifi)
                    BarSwitchRow("Show Battery %", prefs.showPercentage, onTogglePercent)
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun BarSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
private fun MiniPreviewPill(
    level: Int,
    isCharging: Boolean,
    styleStart: Color,
    styleEnd: Color,
    showPercentage: Boolean
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(if (showPercentage) 54.dp else 32.dp)
                .height(21.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.White)
                .border(1.5.dp, styleEnd, RoundedCornerShape(6.dp))
                .padding(2.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth((level / 100f).coerceIn(0.14f, 1f))
                        .height(17.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Brush.verticalGradient(listOf(styleStart, styleEnd)))
                )
            }
            if (showPercentage) {
                Text(
                    text = if (isCharging || level >= 70) "⚡$level%" else "$level%",
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = Color.White
                )
            }
        }
        Box(
            modifier = Modifier
                .padding(start = 1.dp)
                .width(2.5.dp)
                .height(8.dp)
                .clip(RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp))
                .background(styleEnd)
        )
    }
}
