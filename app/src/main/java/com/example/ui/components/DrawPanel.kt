package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedText
import com.example.ui.theme.StudioBorder
import kotlin.math.roundToInt

private val BrushSwatches: List<Long> = listOf(
    0xFFF4F3EE, // Ivory white
    0xFF141418, // Ink black
    0xFFF5A623, // Amber
    0xFFEF6B6B, // Coral red
    0xFFFFD166, // Warm yellow
    0xFF59C99B, // Sage mint
    0xFF5BB2D8, // Sky teal
    0xFF9B7EDE, // Soft violet
)

@Composable
fun DrawPanel(
    brushColorArgb: Long,
    brushWidthFraction: Float,
    brushOpacity: Float,
    strokeCount: Int,
    onSelectColor: (Long) -> Unit,
    onWidthChange: (Float) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onUndoStroke: () -> Unit,
    onClearStrokes: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            PrecisionSlider(
                label = "Size",
                value = brushWidthFraction * 1000f,
                valueRange = 5f..55f,
                defaultValue = 16f,
                formatValue = { "${it.roundToInt()}pt" },
                onValueChange = { onWidthChange(it / 1000f) },
                modifier = Modifier.weight(1f),
                testTag = "brush_size_slider",
            )
            PrecisionSlider(
                label = "Opacity",
                value = brushOpacity * 100f,
                valueRange = 15f..100f,
                defaultValue = 100f,
                formatValue = { "${it.roundToInt()}%" },
                onValueChange = { onOpacityChange(it / 100f) },
                modifier = Modifier.weight(1f),
                testTag = "brush_opacity_slider",
            )
        }

        Spacer(Modifier.height(6.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(BrushSwatches, key = { it }) { hex ->
                    val selected = hex == brushColorArgb
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .border(
                                width = if (selected) 2.5.dp else 1.dp,
                                color = if (selected) AmberAccent else StudioBorder,
                                shape = CircleShape,
                            )
                            .padding(3.dp)
                            .clip(CircleShape)
                            .background(Color(hex))
                            .clickable { onSelectColor(hex) }
                            .testTag("brush_color_${hex.toString(16)}"),
                    )
                }
            }

            IconButton(
                onClick = onUndoStroke,
                enabled = strokeCount > 0,
                modifier = Modifier.testTag("undo_stroke_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = "Undo brush stroke",
                    tint = if (strokeCount > 0) IvoryText else MutedText.copy(alpha = 0.4f),
                    modifier = Modifier.size(20.dp),
                )
            }

            IconButton(
                onClick = onClearStrokes,
                enabled = strokeCount > 0,
                modifier = Modifier.testTag("clear_strokes_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Clear all brush strokes",
                    tint = if (strokeCount > 0) IvoryText else MutedText.copy(alpha = 0.4f),
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        Spacer(Modifier.height(2.dp))
        Text(
            text = if (strokeCount == 0) "Draw directly on the photo" else "$strokeCount stroke${if (strokeCount == 1) "" else "s"} added",
            style = MaterialTheme.typography.bodySmall,
            color = MutedText,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}
