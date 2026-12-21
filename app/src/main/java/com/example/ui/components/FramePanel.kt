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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.FrameState
import com.example.model.FrameStyle
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedText
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import kotlin.math.roundToInt

private val MatteSwatches: List<Long> = listOf(
    0xFFF7F5EE, // Warm gallery white
    0xFFFFFFFF, // Pure white
    0xFFEDE6DA, // Warm parchment
    0xFF1A1A20, // Charcoal matte
    0xFF0A0A0D, // Obsidian black
    0xFFD9C5AC, // Sand
    0xFF28333D, // Slate blue
)

@Composable
fun FramePanel(
    frame: FrameState,
    onSelectStyle: (FrameStyle) -> Unit,
    onSelectColor: (Long) -> Unit,
    onCornerRadiusChange: (Float) -> Unit,
    onCaptionChange: (String) -> Unit,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
    ) {
        if (frame.style != FrameStyle.NONE && frame.style != FrameStyle.CINEMA) {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                PrecisionSlider(
                    label = "Corner Softness",
                    value = frame.cornerRadiusFraction * 100f,
                    valueRange = 0f..14f,
                    defaultValue = 0f,
                    formatValue = { "${it.roundToInt()}" },
                    onValueChange = { onCornerRadiusChange(it / 100f) },
                    onDragStart = onDragStart,
                    onDragEnd = onDragEnd,
                    testTag = "frame_radius_slider",
                )
            }
            Spacer(Modifier.height(6.dp))
        }

        // Frame style selector
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(FrameStyle.entries, key = { it.name }) { style ->
                val selected = style == frame.style
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) AmberContainer else StudioCard)
                        .border(
                            width = 1.dp,
                            color = if (selected) AmberAccent else StudioBorder,
                            shape = RoundedCornerShape(12.dp),
                        )
                        .clickable { onSelectStyle(style) }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .testTag("frame_style_${style.name.lowercase()}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = style.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) AmberAccent else IvoryText,
                    )
                }
            }
        }

        if (frame.style != FrameStyle.NONE && frame.style != FrameStyle.CINEMA) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Matte",
                    style = MaterialTheme.typography.labelMedium,
                    color = MutedText,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(MatteSwatches, key = { it }) { hex ->
                        val selected = hex == frame.colorArgb
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(30.dp)
                                .clip(CircleShape)
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) AmberAccent else StudioBorder,
                                    shape = CircleShape,
                                )
                                .padding(3.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .clickable { onSelectColor(hex) },
                        )
                    }
                }
            }
        }

        if (frame.style == FrameStyle.POLAROID) {
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = frame.caption,
                onValueChange = onCaptionChange,
                placeholder = { Text("Polaroid caption (optional)", color = MutedText) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AmberAccent,
                    unfocusedBorderColor = StudioBorder,
                    focusedTextColor = IvoryText,
                    unfocusedTextColor = IvoryText,
                    cursorColor = AmberAccent,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("polaroid_caption_input"),
            )
        }
    }
}
