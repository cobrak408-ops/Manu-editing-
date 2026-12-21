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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.CropAspect
import com.example.model.CropState
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedText
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import kotlin.math.roundToInt

@Composable
fun CropPanel(
    crop: CropState,
    onSelectAspect: (CropAspect) -> Unit,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit,
    onFlipHorizontal: () -> Unit,
    onFlipVertical: () -> Unit,
    onStraightenChange: (Float) -> Unit,
    onResetCrop: () -> Unit,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
    ) {
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            PrecisionSlider(
                label = "Straighten",
                value = crop.straightenDegrees,
                valueRange = -45f..45f,
                defaultValue = 0f,
                formatValue = { "${it.roundToInt()}°" },
                onValueChange = onStraightenChange,
                onDragStart = onDragStart,
                onDragEnd = onDragEnd,
                onReset = {
                    onDragStart()
                    onStraightenChange(0f)
                    onDragEnd()
                },
                testTag = "straighten_slider",
            )
        }

        Spacer(Modifier.height(6.dp))

        // Aspect ratios
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(CropAspect.entries, key = { it.name }) { aspect ->
                val selected = crop.aspect == aspect
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (selected) AmberContainer else StudioCard)
                        .border(
                            width = 1.dp,
                            color = if (selected) AmberAccent else StudioBorder,
                            shape = RoundedCornerShape(10.dp),
                        )
                        .clickable { onSelectAspect(aspect) }
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                        .testTag("aspect_${aspect.name.lowercase()}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = aspect.label,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) AmberAccent else IvoryText,
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Transform action row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TransformActionButton(
                label = "Rotate L",
                icon = Icons.AutoMirrored.Rounded.RotateLeft,
                onClick = onRotateLeft,
                modifier = Modifier.weight(1f),
                testTag = "rotate_left_button",
            )
            TransformActionButton(
                label = "Rotate R",
                icon = Icons.AutoMirrored.Rounded.RotateRight,
                onClick = onRotateRight,
                modifier = Modifier.weight(1f),
                testTag = "rotate_right_button",
            )
            TransformActionButton(
                label = "Flip H",
                icon = Icons.Rounded.Flip,
                active = crop.flipHorizontal,
                onClick = onFlipHorizontal,
                modifier = Modifier.weight(1f),
                testTag = "flip_h_button",
            )
            TransformActionButton(
                label = "Flip V",
                icon = Icons.Rounded.Flip,
                iconRotation = 90f,
                active = crop.flipVertical,
                onClick = onFlipVertical,
                modifier = Modifier.weight(1f),
                testTag = "flip_v_button",
            )
            TransformActionButton(
                label = "Reset",
                icon = Icons.Rounded.RestartAlt,
                onClick = onResetCrop,
                modifier = Modifier.weight(1f),
                testTag = "reset_crop_button",
            )
        }
    }
}

@Composable
private fun TransformActionButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    iconRotation: Float = 0f,
    testTag: String,
) {
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) AmberContainer else StudioCard)
            .border(
                width = 1.dp,
                color = if (active) AmberAccent else StudioBorder.copy(alpha = 0.7f),
                shape = RoundedCornerShape(12.dp),
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) AmberAccent else IvoryText,
            modifier = Modifier
                .size(18.dp)
                .rotate(iconRotation),
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (active) AmberAccent else MutedText,
        )
    }
}
