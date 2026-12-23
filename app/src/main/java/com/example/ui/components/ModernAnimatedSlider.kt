package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.FredokaFontFamily

/**
 * Modern luxury animated slider with glowing gradient track, spring-expanding tactile thumb,
 * animated value pill badge, and crisp – / + fine-tune buttons (48dp touch targets).
 */
@Composable
fun ModernAnimatedSlider(
    label: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    stepSize: Float = 1f,
    accentStart: Color = MaterialTheme.colorScheme.primary,
    accentEnd: Color = MaterialTheme.colorScheme.secondary,
    showSteppers: Boolean = true,
    testTag: String? = null
) {
    val haptic = LocalHapticFeedback.current
    var isDragging by remember { mutableStateOf(false) }
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    val currentOnValueChange by rememberUpdatedState(onValueChange)
    val currentRange by rememberUpdatedState(valueRange)

    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val targetFraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = if (isDragging) {
            spring(dampingRatio = 0.9f, stiffness = Spring.StiffnessHigh)
        } else {
            spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMedium)
        },
        label = "slider_fraction"
    )

    val thumbScale by animateFloatAsState(
        targetValue = if (isDragging) 1.24f else 1.0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMediumLow),
        label = "thumb_scale"
    )
    val badgeScale by animateFloatAsState(
        targetValue = if (isDragging) 1.08f else 1.0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
        label = "badge_scale"
    )
    val badgeBg by animateColorAsState(
        targetValue = if (isDragging) accentStart else accentStart.copy(alpha = 0.13f),
        animationSpec = tween(180),
        label = "badge_bg"
    )
    val badgeFg by animateColorAsState(
        targetValue = if (isDragging) Color.White else accentStart,
        animationSpec = tween(180),
        label = "badge_fg"
    )

    val shimmerTransition = rememberInfiniteTransition(label = "track_shimmer")
    val shimmerOffset by shimmerTransition.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isDragging) 1100 else 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_x"
    )

    val density = LocalDensity.current
    val thumbPadPx = with(density) { 16.dp.toPx() }

    fun updateFromX(xPx: Float) {
        val usable = (trackWidthPx - thumbPadPx * 2f).coerceAtLeast(1f)
        val frac = ((xPx - thumbPadPx) / usable).coerceIn(0f, 1f)
        val raw = currentRange.start + frac * (currentRange.endInclusive - currentRange.start)
        currentOnValueChange(raw.coerceIn(currentRange.start, currentRange.endInclusive))
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        // Header row: Label + subtitle on left, animated value pill badge on right
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                Text(
                    text = label,
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier
                    .scale(badgeScale)
                    .clip(RoundedCornerShape(50))
                    .background(badgeBg)
                    .border(
                        width = 1.dp,
                        color = accentStart.copy(alpha = if (isDragging) 0.9f else 0.3f),
                        shape = RoundedCornerShape(50)
                    )
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = valueLabel,
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = badgeFg
                )
            }
        }

        // Control row: – stepper | animated glowing track & thumb | + stepper
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            if (showSteppers) {
                SliderStepperButton(
                    symbol = "−",
                    enabled = value > valueRange.start + 0.001f,
                    accentColor = accentStart,
                    contentDescription = "Decrease $label",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onValueChange((value - stepSize).coerceIn(valueRange.start, valueRange.endInclusive))
                    }
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
                    .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                    .semantics {
                        progressBarRangeInfo = ProgressBarRangeInfo(
                            current = value,
                            range = valueRange
                        )
                        setProgress { target ->
                            onValueChange(target.coerceIn(valueRange.start, valueRange.endInclusive))
                            true
                        }
                    }
                    .pointerInput(valueRange) {
                        detectTapGestures { offset ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            updateFromX(offset.x)
                        }
                    }
                    .pointerInput(valueRange) {
                        detectHorizontalDragGestures(
                            onDragStart = { offset ->
                                isDragging = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                updateFromX(offset.x)
                            },
                            onDragEnd = { isDragging = false },
                            onDragCancel = { isDragging = false },
                            onHorizontalDrag = { change, _ ->
                                change.consume()
                                updateFromX(change.position.x)
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                val trackInactive = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                val borderInactive = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    val trackH = 12.dp.toPx()
                    val thumbBaseR = 12.dp.toPx()
                    val padX = thumbBaseR + 4.dp.toPx()
                    val usableW = (size.width - padX * 2f).coerceAtLeast(1f)
                    val centerY = size.height / 2f
                    val thumbX = padX + usableW * animatedFraction
                    val cr = CornerRadius(trackH / 2f, trackH / 2f)

                    // Outer recessed pill track
                    drawRoundRect(
                        color = trackInactive,
                        topLeft = Offset(padX - 4.dp.toPx(), centerY - trackH / 2f),
                        size = Size(usableW + 8.dp.toPx(), trackH),
                        cornerRadius = cr
                    )
                    drawRoundRect(
                        color = borderInactive,
                        topLeft = Offset(padX - 4.dp.toPx(), centerY - trackH / 2f),
                        size = Size(usableW + 8.dp.toPx(), trackH),
                        cornerRadius = cr,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                    )

                    // Subtle tick marks (25%, 50%, 75%)
                    listOf(0.25f, 0.5f, 0.75f).forEach { tick ->
                        val tx = padX + usableW * tick
                        drawCircle(
                            color = if (tick <= animatedFraction) Color.White.copy(alpha = 0.35f)
                            else accentStart.copy(alpha = 0.25f),
                            radius = 2.dp.toPx(),
                            center = Offset(tx, centerY)
                        )
                    }

                    // Active gradient fill capsule
                    val fillW = (thumbX - (padX - 4.dp.toPx())).coerceAtLeast(trackH)
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(accentStart, accentEnd),
                            startX = padX - 4.dp.toPx(),
                            endX = padX + usableW
                        ),
                        topLeft = Offset(padX - 4.dp.toPx(), centerY - trackH / 2f),
                        size = Size(fillW, trackH),
                        cornerRadius = cr
                    )

                    // Glossy highlight strip on active track
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(Color.White.copy(alpha = 0.45f), Color.Transparent)
                        ),
                        topLeft = Offset(padX - 2.dp.toPx(), centerY - trackH / 2f + 1.5.dp.toPx()),
                        size = Size((fillW - 4.dp.toPx()).coerceAtLeast(0f), trackH * 0.42f),
                        cornerRadius = cr
                    )

                    // Subtle traveling shimmer along the active capsule
                    val shimmerCenter = (padX - 4.dp.toPx()) + fillW * shimmerOffset
                    val shimmerW = 28.dp.toPx()
                    if (fillW > shimmerW * 0.8f && shimmerCenter > padX && shimmerCenter < thumbX) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.42f), Color.Transparent),
                                startX = shimmerCenter - shimmerW / 2f,
                                endX = shimmerCenter + shimmerW / 2f
                            ),
                            topLeft = Offset(padX - 4.dp.toPx(), centerY - trackH / 2f),
                            size = Size(fillW, trackH),
                            cornerRadius = cr
                        )
                    }

                    // Outer soft ambient glow halo around thumb
                    val haloR = thumbBaseR * thumbScale * (if (isDragging) 1.65f else 1.28f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentStart.copy(alpha = if (isDragging) 0.42f else 0.22f), Color.Transparent),
                            center = Offset(thumbX, centerY),
                            radius = haloR
                        ),
                        radius = haloR,
                        center = Offset(thumbX, centerY)
                    )

                    // Crisp elevated 3D white thumb with colored ring & inner jewel dot
                    val actualR = thumbBaseR * thumbScale
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.14f),
                        radius = actualR,
                        center = Offset(thumbX, centerY + 2.dp.toPx())
                    )
                    drawCircle(
                        color = Color.White,
                        radius = actualR,
                        center = Offset(thumbX, centerY)
                    )
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(accentStart, accentEnd),
                            start = Offset(thumbX - actualR, centerY - actualR),
                            end = Offset(thumbX + actualR, centerY + actualR)
                        ),
                        radius = actualR - 1.5.dp.toPx(),
                        center = Offset(thumbX, centerY),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.6.dp.toPx())
                    )
                    drawCircle(
                        brush = Brush.linearGradient(
                            colors = listOf(accentStart, accentEnd),
                            start = Offset(thumbX - 5.dp.toPx(), centerY - 5.dp.toPx()),
                            end = Offset(thumbX + 5.dp.toPx(), centerY + 5.dp.toPx())
                        ),
                        radius = if (isDragging) 5.5.dp.toPx() else 4.2.dp.toPx(),
                        center = Offset(thumbX, centerY)
                    )
                }
            }

            if (showSteppers) {
                SliderStepperButton(
                    symbol = "+",
                    enabled = value < valueRange.endInclusive - 0.001f,
                    accentColor = accentEnd,
                    contentDescription = "Increase $label",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onValueChange((value + stepSize).coerceIn(valueRange.start, valueRange.endInclusive))
                    }
                )
            }
        }
    }
}

@Composable
private fun SliderStepperButton(
    symbol: String,
    enabled: Boolean,
    accentColor: Color,
    contentDescription: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(
                    if (enabled) accentColor.copy(alpha = 0.12f)
                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
                .border(
                    width = 1.dp,
                    color = if (enabled) accentColor.copy(alpha = 0.35f)
                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = symbol,
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = if (enabled) accentColor else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
            )
        }
    }
}
