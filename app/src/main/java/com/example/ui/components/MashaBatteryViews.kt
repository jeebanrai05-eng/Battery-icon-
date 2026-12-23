package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.R
import com.example.model.BatteryMood
import com.example.model.BatterySnapshot
import com.example.model.MashaIconStyle
import com.example.model.MashaPoseType
import com.example.render.MashaBitmapRenderer
import com.example.ui.theme.FredokaFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun rememberAvatarImageBitmap(customPhotoUri: String?, useFullBody: Boolean): ImageBitmap? {
    val context = LocalContext.current
    return remember(customPhotoUri, useFullBody) {
        if (customPhotoUri.isNullOrBlank()) {
            null
        } else {
            runCatching {
                val bmp: Bitmap = MashaBitmapRenderer.loadAvatarBitmap(
                    context = context,
                    customPhotoUri = customPhotoUri,
                    useFullBody = useFullBody,
                    targetSizePx = 280
                )
                bmp.asImageBitmap()
            }.getOrNull()
        }
    }
}

@Composable
fun MashaAvatarPortrait(
    mood: BatteryMood,
    customPhotoUri: String?,
    useFullBody: Boolean,
    size: Dp,
    borderColor: Color = Color.White,
    borderWidth: Dp = 3.dp,
    showMoodBadge: Boolean = true,
    animateMotion: Boolean = true,
    modifier: Modifier = Modifier
) {
    val customBitmap = rememberAvatarImageBitmap(customPhotoUri, useFullBody)
    val transition = rememberInfiniteTransition(label = "masha_portrait_motion")
    val bob by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (mood == BatteryMood.CHARGING) 800 else 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob"
    )
    val colorFilter = remember(mood) {
        when (mood) {
            BatteryMood.SLEEPY -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.55f) })
            BatteryMood.CALM -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.86f) })
            else -> null
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                if (animateMotion) {
                    translationY = -3f * bob
                    rotationZ = -2f + 4f * bob
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .shadow(elevation = 6.dp, shape = CircleShape, clip = false)
                .clip(CircleShape)
                .background(Color.White)
                .border(width = borderWidth, color = borderColor, shape = CircleShape)
        ) {
            if (customBitmap != null) {
                Image(
                    bitmap = customBitmap,
                    contentDescription = "Custom battery character",
                    contentScale = ContentScale.Crop,
                    colorFilter = colorFilter,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Image(
                    painter = painterResource(
                        id = if (useFullBody) R.drawable.masha_full else R.drawable.masha_face
                    ),
                    contentDescription = "Masha doll battery avatar",
                    contentScale = ContentScale.Crop,
                    colorFilter = colorFilter,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (showMoodBadge) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(size * 0.34f)
                    .clip(CircleShape)
                    .background(Color.White)
                    .padding(2.dp)
                    .clip(CircleShape)
                    .background(Color(mood.accentHex)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (mood == BatteryMood.SLEEPY) "z" else mood.badgeSymbol,
                    color = Color.White,
                    fontSize = (size.value * 0.16f).sp,
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Renders the iconic viral Masha & Bear / Sitting / Holding / 3D Photo battery graphics
 * matching the user's attached reference screenshots!
 */
@Composable
fun MashaStyledBatteryGraphic(
    snapshot: BatterySnapshot,
    style: MashaIconStyle,
    customPhotoUri: String?,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val mood = snapshot.mood
    val density = LocalDensity.current.density
    val customBitmap = rememberAvatarImageBitmap(customPhotoUri, style.useFullPhoto)

    val animatedLevel by animateFloatAsState(
        targetValue = (snapshot.level / 100f).coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 220f),
        label = "battery_fill"
    )
    val inf = rememberInfiniteTransition(label = "viral_masha_fx")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (snapshot.isCharging) 1800 else 3200,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )
    val bob by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (snapshot.isCharging) 700 else 1500,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bob"
    )

    val colorFilter = remember(mood) {
        when (mood) {
            BatteryMood.SLEEPY -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.55f) })
            BatteryMood.CALM -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0.86f) })
            else -> null
        }
    }

    val startCol = Color(style.startColor)
    val endCol = Color(style.endColor)
    val pillTilt = when (style.poseType) {
        MashaPoseType.DUO_PEEK -> -5f + 4f * bob
        MashaPoseType.SIT_ON_TOP -> -3.5f + 5f * bob
        MashaPoseType.HOLD_SIDE -> -7f + 4f * bob
        MashaPoseType.PHOTO_CIRCLE -> -2f + 4f * sin(phase)
        MashaPoseType.CUSTOM_HUG -> -2.5f + 3f * bob
        MashaPoseType.CUSTOM_CHILL -> 2f - 3f * bob
    }

    // Use custom photo if user picked one in Photo Picker
    val effectivePose = if (customBitmap != null) MashaPoseType.PHOTO_CIRCLE else style.poseType

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        // Subtle dreamy ambient backdrop sparkles/hearts/stars
        Canvas(modifier = Modifier.fillMaxSize().zIndex(-1f)) {
            if (style == MashaIconStyle.NIGHT_MOON) {
                val pts = listOf(
                    Offset(size.width * 0.14f, size.height * 0.22f),
                    Offset(size.width * 0.86f, size.height * 0.20f),
                    Offset(size.width * 0.20f, size.height * 0.62f),
                    Offset(size.width * 0.80f, size.height * 0.56f)
                )
                pts.forEachIndexed { idx, pt ->
                    val a = 0.35f + 0.65f * ((sin(phase * 1.4f + idx * 1.3f) + 1f) / 2f)
                    drawCircle(Color(0xFFFFE57F).copy(alpha = a), if (compact) 2.5.dp.toPx() else 4.dp.toPx(), pt)
                }
            }
            if (style == MashaIconStyle.GOLDEN_SUN) {
                val c = Offset(size.width / 2f, size.height * 0.44f)
                val r = size.minDimension * 0.48f
                for (i in 0 until 8) {
                    val ang = phase * 0.35f + i * (2f * PI.toFloat() / 8f)
                    drawLine(
                        color = startCol.copy(alpha = 0.25f),
                        start = Offset(c.x + cos(ang) * r * 0.45f, c.y + sin(ang) * r * 0.45f),
                        end = Offset(c.x + cos(ang) * r, c.y + sin(ang) * r),
                        strokeWidth = if (compact) 2.5.dp.toPx() else 5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        when (effectivePose) {
            // === VIRAL STYLE 1: Masha & Bear Peeking Side-by-Side Gripping Battery! ===
            MashaPoseType.DUO_PEEK -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            cameraDistance = 12f * density
                            rotationZ = pillTilt * 0.45f
                            rotationY = sin(phase) * 7f
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Glossy angled 3D Battery Pill below
                    Glossy3DBatteryPill(
                        snapshot = snapshot,
                        style = style,
                        animatedLevel = animatedLevel,
                        phase = phase,
                        width = if (compact) 114.dp else 210.dp,
                        height = if (compact) 34.dp else 62.dp,
                        fontSize = if (compact) 14.sp else 26.sp,
                        modifier = Modifier
                            .zIndex(1f)
                            .offset(y = if (compact) 24.dp else 40.dp)
                            .graphicsLayer { rotationZ = pillTilt }
                    )
                    // Transparent cutout Masha & Bear gripping right OVER the battery top rim!
                    Image(
                        painter = painterResource(id = R.drawable.sprite_masha_duo),
                        contentDescription = "Masha and Bear peeking over battery",
                        contentScale = ContentScale.Fit,
                        colorFilter = colorFilter,
                        modifier = Modifier
                            .zIndex(2f)
                            .size(width = if (compact) 104.dp else 188.dp, height = if (compact) 74.dp else 132.dp)
                            .offset(y = if (compact) (-10).dp else (-18).dp)
                            .graphicsLayer {
                                translationY = -4f * bob
                                rotationZ = pillTilt * 0.6f
                            }
                    )
                }
            }

            // === VIRAL STYLE 2: Masha Sitting Happily ON TOP of Battery (Dangling Shoes!) ===
            MashaPoseType.SIT_ON_TOP -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            cameraDistance = 12f * density
                            rotationY = sin(phase * 0.8f) * 9f
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Glossy3DBatteryPill(
                        snapshot = snapshot,
                        style = style,
                        animatedLevel = animatedLevel,
                        phase = phase,
                        width = if (compact) 112.dp else 206.dp,
                        height = if (compact) 34.dp else 60.dp,
                        fontSize = if (compact) 14.sp else 25.sp,
                        modifier = Modifier
                            .zIndex(1f)
                            .offset(y = if (compact) 28.dp else 46.dp)
                            .graphicsLayer { rotationZ = pillTilt }
                    )
                    Image(
                        painter = painterResource(id = R.drawable.sprite_masha_sit),
                        contentDescription = "Masha sitting on top of battery",
                        contentScale = ContentScale.Fit,
                        colorFilter = colorFilter,
                        modifier = Modifier
                            .zIndex(2f)
                            .size(if (compact) 78.dp else 138.dp)
                            .offset(y = if (compact) (-14).dp else (-24).dp)
                            .graphicsLayer {
                                translationY = -5f * bob
                                rotationZ = -4f + 8f * bob
                            }
                    )
                }
            }

            // === VIRAL STYLE 3: Full Masha Standing Beside Holding Battery + Floating Heart! ===
            MashaPoseType.HOLD_SIDE -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            cameraDistance = 12f * density
                            rotationY = sin(phase * 0.7f) * 8f
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Angled Battery Pill held on the right side
                    Glossy3DBatteryPill(
                        snapshot = snapshot,
                        style = style,
                        animatedLevel = animatedLevel,
                        phase = phase,
                        width = if (compact) 84.dp else 156.dp,
                        height = if (compact) 30.dp else 54.dp,
                        fontSize = if (compact) 12.sp else 21.sp,
                        modifier = Modifier
                            .zIndex(1f)
                            .offset(
                                x = if (compact) 22.dp else 44.dp,
                                y = if (compact) 12.dp else 22.dp
                            )
                            .graphicsLayer { rotationZ = pillTilt * 1.4f }
                    )

                    // Floating cute heart above the battery!
                    Text(
                        text = if (snapshot.isCharging) "⚡" else "♡",
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 18.sp else 30.sp,
                        color = if (snapshot.isCharging) Color(0xFFFFB300) else Color(0xFFD81B60),
                        modifier = Modifier
                            .zIndex(3f)
                            .offset(
                                x = if (compact) 24.dp else 44.dp,
                                y = if (compact) (-22 - 4 * bob).dp else (-36 - 8 * bob).dp
                            )
                            .graphicsLayer {
                                scaleX = 0.92f + 0.16f * bob
                                scaleY = 0.92f + 0.16f * bob
                            }
                    )

                    // Full-body Masha standing on the left holding the battery!
                    Image(
                        painter = painterResource(id = R.drawable.sprite_masha_stand),
                        contentDescription = "Masha standing and holding battery",
                        contentScale = ContentScale.Fit,
                        colorFilter = colorFilter,
                        modifier = Modifier
                            .zIndex(2f)
                            .size(if (compact) 88.dp else 158.dp)
                            .offset(
                                x = if (compact) (-30).dp else (-58).dp,
                                y = if (compact) 0.dp else 2.dp
                            )
                            .graphicsLayer {
                                translationY = -4f * bob
                                rotationZ = -3f + 5f * bob
                            }
                    )
                }
            }

            // === 3D TRANSPARENT CUTOUTS (User's Realistic Transparent Masha & Bestie PNGs!) ===
            MashaPoseType.CUSTOM_HUG, MashaPoseType.CUSTOM_CHILL -> {
                val spriteRes = if (effectivePose == MashaPoseType.CUSTOM_HUG) {
                    R.drawable.sprite_masha_hug
                } else {
                    R.drawable.sprite_masha_chill
                }
                val tilt = -2.2f + 4.4f * bob
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            cameraDistance = 14f * density
                            rotationY = sin(phase * 0.75f) * 9f
                            rotationX = cos(phase * 0.65f) * 3f
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Soft ambient radial glow + glossy floor reflection under the 3D battery pill
                    Canvas(modifier = Modifier.fillMaxSize().zIndex(0f)) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(startCol.copy(alpha = 0.28f), Color.Transparent),
                                center = Offset(size.width / 2f, size.height * 0.38f),
                                radius = size.minDimension * 0.56f
                            ),
                            center = Offset(size.width / 2f, size.height * 0.38f),
                            radius = size.minDimension * 0.56f
                        )
                        val reflW = if (compact) size.width * 0.72f else size.width * 0.68f
                        val reflH = if (compact) 8.dp.toPx() else 14.dp.toPx()
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(endCol.copy(alpha = 0.34f), Color.Transparent),
                                center = Offset(size.width / 2f, size.height * 0.90f),
                                radius = reflW * 0.52f
                            ),
                            topLeft = Offset((size.width - reflW) / 2f, size.height * 0.90f - reflH / 2f),
                            size = Size(reflW, reflH)
                        )
                    }

                    // Pure transparent 3D cutout perched flush BEHIND the live glossy battery pill rim!
                    Image(
                        painter = painterResource(id = spriteRes),
                        contentDescription = style.displayName,
                        contentScale = ContentScale.Fit,
                        colorFilter = colorFilter,
                        modifier = Modifier
                            .zIndex(1f)
                            .width(if (compact) 118.dp else 212.dp)
                            .height(if (compact) 98.dp else 176.dp)
                            .offset(y = if (compact) (-15).dp else (-27).dp)
                            .graphicsLayer {
                                translationY = -3.5f * bob
                                rotationZ = tilt * 0.45f
                            }
                    )

                    // Live double-rimmed glossy 3D pink battery pill directly in FRONT of their arms/shoulders
                    Glossy3DBatteryPill(
                        snapshot = snapshot,
                        style = style,
                        animatedLevel = animatedLevel,
                        phase = phase,
                        width = if (compact) 124.dp else 224.dp,
                        height = if (compact) 36.dp else 64.dp,
                        fontSize = if (compact) 15.sp else 27.sp,
                        doubleRim = true,
                        modifier = Modifier
                            .zIndex(2f)
                            .offset(y = if (compact) 28.dp else 48.dp)
                            .graphicsLayer { rotationZ = tilt * 0.25f }
                    )
                }
            }

            // === STYLE 4: Real Photo / Custom Photo Orbiting 3D ===
            MashaPoseType.PHOTO_CIRCLE -> {
                val inFront = cos(phase) >= 0f
                val orbitX = (if (compact) 36f else 66f) * sin(phase)
                val orbitY = (if (compact) -14f else -24f) + (if (compact) 8f else 14f) * sin(phase * 2f)

                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (style == MashaIconStyle.ORBITAL_RING) {
                        val ringSize = if (compact) 86.dp else 154.dp
                        Box(modifier = Modifier.size(ringSize).zIndex(1f), contentAlignment = Alignment.Center) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val sw = if (compact) 7.dp.toPx() else 12.dp.toPx()
                                val pad = sw / 2f
                                drawArc(
                                    color = startCol.copy(alpha = 0.2f),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(pad, pad),
                                    size = Size(size.width - sw, size.height - sw),
                                    style = Stroke(width = sw, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    brush = Brush.sweepGradient(listOf(startCol, endCol, startCol)),
                                    startAngle = -90f + phase * 18f,
                                    sweepAngle = 360f * animatedLevel.coerceAtLeast(0.06f),
                                    useCenter = false,
                                    topLeft = Offset(pad, pad),
                                    size = Size(size.width - sw, size.height - sw),
                                    style = Stroke(width = sw, cap = StrokeCap.Round)
                                )
                            }
                            Text(
                                text = if (snapshot.isCharging) "⚡${snapshot.level}%" else "${snapshot.level}%",
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = if (compact) 14.sp else 24.sp,
                                color = if (style.isDarkCard) Color.White else endCol
                            )
                        }
                    } else {
                        Glossy3DBatteryPill(
                            snapshot = snapshot,
                            style = style,
                            animatedLevel = animatedLevel,
                            phase = phase,
                            width = if (compact) 114.dp else 210.dp,
                            height = if (compact) 34.dp else 60.dp,
                            fontSize = if (compact) 14.sp else 25.sp,
                            modifier = Modifier
                                .zIndex(1f)
                                .offset(y = if (compact) 18.dp else 32.dp)
                                .graphicsLayer { rotationZ = pillTilt }
                        )
                    }

                    MashaAvatarPortrait(
                        mood = mood,
                        customPhotoUri = customPhotoUri,
                        useFullBody = style.useFullPhoto,
                        size = if (compact) 54.dp else 98.dp,
                        borderColor = Color.White,
                        borderWidth = 3.dp,
                        showMoodBadge = true,
                        animateMotion = false,
                        modifier = Modifier
                            .zIndex(if (inFront) 2f else -1f)
                            .graphicsLayer {
                                cameraDistance = 12f * density
                                translationX = orbitX * density
                                translationY = orbitY * density
                                rotationY = -20f * sin(phase)
                                val sc = 0.84f + 0.22f * (cos(phase) * 0.5f + 0.5f)
                                scaleX = sc
                                scaleY = sc
                            }
                    )
                }
            }
        }
    }
}

@Composable
private fun Glossy3DBatteryPill(
    snapshot: BatterySnapshot,
    style: MashaIconStyle,
    animatedLevel: Float,
    phase: Float,
    width: Dp,
    height: Dp,
    fontSize: androidx.compose.ui.unit.TextUnit,
    doubleRim: Boolean = false,
    modifier: Modifier = Modifier
) {
    val startCol = Color(style.startColor)
    val endCol = Color(style.endColor)
    val outerRadius = height * 0.34f
    val innerRadius = height * 0.26f

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.width(width)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(height)
                .shadow(
                    elevation = if (doubleRim) 12.dp else 8.dp,
                    shape = RoundedCornerShape(outerRadius),
                    spotColor = endCol.copy(alpha = if (doubleRim) 0.72f else 0.55f)
                )
                .clip(RoundedCornerShape(outerRadius))
                .background(
                    Brush.verticalGradient(
                        if (doubleRim) listOf(Color(0xFFFFD6EE), endCol, Color(0xFFA80D60))
                        else if (style.isDarkCard) listOf(Color(0xFF3E2E52), Color(0xFF1F162B))
                        else listOf(Color.White, Color(0xFFFFE5EE))
                    )
                )
                .border(
                    width = if (doubleRim) 2.dp else 2.dp,
                    brush = Brush.verticalGradient(
                        if (doubleRim) listOf(Color.White, startCol, Color(0xFFFF88CE))
                        else listOf(Color.White, endCol)
                    ),
                    shape = RoundedCornerShape(outerRadius)
                )
                .padding(if (doubleRim) 3.5.dp else 3.dp)
                .then(
                    if (doubleRim) Modifier
                        .clip(RoundedCornerShape(innerRadius))
                        .border(
                            width = 1.2.dp,
                            brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.85f), Color.White.copy(alpha = 0.25f))),
                            shape = RoundedCornerShape(innerRadius)
                        )
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFFFFE3F3), Color(0xFFF3CBE2))
                            )
                        )
                        .padding(1.5.dp)
                    else Modifier
                ),
            contentAlignment = Alignment.Center
        ) {
            if (style == MashaIconStyle.TWIN_CAPSULE) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(5) { idx ->
                        val active = snapshot.level >= (idx + 1) * 20 - 12
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(0.86f)
                                .clip(RoundedCornerShape(5.dp))
                                .background(
                                    if (active) Brush.verticalGradient(listOf(startCol, endCol))
                                    else Brush.verticalGradient(listOf(startCol.copy(alpha = 0.16f), startCol.copy(alpha = 0.12f)))
                                )
                        )
                    }
                }
            } else {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val fillW = size.width * animatedLevel.coerceIn(0.1f, 1f)
                    val cr = CornerRadius(size.height * 0.24f, size.height * 0.24f)
                    val clipP = Path().apply {
                        addRoundRect(RoundRect(0f, 0f, size.width, size.height, cr))
                    }
                    clipPath(clipP) {
                        if (style == MashaIconStyle.LIQUID_WAVE) {
                            val wp = Path().apply {
                                moveTo(0f, size.height)
                                lineTo(0f, 0f)
                                for (i in 0..14) {
                                    val y = (i / 14f) * size.height
                                    val x = fillW + sin((y / size.height) * 5f + phase * 1.6f) * 4.dp.toPx()
                                    lineTo(x, y)
                                }
                                lineTo(0f, size.height)
                                close()
                            }
                            drawPath(wp, brush = Brush.horizontalGradient(listOf(startCol, endCol)))
                        } else {
                            drawRoundRect(
                                brush = Brush.verticalGradient(listOf(startCol, endCol)),
                                topLeft = Offset.Zero,
                                size = Size(fillW, size.height),
                                cornerRadius = cr
                            )
                        }
                        // Glossy top candy highlight
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = if (doubleRim) 0.72f else 0.58f), Color.Transparent)
                            ),
                            topLeft = Offset(4f, 2f),
                            size = Size((fillW - 8f).coerceAtLeast(0f), size.height * 0.42f),
                            cornerRadius = cr
                        )
                        // Subtle bottom specular bounce for 3D glass realism
                        if (doubleRim) {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    listOf(Color.Transparent, Color.White.copy(alpha = 0.28f))
                                ),
                                topLeft = Offset(4f, size.height * 0.72f),
                                size = Size((fillW - 8f).coerceAtLeast(0f), size.height * 0.26f),
                                cornerRadius = cr
                            )
                        }
                    }
                }
            }

            // Crisp lightning bolt + bold white % with subtle 3D shadow
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (snapshot.isCharging || snapshot.level >= 70) {
                    Text(
                        text = "⚡",
                        fontSize = fontSize * 0.85f
                    )
                }
                Text(
                    text = "${snapshot.level}%",
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = fontSize,
                    color = if (snapshot.level >= 38 || style.isDarkCard || style == MashaIconStyle.TWIN_CAPSULE) {
                        Color.White
                    } else {
                        Color(0xFF2B1221)
                    },
                    style = androidx.compose.ui.text.TextStyle(
                        shadow = androidx.compose.ui.graphics.Shadow(
                            color = if (doubleRim) Color(0xFF8C094B).copy(alpha = 0.65f) else Color.Black.copy(alpha = 0.28f),
                            offset = Offset(0f, 2f),
                            blurRadius = 4f
                        )
                    )
                )
            }
        }

        // Cute rounded 3D battery nub
        Box(
            modifier = Modifier
                .padding(start = 1.5.dp)
                .width(if (height < 40.dp) 4.5.dp else 8.dp)
                .height(height * 0.46f)
                .clip(RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp))
                .background(Brush.verticalGradient(listOf(Color.White, startCol, endCol)))
                .border(
                    width = if (doubleRim) 1.dp else 0.dp,
                    color = Color.White.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp)
                )
        )
    }
}
