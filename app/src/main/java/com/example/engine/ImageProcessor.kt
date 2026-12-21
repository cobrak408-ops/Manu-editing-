package com.example.engine

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.FilterCatalog
import com.example.model.ExportFormat
import com.example.model.ExportOptions
import com.example.model.ExportScale
import com.example.model.FilterPreset
import com.example.model.FrameStyle
import com.example.model.PhotoEditState
import com.example.model.PhotoSource
import com.example.model.TextFontStyle
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

object ImageProcessor {

    data class DecodedPhoto(
        val preview: Bitmap,
        val thumbnail: Bitmap,
        val originalWidth: Int,
        val originalHeight: Int,
    )

    fun decodeSource(context: Context, source: PhotoSource, maxPreviewPx: Int = 1440): DecodedPhoto? {
        val raw = when (source) {
            is PhotoSource.Sample -> decodeResourceScaled(context, source.resId, maxPreviewPx)
            is PhotoSource.GalleryUri -> decodeUriScaled(context, Uri.parse(source.uriString), maxPreviewPx)
        } ?: return null

        val bounds = when (source) {
            is PhotoSource.Sample -> readResourceBounds(context, source.resId)
            is PhotoSource.GalleryUri -> readUriBounds(context, Uri.parse(source.uriString))
        }

        val thumb = scaleDown(raw, 220)
        return DecodedPhoto(
            preview = raw,
            thumbnail = thumb,
            originalWidth = bounds.first.takeIf { it > 0 } ?: raw.width,
            originalHeight = bounds.second.takeIf { it > 0 } ?: raw.height,
        )
    }

    fun decodeExportSource(context: Context, source: PhotoSource, maxDim: Int?): Bitmap? {
        val cap = maxDim ?: 3200
        return when (source) {
            is PhotoSource.Sample -> decodeResourceScaled(context, source.resId, cap)
            is PhotoSource.GalleryUri -> decodeUriScaled(context, Uri.parse(source.uriString), cap)
        }
    }

    private fun readResourceBounds(context: Context, resId: Int): Pair<Int, Int> {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, opts)
        return opts.outWidth to opts.outHeight
    }

    private fun readUriBounds(context: Context, uri: Uri): Pair<Int, Int> {
        val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        runCatching {
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        }
        return opts.outWidth to opts.outHeight
    }

    private fun decodeResourceScaled(context: Context, resId: Int, maxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeResource(context.resources, resId, bounds)
        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeResource(context.resources, resId, opts) ?: return null
        return scaleDown(decoded, maxDim)
    }

    private fun decodeUriScaled(context: Context, uri: Uri, maxDim: Int): Bitmap? {
        val resolver = context.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) } ?: return null
        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, maxDim)
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sampleSize
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
            ?: return null

        val exifRotation = runCatching {
            resolver.openInputStream(uri)?.use { input ->
                when (ExifInterface(input).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)

        val oriented = if (exifRotation != 0f) {
            val matrix = Matrix().apply { postRotate(exifRotation) }
            Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
                .also { if (it !== decoded) decoded.recycle() }
        } else {
            decoded
        }
        return scaleDown(oriented, maxDim)
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        val largest = max(width, height)
        while (largest / (sample * 2) >= maxDim) {
            sample *= 2
        }
        return sample
    }

    fun scaleDown(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val targetW = max(1, (bitmap.width * ratio).roundToInt())
        val targetH = max(1, (bitmap.height * ratio).roundToInt())
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    /**
     * Builds the unified 4x5 Android ColorMatrix combining:
     * 1. Active filter preset interpolated by [PhotoEditState.filterIntensity]
     * 2. All tone & color manual adjustments
     */
    fun buildCombinedColorMatrix(
        state: PhotoEditState,
        customFilters: List<FilterPreset>,
    ): FloatArray {
        val preset = FilterCatalog.findById(state.filterId, customFilters)
        val intensity = state.filterIntensity.coerceIn(0f, 1f)
        val combined = ColorMatrix(FilterCatalog.interpolateMatrix(preset.colorMatrix, intensity))
        val adj = state.adjustments

        // Exposure (-100..100 => gain multiplier)
        val exposureStops = adj.exposure / 55f
        if (abs(exposureStops) > 0.005f) {
            val gain = Math.pow(2.0, exposureStops.toDouble()).toFloat().coerceIn(0.32f, 2.8f)
            combined.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        gain, 0f, 0f, 0f, 0f,
                        0f, gain, 0f, 0f, 0f,
                        0f, 0f, gain, 0f, 0f,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
        }

        // Brightness + Shadows + Highlights tonal lift
        val brightOffset = adj.brightness * 0.9f
        val shadowLift = adj.shadows * 0.42f
        val highlightShift = adj.highlights * 0.35f
        val totalOffset = brightOffset + shadowLift * 0.65f
        val highlightScale = 1f + (highlightShift / 260f)
        if (abs(totalOffset) > 0.1f || abs(highlightScale - 1f) > 0.002f) {
            combined.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        highlightScale, 0f, 0f, 0f, totalOffset,
                        0f, highlightScale, 0f, 0f, totalOffset,
                        0f, 0f, highlightScale, 0f, totalOffset,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
        }

        // Contrast (-100..100)
        if (abs(adj.contrast) > 0.1f) {
            val scale = (1f + adj.contrast / 100f * 0.72f).coerceIn(0.32f, 1.9f)
            val translate = (1f - scale) * 128f
            combined.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        scale, 0f, 0f, 0f, translate,
                        0f, scale, 0f, 0f, translate,
                        0f, 0f, scale, 0f, translate,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
        }

        // Saturation + Vibrance (-100..100)
        val satFactor = (1f + adj.saturation / 100f + adj.vibrance * 0.55f / 100f).coerceIn(0f, 2.35f)
        if (abs(satFactor - 1f) > 0.005f) {
            val satMatrix = ColorMatrix().apply { setSaturation(satFactor) }
            combined.postConcat(satMatrix)
        }

        // Warmth & Tint (combined with preset's subtle warmth)
        val totalWarmth = adj.warmth + preset.extraWarmth * intensity
        if (abs(totalWarmth) > 0.1f || abs(adj.tint) > 0.1f) {
            val w = totalWarmth * 0.36f
            val tintShift = adj.tint * 0.28f
            combined.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        1f, 0f, 0f, 0f, w,
                        0f, 1f, 0f, 0f, -tintShift * 0.65f,
                        0f, 0f, 1f, 0f, -w,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
        }

        // Fade (lifted blacks)
        val totalFade = (adj.fade + preset.extraFade * intensity).coerceIn(0f, 100f)
        if (totalFade > 0.3f) {
            val f = totalFade / 100f
            val lift = f * 48f
            val compress = 1f - f * 0.20f
            combined.postConcat(
                ColorMatrix(
                    floatArrayOf(
                        compress, 0f, 0f, 0f, lift,
                        0f, compress, 0f, 0f, lift,
                        0f, 0f, compress, 0f, lift,
                        0f, 0f, 0f, 1f, 0f,
                    )
                )
            )
        }

        return combined.array.copyOf()
    }

    /** Compute effective extra vignette/grain strength from manual + active preset intensity */
    fun effectiveVignette(state: PhotoEditState, customFilters: List<FilterPreset>): Float {
        val preset = FilterCatalog.findById(state.filterId, customFilters)
        return (state.adjustments.vignette + preset.extraVignette * state.filterIntensity).coerceIn(0f, 100f)
    }

    fun effectiveGrain(state: PhotoEditState, customFilters: List<FilterPreset>): Float {
        val preset = FilterCatalog.findById(state.filterId, customFilters)
        return (state.adjustments.grain + preset.extraGrain * state.filterIntensity).coerceIn(0f, 100f)
    }

    /** Fast thumbnail preview rendering for the Filter Library strip */
    fun renderFilterThumbnail(source: Bitmap, preset: FilterPreset, intensity: Float = 1f): Bitmap {
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val state = PhotoEditState(filterId = preset.id, filterIntensity = intensity)
        val matrix = buildCombinedColorMatrix(state, listOf(preset))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(matrix)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        val vig = (preset.extraVignette * intensity).coerceIn(0f, 100f)
        if (vig > 1f) drawVignette(canvas, out.width.toFloat(), out.height.toFloat(), vig / 100f)
        return out
    }

    /** Full non-destructive render pipeline for both live high-quality export and thumbnails */
    fun renderFullBitmap(
        source: Bitmap,
        state: PhotoEditState,
        customFilters: List<FilterPreset>,
        includeFrame: Boolean = true,
        includeOverlays: Boolean = true,
        applyCrop: Boolean = true,
    ): Bitmap {
        val base = if (applyCrop) applyTransformsAndCrop(source, state) else source
        val w = base.width
        val h = base.height
        val colored = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(colored)

        val colorMatrix = buildCombinedColorMatrix(state, customFilters)
        val colorPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(colorMatrix)
        }
        canvas.drawBitmap(base, 0f, 0f, colorPaint)

        // Optional dreamy soft blur
        val blurAmount = state.adjustments.blur.coerceIn(0f, 100f)
        if (blurAmount > 2f) {
            val downFactor = (1f - (blurAmount / 100f) * 0.88f).coerceIn(0.08f, 0.9f)
            val bw = max(12, (w * downFactor).roundToInt())
            val bh = max(12, (h * downFactor).roundToInt())
            val small = Bitmap.createScaledBitmap(colored, bw, bh, true)
            val blurred = Bitmap.createScaledBitmap(small, w, h, true)
            if (small !== colored) small.recycle()
            val alpha = ((blurAmount / 100f) * 230).roundToInt().coerceIn(0, 230)
            canvas.drawBitmap(blurred, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG).apply { this.alpha = alpha })
            blurred.recycle()
        }

        // Radial vignette
        val vig = effectiveVignette(state, customFilters)
        if (vig > 0.5f) {
            drawVignette(canvas, w.toFloat(), h.toFloat(), vig / 100f)
        }

        // Organic film grain
        val grain = effectiveGrain(state, customFilters)
        if (grain > 0.5f) {
            drawFilmGrain(canvas, w, h, grain / 100f)
        }

        // Brush strokes & Text overlays
        if (includeOverlays) {
            drawStrokes(canvas, state, w.toFloat(), h.toFloat())
            drawTextOverlays(canvas, state, w.toFloat(), h.toFloat())
        }

        if (base !== source) base.recycle()

        return if (includeFrame && state.frame.isModified) {
            applyFrame(colored, state).also { if (it !== colored) colored.recycle() }
        } else {
            colored
        }
    }

    private fun applyTransformsAndCrop(source: Bitmap, state: PhotoEditState): Bitmap {
        val crop = state.crop
        val totalAngle = (crop.rotationDegrees % 360 + 360) % 360
        val matrix = Matrix().apply {
            if (crop.flipHorizontal || crop.flipVertical) {
                postScale(
                    if (crop.flipHorizontal) -1f else 1f,
                    if (crop.flipVertical) -1f else 1f,
                    source.width / 2f,
                    source.height / 2f,
                )
            }
            if (totalAngle != 0) {
                postRotate(totalAngle.toFloat())
            }
        }
        val rotated = if (!matrix.isIdentity) {
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        } else {
            source
        }

        // Subtle straighten inside crop bounds
        val straightened = if (abs(crop.straightenDegrees) > 0.15f) {
            val w = rotated.width
            val h = rotated.height
            val rad = Math.toRadians(abs(crop.straightenDegrees).toDouble())
            val zoom = (Math.cos(rad) + Math.sin(rad) * max(w.toFloat() / h, h.toFloat() / w)).toFloat()
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val c = Canvas(out)
            val m = Matrix().apply {
                postTranslate(-w / 2f, -h / 2f)
                postRotate(crop.straightenDegrees)
                postScale(zoom, zoom)
                postTranslate(w / 2f, h / 2f)
            }
            c.drawBitmap(rotated, m, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            if (rotated !== source) rotated.recycle()
            out
        } else {
            rotated
        }

        val cx = (crop.left.coerceIn(0f, 0.95f) * straightened.width).roundToInt()
        val cy = (crop.top.coerceIn(0f, 0.95f) * straightened.height).roundToInt()
        val cw = ((crop.right.coerceIn(0.05f, 1f) - crop.left.coerceIn(0f, 0.95f)) * straightened.width)
            .roundToInt().coerceIn(16, straightened.width - cx)
        val ch = ((crop.bottom.coerceIn(0.05f, 1f) - crop.top.coerceIn(0f, 0.95f)) * straightened.height)
            .roundToInt().coerceIn(16, straightened.height - cy)

        return if (cx == 0 && cy == 0 && cw == straightened.width && ch == straightened.height) {
            straightened
        } else {
            Bitmap.createBitmap(straightened, cx, cy, cw, ch).also {
                if (straightened !== source && it !== straightened) straightened.recycle()
            }
        }
    }

    private fun drawVignette(canvas: Canvas, width: Float, height: Float, strength: Float) {
        val radius = max(width, height) * 0.72f
        val alpha = (strength * 195).roundToInt().coerceIn(0, 220)
        val shader = RadialGradient(
            width / 2f,
            height / 2f,
            radius,
            intArrayOf(
                Color.TRANSPARENT,
                Color.TRANSPARENT,
                Color.argb(alpha, 8, 8, 10),
            ),
            floatArrayOf(0f, 0.44f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, width, height, Paint(Paint.ANTI_ALIAS_FLAG).apply { this.shader = shader })
    }

    private fun drawFilmGrain(canvas: Canvas, width: Int, height: Int, strength: Float) {
        val grainW = min(220, max(80, width / 4))
        val grainH = min(220, max(80, height / 4))
        val pixels = IntArray(grainW * grainH)
        val rng = Random(42)
        val alpha = (strength * 58).roundToInt().coerceIn(0, 72)
        for (i in pixels.indices) {
            val luma = rng.nextInt(40, 235)
            pixels[i] = Color.argb(alpha, luma, luma, luma)
        }
        val noise = Bitmap.createBitmap(pixels, grainW, grainH, Bitmap.Config.ARGB_8888)
        canvas.drawBitmap(
            noise,
            Rect(0, 0, grainW, grainH),
            Rect(0, 0, width, height),
            Paint(Paint.FILTER_BITMAP_FLAG),
        )
        noise.recycle()
    }

    private fun drawStrokes(canvas: Canvas, state: PhotoEditState, width: Float, height: Float) {
        val minDim = min(width, height)
        state.strokes.forEach { stroke ->
            if (stroke.points.isEmpty()) return@forEach
            val baseColor = stroke.colorArgb.toInt()
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(
                    (stroke.opacity.coerceIn(0.05f, 1f) * 255).roundToInt(),
                    Color.red(baseColor),
                    Color.green(baseColor),
                    Color.blue(baseColor),
                )
                strokeWidth = (stroke.widthFraction * minDim).coerceAtLeast(3f)
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
            if (stroke.points.size == 1) {
                val pt = stroke.points.first()
                canvas.drawPoint(pt.x * width, pt.y * height, paint)
            } else {
                val path = Path()
                path.moveTo(stroke.points[0].x * width, stroke.points[0].y * height)
                for (i in 1 until stroke.points.size) {
                    val prev = stroke.points[i - 1]
                    val curr = stroke.points[i]
                    val midX = (prev.x + curr.x) * 0.5f * width
                    val midY = (prev.y + curr.y) * 0.5f * height
                    path.quadTo(prev.x * width, prev.y * height, midX, midY)
                }
                val last = stroke.points.last()
                path.lineTo(last.x * width, last.y * height)
                canvas.drawPath(path, paint)
            }
        }
    }

    private fun drawTextOverlays(canvas: Canvas, state: PhotoEditState, width: Float, height: Float) {
        val minDim = min(width, height)
        state.textItems.forEach { item ->
            if (item.text.isBlank()) return@forEach
            val textSize = minDim * 0.072f * item.scale.coerceIn(0.4f, 3.0f)
            val typeface = when (item.fontStyle) {
                TextFontStyle.DISPLAY -> Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                TextFontStyle.CLEAN -> Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
                TextFontStyle.MONO -> Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                TextFontStyle.SERIF -> Typeface.create(Typeface.SERIF, Typeface.ITALIC)
            }
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = item.colorArgb.toInt()
                this.textSize = textSize
                this.typeface = typeface
                textAlign = Paint.Align.CENTER
                if (!item.hasPillBackground) {
                    setShadowLayer(textSize * 0.14f, 0f, textSize * 0.05f, Color.argb(140, 0, 0, 0))
                }
            }
            val cx = item.xFraction * width
            val cy = item.yFraction * height
            val fm = textPaint.fontMetrics
            val lines = item.text.split("\n")
            val lineHeight = fm.descent - fm.ascent
            val totalHeight = lineHeight * lines.size
            val maxLineWidth = lines.maxOfOrNull { textPaint.measureText(it) } ?: 0f

            canvas.save()
            canvas.translate(cx, cy)
            canvas.rotate(item.rotationDegrees)

            if (item.hasPillBackground) {
                val padX = textSize * 0.48f
                val padY = textSize * 0.24f
                val bgRect = RectF(
                    -maxLineWidth / 2f - padX,
                    -totalHeight / 2f - padY,
                    maxLineWidth / 2f + padX,
                    totalHeight / 2f + padY,
                )
                val bgColor = if (isLightColor(item.colorArgb.toInt())) {
                    Color.argb(215, 16, 16, 20)
                } else {
                    Color.argb(230, 248, 246, 240)
                }
                val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor }
                canvas.drawRoundRect(bgRect, textSize * 0.34f, textSize * 0.34f, bgPaint)
            }

            var baseline = -totalHeight / 2f - fm.ascent
            lines.forEach { line ->
                canvas.drawText(line, 0f, baseline, textPaint)
                baseline += lineHeight
            }
            canvas.restore()
        }
    }

    private fun applyFrame(source: Bitmap, state: PhotoEditState): Bitmap {
        val frame = state.frame
        val w = source.width
        val h = source.height
        val minDim = min(w, h)
        val radius = frame.cornerRadiusFraction.coerceIn(0f, 0.16f) * minDim

        val (padL, padT, padR, padB) = when (frame.style) {
            FrameStyle.NONE -> listOf(0, 0, 0, 0)
            FrameStyle.THIN -> {
                val p = (minDim * 0.028f).roundToInt()
                listOf(p, p, p, p)
            }
            FrameStyle.GALLERY -> {
                val p = (minDim * 0.09f).roundToInt()
                listOf(p, p, p, p)
            }
            FrameStyle.POLAROID -> {
                val side = (minDim * 0.065f).roundToInt()
                val bottom = (minDim * 0.24f).roundToInt()
                listOf(side, side, side, bottom)
            }
            FrameStyle.CINEMA -> {
                val bar = (h * 0.105f).roundToInt()
                listOf(0, bar, 0, bar)
            }
        }

        val outW = w + padL + padR
        val outH = h + padT + padB
        val out = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val bgColor = if (frame.style == FrameStyle.CINEMA) Color.rgb(10, 10, 12) else frame.colorArgb.toInt()
        canvas.drawColor(bgColor)

        val rounded = if (radius > 2f && frame.style != FrameStyle.CINEMA) {
            val mask = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val mc = Canvas(mask)
            val p = Paint(Paint.ANTI_ALIAS_FLAG)
            mc.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), radius, radius, p)
            p.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
            mc.drawBitmap(source, 0f, 0f, p)
            mask
        } else {
            source
        }

        canvas.drawBitmap(rounded, padL.toFloat(), padT.toFloat(), Paint(Paint.ANTI_ALIAS_FLAG))
        if (rounded !== source) rounded.recycle()

        if (frame.style == FrameStyle.POLAROID && frame.caption.isNotBlank()) {
            val captionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isLightColor(bgColor)) Color.rgb(34, 32, 30) else Color.rgb(240, 238, 232)
                textSize = (padB * 0.28f).coerceAtLeast(18f)
                typeface = Typeface.create(Typeface.SERIF, Typeface.ITALIC)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(
                frame.caption.take(40),
                outW / 2f,
                padT + h + padB * 0.56f,
                captionPaint,
            )
        }
        return out
    }

    private fun isLightColor(color: Int): Boolean {
        val luminance = (0.299 * Color.red(color) + 0.587 * Color.green(color) + 0.114 * Color.blue(color)) / 255.0
        return luminance > 0.58
    }

    data class CompressedResult(
        val bytes: ByteArray,
        val width: Int,
        val height: Int,
        val qualityUsed: Int,
        val formatUsed: ExportFormat,
        val downscaledToFit: Boolean,
    )

    fun formatBytes(bytes: Long): String {
        if (bytes <= 0L) return "0 KB"
        val kb = bytes / 1024.0
        return if (kb >= 1024.0) {
            String.format(java.util.Locale.US, "%.2f MB", kb / 1024.0)
        } else {
            String.format(java.util.Locale.US, "%.0f KB", kb.coerceAtLeast(1.0))
        }
    }

    /** Compute cropped base dimensions prior to resize options */
    fun computeBaseCroppedDimensions(
        originalW: Int,
        originalH: Int,
        state: PhotoEditState,
    ): Pair<Int, Int> {
        val rotated = (state.crop.rotationDegrees % 180 != 0)
        val baseW = if (rotated) originalH else originalW
        val baseH = if (rotated) originalW else originalH
        val cropW = (baseW * (state.crop.right - state.crop.left)).roundToInt().coerceAtLeast(1)
        val cropH = (baseH * (state.crop.bottom - state.crop.top)).roundToInt().coerceAtLeast(1)
        return cropW to cropH
    }

    /** Compute final pixel dimensions based on resize preset, scale percentage, or custom W/H */
    fun computeOutputDimensions(
        originalW: Int,
        originalH: Int,
        state: PhotoEditState,
        options: ExportOptions,
    ): Pair<Int, Int> {
        val (cropW, cropH) = computeBaseCroppedDimensions(originalW, originalH, state)
        return when (options.scale) {
            ExportScale.ORIGINAL -> {
                if (options.scalePercent in 10..99) {
                    val f = options.scalePercent / 100f
                    max(1, (cropW * f).roundToInt()) to max(1, (cropH * f).roundToInt())
                } else {
                    cropW to cropH
                }
            }
            ExportScale.CUSTOM -> {
                val cw = (options.customWidth ?: cropW).coerceIn(64, 6000)
                val ch = (options.customHeight ?: cropH).coerceIn(64, 6000)
                cw to ch
            }
            else -> {
                val cap = options.scale.maxDimension ?: return cropW to cropH
                val largest = max(cropW, cropH)
                if (largest <= cap) cropW to cropH
                else {
                    val ratio = cap.toFloat() / largest.toFloat()
                    max(1, (cropW * ratio).roundToInt()) to max(1, (cropH * ratio).roundToInt())
                }
            }
        }
    }

    private fun androidCompressFormat(format: ExportFormat): Bitmap.CompressFormat = when (format) {
        ExportFormat.JPEG -> Bitmap.CompressFormat.JPEG
        ExportFormat.PNG -> Bitmap.CompressFormat.PNG
        ExportFormat.WEBP -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }
    }

    /**
     * Resize the rendered bitmap to the requested target dimensions and compress it.
     * When [ExportOptions.activeTargetKb] is set, binary-searches quality (96 -> 14) and
     * progressively downscales dimensions if needed until the file fits under the target MB/KB.
     */
    fun resizeAndCompress(
        rendered: Bitmap,
        targetW: Int,
        targetH: Int,
        options: ExportOptions,
    ): CompressedResult {
        var working = if (rendered.width != targetW || rendered.height != targetH) {
            Bitmap.createScaledBitmap(rendered, max(1, targetW), max(1, targetH), true)
        } else {
            rendered
        }

        val targetKb = options.activeTargetKb
        val effectiveFormat = if (targetKb != null && options.format == ExportFormat.PNG) {
            ExportFormat.JPEG
        } else {
            options.format
        }
        val compressFormat = androidCompressFormat(effectiveFormat)

        if (targetKb == null || effectiveFormat == ExportFormat.PNG) {
            val out = ByteArrayOutputStream()
            val quality = options.quality.coerceIn(10, 100)
            working.compress(compressFormat, quality, out)
            val bytes = out.toByteArray()
            val finalW = working.width
            val finalH = working.height
            if (working !== rendered) working.recycle()
            return CompressedResult(
                bytes = bytes,
                width = finalW,
                height = finalH,
                qualityUsed = quality,
                formatUsed = effectiveFormat,
                downscaledToFit = false,
            )
        }

        val maxBytes = targetKb.toLong() * 1024L
        var downscaled = false
        var bestBytes = ByteArray(0)
        var bestQuality = options.quality.coerceIn(15, 96)

        repeat(6) {
            var low = 14
            var high = 96
            var foundUnder: ByteArray? = null
            var foundQuality = low

            val topOut = ByteArrayOutputStream()
            working.compress(compressFormat, high, topOut)
            val topBytes = topOut.toByteArray()
            if (topBytes.size <= maxBytes) {
                foundUnder = topBytes
                foundQuality = high
            } else {
                var smallestBytes = topBytes
                var smallestQuality = high
                while (low <= high) {
                    val mid = (low + high) / 2
                    val trialOut = ByteArrayOutputStream()
                    working.compress(compressFormat, mid, trialOut)
                    val trialBytes = trialOut.toByteArray()
                    if (trialBytes.size < smallestBytes.size) {
                        smallestBytes = trialBytes
                        smallestQuality = mid
                    }
                    if (trialBytes.size <= maxBytes) {
                        foundUnder = trialBytes
                        foundQuality = mid
                        low = mid + 1
                    } else {
                        high = mid - 1
                    }
                }
                if (foundUnder == null) {
                    bestBytes = smallestBytes
                    bestQuality = smallestQuality
                }
            }

            if (foundUnder != null) {
                val finalW = working.width
                val finalH = working.height
                if (working !== rendered) working.recycle()
                return CompressedResult(
                    bytes = foundUnder,
                    width = finalW,
                    height = finalH,
                    qualityUsed = foundQuality,
                    formatUsed = effectiveFormat,
                    downscaledToFit = downscaled,
                )
            }

            val nextW = max(180, (working.width * 0.80f).roundToInt())
            val nextH = max(180, (working.height * 0.80f).roundToInt())
            if (nextW == working.width && nextH == working.height) {
                val finalW = working.width
                val finalH = working.height
                if (working !== rendered) working.recycle()
                return CompressedResult(
                    bytes = bestBytes,
                    width = finalW,
                    height = finalH,
                    qualityUsed = bestQuality,
                    formatUsed = effectiveFormat,
                    downscaledToFit = downscaled,
                )
            }
            val nextBmp = Bitmap.createScaledBitmap(working, nextW, nextH, true)
            if (working !== rendered) working.recycle()
            working = nextBmp
            downscaled = true
        }

        val finalW = working.width
        val finalH = working.height
        if (working !== rendered) working.recycle()
        return CompressedResult(
            bytes = bestBytes,
            width = finalW,
            height = finalH,
            qualityUsed = bestQuality,
            formatUsed = effectiveFormat,
            downscaledToFit = downscaled,
        )
    }

    fun saveBytesToGallery(
        context: Context,
        result: CompressedResult,
        displayName: String,
    ): Result<Uri> {
        return runCatching {
            val safeName = displayName.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "luma_edit" }
            val filename = "${safeName}_${System.currentTimeMillis()}.${result.formatUsed.extension}"

            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, result.formatUsed.mimeType)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Luma")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Unable to create gallery entry")

            resolver.openOutputStream(uri)?.use { out ->
                out.write(result.bytes)
                out.flush()
            } ?: error("Unable to open output stream")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            uri
        }
    }

    fun createShareUriFromBytes(
        context: Context,
        result: CompressedResult,
    ): Result<Uri> {
        return runCatching {
            val dir = File(context.cacheDir, "shared").apply { if (!exists()) mkdirs() }
            val file = File(dir, "luma_share_${System.currentTimeMillis()}.${result.formatUsed.extension}")
            FileOutputStream(file).use { out ->
                out.write(result.bytes)
                out.flush()
            }
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        }
    }
}
