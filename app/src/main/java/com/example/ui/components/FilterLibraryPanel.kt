package com.example.ui.components

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.FilterCategory
import com.example.model.FilterPreset
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.IvoryText
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.MutedText
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnAmber
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioElevated
import kotlin.math.roundToInt

/**
 * Filter Library tool deck featuring categorized presets (including Grayscale, Sepia,
 * High Contrast, Vintage, Vibrant + Film & Mood collections), live photo thumbnails,
 * grid/carousel toggle, custom look saving, and an integrated Intensity slider.
 */
@Composable
fun FilterLibraryPanel(
    presets: List<FilterPreset>,
    activePreset: FilterPreset,
    activeCategory: FilterCategory,
    intensity: Float,
    thumbnails: Map<String, Bitmap>,
    showGrid: Boolean,
    hasCustomFilters: Boolean,
    onSelectCategory: (FilterCategory) -> Unit,
    onSelectPreset: (String) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onIntensityDragStart: () -> Unit,
    onIntensityDragEnd: () -> Unit,
    onToggleGrid: () -> Unit,
    onSaveCustomLook: (String) -> Unit,
    onDeleteCustomLook: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showSaveDialog by remember { mutableStateOf(false) }
    var customName by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
    ) {
        // Intensity slider when a non-original filter is selected
        AnimatedVisibility(
            visible = activePreset.id != "original",
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                PrecisionSlider(
                    label = "${activePreset.name} Intensity",
                    value = intensity * 100f,
                    valueRange = 0f..100f,
                    defaultValue = 100f,
                    formatValue = { "${it.roundToInt()}%" },
                    onValueChange = { onIntensityChange(it / 100f) },
                    onDragStart = onIntensityDragStart,
                    onDragEnd = onIntensityDragEnd,
                    onReset = {
                        onIntensityDragStart()
                        onIntensityChange(1f)
                        onIntensityDragEnd()
                    },
                    testTag = "filter_intensity_slider",
                )
                Spacer(Modifier.height(4.dp))
            }
        }

        // Category pills + Grid toggle + Save Look CTA
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(horizontal = 4.dp),
            ) {
                val categories = FilterCategory.entries.filter {
                    it != FilterCategory.CUSTOM || hasCustomFilters
                }
                items(categories, key = { it.name }) { category ->
                    val selected = category == activeCategory
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) AmberContainer else Color.Transparent)
                            .border(
                                width = 1.dp,
                                color = if (selected) AmberAccent.copy(alpha = 0.7f) else StudioBorder.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(10.dp),
                            )
                            .clickable { onSelectCategory(category) }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                            .testTag("filter_cat_${category.name.lowercase()}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = category.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontSize = 12.sp,
                            color = if (selected) AmberAccent else MutedText,
                        )
                    }
                }
            }

            IconButton(
                onClick = onToggleGrid,
                modifier = Modifier.testTag("toggle_filter_grid_button"),
            ) {
                Icon(
                    imageVector = if (showGrid) Icons.Rounded.ViewCarousel else Icons.Rounded.GridView,
                    contentDescription = if (showGrid) "Switch to carousel view" else "Browse all filters grid",
                    tint = IvoryText,
                    modifier = Modifier.size(20.dp),
                )
            }

            IconButton(
                onClick = {
                    customName = ""
                    showSaveDialog = true
                },
                modifier = Modifier.testTag("save_custom_look_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Save current look as custom filter",
                    tint = AmberAccent,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        Spacer(Modifier.height(6.dp))

        if (presets.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(106.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Tap + to save your current look as a preset",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedText,
                )
            }
        } else if (showGrid) {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 86.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(216.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(presets, key = { it.id }) { preset ->
                    FilterThumbnailCard(
                        preset = preset,
                        thumbnail = thumbnails[preset.id],
                        isSelected = preset.id == activePreset.id,
                        intensityPercent = (intensity * 100f).roundToInt(),
                        onClick = { onSelectPreset(preset.id) },
                        onDeleteCustom = if (preset.isCustom) {
                            { onDeleteCustomLook(preset.id) }
                        } else null,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        } else {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(presets, key = { it.id }) { preset ->
                    FilterThumbnailCard(
                        preset = preset,
                        thumbnail = thumbnails[preset.id],
                        isSelected = preset.id == activePreset.id,
                        intensityPercent = (intensity * 100f).roundToInt(),
                        onClick = { onSelectPreset(preset.id) },
                        onDeleteCustom = if (preset.isCustom) {
                            { onDeleteCustomLook(preset.id) }
                        } else null,
                        modifier = Modifier.width(82.dp),
                    )
                }
            }
        }

        // Subtle description footer for active filter
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = Color(activePreset.accentHex).copy(alpha = 0.85f),
                modifier = Modifier.size(13.dp),
            )
            Text(
                text = "${activePreset.name} — ${activePreset.description}",
                style = MaterialTheme.typography.bodySmall,
                color = MutedText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }

    if (showSaveDialog) {
        AlertDialog(
            onDismissRequest = { showSaveDialog = false },
            containerColor = StudioElevated,
            titleContentColor = IvoryText,
            textContentColor = MutedText,
            title = {
                Text("Save Custom Look", style = MaterialTheme.typography.titleLarge)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Store your current filter, color, and tone adjustments in the Filter Library.",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    OutlinedTextField(
                        value = customName,
                        onValueChange = { if (it.length <= 20) customName = it },
                        placeholder = { Text("e.g., Sunset Film", color = MutedText) },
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
                            .testTag("custom_look_name_input"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveCustomLook(customName)
                        showSaveDialog = false
                    },
                    enabled = customName.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberAccent,
                        contentColor = OnAmber,
                    ),
                    modifier = Modifier.testTag("confirm_save_look_button"),
                ) {
                    Text("Save Look")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveDialog = false }) {
                    Text("Cancel", color = MutedText)
                }
            },
        )
    }
}

@Composable
private fun FilterThumbnailCard(
    preset: FilterPreset,
    thumbnail: Bitmap?,
    isSelected: Boolean,
    intensityPercent: Int,
    onClick: () -> Unit,
    onDeleteCustom: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("filter_card_${preset.id}"),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.92f)
                .clip(RoundedCornerShape(12.dp))
                .background(StudioCard)
                .border(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = if (isSelected) AmberAccent else StudioBorder.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(12.dp),
                ),
        ) {
            if (thumbnail != null) {
                Image(
                    bitmap = thumbnail.asImageBitmap(),
                    contentDescription = "${preset.name} filter preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(preset.accentHex).copy(alpha = 0.55f), StudioCard)
                            )
                        )
                )
            }

            // Bottom subtle scrim for clean intensity pill legibility
            if (isSelected && preset.id != "original") {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(ObsidianBg.copy(alpha = 0.72f))
                        .padding(vertical = 2.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "$intensityPercent%",
                        fontFamily = JetBrainsMonoFamily,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = AmberAccent,
                    )
                }
            }

            if (onDeleteCustom != null) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(3.dp)
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(ObsidianBg.copy(alpha = 0.78f))
                        .clickable(onClick = onDeleteCustom),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Delete custom filter ${preset.name}",
                        tint = IvoryText,
                        modifier = Modifier.size(12.dp),
                    )
                }
            }
        }

        Spacer(Modifier.height(5.dp))

        Text(
            text = preset.name,
            style = MaterialTheme.typography.labelMedium,
            color = if (isSelected) AmberAccent else IvoryText.copy(alpha = 0.88f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
