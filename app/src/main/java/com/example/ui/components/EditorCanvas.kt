package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.ImageProcessor
import com.example.model.DrawingStroke
import com.example.model.EditorTab
import com.example.model.FilterPreset
import com.example.model.FrameStyle
import com.example.model.PhotoEditState
import com.example.model.StrokePoint
import com.example.model.TextFontStyle
import com.example.model.TextOverlayItem
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.IvoryText
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.SpaceGroteskFamily
import java.util.UUID
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Interactive darkroom canvas supporting:
 * - Real-time GPU ColorMatrix filter + intensity + tone adjustments
 * - Vignette, organic film grain, soft blur glow
 * - Live editorial frames (Thin, Gallery, Polaroid, Cinema)
 * - Hold-to-compare and interactive split-screen Before/After slider
 * - Pinch-to-zoom & pan inspection
 * - Interactive Crop box with rule-of-thirds & draggable corners
 * - Smooth freehand Bezier brush drawing
 * - Draggable text overlays
 */
@Composable
fun EditorCanvas(
    bitmap: Bitmap,
    editState: PhotoEditState,
    customFilters: List<FilterPreset>,
    activeTab: EditorTab,
    isComparingHold: Boolean,
    isSplitCompare: Boolean,
    splitFraction: Float,
    brushColorArgb: Long,
    brushWidthFraction: Float,
    brushOpacity: Float,
    selectedTextId: String?,
    onSplitChange: (Float) -> Unit,
    onCropRectChange: (Float, Float, Float, Float) -> Unit,
    onAddStroke: (DrawingStroke) -> Unit,
    onSelectText: (String?) -> Unit,
    onMoveText: (String, Float, Float) -> Unit,
    onContinuousEditStart: () -> Unit,
    onContinuousEditEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val imageBitmap = remember(bitmap) { bitmap.asImageBitmap() }
    val density = LocalDensity.current

    // Zoom & pan state (enabled when inspecting photo outside Crop/Draw modes)
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val colorMatrixArray = remember(editState.filterId, editState.filterIntensity, editState.adjustments, customFilters) {
        ImageProcessor.buildCombinedColorMatrix(editState, customFilters)
    }
    val effectiveVig = remember(editState.filterId, editState.filterIntensity, editState.adjustments.vignette, customFilters) {
        ImageProcessor.effectiveVignette(editState, customFilters) / 100f
    }
    val effectiveGrain = remember(editState.filterId, editState.filterIntensity, editState.adjustments.grain, customFilters) {
        ImageProcessor.effectiveGrain(editState, customFilters) / 100f
    }

    // Active drawing stroke being captured
    val liveStrokePoints = remember { mutableStateListOf<StrokePoint>() }

    // Pre-generate static organic grain dots once so drawing is 60fps smooth
    val grainPoints = remember {
        val rng = Random(7)
        List(900) {
            Triple(rng.nextFloat(), rng.nextFloat(), if (rng.nextBoolean()) 1f else 0f)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .padding(14.dp),
        contentAlignment = Alignment.Center,
    ) {
        val rotated = (editState.crop.rotationDegrees % 180 != 0)
        val rawW = if (rotated) bitmap.height.toFloat() else bitmap.width.toFloat()
        val rawH = if (rotated) bitmap.width.toFloat() else bitmap.height.toFloat()

        // In non-crop mode show cropped ratio; in crop mode show full image so handles can adjust
        val cropFracW = if (activeTab == EditorTab.CROP) 1f else (editState.crop.right - editState.crop.left).coerceAtLeast(0.15f)
        val cropFracH = if (activeTab == EditorTab.CROP) 1f else (editState.crop.bottom - editState.crop.top).coerceAtLeast(0.15f)
        val visualRatio = (rawW * cropFracW) / (rawH * cropFracH)

        val availW = maxWidth
        val availH = maxHeight
        val frame = editState.frame
        val hasFrame = activeTab != EditorTab.CROP && frame.style != FrameStyle.NONE

        // Reserve subtle padding for matte borders if frame enabled
        val maxImgW = if (hasFrame && frame.style != FrameStyle.CINEMA) availW * 0.90f else availW
        val maxImgH = when {
            frame.style == FrameStyle.POLAROID && hasFrame -> availH * 0.80f
            hasFrame && frame.style != FrameStyle.CINEMA -> availH * 0.88f
            else -> availH
        }

        val (displayW, displayH) = if (maxImgW / maxImgH > visualRatio) {
            (maxImgH * visualRatio) to maxImgH
        } else {
            maxImgW to (maxImgW / visualRatio)
        }

        val displayWPx = with(density) { displayW.toPx() }.coerceAtLeast(1f)
        val displayHPx = with(density) { displayH.toPx() }.coerceAtLeast(1f)
        val minDisplayPx = min(displayWPx, displayHPx)
        val cornerDp = if (hasFrame && frame.style != FrameStyle.CINEMA) {
            with(density) { (frame.cornerRadiusFraction * minDisplayPx).toDp() }
        } else 0.dp

        val padSide = when {
            !hasFrame -> 0.dp
            frame.style == FrameStyle.THIN -> 8.dp
            frame.style == FrameStyle.GALLERY -> 22.dp
            frame.style == FrameStyle.POLAROID -> 14.dp
            else -> 0.dp
        }
        val padBottom = if (hasFrame && frame.style == FrameStyle.POLAROID) 48.dp else padSide
        val padTop = padSide
        val matteColor = if (frame.style == FrameStyle.CINEMA) Color(0xFF0A0A0C) else Color(frame.colorArgb)

        val interactiveZoomModifier = if (activeTab != EditorTab.CROP && activeTab != EditorTab.DRAW && !isSplitCompare) {
            Modifier
                .pointerInput(Unit) {
                    detectTapGestures(
                        onDoubleTap = {
                            zoomScale = 1f
                            panOffset = Offset.Zero
                        },
                        onTap = {
                            if (activeTab == EditorTab.TEXT) onSelectText(null)
                        },
                    )
                }
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextZoom = (zoomScale * zoom).coerceIn(1f, 3.5f)
                        zoomScale = nextZoom
                        panOffset = if (nextZoom > 1.02f) {
                            Offset(
                                x = (panOffset.x + pan.x).coerceIn(-displayWPx * 0.6f, displayWPx * 0.6f),
                                y = (panOffset.y + pan.y).coerceIn(-displayHPx * 0.6f, displayHPx * 0.6f),
                            )
                        } else {
                            Offset.Zero
                        }
                    }
                }
        } else Modifier

        Box(
            modifier = Modifier
                .graphicsLayer {
                    scaleX = if (activeTab == EditorTab.CROP) 1f else zoomScale
                    scaleY = if (activeTab == EditorTab.CROP) 1f else zoomScale
                    translationX = if (activeTab == EditorTab.CROP) 0f else panOffset.x
                    translationY = if (activeTab == EditorTab.CROP) 0f else panOffset.y
                }
                .then(interactiveZoomModifier)
                .background(if (hasFrame) matteColor else Color.Transparent, RoundedCornerShape(4.dp))
                .padding(start = padSide, end = padSide, top = padTop, bottom = padBottom),
        ) {
            Box(
                modifier = Modifier
                    .width(displayW)
                    .height(displayH)
                    .clip(RoundedCornerShape(cornerDp))
                    .clipToBounds(),
            ) {
                val blurDp = if (isComparingHold) 0.dp else (editState.adjustments.blur / 100f * 14f).dp

                val straightenZoom = remember(editState.crop.straightenDegrees, rawW, rawH) {
                    val rad = Math.toRadians(abs(editState.crop.straightenDegrees).toDouble())
                    if (abs(editState.crop.straightenDegrees) < 0.1f) 1f
                    else (Math.cos(rad) + Math.sin(rad) * max(rawW / rawH, rawH / rawW)).toFloat()
                }

                // Shared image layer renderer (original vs edited)
                @Composable
                fun PhotoLayer(applyEdits: Boolean, modifier: Modifier = Modifier) {
                    val crop = editState.crop
                    val shiftX = if (activeTab == EditorTab.CROP) 0f else (0.5f - (crop.left + crop.right) / 2f)
                    val shiftY = if (activeTab == EditorTab.CROP) 0f else (0.5f - (crop.top + crop.bottom) / 2f)
                    val cropZoomX = if (activeTab == EditorTab.CROP) 1f else 1f / cropFracW
                    val cropZoomY = if (activeTab == EditorTab.CROP) 1f else 1f / cropFracH
                    val cropScale = max(cropZoomX, cropZoomY)

                    Box(modifier = modifier.fillMaxSize()) {
                        Image(
                            bitmap = imageBitmap,
                            contentDescription = if (applyEdits) "Edited photo preview" else "Original photo",
                            contentScale = ContentScale.Fit,
                            colorFilter = if (applyEdits) ColorFilter.colorMatrix(ColorMatrix(colorMatrixArray)) else null,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    rotationZ = crop.rotationDegrees.toFloat() + crop.straightenDegrees
                                    scaleX = (if (crop.flipHorizontal) -1f else 1f) * straightenZoom * cropScale
                                    scaleY = (if (crop.flipVertical) -1f else 1f) * straightenZoom * cropScale
                                    translationX = shiftX * displayWPx * cropScale
                                    translationY = shiftY * displayHPx * cropScale
                                }
                                .then(if (applyEdits && blurDp > 0.2.dp) Modifier.blur(blurDp) else Modifier),
                        )

                        if (applyEdits && effectiveVig > 0.01f) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val radius = max(size.width, size.height) * 0.72f
                                drawRect(
                                    brush = Brush.radialGradient(
                                        0f to Color.Transparent,
                                        0.45f to Color.Transparent,
                                        1f to Color.Black.copy(alpha = (effectiveVig * 0.78f).coerceIn(0f, 0.85f)),
                                        center = Offset(size.width / 2f, size.height / 2f),
                                        radius = radius,
                                    )
                                )
                            }
                        }

                        if (applyEdits && effectiveGrain > 0.01f) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val alpha = (effectiveGrain * 0.22f).coerceIn(0f, 0.28f)
                                grainPoints.forEach { (nx, ny, bright) ->
                                    drawCircle(
                                        color = if (bright > 0.5f) Color.White.copy(alpha = alpha) else Color.Black.copy(alpha = alpha),
                                        radius = 1.4f,
                                        center = Offset(nx * size.width, ny * size.height),
                                    )
                                }
                            }
                        }
                    }
                }

                // Base photo (edited, or original while holding compare)
                if (isSplitCompare && !isComparingHold) {
                    PhotoLayer(applyEdits = false)
                    val clipShape = remember(splitFraction) {
                        GenericShape { size, _ ->
                            addRect(Rect(size.width * splitFraction, 0f, size.width, size.height))
                        }
                    }
                    PhotoLayer(
                        applyEdits = true,
                        modifier = Modifier.clip(clipShape),
                    )
                } else {
                    PhotoLayer(applyEdits = !isComparingHold)
                }

                // Drawing strokes layer
                if (!isComparingHold) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (activeTab == EditorTab.DRAW) {
                                    Modifier.pointerInput(brushColorArgb, brushWidthFraction, brushOpacity) {
                                        detectDragGestures(
                                            onDragStart = { start ->
                                                liveStrokePoints.clear()
                                                liveStrokePoints.add(
                                                    StrokePoint(
                                                        (start.x / size.width).coerceIn(0f, 1f),
                                                        (start.y / size.height).coerceIn(0f, 1f),
                                                    )
                                                )
                                            },
                                            onDrag = { change, _ ->
                                                change.consume()
                                                liveStrokePoints.add(
                                                    StrokePoint(
                                                        (change.position.x / size.width).coerceIn(0f, 1f),
                                                        (change.position.y / size.height).coerceIn(0f, 1f),
                                                    )
                                                )
                                            },
                                            onDragEnd = {
                                                if (liveStrokePoints.isNotEmpty()) {
                                                    onAddStroke(
                                                        DrawingStroke(
                                                            id = UUID.randomUUID().toString(),
                                                            points = liveStrokePoints.toList(),
                                                            colorArgb = brushColorArgb,
                                                            widthFraction = brushWidthFraction,
                                                            opacity = brushOpacity,
                                                        )
                                                    )
                                                }
                                                liveStrokePoints.clear()
                                            },
                                            onDragCancel = { liveStrokePoints.clear() },
                                        )
                                    }
                                } else Modifier
                            ),
                    ) {
                        val minDim = min(size.width, size.height)
                        fun drawStroke(points: List<StrokePoint>, colorLong: Long, widthFrac: Float, opacity: Float) {
                            if (points.isEmpty()) return
                            val strokeColor = Color(colorLong).copy(alpha = opacity)
                            val strokeWidth = (widthFrac * minDim).coerceAtLeast(3f)
                            if (points.size == 1) {
                                drawCircle(strokeColor, strokeWidth / 2f, Offset(points[0].x * size.width, points[0].y * size.height))
                            } else {
                                val path = Path().apply {
                                    moveTo(points[0].x * size.width, points[0].y * size.height)
                                    for (i in 1 until points.size) {
                                        val prev = points[i - 1]
                                        val curr = points[i]
                                        quadraticTo(
                                            prev.x * size.width,
                                            prev.y * size.height,
                                            (prev.x + curr.x) * 0.5f * size.width,
                                            (prev.y + curr.y) * 0.5f * size.height,
                                        )
                                    }
                                    lineTo(points.last().x * size.width, points.last().y * size.height)
                                }
                                drawPath(
                                    path = path,
                                    color = strokeColor,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round),
                                )
                            }
                        }

                        editState.strokes.forEach { s ->
                            drawStroke(s.points, s.colorArgb, s.widthFraction, s.opacity)
                        }
                        if (liveStrokePoints.isNotEmpty()) {
                            drawStroke(liveStrokePoints, brushColorArgb, brushWidthFraction, brushOpacity)
                        }
                    }

                    // Draggable text overlays
                    editState.textItems.forEach { item ->
                        DraggableTextOverlay(
                            item = item,
                            containerWidthPx = displayWPx,
                            containerHeightPx = displayHPx,
                            isSelected = activeTab == EditorTab.TEXT && item.id == selectedTextId,
                            interactive = activeTab == EditorTab.TEXT,
                            onSelect = { onSelectText(item.id) },
                            onMove = { nx, ny -> onMoveText(item.id, nx, ny) },
                            onDragStart = onContinuousEditStart,
                            onDragEnd = onContinuousEditEnd,
                        )
                    }
                }

                // Cinema letterbox bars
                if (hasFrame && frame.style == FrameStyle.CINEMA) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .fillMaxWidth()
                            .fillMaxHeight(0.105f)
                            .background(Color(0xFF0A0A0C)),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .fillMaxHeight(0.105f)
                            .background(Color(0xFF0A0A0C)),
                    )
                }

                // Before / After Split Divider Handle
                if (isSplitCompare && !isComparingHold) {
                    val handleOffsetX = with(density) { (displayWPx * splitFraction).toDp() }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(displayWPx) {
                                detectHorizontalDragGestures { change, dragAmount ->
                                    change.consume()
                                    onSplitChange(splitFraction + dragAmount / displayWPx)
                                }
                            },
                    ) {
                        Box(
                            modifier = Modifier
                                .offset(x = handleOffsetX - 1.dp)
                                .width(2.dp)
                                .fillMaxHeight()
                                .background(AmberAccent),
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .offset(x = handleOffsetX - 18.dp)
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(AmberAccent)
                                .border(2.dp, IvoryText, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Code,
                                contentDescription = "Drag to compare original and edited",
                                tint = ObsidianBg,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        // Labels
                        Text(
                            text = "BEFORE",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            color = IvoryText,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(ObsidianBg.copy(alpha = 0.65f))
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                        )
                        Text(
                            text = "AFTER",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            color = AmberAccent,
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(ObsidianBg.copy(alpha = 0.65f))
                                .padding(horizontal = 6.dp, vertical = 3.dp),
                        )
                    }
                }

                // Original badge while holding Compare
                if (isComparingHold) {
                    Text(
                        text = "ORIGINAL",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = IvoryText,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(12.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(ObsidianBg.copy(alpha = 0.78f))
                            .border(1.dp, IvoryText.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }

                // Interactive Crop Box Overlay
                if (activeTab == EditorTab.CROP) {
                    InteractiveCropOverlay(
                        cropLeft = editState.crop.left,
                        cropTop = editState.crop.top,
                        cropRight = editState.crop.right,
                        cropBottom = editState.crop.bottom,
                        onCropChange = onCropRectChange,
                        onDragStart = onContinuousEditStart,
                        onDragEnd = onContinuousEditEnd,
                    )
                }
            }

            // Polaroid caption rendered in bottom matte margin
            if (hasFrame && frame.style == FrameStyle.POLAROID && frame.caption.isNotBlank()) {
                val isLightMatte = (Color(frame.colorArgb).red * 0.299f + Color(frame.colorArgb).green * 0.587f + Color(frame.colorArgb).blue * 0.114f) > 0.55f
                Text(
                    text = frame.caption,
                    fontFamily = FontFamily.Serif,
                    fontStyle = FontStyle.Italic,
                    fontSize = 14.sp,
                    color = if (isLightMatte) Color(0xFF232120) else IvoryText,
                    maxLines = 1,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .offset(y = 32.dp),
                )
            }
        }
    }
}

@Composable
private fun DraggableTextOverlay(
    item: TextOverlayItem,
    containerWidthPx: Float,
    containerHeightPx: Float,
    isSelected: Boolean,
    interactive: Boolean,
    onSelect: () -> Unit,
    onMove: (Float, Float) -> Unit,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
) {
    val currentX by rememberUpdatedState(item.xFraction)
    val currentY by rememberUpdatedState(item.yFraction)
    val minDim = min(containerWidthPx, containerHeightPx)
    val fontSizeSp = (minDim * 0.025f * item.scale).coerceIn(12f, 44f).sp
    val fontFamily = when (item.fontStyle) {
        TextFontStyle.DISPLAY -> SpaceGroteskFamily
        TextFontStyle.CLEAN -> PlusJakartaSansFamily
        TextFontStyle.MONO -> JetBrainsMonoFamily
        TextFontStyle.SERIF -> FontFamily.Serif
    }
    val textColor = Color(item.colorArgb)
    val isLight = (textColor.red * 0.299f + textColor.green * 0.587f + textColor.blue * 0.114f) > 0.58f

    val density = LocalDensity.current
    var measuredWidthPx by remember { mutableFloatStateOf(with(density) { 160.dp.toPx() }) }
    var measuredHeightPx by remember { mutableFloatStateOf(with(density) { 44.dp.toPx() }) }

    Box(
        modifier = Modifier
            .offset {
                IntOffset(
                    x = (item.xFraction * containerWidthPx - measuredWidthPx / 2f).roundToInt(),
                    y = (item.yFraction * containerHeightPx - measuredHeightPx / 2f).roundToInt(),
                )
            }
            .graphicsLayer { rotationZ = item.rotationDegrees }
            .then(
                if (interactive) {
                    Modifier
                        .pointerInput(item.id) {
                            detectTapGestures { onSelect() }
                        }
                        .pointerInput(item.id, containerWidthPx, containerHeightPx) {
                            detectDragGestures(
                                onDragStart = {
                                    onSelect()
                                    onDragStart()
                                },
                                onDragEnd = { onDragEnd() },
                                onDragCancel = { onDragEnd() },
                                onDrag = { change, drag ->
                                    change.consume()
                                    onMove(
                                        currentX + drag.x / containerWidthPx,
                                        currentY + drag.y / containerHeightPx,
                                    )
                                },
                            )
                        }
                } else Modifier
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .then(
                    if (isSelected) {
                        Modifier.border(1.5.dp, AmberAccent, RoundedCornerShape(8.dp))
                    } else Modifier
                )
                .then(
                    if (item.hasPillBackground) {
                        Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isLight) Color(0xD8101014) else Color(0xE8F8F6F0))
                    } else Modifier
                )
                .padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Text(
                text = item.text,
                fontFamily = fontFamily,
                fontStyle = if (item.fontStyle == TextFontStyle.SERIF) FontStyle.Italic else FontStyle.Normal,
                fontWeight = if (item.fontStyle == TextFontStyle.CLEAN) FontWeight.Normal else FontWeight.Bold,
                fontSize = fontSizeSp,
                color = textColor,
                textAlign = TextAlign.Center,
                onTextLayout = { result ->
                    measuredWidthPx = result.size.width.toFloat() + with(density) { 20.dp.toPx() }
                    measuredHeightPx = result.size.height.toFloat() + with(density) { 10.dp.toPx() }
                },
            )
        }
    }
}

@Composable
private fun InteractiveCropOverlay(
    cropLeft: Float,
    cropTop: Float,
    cropRight: Float,
    cropBottom: Float,
    onCropChange: (Float, Float, Float, Float) -> Unit,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
) {
    val curL by rememberUpdatedState(cropLeft)
    val curT by rememberUpdatedState(cropTop)
    val curR by rememberUpdatedState(cropRight)
    val curB by rememberUpdatedState(cropBottom)
    var activeHandle by remember { mutableStateOf<String?>(null) }

    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { offset ->
                        val nx = offset.x / size.width
                        val ny = offset.y / size.height
                        val threshold = 0.14f
                        activeHandle = when {
                            abs(nx - curL) < threshold && abs(ny - curT) < threshold -> "tl"
                            abs(nx - curR) < threshold && abs(ny - curT) < threshold -> "tr"
                            abs(nx - curL) < threshold && abs(ny - curB) < threshold -> "bl"
                            abs(nx - curR) < threshold && abs(ny - curB) < threshold -> "br"
                            nx in curL..curR && ny in curT..curB -> "move"
                            else -> null
                        }
                        if (activeHandle != null) onDragStart()
                    },
                    onDragEnd = {
                        activeHandle = null
                        onDragEnd()
                    },
                    onDragCancel = {
                        activeHandle = null
                        onDragEnd()
                    },
                    onDrag = { change, drag ->
                        val handle = activeHandle ?: return@detectDragGestures
                        change.consume()
                        val dx = drag.x / size.width
                        val dy = drag.y / size.height
                        when (handle) {
                            "tl" -> onCropChange(curL + dx, curT + dy, curR, curB)
                            "tr" -> onCropChange(curL, curT + dy, curR + dx, curB)
                            "bl" -> onCropChange(curL + dx, curT, curR, curB + dy)
                            "br" -> onCropChange(curL, curT, curR + dx, curB + dy)
                            "move" -> {
                                val w = curR - curL
                                val h = curB - curT
                                val nextL = (curL + dx).coerceIn(0f, 1f - w)
                                val nextT = (curT + dy).coerceIn(0f, 1f - h)
                                onCropChange(nextL, nextT, nextL + w, nextT + h)
                            }
                        }
                    },
                )
            },
    ) {
        val w = size.width
        val h = size.height
        val l = cropLeft * w
        val t = cropTop * h
        val r = cropRight * w
        val b = cropBottom * h
        val scrim = Color.Black.copy(alpha = 0.56f)

        // Outside darkened scrim
        drawRect(scrim, Offset(0f, 0f), Size(w, t))
        drawRect(scrim, Offset(0f, b), Size(w, h - b))
        drawRect(scrim, Offset(0f, t), Size(l, b - t))
        drawRect(scrim, Offset(r, t), Size(w - r, b - t))

        // Crop border
        drawRect(
            color = IvoryText,
            topLeft = Offset(l, t),
            size = Size(r - l, b - t),
            style = Stroke(width = 2.dp.toPx()),
        )

        // Rule of thirds grid
        val dash = PathEffect.dashPathEffect(floatArrayOf(8f, 8f), 0f)
        for (i in 1..2) {
            val gx = l + (r - l) * (i / 3f)
            val gy = t + (b - t) * (i / 3f)
            drawLine(IvoryText.copy(alpha = 0.45f), Offset(gx, t), Offset(gx, b), strokeWidth = 1.dp.toPx(), pathEffect = dash)
            drawLine(IvoryText.copy(alpha = 0.45f), Offset(l, gy), Offset(r, gy), strokeWidth = 1.dp.toPx(), pathEffect = dash)
        }

        // Bold amber corner brackets
        val arm = 20.dp.toPx()
        val stroke = 4.dp.toPx()
        val corners = listOf(
            listOf(Offset(l, t + arm), Offset(l, t), Offset(l + arm, t)),
            listOf(Offset(r - arm, t), Offset(r, t), Offset(r, t + arm)),
            listOf(Offset(l, b - arm), Offset(l, b), Offset(l + arm, b)),
            listOf(Offset(r - arm, b), Offset(r, b), Offset(r, b - arm)),
        )
        corners.forEach { pts ->
            drawLine(AmberAccent, pts[0], pts[1], strokeWidth = stroke, cap = StrokeCap.Round)
            drawLine(AmberAccent, pts[1], pts[2], strokeWidth = stroke, cap = StrokeCap.Round)
        }
    }
}
