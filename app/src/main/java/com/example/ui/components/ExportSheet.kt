package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.LinkOff
import androidx.compose.material.icons.rounded.PhotoSizeSelectLarge
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.ImageProcessor
import com.example.model.ExportFormat
import com.example.model.ExportOptions
import com.example.model.ExportScale
import com.example.model.PhotoEditState
import com.example.model.TargetSizePreset
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.IvoryText
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MutedText
import com.example.ui.theme.OnAmber
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageSuccess
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioElevated
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExportSheet(
    options: ExportOptions,
    editState: PhotoEditState,
    originalWidth: Int,
    originalHeight: Int,
    originalEstimatedBytes: Long,
    estimatedBytes: Long,
    estimatedWidth: Int,
    estimatedHeight: Int,
    estimatedQualityUsed: Int,
    estimatedDownscaledToFit: Boolean,
    isEstimatingSize: Boolean,
    activeFilterName: String,
    isExporting: Boolean,
    onOptionsChange: (ExportOptions) -> Unit,
    onSaveToGallery: () -> Unit,
    onShare: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val (baseW, baseH) = remember(originalWidth, originalHeight, editState.crop) {
        ImageProcessor.computeBaseCroppedDimensions(
            originalWidth.coerceAtLeast(1),
            originalHeight.coerceAtLeast(1),
            editState,
        )
    }
    val aspectRatio = remember(baseW, baseH) { baseW.toFloat() / max(1, baseH).toFloat() }

    val displayW = if (estimatedWidth > 0) estimatedWidth else ImageProcessor.computeOutputDimensions(
        originalWidth.coerceAtLeast(1),
        originalHeight.coerceAtLeast(1),
        editState,
        options,
    ).first
    val displayH = if (estimatedHeight > 0) estimatedHeight else ImageProcessor.computeOutputDimensions(
        originalWidth.coerceAtLeast(1),
        originalHeight.coerceAtLeast(1),
        editState,
        options,
    ).second

    var widthText by remember { mutableStateOf((options.customWidth ?: baseW).toString()) }
    var heightText by remember { mutableStateOf((options.customHeight ?: baseH).toString()) }

    LaunchedEffect(options.scale, baseW, baseH) {
        if (options.scale == ExportScale.CUSTOM) {
            widthText = (options.customWidth ?: baseW).toString()
            heightText = (options.customHeight ?: baseH).toString()
        }
    }

    val savingsPct = remember(originalEstimatedBytes, estimatedBytes) {
        if (originalEstimatedBytes > 0L && estimatedBytes in 1 until originalEstimatedBytes) {
            (((originalEstimatedBytes - estimatedBytes).toDouble() / originalEstimatedBytes.toDouble()) * 100.0).roundToInt()
        } else 0
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = StudioElevated,
        contentColor = IvoryText,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "Resize & Export",
                        style = MaterialTheme.typography.headlineSmall,
                        color = IvoryText,
                    )
                    Text(
                        text = "Look: $activeFilterName",
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedText,
                    )
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(StudioCard)
                        .border(1.dp, StudioBorder, RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Text(
                        text = "$displayW × $displayH px",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.labelMedium,
                        color = AmberAccent,
                    )
                }
            }

            // Live Size Before -> After Comparison Card
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(StudioCard)
                    .border(1.dp, StudioBorder, RoundedCornerShape(14.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text("ORIGINAL", fontFamily = JetBrainsMonoFamily, fontSize = 9.sp, color = MutedText)
                    Text(
                        text = if (originalEstimatedBytes > 0L) ImageProcessor.formatBytes(originalEstimatedBytes) else "—",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = IvoryText.copy(alpha = 0.85f),
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                    contentDescription = null,
                    tint = AmberAccent,
                    modifier = Modifier.size(18.dp),
                )

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("OUTPUT SIZE", fontFamily = JetBrainsMonoFamily, fontSize = 9.sp, color = MutedText)
                    if (isEstimatingSize) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CircularProgressIndicator(
                                color = AmberAccent,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(13.dp),
                            )
                            Text(
                                text = "Calculating…",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 12.sp,
                                color = AmberAccent,
                            )
                        }
                    } else {
                        Text(
                            text = if (estimatedBytes > 0L) ImageProcessor.formatBytes(estimatedBytes) else "—",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (savingsPct > 0) SageSuccess else AmberAccent,
                        )
                    }
                }

                if (savingsPct > 0 && !isEstimatingSize) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(SageContainer)
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = "-$savingsPct%",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = SageSuccess,
                        )
                    }
                } else {
                    Spacer(Modifier.width(42.dp))
                }
            }

            // SECTION 1: IMAGE RESIZE
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoSizeSelectLarge,
                        contentDescription = null,
                        tint = AmberAccent,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Resize Image",
                        style = MaterialTheme.typography.titleSmall,
                        color = IvoryText,
                    )
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    items(ExportScale.entries, key = { it.name }) { scale ->
                        val selected = options.scale == scale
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
                                .clickable {
                                    val next = if (scale == ExportScale.CUSTOM) {
                                        options.copy(
                                            scale = scale,
                                            customWidth = options.customWidth ?: baseW,
                                            customHeight = options.customHeight ?: baseH,
                                        )
                                    } else {
                                        options.copy(scale = scale)
                                    }
                                    onOptionsChange(next)
                                }
                                .padding(horizontal = 13.dp, vertical = 9.dp)
                                .testTag("export_scale_${scale.name.lowercase()}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = scale.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontSize = 12.sp,
                                color = if (selected) AmberAccent else IvoryText,
                            )
                        }
                    }
                }

                // Scale % slider when Original preset is chosen
                AnimatedVisibility(
                    visible = options.scale == ExportScale.ORIGINAL,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    PrecisionSlider(
                        label = "Scale Percentage",
                        value = options.scalePercent.toFloat(),
                        valueRange = 10f..100f,
                        defaultValue = 100f,
                        formatValue = { "${it.roundToInt()}%" },
                        onValueChange = { pct ->
                            onOptionsChange(options.copy(scalePercent = pct.roundToInt()))
                        },
                        testTag = "resize_percent_slider",
                    )
                }

                // Custom W × H fields with aspect lock
                AnimatedVisibility(
                    visible = options.scale == ExportScale.CUSTOM,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = widthText,
                            onValueChange = { input ->
                                val filtered = input.filter { it.isDigit() }.take(4)
                                widthText = filtered
                                val wVal = filtered.toIntOrNull()?.coerceIn(64, 6000)
                                if (wVal != null) {
                                    val hVal = if (options.lockAspectRatio) {
                                        (wVal / aspectRatio).roundToInt().coerceIn(64, 6000)
                                    } else {
                                        options.customHeight ?: baseH
                                    }
                                    if (options.lockAspectRatio) heightText = hVal.toString()
                                    onOptionsChange(options.copy(customWidth = wVal, customHeight = hVal))
                                }
                            },
                            label = { Text("Width (px)", fontSize = 11.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AmberAccent,
                                unfocusedBorderColor = StudioBorder,
                                focusedTextColor = IvoryText,
                                unfocusedTextColor = IvoryText,
                                focusedLabelColor = AmberAccent,
                                unfocusedLabelColor = MutedText,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("custom_width_input"),
                        )

                        IconButton(
                            onClick = {
                                val nextLock = !options.lockAspectRatio
                                onOptionsChange(options.copy(lockAspectRatio = nextLock))
                            },
                            modifier = Modifier.testTag("lock_aspect_button"),
                        ) {
                            Icon(
                                imageVector = if (options.lockAspectRatio) Icons.Rounded.Link else Icons.Rounded.LinkOff,
                                contentDescription = if (options.lockAspectRatio) "Aspect ratio locked" else "Aspect ratio unlocked",
                                tint = if (options.lockAspectRatio) AmberAccent else MutedText,
                            )
                        }

                        OutlinedTextField(
                            value = heightText,
                            onValueChange = { input ->
                                val filtered = input.filter { it.isDigit() }.take(4)
                                heightText = filtered
                                val hVal = filtered.toIntOrNull()?.coerceIn(64, 6000)
                                if (hVal != null) {
                                    val wVal = if (options.lockAspectRatio) {
                                        (hVal * aspectRatio).roundToInt().coerceIn(64, 6000)
                                    } else {
                                        options.customWidth ?: baseW
                                    }
                                    if (options.lockAspectRatio) widthText = wVal.toString()
                                    onOptionsChange(options.copy(customWidth = wVal, customHeight = hVal))
                                }
                            },
                            label = { Text("Height (px)", fontSize = 11.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = AmberAccent,
                                unfocusedBorderColor = StudioBorder,
                                focusedTextColor = IvoryText,
                                unfocusedTextColor = IvoryText,
                                focusedLabelColor = AmberAccent,
                                unfocusedLabelColor = MutedText,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("custom_height_input"),
                        )
                    }
                }
            }

            // SECTION 2: REDUCE TOTAL MB / TARGET FILE SIZE
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Compress,
                        contentDescription = null,
                        tint = SageSuccess,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Reduce File Size (Max MB / KB)",
                        style = MaterialTheme.typography.titleSmall,
                        color = IvoryText,
                    )
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    items(TargetSizePreset.entries, key = { it.name }) { target ->
                        val selected = options.targetSizePreset == target
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) SageContainer else StudioCard)
                                .border(
                                    width = 1.dp,
                                    color = if (selected) SageSuccess else StudioBorder,
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .clickable {
                                    // Auto switch PNG -> JPEG when user picks a strict MB target
                                    val nextFormat = if (target != TargetSizePreset.NONE && options.format == ExportFormat.PNG) {
                                        ExportFormat.JPEG
                                    } else options.format
                                    onOptionsChange(options.copy(targetSizePreset = target, format = nextFormat))
                                }
                                .padding(horizontal = 13.dp, vertical = 9.dp)
                                .testTag("target_mb_${target.name.lowercase()}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = target.label,
                                style = MaterialTheme.typography.labelLarge,
                                fontSize = 12.sp,
                                color = if (selected) SageSuccess else IvoryText,
                            )
                        }
                    }
                }

                // Custom MB/KB target slider
                AnimatedVisibility(
                    visible = options.targetSizePreset == TargetSizePreset.CUSTOM,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically(),
                ) {
                    PrecisionSlider(
                        label = "Target Max Size",
                        value = options.customTargetKb.toFloat(),
                        valueRange = 50f..5120f,
                        defaultValue = 500f,
                        formatValue = { kb ->
                            if (kb >= 1024f) String.format(java.util.Locale.US, "%.1f MB", kb / 1024f)
                            else "${kb.roundToInt()} KB"
                        },
                        onValueChange = { kb ->
                            onOptionsChange(options.copy(customTargetKb = kb.roundToInt()))
                        },
                        testTag = "custom_target_mb_slider",
                    )
                }

                // Helpful status note about auto quality / downscaling
                if (options.activeTargetKb != null) {
                    val hint = buildString {
                        append("Auto quality: $estimatedQualityUsed%")
                        if (estimatedDownscaledToFit) append(" · scaled to fit under limit")
                        if (options.format == ExportFormat.PNG) append(" · saved as JPEG")
                    }
                    Text(
                        text = hint,
                        style = MaterialTheme.typography.bodySmall,
                        color = SageSuccess.copy(alpha = 0.9f),
                    )
                }
            }

            // Format selection
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Format", style = MaterialTheme.typography.labelLarge, color = MutedText)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    ExportFormat.entries.forEach { format ->
                        val selected = options.format == format
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) AmberContainer else StudioCard)
                                .border(
                                    width = 1.dp,
                                    color = if (selected) AmberAccent else StudioBorder,
                                    shape = RoundedCornerShape(12.dp),
                                )
                                .clickable {
                                    val nextTarget = if (format == ExportFormat.PNG && options.targetSizePreset != TargetSizePreset.NONE) {
                                        TargetSizePreset.NONE
                                    } else options.targetSizePreset
                                    onOptionsChange(options.copy(format = format, targetSizePreset = nextTarget))
                                }
                                .padding(vertical = 11.dp)
                                .testTag("export_format_${format.name.lowercase()}"),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = format.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) AmberAccent else IvoryText,
                            )
                        }
                    }
                }
            }

            // Manual Quality slider when no MB target cap is active
            if (options.format != ExportFormat.PNG && options.targetSizePreset == TargetSizePreset.NONE) {
                PrecisionSlider(
                    label = "Compression Quality",
                    value = options.quality.toFloat(),
                    valueRange = 20f..100f,
                    defaultValue = 90f,
                    formatValue = { "${it.roundToInt()}%" },
                    onValueChange = { onOptionsChange(options.copy(quality = it.roundToInt())) },
                    testTag = "export_quality_slider",
                )
            }

            Spacer(Modifier.height(2.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedButton(
                    onClick = onShare,
                    enabled = !isExporting,
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .testTag("export_share_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = IvoryText,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Share", color = IvoryText)
                }

                Button(
                    onClick = onSaveToGallery,
                    enabled = !isExporting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberAccent,
                        contentColor = OnAmber,
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(52.dp)
                        .testTag("export_save_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(
                            color = OnAmber,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Save Image")
                    }
                }
            }
        }
    }
}
