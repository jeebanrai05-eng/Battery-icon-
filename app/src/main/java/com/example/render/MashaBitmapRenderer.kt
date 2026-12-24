package com.example.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import com.example.R
import com.example.model.BatteryMood
import com.example.model.BatterySnapshot
import com.example.model.MashaIconStyle
import com.example.model.MashaPoseType
import com.example.model.StatusBarAvatarMode
import com.example.model.StatusBarTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sin

object MashaBitmapRenderer {

    fun loadPoseSprite(
        context: Context,
        avatarMode: StatusBarAvatarMode,
        customPhotoUri: String?
    ): Bitmap {
        if (avatarMode == StatusBarAvatarMode.FULL && !customPhotoUri.isNullOrBlank()) {
            return loadAvatarBitmap(context, customPhotoUri, useFullBody = false, targetSizePx = 160)
        }
        val resId = when (avatarMode) {
            StatusBarAvatarMode.PEEK -> R.drawable.sprite_masha_duo
            StatusBarAvatarMode.CIRCLE -> R.drawable.sprite_masha_sit
            StatusBarAvatarMode.STICKER -> R.drawable.sprite_masha_stand
            StatusBarAvatarMode.HUG_FRAME -> R.drawable.sprite_masha_hug
            StatusBarAvatarMode.CHILL_FRAME -> R.drawable.sprite_masha_chill
            StatusBarAvatarMode.FULL -> R.drawable.masha_face
        }
        return BitmapFactory.decodeResource(context.resources, resId)
    }

    fun loadAvatarBitmap(
        context: Context,
        customPhotoUri: String?,
        useFullBody: Boolean = false,
        targetSizePx: Int = 192
    ): Bitmap {
        if (!customPhotoUri.isNullOrBlank()) {
            try {
                val uri = Uri.parse(customPhotoUri)
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                }
                if (opts.outWidth > 0 && opts.outHeight > 0) {
                    var sample = 1
                    while (opts.outWidth / sample > targetSizePx * 2 ||
                        opts.outHeight / sample > targetSizePx * 2
                    ) {
                        sample *= 2
                    }
                    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val bmp = BitmapFactory.decodeStream(stream, null, decodeOpts)
                        if (bmp != null) return bmp
                    }
                }
            } catch (_: Exception) {
            }
        }
        val resId = if (useFullBody) R.drawable.masha_full else R.drawable.masha_face
        return BitmapFactory.decodeResource(context.resources, resId)
    }

    fun renderStatusBarSmallIcon(level: Int, isCharging: Boolean): Bitmap {
        val size = 96
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val outer = RectF(6f, 20f, 84f, 76f)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 6f
        paint.color = Color.WHITE
        canvas.drawRoundRect(outer, 14f, 14f, paint)

        paint.style = Paint.Style.FILL
        canvas.drawRoundRect(RectF(85f, 38f, 92f, 58f), 4f, 4f, paint)

        val fillFrac = (level / 100f).coerceIn(0.06f, 1f)
        paint.alpha = 120
        canvas.drawRoundRect(RectF(12f, 62f, 12f + (66f * fillFrac), 70f), 3f, 3f, paint)
        paint.alpha = 255

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textSize = if (isCharging) (if (level >= 100) 24f else 28f) else (if (level >= 100) 29f else 36f)
        }
        val label = if (isCharging) "⚡$level" else "$level"
        val y = outer.centerY() - (textPaint.descent() + textPaint.ascent()) / 2f - 4f
        canvas.drawText(label, outer.centerX(), y, textPaint)
        return bmp
    }

    /**
     * Renders the iconic viral Masha cutout card for Home Screen Widgets & Notifications.
     */
    fun renderBannerBitmap(
        context: Context,
        snapshot: BatterySnapshot,
        style: MashaIconStyle,
        customPhotoUri: String?,
        widthPx: Int = 680,
        heightPx: Int = 220
    ): Bitmap {
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val mood = snapshot.mood

        val cardRect = RectF(6f, 6f, widthPx - 6f, heightPx - 6f)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = style.surfaceBg.toInt() }
        canvas.drawRoundRect(cardRect, 44f, 44f, bgPaint)

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.style = Paint.Style.STROKE
            strokeWidth = 4f
            shader = LinearGradient(
                0f, 0f, widthPx.toFloat(), heightPx.toFloat(),
                style.startColor.toInt(), style.endColor.toInt(), Shader.TileMode.CLAMP
            )
            alpha = 180
        }
        canvas.drawRoundRect(cardRect, 44f, 44f, strokePaint)

        val spriteRes = when (style.poseType) {
            MashaPoseType.DUO_PEEK -> R.drawable.sprite_masha_duo
            MashaPoseType.SIT_ON_TOP -> R.drawable.sprite_masha_sit
            MashaPoseType.HOLD_SIDE -> R.drawable.sprite_masha_stand
            MashaPoseType.CUSTOM_HUG -> R.drawable.sprite_masha_hug
            MashaPoseType.CUSTOM_CHILL -> R.drawable.sprite_masha_chill
            MashaPoseType.PHOTO_CIRCLE -> 0
        }
        val leftBmp = if (spriteRes != 0 && customPhotoUri.isNullOrBlank()) {
            BitmapFactory.decodeResource(context.resources, spriteRes)
        } else {
            loadAvatarBitmap(context, customPhotoUri, useFullBody = style.useFullPhoto, targetSizePx = 180)
        }

        val spriteDrawRect = RectF(22f, 10f, 236f, heightPx - 12f)
        if (spriteRes != 0 && customPhotoUri.isNullOrBlank()) {
            drawBitmapFit(canvas, leftBmp, spriteDrawRect, mood)
        } else {
            val r = heightPx * 0.34f
            drawCircularBitmap(canvas, leftBmp, 128f, heightPx / 2f, r, mood)
        }

        val contentLeft = 250f
        val contentRight = widthPx - 36f
        val titleColor = if (style.isDarkCard) Color.WHITE else Color.parseColor("#2B1221")
        val subColor = if (style.isDarkCard) Color.parseColor("#E0CBE9") else Color.parseColor("#6E4860")

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = titleColor
            textSize = heightPx * 0.19f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText("${mood.badgeSymbol} ${mood.title}", contentLeft, heightPx * 0.32f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = subColor
            textSize = heightPx * 0.115f
        }
        val tempText = snapshot.temperatureC?.let { " • ${"%.1f".format(it)}°C" }.orEmpty()
        canvas.drawText(
            "${style.displayName} • ${snapshot.powerSource}$tempText",
            contentLeft,
            heightPx * 0.45f,
            subPaint
        )

        val pillRect = RectF(contentLeft, heightPx * 0.55f, contentRight - 14f, heightPx * 0.85f)
        drawGlossyPill(canvas, pillRect, snapshot, style)
        return bmp
    }

    /**
     * Draws the solid opaque top status bar with the EXACT viral layout from the reference images:
     * Left: Clean Time  |  Right: Signal + Wi-Fi + Masha/Bear Sprite sitting directly on/beside Battery Pill!
     */
    fun drawOpaqueStatusBar(
        canvas: Canvas,
        widthPx: Int,
        heightPx: Int,
        snapshot: BatterySnapshot,
        style: MashaIconStyle,
        barTheme: StatusBarTheme,
        avatarMode: StatusBarAvatarMode,
        cachedAvatar: Bitmap,
        cornerRadiusPx: Float,
        opacity: Float,
        fullCover: Boolean,
        showClock: Boolean,
        showSignal: Boolean,
        showWifi: Boolean,
        showPercent: Boolean,
        hasWifi: Boolean,
        hasCellular: Boolean,
        animPhase: Float
    ) {
        canvas.drawColor(Color.TRANSPARENT, android.graphics.PorterDuff.Mode.CLEAR)

        val effectiveAlpha = (opacity.coerceIn(0.30f, 1f) * 255).toInt()
        val effectiveTopRadius = if (fullCover) 0f else cornerRadiusPx
        val effectiveBottomRadius = cornerRadiusPx.coerceAtMost(heightPx * 0.5f)

        val bgPath = Path().apply {
            val radii = floatArrayOf(
                effectiveTopRadius, effectiveTopRadius,
                effectiveTopRadius, effectiveTopRadius,
                effectiveBottomRadius, effectiveBottomRadius,
                effectiveBottomRadius, effectiveBottomRadius
            )
            val rect = if (fullCover) RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat())
            else RectF(2f, 0f, widthPx - 2f, heightPx - 2f)
            addRoundRect(rect, radii, Path.Direction.CW)
        }

        // Solid opaque base guarantees 0% bleed-through of old Android status bar icons
        canvas.drawPath(bgPath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = barTheme.startColor.toInt()
            alpha = effectiveAlpha
        })
        canvas.drawPath(bgPath, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, widthPx.toFloat(), 0f,
                barTheme.startColor.toInt(), barTheme.endColor.toInt(), Shader.TileMode.CLAMP
            )
            alpha = effectiveAlpha
        })

        // Subtle crisp bottom border
        canvas.drawLine(0f, heightPx - 1.5f, widthPx.toFloat(), heightPx - 1.5f, Paint().apply {
            color = if (barTheme.isLightContent) Color.argb(55, 255, 255, 255) else Color.argb(35, 216, 27, 96)
            strokeWidth = 2f
        })

        val fgColor = if (barTheme.isLightContent) Color.WHITE else Color.parseColor("#3B1928")
        val sidePad = (heightPx * 0.34f).coerceAtLeast(20f)
        val contentBottom = heightPx - (heightPx * 0.14f)
        val contentCenterY = heightPx * 0.62f

        // Left: Crisp Clock
        if (showClock) {
            val timeStr = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            val clockPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fgColor
                textSize = heightPx * 0.34f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val y = contentCenterY - (clockPaint.descent() + clockPaint.ascent()) / 2f
            canvas.drawText(timeStr, sidePad, y, clockPaint)
        }

        // === RIGHT CLUSTER: VIRAL MASHA/BEAR BATTERY ICON ===
        val bobY = sin(animPhase) * (heightPx * 0.032f)
        val bHeight = heightPx * 0.42f
        val bWidth = if (showPercent) heightPx * 1.48f else heightPx * 0.92f
        val nubW = (heightPx * 0.07f).coerceAtLeast(4f)
        val bRight = widthPx - sidePad - nubW - 2f
        val bLeft = bRight - bWidth
        val bBottom = contentBottom
        val bTop = bBottom - bHeight
        val bRect = RectF(bLeft, bTop, bRight, bBottom)

        // Draw transparent cutout BEHIND battery pill rim for HUG/CHILL so arms sit flush behind battery lip!
        val drawCutoutBehind = avatarMode == StatusBarAvatarMode.HUG_FRAME || avatarMode == StatusBarAvatarMode.CHILL_FRAME
        if (drawCutoutBehind) {
            val sH = heightPx * 0.78f
            val sW = sH * (cachedAvatar.width.toFloat() / cachedAvatar.height.toFloat().coerceAtLeast(1f))
            val sLeft = bRect.centerX() - sW / 2f
            val sBottom = bTop + bHeight * 0.24f + bobY
            val sRect = RectF(sLeft, sBottom - sH, sLeft + sW, sBottom)
            drawBitmapFit(canvas, cachedAvatar, sRect, snapshot.mood)
        }

        // Draw battery pill
        drawMiniTopBarPill(canvas, bRect, nubW, snapshot, style, showPercent)

        // Place foreground transparent cutout sprite directly on top / beside the battery pill
        when (avatarMode) {
            StatusBarAvatarMode.PEEK -> {
                // Masha & Bear peeking right over top edge gripping the battery!
                val sH = heightPx * 0.62f
                val sW = sH * (cachedAvatar.width.toFloat() / cachedAvatar.height.toFloat().coerceAtLeast(1f))
                val sLeft = bRect.centerX() - sW / 2f
                val sBottom = bTop + bHeight * 0.24f + bobY
                val sRect = RectF(sLeft, sBottom - sH, sLeft + sW, sBottom)
                drawBitmapFit(canvas, cachedAvatar, sRect, snapshot.mood)
            }
            StatusBarAvatarMode.CIRCLE -> {
                // Masha sitting right ON TOP of battery!
                val sH = heightPx * 0.68f
                val sW = sH * (cachedAvatar.width.toFloat() / cachedAvatar.height.toFloat().coerceAtLeast(1f))
                val sLeft = bRect.centerX() - sW / 2f
                val sBottom = bTop + bHeight * 0.30f + bobY
                val sRect = RectF(sLeft, sBottom - sH, sLeft + sW, sBottom)
                drawBitmapFit(canvas, cachedAvatar, sRect, snapshot.mood)
            }
            StatusBarAvatarMode.STICKER -> {
                // Full Masha standing right on the LEFT side holding the battery + cute heart!
                val sH = heightPx * 0.86f
                val sW = sH * (cachedAvatar.width.toFloat() / cachedAvatar.height.toFloat().coerceAtLeast(1f))
                val sRight = bLeft + 8f
                val sRect = RectF(sRight - sW, bBottom - sH + bobY, sRight, bBottom + bobY)
                drawBitmapFit(canvas, cachedAvatar, sRect, snapshot.mood)

                // Cute tiny floating heart above the battery!
                val heartPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (barTheme.isLightContent) Color.WHITE else Color.parseColor("#D81B60")
                    textSize = heightPx * 0.26f
                    textAlign = Paint.Align.CENTER
                    typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                }
                canvas.drawText(
                    if (snapshot.isCharging) "⚡" else "♡",
                    bRect.centerX(),
                    bTop - 6f + bobY,
                    heartPaint
                )
            }
            StatusBarAvatarMode.HUG_FRAME, StatusBarAvatarMode.CHILL_FRAME -> Unit
            StatusBarAvatarMode.FULL -> {
                // Circular custom photo peeking neatly over battery
                val r = heightPx * 0.26f
                drawCircularBitmap(canvas, cachedAvatar, bRect.centerX(), bTop - r * 0.35f + bobY, r, snapshot.mood)
            }
        }

        // Shift cursor left of the battery (and standing Masha / cutout)
        var cursorX = when (avatarMode) {
            StatusBarAvatarMode.STICKER -> bLeft - heightPx * 0.72f
            StatusBarAvatarMode.HUG_FRAME, StatusBarAvatarMode.CHILL_FRAME -> bLeft - heightPx * 0.28f
            else -> bLeft - heightPx * 0.24f
        }

        if (showWifi) {
            val wifiPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fgColor
                alpha = if (hasWifi) 255 else 110
                this.style = Paint.Style.STROKE
                strokeWidth = (heightPx * 0.055f).coerceAtLeast(3f)
                strokeCap = Paint.Cap.ROUND
            }
            val wx = cursorX - heightPx * 0.19f
            val wy = contentCenterY + heightPx * 0.11f
            val arc1 = heightPx * 0.22f
            val arc2 = heightPx * 0.13f
            canvas.drawArc(RectF(wx - arc1, wy - arc1 * 1.15f, wx + arc1, wy + arc1 * 0.85f), 225f, 90f, false, wifiPaint)
            canvas.drawArc(RectF(wx - arc2, wy - arc2 * 1.15f, wx + arc2, wy + arc2 * 0.85f), 225f, 90f, false, wifiPaint)
            wifiPaint.style = Paint.Style.FILL
            canvas.drawCircle(wx, wy - 1f, (heightPx * 0.042f).coerceAtLeast(3f), wifiPaint)
            cursorX -= heightPx * 0.50f
        }

        if (showSignal) {
            val sigPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = fgColor
                alpha = if (hasCellular || hasWifi) 255 else 110
                strokeCap = Paint.Cap.ROUND
            }
            val baseBottom = contentCenterY + heightPx * 0.13f
            val barW = (heightPx * 0.068f).coerceAtLeast(4f)
            val gap = barW * 1.65f
            val heights = floatArrayOf(0.11f, 0.18f, 0.25f, 0.32f)
            for (i in 0..3) {
                val bx = cursorX - (3 - i) * gap - barW
                val bh = heightPx * heights[i]
                canvas.drawRoundRect(RectF(bx, baseBottom - bh, bx + barW, baseBottom), 3f, 3f, sigPaint)
            }
        }
    }

    private fun drawMiniTopBarPill(
        canvas: Canvas,
        bRect: RectF,
        nubW: Float,
        snapshot: BatterySnapshot,
        style: MashaIconStyle,
        showPercent: Boolean
    ) {
        // Subtle shadow
        canvas.drawRoundRect(
            RectF(bRect.left, bRect.top + 3f, bRect.right, bRect.bottom + 3f),
            bRect.height() * 0.30f, bRect.height() * 0.30f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(45, 0, 0, 0) }
        )

        val shellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
        }
        canvas.drawRoundRect(bRect, bRect.height() * 0.30f, bRect.height() * 0.30f, shellPaint)
        canvas.drawRoundRect(
            RectF(bRect.right + 1.5f, bRect.centerY() - bRect.height() * 0.22f, bRect.right + 1.5f + nubW, bRect.centerY() + bRect.height() * 0.22f),
            3f, 3f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = style.endColor.toInt() }
        )

        val inner = 3f
        val fillW = (bRect.width() - inner * 2f) * (snapshot.level / 100f).coerceIn(0.14f, 1f)
        val fillRect = RectF(bRect.left + inner, bRect.top + inner, bRect.left + inner + fillW, bRect.bottom - inner)
        canvas.drawRoundRect(
            fillRect, bRect.height() * 0.22f, bRect.height() * 0.22f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    fillRect.left, fillRect.top, fillRect.right, fillRect.bottom,
                    style.startColor.toInt(), style.endColor.toInt(), Shader.TileMode.CLAMP
                )
            }
        )

        // Border stroke
        canvas.drawRoundRect(
            bRect, bRect.height() * 0.30f, bRect.height() * 0.30f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = 2.5f
                color = style.endColor.toInt()
            }
        )

        // Gloss highlight
        canvas.drawRoundRect(
            RectF(fillRect.left + 4f, fillRect.top + 2f, (fillRect.right - 4f).coerceAtLeast(fillRect.left + 6f), fillRect.top + fillRect.height() * 0.36f),
            4f, 4f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(95, 255, 255, 255) }
        )

        if (showPercent) {
            val pPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = bRect.height() * 0.62f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                setShadowLayer(2.5f, 0f, 1f, Color.argb(145, 0, 0, 0))
            }
            val pY = bRect.centerY() - (pPaint.descent() + pPaint.ascent()) / 2f
            val txt = if (snapshot.isCharging || snapshot.level >= 70) "⚡${snapshot.level}%" else "${snapshot.level}%"
            canvas.drawText(txt, bRect.centerX(), pY, pPaint)
        }
    }

    private fun drawGlossyPill(
        canvas: Canvas,
        pillRect: RectF,
        snapshot: BatterySnapshot,
        style: MashaIconStyle
    ) {
        canvas.drawRoundRect(
            RectF(pillRect.left + 2f, pillRect.top + 6f, pillRect.right + 2f, pillRect.bottom + 6f),
            24f, 24f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(40, 0, 0, 0) }
        )
        canvas.drawRoundRect(
            pillRect, 24f, 24f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (style.isDarkCard) Color.parseColor("#352745") else Color.WHITE
            }
        )
        canvas.drawRoundRect(
            RectF(pillRect.right + 4f, pillRect.centerY() - 15f, pillRect.right + 14f, pillRect.centerY() + 15f),
            6f, 6f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = style.endColor.toInt() }
        )

        val innerPad = 6f
        val fillWidth = (pillRect.width() - innerPad * 2f) * (snapshot.level / 100f).coerceIn(0.08f, 1f)
        val fillRect = RectF(pillRect.left + innerPad, pillRect.top + innerPad, pillRect.left + innerPad + fillWidth, pillRect.bottom - innerPad)
        canvas.drawRoundRect(
            fillRect, 18f, 18f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    fillRect.left, fillRect.top, fillRect.right, fillRect.bottom,
                    style.startColor.toInt(), style.endColor.toInt(), Shader.TileMode.CLAMP
                )
            }
        )
        canvas.drawRoundRect(
            pillRect, 24f, 24f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = 3f
                color = style.endColor.toInt()
            }
        )
        val pctPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (snapshot.level >= 40 || style.isDarkCard) Color.WHITE else Color.parseColor("#2B1221")
            textSize = pillRect.height() * 0.56f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(4f, 0f, 1f, Color.argb(100, 0, 0, 0))
        }
        val pctY = pillRect.centerY() - (pctPaint.descent() + pctPaint.ascent()) / 2f
        val pctStr = if (snapshot.isCharging || snapshot.level >= 70) "⚡ ${snapshot.level}%" else "${snapshot.level}%"
        canvas.drawText(pctStr, pillRect.centerX(), pctY, pctPaint)
    }

    private fun drawBitmapFit(canvas: Canvas, source: Bitmap, dst: RectF, mood: BatteryMood) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = when (mood) {
                BatteryMood.SLEEPY -> ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0.55f) })
                BatteryMood.CALM -> ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0.86f) })
                else -> null
            }
        }
        val scale = minOf(dst.width() / source.width, dst.height() / source.height)
        val w = source.width * scale
        val h = source.height * scale
        val left = dst.centerX() - w / 2f
        val top = dst.bottom - h
        canvas.drawBitmap(source, null, RectF(left, top, left + w, top + h), paint)
    }

    private fun drawCircularBitmap(
        canvas: Canvas,
        source: Bitmap,
        cx: Float,
        cy: Float,
        radius: Float,
        mood: BatteryMood
    ) {
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawCircle(cx, cy, radius + 3f, ring)
        val shader = BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        val matrix = Matrix()
        val scale = (radius * 2f) / minOf(source.width, source.height).toFloat()
        matrix.setScale(scale, scale)
        matrix.postTranslate(cx - (source.width * scale) / 2f, cy - (source.height * scale) / 2f)
        shader.setLocalMatrix(matrix)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.shader = shader
            colorFilter = when (mood) {
                BatteryMood.SLEEPY -> ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0.55f) })
                BatteryMood.CALM -> ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0.85f) })
                else -> null
            }
        }
        canvas.drawCircle(cx, cy, radius, paint)
    }
}
