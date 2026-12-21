package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Contrast
import androidx.compose.material.icons.rounded.Exposure
import androidx.compose.material.icons.rounded.FilterTiltShift
import androidx.compose.material.icons.rounded.Gradient
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.InvertColors
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Tonality
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AdjustmentParam
import com.example.model.Adjustments
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedText
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import kotlin.math.abs

@Composable
fun AdjustPanel(
    adjustments: Adjustments,
    activeParam: AdjustmentParam,
    onSelectParam: (AdjustmentParam) -> Unit,
    onValueChange: (AdjustmentParam, Float) -> Unit,
    onResetParam: (AdjustmentParam) -> Unit,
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
                label = activeParam.label,
                value = adjustments.get(activeParam),
                valueRange = activeParam.min..activeParam.max,
                defaultValue = activeParam.defaultValue,
                onValueChange = { onValueChange(activeParam, it) },
                onDragStart = onDragStart,
                onDragEnd = onDragEnd,
                onReset = { onResetParam(activeParam) },
                testTag = "adjust_slider_${activeParam.name.lowercase()}",
            )
        }

        Spacer(Modifier.height(10.dp))

        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(AdjustmentParam.entries, key = { it.name }) { param ->
                val isSelected = param == activeParam
                val isModified = abs(adjustments.get(param) - param.defaultValue) > 0.5f
                Column(
                    modifier = Modifier
                        .width(68.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) AmberContainer else StudioCard.copy(alpha = 0.72f))
                        .border(
                            width = 1.dp,
                            color = if (isSelected) AmberAccent else StudioBorder.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(14.dp),
                        )
                        .clickable { onSelectParam(param) }
                        .padding(vertical = 10.dp, horizontal = 4.dp)
                        .testTag("adjust_param_${param.name.lowercase()}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box {
                        Icon(
                            imageVector = paramIcon(param),
                            contentDescription = param.label,
                            tint = if (isSelected) AmberAccent else IvoryText.copy(alpha = 0.85f),
                            modifier = Modifier.size(21.dp),
                        )
                        if (isModified) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(AmberAccent),
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = param.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) AmberAccent else MutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

private fun paramIcon(param: AdjustmentParam): ImageVector = when (param) {
    AdjustmentParam.EXPOSURE -> Icons.Rounded.Exposure
    AdjustmentParam.BRIGHTNESS -> Icons.Rounded.Brightness6
    AdjustmentParam.CONTRAST -> Icons.Rounded.Contrast
    AdjustmentParam.SATURATION -> Icons.Rounded.Palette
    AdjustmentParam.VIBRANCE -> Icons.Rounded.InvertColors
    AdjustmentParam.WARMTH -> Icons.Rounded.WbSunny
    AdjustmentParam.TINT -> Icons.Rounded.WbTwilight
    AdjustmentParam.HIGHLIGHTS -> Icons.Rounded.Tonality
    AdjustmentParam.SHADOWS -> Icons.Rounded.Gradient
    AdjustmentParam.FADE -> Icons.Rounded.FilterTiltShift
    AdjustmentParam.VIGNETTE -> Icons.Rounded.FilterTiltShift
    AdjustmentParam.GRAIN -> Icons.Rounded.Grain
    AdjustmentParam.BLUR -> Icons.Rounded.BlurOn
}
