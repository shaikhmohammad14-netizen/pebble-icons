package com.pebble.icons.render

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.os.Build
import com.pebble.icons.data.IconStyle
import com.pebble.icons.data.LayerEntity
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

data class StylePreset(
    val id: String,
    val name: String,
    val backdropType: String,
    val gradientStyle: String,
    val gradientAngleDeg: Float,
    val colorsCsv: String,
    val glyphTintEnabled: Boolean,
    val glyphTintHex: Long,
    val dropShadow: Float,
    val innerGlow: Float,
    val glassBlur: Float,
    val noiseGrain: Float,
    val outlineWidth: Float,
    val duotoneAmount: Float,
    val bevelHighlight: Float,
)

val BuiltInPresets = listOf(
    StylePreset(
        id = "glass_glow",
        name = "Glass Glow",
        backdropType = "GLASS",
        gradientStyle = "LINEAR",
        gradientAngleDeg = 135f,
        colorsCsv = "#FF2563EB,#FFC8297D",
        glyphTintEnabled = true,
        glyphTintHex = 0xFFFFFFFFL,
        dropShadow = 0.42f,
        innerGlow = 0.64f,
        glassBlur = 18f,
        noiseGrain = 0.08f,
        outlineWidth = 0.04f,
        duotoneAmount = 0f,
        bevelHighlight = 0.35f,
    ),
    StylePreset(
        id = "candy_pebbles",
        name = "Candy Pebbles",
        backdropType = "MESH",
        gradientStyle = "RADIAL",
        gradientAngleDeg = 45f,
        colorsCsv = "#FF2563EB,#FFFEA619,#FFC8297D",
        glyphTintEnabled = true,
        glyphTintHex = 0xFFFFFFFFL,
        dropShadow = 0.38f,
        innerGlow = 0.55f,
        glassBlur = 12f,
        noiseGrain = 0f,
        outlineWidth = 0f,
        duotoneAmount = 0f,
        bevelHighlight = 0.5f,
    ),
    StylePreset(
        id = "bevel_3d",
        name = "3D Bevel",
        backdropType = "GRADIENT",
        gradientStyle = "LINEAR",
        gradientAngleDeg = 160f,
        colorsCsv = "#FFFEA619,#FFEE9800,#FFD97706",
        glyphTintEnabled = true,
        glyphTintHex = 0xFF3B2200L,
        dropShadow = 0.5f,
        innerGlow = 0.48f,
        glassBlur = 6f,
        noiseGrain = 0.04f,
        outlineWidth = 0.03f,
        duotoneAmount = 0f,
        bevelHighlight = 0.85f,
    ),
    StylePreset(
        id = "velvet_noir",
        name = "Velvet Noir",
        backdropType = "GRADIENT",
        gradientStyle = "RADIAL",
        gradientAngleDeg = 135f,
        colorsCsv = "#FF2E3039,#FF11131B",
        glyphTintEnabled = true,
        glyphTintHex = 0xFFB4C5FFL,
        dropShadow = 0.55f,
        innerGlow = 0.30f,
        glassBlur = 10f,
        noiseGrain = 0.14f,
        outlineWidth = 0.05f,
        duotoneAmount = 0.65f,
        bevelHighlight = 0.25f,
    ),
    StylePreset(
        id = "amber_pop",
        name = "Amber Pop",
        backdropType = "SOLID",
        gradientStyle = "LINEAR",
        gradientAngleDeg = 90f,
        colorsCsv = "#FFFEA619",
        glyphTintEnabled = true,
        glyphTintHex = 0xFF191B23L,
        dropShadow = 0.28f,
        innerGlow = 0.4f,
        glassBlur = 0f,
        noiseGrain = 0f,
        outlineWidth = 0f,
        duotoneAmount = 0f,
        bevelHighlight = 0.4f,
    ),
    StylePreset(
        id = "clean_original",
        name = "Original Clean",
        backdropType = "TRANSPARENT",
        gradientStyle = "LINEAR",
        gradientAngleDeg = 135f,
        colorsCsv = "#FF004AC6,#FF2563EB",
        glyphTintEnabled = false,
        glyphTintHex = 0xFFFFFFFFL,
        dropShadow = 0.2f,
        innerGlow = 0f,
        glassBlur = 0f,
        noiseGrain = 0f,
        outlineWidth = 0f,
        duotoneAmount = 0f,
        bevelHighlight = 0f,
    ),
)

data class GlyphOption(val key: String, val label: String, val symbol: String)

val BuiltInGlyphs = listOf(
    GlyphOption("camera", "Camera", "📷"),
    GlyphOption("music", "Music", "🎵"),
    GlyphOption("chat", "Chat", "💬"),
    GlyphOption("sun", "Weather", "☀"),
    GlyphOption("star", "Star", "★"),
    GlyphOption("bolt", "Bolt", "⚡"),
    GlyphOption("heart", "Heart", "♥"),
    GlyphOption("mail", "Mail", "✉"),
    GlyphOption("phone", "Phone", "☎"),
    GlyphOption("compass", "Maps", "⌖"),
    GlyphOption("gear", "Settings", "⚙"),
    GlyphOption("palette", "Studio", "🎨"),
    GlyphOption("play", "Media", "▶"),
    GlyphOption("note", "Notes", "✎"),
    GlyphOption("clock", "Clock", "◷"),
    GlyphOption("cloud", "Cloud", "☁"),
    GlyphOption("lock", "Vault", "◆"),
    GlyphOption("globe", "Browser", "◎"),
    GlyphOption("spark", "Sparkle", "✦"),
    GlyphOption("home", "Home", "⌂"),
)

object IconRenderer {
    fun defaultLayers(ownerPackage: String): List<LayerEntity> = listOf(
        LayerEntity(ownerPackage = ownerPackage, name = "Backdrop", kind = "BACKDROP", sortOrder = 0, opacity = 1f, blendModeName = "SRC_OVER"),
        LayerEntity(ownerPackage = ownerPackage, name = "Icon Glyph", kind = "GLYPH", sortOrder = 1, opacity = 1f, blendModeName = "SRC_OVER"),
        LayerEntity(ownerPackage = ownerPackage, name = "Inner Glow & Bevel", kind = "HIGHLIGHT", sortOrder = 2, opacity = 0.85f, blendModeName = "SCREEN"),
        LayerEntity(ownerPackage = ownerPackage, name = "Grain Texture", kind = "GRAIN", sortOrder = 3, opacity = 0.65f, blendModeName = "OVERLAY"),
    )

    fun parseColorsCsv(csv: String): List<Int> {
        val parsed = csv.split(",")
            .mapNotNull { raw ->
                val trimmed = raw.trim()
                if (trimmed.isEmpty()) null
                else runCatching { Color.parseColor(trimmed) }.getOrNull()
            }
        return if (parsed.isEmpty()) listOf(0xFF2563EB.toInt(), 0xFFC8297D.toInt()) else parsed
    }

    fun toHexString(argb: Int): String = String.format("#%08X", argb)

    fun computeContrastRatio(fgArgb: Int, bgArgb: Int): Float {
        val l1 = relativeLuminance(fgArgb)
        val l2 = relativeLuminance(bgArgb)
        val bright = max(l1, l2)
        val dark = min(l1, l2)
        return ((bright + 0.05) / (dark + 0.05)).toFloat()
    }

    fun contrastBadge(ratio: Float): String {
        val formatted = String.format("%.1f", ratio)
        return when {
            ratio >= 7.0f -> "Contrast AAA $formatted:1"
            ratio >= 4.5f -> "Contrast AA $formatted:1"
            ratio >= 3.0f -> "Contrast AA+ $formatted:1"
            else -> "Contrast $formatted:1"
        }
    }

    private fun relativeLuminance(argb: Int): Double {
        fun channel(v: Int): Double {
            val s = v / 255.0
            return if (s <= 0.03928) s / 12.92 else ((s + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(Color.red(argb)) +
            0.7152 * channel(Color.green(argb)) +
            0.0722 * channel(Color.blue(argb))
    }

    fun render(
        style: IconStyle,
        layers: List<LayerEntity>,
        sourceBitmap: Bitmap?,
        sizePx: Int = 512,
        monochromeOnly: Boolean = false,
        foregroundOnly: Boolean = false,
        backgroundOnly: Boolean = false,
    ): Bitmap {
        val size = sizePx.coerceIn(48, 512)
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val activeLayers = if (layers.isEmpty()) defaultLayers(style.packageName) else layers.sortedBy { it.sortOrder }

        val colors = parseColorsCsv(style.backdropColorsCsv)
        val hasBackdrop = style.backdropType != "TRANSPARENT" && style.shapeType != "ORIGINAL"
        // Keep backdrop artwork inside a 10% breathing margin so shadows, outlines,
        // and corners never clip against drawable bounds or launcher masks.
        val inset = if (hasBackdrop) size * 0.10f else size * 0.08f
        val rect = RectF(inset, inset, size - inset, size - inset)
        val radius = when (style.shapeType) {
            "ROUNDED" -> rect.width() * 0.20f
            "CIRCLE" -> rect.width() * 0.5f
            "TEARDROP" -> rect.width() * 0.5f
            else -> rect.width() * 0.28f // PEBBLE
        }
        val cardPath = Path().apply {
            if (style.shapeType == "TEARDROP") {
                val r = rect.width() * 0.5f
                val corner = rect.width() * 0.12f
                addRoundRect(rect, floatArrayOf(r, r, r, r, corner, corner, r, r), Path.Direction.CW)
            } else {
                addRoundRect(rect, radius, radius, Path.Direction.CW)
            }
        }

        if (monochromeOnly) {
            drawGlyphContent(
                canvas = canvas,
                style = style.copy(glyphTintEnabled = true, glyphTintHex = 0xFF191B23L),
                sourceBitmap = sourceBitmap,
                size = size,
                layerOpacity = 1f,
                xferMode = null,
            )
            return output
        }

        // Drop shadow kept safely inside outer margin
        if (style.dropShadow > 0.01f && !backgroundOnly && hasBackdrop) {
            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(
                    (style.dropShadow * 105).toInt().coerceIn(0, 125),
                    Color.red(colors.first()),
                    Color.green(colors.first()),
                    Color.blue(colors.first()),
                )
                maskFilter = BlurMaskFilter(max(2f, size * 0.04f * style.dropShadow), BlurMaskFilter.Blur.NORMAL)
            }
            canvas.save()
            canvas.translate(0f, size * 0.02f)
            canvas.drawPath(cardPath, shadowPaint)
            canvas.restore()
        }

        for (layer in activeLayers) {
            if (!layer.visible || layer.opacity <= 0.01f) continue
            val mode = toPorterDuffMode(layer.blendModeName)
            when (layer.kind) {
                "BACKDROP" -> if (!foregroundOnly && hasBackdrop) {
                    canvas.save()
                    canvas.clipPath(cardPath)
                    drawBackdrop(canvas, rect, style, colors, layer.opacity)
                    canvas.restore()
                }
                "GLYPH" -> if (!backgroundOnly) {
                    if (hasBackdrop) {
                        canvas.save()
                        canvas.clipPath(cardPath)
                        drawGlyphContent(canvas, style, sourceBitmap, size, layer.opacity, mode)
                        canvas.restore()
                    } else {
                        drawGlyphContent(canvas, style, sourceBitmap, size, layer.opacity, mode)
                    }
                }
                "HIGHLIGHT" -> if (!foregroundOnly && hasBackdrop) {
                    canvas.save()
                    canvas.clipPath(cardPath)
                    drawHighlights(canvas, rect, cardPath, style, layer.opacity)
                    canvas.restore()
                }
                "GRAIN" -> if (!foregroundOnly && style.noiseGrain > 0.01f && hasBackdrop) {
                    canvas.save()
                    canvas.clipPath(cardPath)
                    drawNoiseGrain(canvas, rect, style.noiseGrain * layer.opacity, size)
                    canvas.restore()
                }
            }
        }

        // Crisp outline ring following the EXACT shape path (fixes TEARDROP / CIRCLE mismatch).
        if (!foregroundOnly && style.outlineWidth > 0.005f && hasBackdrop) {
            val strokePx = max(1.5f, size * style.outlineWidth * 0.14f)
            val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = strokePx
                color = style.outlineColorHex.toInt()
                alpha = 185
            }
            val insetRect = RectF(
                rect.left + strokePx / 2f,
                rect.top + strokePx / 2f,
                rect.right - strokePx / 2f,
                rect.bottom - strokePx / 2f,
            )
            val outlinePath = Path().apply {
                if (style.shapeType == "TEARDROP") {
                    val r = insetRect.width() * 0.5f
                    val corner = (insetRect.width() * 0.12f).coerceAtLeast(1f)
                    addRoundRect(insetRect, floatArrayOf(r, r, r, r, corner, corner, r, r), Path.Direction.CW)
                } else {
                    addRoundRect(insetRect, (radius - strokePx / 2f).coerceAtLeast(0f), (radius - strokePx / 2f).coerceAtLeast(0f), Path.Direction.CW)
                }
            }
            canvas.drawPath(outlinePath, outlinePaint)
        }

        return output
    }

    private fun drawBackdrop(
        canvas: Canvas,
        rect: RectF,
        style: IconStyle,
        colors: List<Int>,
        opacity: Float,
    ) {
        val alphaInt = (opacity * 255).toInt().coerceIn(0, 255)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { alpha = alphaInt }
        val c0 = colors.first()
        val cList = if (colors.size >= 2) colors.toIntArray() else intArrayOf(c0, darken(c0, 0.72f))

        when (style.backdropType) {
            "SOLID" -> {
                paint.color = c0
                canvas.drawRect(rect, paint)
            }
            "MESH" -> {
                paint.color = c0
                canvas.drawRect(rect, paint)
                val cx = rect.centerX()
                val cy = rect.centerY()
                val r = rect.width() * 0.75f
                val blobColors = if (colors.size >= 3) colors else listOf(c0, cList.last(), 0xFFFEA619.toInt())
                val offsets = listOf(
                    rect.left + rect.width() * 0.22f to rect.top + rect.height() * 0.25f,
                    rect.left + rect.width() * 0.82f to rect.top + rect.height() * 0.72f,
                    rect.left + rect.width() * 0.25f to rect.top + rect.height() * 0.85f,
                    rect.left + rect.width() * 0.80f to rect.top + rect.height() * 0.22f,
                )
                blobColors.forEachIndexed { idx, col ->
                    val (bx, by) = offsets[idx % offsets.size]
                    val bp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        shader = RadialGradient(
                            bx, by, r,
                            intArrayOf(col, Color.argb(0, Color.red(col), Color.green(col), Color.blue(col))),
                            floatArrayOf(0f, 1f),
                            Shader.TileMode.CLAMP,
                        )
                        alpha = (alphaInt * 0.92f).toInt()
                    }
                    canvas.drawCircle(cx, cy, rect.width(), bp)
                }
            }
            "GLASS" -> {
                // Soft gradient base + frosted inner glow plate
                paint.shader = makeDirectionalGradient(rect, style.gradientAngleDeg, cList)
                canvas.drawRect(rect, paint)
                val blurFactor = (style.glassBlur / 32f).coerceIn(0f, 1f)
                val plateInset = rect.width() * 0.14f
                val plateRect = RectF(
                    rect.left + plateInset,
                    rect.top + plateInset,
                    rect.right - plateInset,
                    rect.bottom - plateInset,
                )
                val platePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.argb((45 + 65 * blurFactor).toInt(), 255, 255, 255)
                }
                canvas.drawRoundRect(plateRect, plateRect.width() * 0.24f, plateRect.width() * 0.24f, platePaint)
            }
            else -> {
                paint.shader = when (style.gradientStyle) {
                    "RADIAL" -> RadialGradient(
                        rect.centerX(),
                        rect.centerY() - rect.height() * 0.15f,
                        rect.width() * 0.85f,
                        cList,
                        null,
                        Shader.TileMode.CLAMP,
                    )
                    "SWEEP" -> {
                        val sweep = SweepGradient(rect.centerX(), rect.centerY(), cList + cList.first(), null)
                        val m = Matrix().apply { postRotate(style.gradientAngleDeg, rect.centerX(), rect.centerY()) }
                        sweep.setLocalMatrix(m)
                        sweep
                    }
                    else -> makeDirectionalGradient(rect, style.gradientAngleDeg, cList)
                }
                canvas.drawRect(rect, paint)
            }
        }
    }

    private fun makeDirectionalGradient(rect: RectF, angleDeg: Float, colors: IntArray): Shader {
        val rad = angleDeg * PI / 180.0
        val dx = cos(rad).toFloat() * rect.width() * 0.5f
        val dy = sin(rad).toFloat() * rect.height() * 0.5f
        return LinearGradient(
            rect.centerX() - dx,
            rect.centerY() - dy,
            rect.centerX() + dx,
            rect.centerY() + dy,
            colors,
            null,
            Shader.TileMode.CLAMP,
        )
    }

    private fun drawHighlights(
        canvas: Canvas,
        rect: RectF,
        cardPath: Path,
        style: IconStyle,
        opacity: Float,
    ) {
        if (style.innerGlow > 0.01f) {
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                this.style = Paint.Style.STROKE
                strokeWidth = max(4f, rect.width() * 0.11f)
                color = Color.argb((style.innerGlow * opacity * 140).toInt().coerceIn(0, 195), 255, 255, 255)
                maskFilter = BlurMaskFilter(max(3f, rect.width() * 0.055f), BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawPath(cardPath, glowPaint)
        }
        if (style.bevelHighlight > 0.01f) {
            val topGloss = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    rect.centerX(), rect.top,
                    rect.centerX(), rect.top + rect.height() * 0.48f,
                    intArrayOf(
                        Color.argb((style.bevelHighlight * opacity * 135).toInt().coerceIn(0, 180), 255, 255, 255),
                        Color.TRANSPARENT,
                    ),
                    null,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(rect.left, rect.top, rect.right, rect.top + rect.height() * 0.5f, topGloss)

            val bottomShade = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    rect.centerX(), rect.bottom - rect.height() * 0.30f,
                    rect.centerX(), rect.bottom,
                    intArrayOf(
                        Color.TRANSPARENT,
                        Color.argb((style.bevelHighlight * opacity * 95).toInt().coerceIn(0, 130), 0, 0, 0),
                    ),
                    null,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(rect.left, rect.bottom - rect.height() * 0.30f, rect.right, rect.bottom, bottomShade)
        }
    }

    private fun drawNoiseGrain(canvas: Canvas, rect: RectF, amount: Float, size: Int) {
        val count = ((size * 0.9f) * (1.2f + amount * 3f)).toInt().coerceIn(80, 900)
        val rng = Random(42)
        val paint = Paint().apply { strokeWidth = max(1f, size / 256f) }
        repeat(count) {
            val x = rect.left + rng.nextFloat() * rect.width()
            val y = rect.top + rng.nextFloat() * rect.height()
            val bright = rng.nextBoolean()
            val a = (amount * rng.nextFloat() * 75f).toInt().coerceIn(0, 85)
            paint.color = if (bright) Color.argb(a, 255, 255, 255) else Color.argb(a, 10, 12, 20)
            canvas.drawPoint(x, y, paint)
        }
    }

    private fun drawGlyphContent(
        canvas: Canvas,
        style: IconStyle,
        sourceBitmap: Bitmap?,
        size: Int,
        layerOpacity: Float,
        xferMode: PorterDuff.Mode?,
    ) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            alpha = (style.glyphOpacity * layerOpacity * 255).toInt().coerceIn(0, 255)
            if (xferMode != null && xferMode != PorterDuff.Mode.SRC_OVER) {
                xfermode = PorterDuffXfermode(xferMode)
            }
        }

        if (style.glyphTintEnabled) {
            paint.colorFilter = PorterDuffColorFilter(style.glyphTintHex.toInt(), PorterDuff.Mode.SRC_IN)
        } else if (style.duotoneAmount > 0.01f) {
            val sat = (1f - style.duotoneAmount).coerceIn(0f, 1f)
            val cm = ColorMatrix().apply { setSaturation(sat) }
            paint.colorFilter = ColorMatrixColorFilter(cm)
        }

        canvas.save()
        val cx = size * 0.5f + style.glyphOffsetX * size * 0.35f
        val cy = size * 0.5f + style.glyphOffsetY * size * 0.35f
        canvas.translate(cx, cy)
        canvas.rotate(style.glyphRotation)
        canvas.scale(
            if (style.glyphFlipX) -1f else 1f,
            if (style.glyphFlipY) -1f else 1f,
        )

        if (style.sourceType == "EMOJI" && !style.sourceEmojiText.isNullOrBlank()) {
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                textSize = size * style.glyphScale * 0.68f
                typeface = Typeface.DEFAULT_BOLD
                color = if (style.glyphTintEnabled) style.glyphTintHex.toInt() else Color.WHITE
                alpha = paint.alpha
            }
            val fm = textPaint.fontMetrics
            canvas.drawText(style.sourceEmojiText.take(2), 0f, -(fm.ascent + fm.descent) / 2f, textPaint)
        } else if (style.sourceType == "GLYPH" && !style.sourceGlyphKey.isNullOrBlank()) {
            val glyphSymbol = BuiltInGlyphs.firstOrNull { it.key == style.sourceGlyphKey }?.symbol ?: "✦"
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                textSize = size * style.glyphScale * 0.66f
                typeface = Typeface.DEFAULT_BOLD
                color = if (style.glyphTintEnabled) style.glyphTintHex.toInt() else Color.WHITE
                alpha = paint.alpha
            }
            val fm = textPaint.fontMetrics
            canvas.drawText(glyphSymbol, 0f, -(fm.ascent + fm.descent) / 2f, textPaint)
        } else if (sourceBitmap != null && !sourceBitmap.isRecycled) {
            val drawSize = size * style.glyphScale.coerceIn(0.20f, 0.96f)
            val fit = IconBoundsMath.fitCenteredAtOrigin(sourceBitmap.width, sourceBitmap.height, drawSize)
            val dst = RectF(fit.left, fit.top, fit.right, fit.bottom)
            canvas.drawBitmap(sourceBitmap, null, dst, paint)
        } else {
            val fallbackText = style.appLabel.take(1).uppercase().ifEmpty { "P" }
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                textAlign = Paint.Align.CENTER
                textSize = size * style.glyphScale * 0.62f
                typeface = Typeface.DEFAULT_BOLD
                color = if (style.glyphTintEnabled) style.glyphTintHex.toInt() else Color.WHITE
                alpha = paint.alpha
            }
            val fm = textPaint.fontMetrics
            canvas.drawText(fallbackText, 0f, -(fm.ascent + fm.descent) / 2f, textPaint)
        }

        canvas.restore()
    }

    private fun darken(argb: Int, factor: Float): Int = Color.argb(
        Color.alpha(argb),
        (Color.red(argb) * factor).toInt().coerceIn(0, 255),
        (Color.green(argb) * factor).toInt().coerceIn(0, 255),
        (Color.blue(argb) * factor).toInt().coerceIn(0, 255),
    )

    private fun toPorterDuffMode(name: String): PorterDuff.Mode = when (name) {
        "MULTIPLY" -> PorterDuff.Mode.MULTIPLY
        "SCREEN" -> PorterDuff.Mode.SCREEN
        "OVERLAY" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) PorterDuff.Mode.OVERLAY else PorterDuff.Mode.SRC_OVER
        "DARKEN" -> PorterDuff.Mode.DARKEN
        "LIGHTEN" -> PorterDuff.Mode.LIGHTEN
        else -> PorterDuff.Mode.SRC_OVER
    }

    fun saveRenderedPng(context: Context, packageName: String, bitmap: Bitmap): String {
        val dir = File(context.filesDir, "rendered_icons").apply { mkdirs() }
        val safeName = packageName.replace(Regex("""[^a-zA-Z0-9._-]"""), "_")
        val file = File(dir, "$safeName.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return file.absolutePath
    }
}
