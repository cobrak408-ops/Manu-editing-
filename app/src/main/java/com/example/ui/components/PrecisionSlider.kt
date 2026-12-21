package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.IvoryText
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MutedText
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Tactile darkroom ruler slider with tick marks, zero-center anchor, haptic detent,
 * and monospace numeric readout.
 */
@Composable
fun PrecisionSlider(
    label: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    defaultValue: Float = 0f,
    formatValue: (Float) -> String = { v ->
        val r = v.roundToInt()
        when {
            r > 0 && valueRange.start < 0f -> "+$r"
            else -> "$r"
        }
    },
    onDragStart: () -> Unit = {},
    onDragEnd: () -> Unit = {},
    onReset: (() -> Unit)? = null,
    testTag: String = "precision_slider",
) {
    val haptic = LocalHapticFeedback.current
    val currentValue by rememberUpdatedState(value)
    val currentOnChange by rememberUpdatedState(onValueChange)
    val currentOnStart by rememberUpdatedState(onDragStart)
    val currentOnEnd by rememberUpdatedState(onDragEnd)
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val defaultFraction = ((defaultValue - valueRange.start) / span).coerceIn(0f, 1f)
    val isModified = abs(value - defaultValue) > span * 0.004f

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isModified) IvoryText else MutedText,
                )
                if (onReset != null && isModified) {
                    Spacer(Modifier.width(6.dp))
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onReset)
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                            .testTag("${testTag}_reset"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = "Reset $label",
                            tint = AmberAccent,
                            modifier = Modifier
                                .height(15.dp)
                                .width(15.dp),
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (isModified) AmberContainer else StudioCard)
                    .padding(horizontal = 8.dp, vertical = 3.dp),
            ) {
                Text(
                    text = formatValue(value),
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isModified) AmberAccent else MutedText,
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(valueRange) {
                    detectTapGestures(
                        onDoubleTap = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            currentOnStart()
                            currentOnChange(defaultValue)
                            currentOnEnd()
                        },
                        onTap = { offset ->
                            val frac = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                            val next = valueRange.start + frac * span
                            currentOnStart()
                            currentOnChange(next)
                            currentOnEnd()
                        },
                    )
                }
                .pointerInput(valueRange) {
                    detectHorizontalDragGestures(
                        onDragStart = { currentOnStart() },
                        onDragEnd = { currentOnEnd() },
                        onDragCancel = { currentOnEnd() },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            val delta = (dragAmount / trackWidthPx) * span
                            val prev = currentValue
                            var next = (prev + delta).coerceIn(valueRange.start, valueRange.endInclusive)
                            // Gentle magnetic detent at default value (zero/baseline)
                            val crossedZero = (prev < defaultValue && next >= defaultValue) ||
                                (prev > defaultValue && next <= defaultValue)
                            if (crossedZero) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                next = defaultValue
                            }
                            currentOnChange(next)
                        },
                    )
                }
                .testTag(testTag),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp),
            ) {
                val w = size.width
                val h = size.height
                val midY = h / 2f
                val pad = 10.dp.toPx()
                val usableW = (w - pad * 2f).coerceAtLeast(1f)

                // Ruler ticks
                val tickCount = 24
                for (i in 0..tickCount) {
                    val tx = pad + (i.toFloat() / tickCount) * usableW
                    val isMajor = i % 6 == 0
                    val isCenter = abs((i.toFloat() / tickCount) - defaultFraction) < 0.025f
                    val tickH = when {
                        isCenter -> 16.dp.toPx()
                        isMajor -> 10.dp.toPx()
                        else -> 5.dp.toPx()
                    }
                    drawLine(
                        color = if (isCenter) IvoryText.copy(alpha = 0.7f) else StudioBorder,
                        start = Offset(tx, midY - tickH / 2f),
                        end = Offset(tx, midY + tickH / 2f),
                        strokeWidth = if (isCenter) 2.dp.toPx() else 1.2.dp.toPx(),
                    )
                }

                // Track background
                val trackH = 3.dp.toPx()
                drawRoundRect(
                    color = StudioBorder.copy(alpha = 0.9f),
                    topLeft = Offset(pad, midY - trackH / 2f),
                    size = Size(usableW, trackH),
                    cornerRadius = CornerRadius(trackH, trackH),
                )

                // Active segment from default anchor to current thumb
                val startX = pad + defaultFraction * usableW
                val thumbX = pad + fraction * usableW
                val segLeft = minOf(startX, thumbX)
                val segWidth = abs(thumbX - startX).coerceAtLeast(0f)
                if (segWidth > 1f) {
                    drawRoundRect(
                        color = AmberAccent,
                        topLeft = Offset(segLeft, midY - trackH / 2f),
                        size = Size(segWidth, trackH),
                        cornerRadius = CornerRadius(trackH, trackH),
                    )
                }

                // Subtle thumb halo + crisp amber thumb pill
                drawCircle(
                    color = AmberAccent.copy(alpha = 0.24f),
                    radius = 13.dp.toPx(),
                    center = Offset(thumbX, midY),
                )
                drawCircle(
                    color = IvoryText,
                    radius = 8.dp.toPx(),
                    center = Offset(thumbX, midY),
                )
                drawCircle(
                    color = AmberAccent,
                    radius = 5.dp.toPx(),
                    center = Offset(thumbX, midY),
                )
            }
        }
    }
}
