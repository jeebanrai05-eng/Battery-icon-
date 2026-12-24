package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GlassFillBottom
import com.example.ui.theme.GlassFillTop
import com.example.ui.theme.NeonAmber
import com.example.ui.theme.NeonBerry
import com.example.ui.theme.NeonCoral
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonEmerald
import com.example.ui.theme.NeonViolet

/**
 * Reusable glassmorphism container card for the Sabita&Misha v2.0.1 dark dashboard.
 */
@Composable
fun BatteryDashboardCard(
    modifier: Modifier = Modifier,
    accentStart: Color = NeonBerry,
    accentEnd: Color = NeonViolet,
    cornerRadius: Dp = 26.dp,
    borderAlpha: Float = 0.42f,
    ambientGlow: Boolean = false,
    contentPadding: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (ambientGlow) {
                    Modifier.drawBehind {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accentStart.copy(alpha = 0.16f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.22f, size.height * 0.18f),
                                radius = size.maxDimension * 0.65f
                            ),
                            radius = size.maxDimension * 0.65f,
                            center = Offset(size.width * 0.22f, size.height * 0.18f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    accentEnd.copy(alpha = 0.14f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.84f, size.height * 0.78f),
                                radius = size.maxDimension * 0.55f
                            ),
                            radius = size.maxDimension * 0.55f,
                            center = Offset(size.width * 0.84f, size.height * 0.78f)
                        )
                    }
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        GlassFillTop.copy(alpha = 0.92f),
                        GlassFillBottom.copy(alpha = 0.95f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        accentStart.copy(alpha = borderAlpha),
                        Color.White.copy(alpha = 0.12f),
                        accentEnd.copy(alpha = borderAlpha * 0.7f)
                    )
                ),
                shape = shape
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Animated circular battery gauge with smooth percentage counter and subtle charging pulse.
 */
@Composable
fun BatteryPercentageDisplay(
    level: Int,
    levelAvailable: Boolean,
    isCharging: Boolean,
    statusLabel: String,
    accentStart: Color = NeonBerry,
    accentEnd: Color = NeonCyan,
    size: Dp = 136.dp,
    modifier: Modifier = Modifier
) {
    val targetFraction = if (levelAvailable) (level / 100f).coerceIn(0f, 1f) else 0f
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 170f),
        label = "dashboard_level_fraction"
    )
    val animatedPercent by animateIntAsState(
        targetValue = if (levelAvailable) level.coerceIn(0, 100) else 0,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "dashboard_level_int"
    )
    val activeAccent by animateColorAsState(
        targetValue = when {
            !levelAvailable -> MaterialTheme.colorScheme.outline
            isCharging -> NeonEmerald
            level <= 20 -> NeonCoral
            level <= 45 -> NeonAmber
            else -> accentStart
        },
        animationSpec = tween(320),
        label = "dashboard_level_color"
    )
    val pulseTransition = rememberInfiniteTransition(label = "ring_charge_pulse")
    val glowAlpha by pulseTransition.animateFloat(
        initialValue = 0.22f,
        targetValue = if (isCharging) 0.56f else 0.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (isCharging) 1150 else 2600,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ring_glow_alpha"
    )
    val chargeSweepAngle by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "charge_sweep_angle"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 11.dp.toPx()
            val inset = strokePx * 0.9f
            val arcSize = Size(this.size.width - inset * 2f, this.size.height - inset * 2f)
            val topLeft = Offset(inset, inset)

            // Soft outer neon halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeAccent.copy(alpha = glowAlpha * 0.45f),
                        Color.Transparent
                    )
                ),
                radius = this.size.minDimension * 0.5f
            )

            // Track arc
            drawArc(
                color = Color.White.copy(alpha = 0.10f),
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            // Active progress arc with gradient
            val sweep = 270f * animatedFraction
            if (sweep > 0.5f) {
                // Soft glow under active arc
                drawArc(
                    color = activeAccent.copy(alpha = glowAlpha * 0.55f),
                    startAngle = 135f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx + 6.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(activeAccent, accentEnd, activeAccent)
                    ),
                    startAngle = 135f,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }

            // Lightweight orbiting spark dot while charging
            if (isCharging && levelAvailable) {
                val angleRad = Math.toRadians(chargeSweepAngle.toDouble())
                val radius = this.size.minDimension * 0.5f - inset * 0.3f
                val dotCenter = Offset(
                    x = center.x + (radius * kotlin.math.cos(angleRad)).toFloat(),
                    y = center.y + (radius * kotlin.math.sin(angleRad)).toFloat()
                )
                drawCircle(
                    color = NeonEmerald.copy(alpha = 0.85f),
                    radius = 3.2.dp.toPx(),
                    center = dotCenter
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            if (levelAvailable) {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        text = "$animatedPercent",
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 36.sp,
                        lineHeight = 36.sp,
                        color = Color.White
                    )
                    Text(
                        text = "%",
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = activeAccent,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            } else {
                Text(
                    text = "N/A",
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelSmall,
                color = activeAccent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Compact glowing status pill for live battery charging state.
 */
@Composable
fun BatteryStatusIndicator(
    statusLabel: String,
    isCharging: Boolean,
    isPreview: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val dotColor by animateColorAsState(
        targetValue = when {
            isPreview -> NeonAmber
            isCharging -> NeonEmerald
            statusLabel.equals("Full", ignoreCase = true) -> NeonCyan
            statusLabel.equals("Unknown", ignoreCase = true) -> MaterialTheme.colorScheme.onSurfaceVariant
            else -> NeonBerry
        },
        label = "status_indicator_color"
    )
    val pulse = rememberInfiniteTransition(label = "status_dot_pulse")
    val dotScale by pulse.animateFloat(
        initialValue = 0.85f,
        targetValue = if (isCharging || isPreview) 1.3f else 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isCharging) 750 else 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "status_dot_scale"
    )

    Surface(
        onClick = { onClick?.invoke() },
        enabled = onClick != null,
        shape = RoundedCornerShape(50),
        color = dotColor.copy(alpha = 0.14f),
        modifier = modifier
            .border(1.dp, dotColor.copy(alpha = 0.45f), RoundedCornerShape(50))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .scale(dotScale)
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelMedium,
                color = dotColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Reusable glass telemetry card for Battery Level, Voltage, Status, Technology, and Health.
 */
@Composable
fun BatteryInformationCard(
    @DrawableRes iconRes: Int,
    title: String,
    value: String,
    subtitle: String? = null,
    accent: Color = NeonBerry,
    progressFraction: Float? = null,
    badgeText: String? = null,
    badgeColor: Color = accent,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(22.dp)
    val animatedProgress by animateFloatAsState(
        targetValue = progressFraction?.coerceIn(0f, 1f) ?: 0f,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 190f),
        label = "info_card_progress"
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        GlassFillTop.copy(alpha = 0.88f),
                        GlassFillBottom.copy(alpha = 0.94f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.42f), Color.White.copy(alpha = 0.08f))
                ),
                shape = shape
            )
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.16f))
                        .border(1.dp, accent.copy(alpha = 0.3f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = iconRes),
                        contentDescription = title,
                        tint = accent,
                        modifier = Modifier.size(19.dp)
                    )
                }
                if (badgeText != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = badgeColor.copy(alpha = 0.15f),
                        modifier = Modifier.border(
                            0.7.dp,
                            badgeColor.copy(alpha = 0.42f),
                            RoundedCornerShape(50)
                        )
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeColor,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = value,
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (progressFraction != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color.White.copy(alpha = 0.10f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(animatedProgress)
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                Brush.horizontalGradient(listOf(accent, NeonCyan))
                            )
                    )
                }
            }
        }
    }
}

/**
 * Specialized Temperature card with Celsius reading and real thermal warning badge.
 */
@Composable
fun BatteryTemperatureCard(
    temperatureC: Float?,
    modifier: Modifier = Modifier
) {
    val (accent, badgeText, subtitle) = when {
        temperatureC == null -> Triple(
            MaterialTheme.colorScheme.onSurfaceVariant,
            "Unavailable",
            "Sensor not reported"
        )
        temperatureC >= 42f -> Triple(
            NeonCoral,
            "High Temp",
            "Let device cool down"
        )
        temperatureC >= 38f -> Triple(
            NeonAmber,
            "Warm",
            "Elevated thermal load"
        )
        temperatureC <= 5f -> Triple(
            NeonCyan,
            "Cold",
            "Low temperature alert"
        )
        else -> Triple(
            NeonEmerald,
            "Normal",
            "Optimal range"
        )
    }

    BatteryInformationCard(
        iconRes = R.drawable.ic_thermometer,
        title = "Temperature",
        value = temperatureC?.let { "${"%.1f".format(it)} °C" } ?: "Not Available",
        subtitle = subtitle,
        accent = accent,
        badgeText = badgeText,
        badgeColor = accent,
        modifier = modifier
    )
}

/**
 * Accessible glass Quick Action tile for the Home Dashboard (>= 48.dp touch target).
 */
@Composable
fun BatteryQuickActionButton(
    @DrawableRes iconRes: Int,
    label: String,
    subtitle: String,
    accent: Color,
    tagText: String? = null,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .heightIn(min = 76.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        GlassFillTop.copy(alpha = 0.85f),
                        GlassFillBottom.copy(alpha = 0.92f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.linearGradient(
                    listOf(accent.copy(alpha = 0.45f), Color.White.copy(alpha = 0.08f))
                ),
                shape = shape
            )
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accent.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = iconRes),
                        contentDescription = label,
                        tint = accent,
                        modifier = Modifier.size(19.dp)
                    )
                }
                if (tagText != null) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = accent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = tagText,
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Compact key-value readout chip used inside the central battery hero card.
 */
@Composable
fun BatteryHeroTelemetryPill(
    @DrawableRes iconRes: Int,
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = label,
            tint = accent,
            modifier = Modifier.size(17.dp)
        )
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
