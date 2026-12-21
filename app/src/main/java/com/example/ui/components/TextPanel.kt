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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.TextFontStyle
import com.example.model.TextOverlayItem
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.CoralDanger
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedText
import com.example.ui.theme.OnAmber
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioCard
import com.example.ui.theme.StudioElevated
import kotlin.math.roundToInt

private val TextSwatches: List<Long> = listOf(
    0xFFFFFFFF,
    0xFF141418,
    0xFFF5A623,
    0xFFF2C29B,
    0xFF59C99B,
    0xFF5BB2D8,
    0xFFEF6B6B,
)

@Composable
fun TextPanel(
    selectedItem: TextOverlayItem?,
    itemCount: Int,
    onAddText: (String) -> Unit,
    onUpdateSelected: ((TextOverlayItem) -> TextOverlayItem) -> Unit,
    onDeleteSelected: () -> Unit,
    onDragStart: () -> Unit,
    onDragEnd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var dialogMode by remember { mutableStateOf<String?>(null) } // "add" or "edit"
    var draftText by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
    ) {
        if (selectedItem == null) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = if (itemCount == 0) {
                        "Add titles, timestamps, or captions directly onto your photo."
                    } else {
                        "Tap a text layer on the photo to edit it, or add another."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MutedText,
                )
                Button(
                    onClick = {
                        draftText = ""
                        dialogMode = "add"
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberAccent,
                        contentColor = OnAmber,
                    ),
                    modifier = Modifier.testTag("add_text_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Text")
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PrecisionSlider(
                    label = "Size",
                    value = selectedItem.scale * 100f,
                    valueRange = 45f..240f,
                    defaultValue = 100f,
                    formatValue = { "${it.roundToInt()}%" },
                    onValueChange = { pct ->
                        onUpdateSelected { it.copy(scale = pct / 100f) }
                    },
                    onDragStart = onDragStart,
                    onDragEnd = onDragEnd,
                    modifier = Modifier.weight(1f),
                    testTag = "text_scale_slider",
                )
                PrecisionSlider(
                    label = "Rotate",
                    value = selectedItem.rotationDegrees,
                    valueRange = -45f..45f,
                    defaultValue = 0f,
                    formatValue = { "${it.roundToInt()}°" },
                    onValueChange = { deg ->
                        onUpdateSelected { it.copy(rotationDegrees = deg) }
                    },
                    onDragStart = onDragStart,
                    onDragEnd = onDragEnd,
                    modifier = Modifier.weight(1f),
                    testTag = "text_rotate_slider",
                )
            }

            Spacer(Modifier.height(4.dp))

            // Font style + Pill toggle + Edit/Add/Delete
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
                    items(TextFontStyle.entries, key = { it.name }) { style ->
                        val active = selectedItem.fontStyle == style
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) AmberContainer else StudioCard)
                                .border(
                                    width = 1.dp,
                                    color = if (active) AmberAccent else StudioBorder,
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .clickable { onUpdateSelected { it.copy(fontStyle = style) } }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = style.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) AmberAccent else IvoryText,
                            )
                        }
                    }

                    item {
                        val active = selectedItem.hasPillBackground
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) AmberContainer else StudioCard)
                                .border(
                                    width = 1.dp,
                                    color = if (active) AmberAccent else StudioBorder,
                                    shape = RoundedCornerShape(10.dp),
                                )
                                .clickable { onUpdateSelected { it.copy(hasPillBackground = !it.hasPillBackground) } }
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = "Backdrop",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) AmberAccent else IvoryText,
                            )
                        }
                    }
                }

                IconButton(
                    onClick = {
                        draftText = selectedItem.text
                        dialogMode = "edit"
                    },
                    modifier = Modifier.testTag("edit_text_button"),
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Edit text", tint = IvoryText, modifier = Modifier.size(19.dp))
                }

                IconButton(
                    onClick = {
                        draftText = ""
                        dialogMode = "add"
                    },
                    modifier = Modifier.testTag("add_another_text_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add new text", tint = AmberAccent, modifier = Modifier.size(21.dp))
                }

                IconButton(
                    onClick = onDeleteSelected,
                    modifier = Modifier.testTag("delete_text_button"),
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete text", tint = CoralDanger, modifier = Modifier.size(19.dp))
                }
            }

            Spacer(Modifier.height(4.dp))

            // Color swatches
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(TextSwatches, key = { it }) { hex ->
                    val selected = hex == selectedItem.colorArgb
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
                            .clickable { onUpdateSelected { it.copy(colorArgb = hex) } },
                    )
                }
            }
        }
    }

    if (dialogMode != null) {
        AlertDialog(
            onDismissRequest = { dialogMode = null },
            containerColor = StudioElevated,
            titleContentColor = IvoryText,
            title = {
                Text(if (dialogMode == "add") "Add Text Overlay" else "Edit Text")
            },
            text = {
                OutlinedTextField(
                    value = draftText,
                    onValueChange = { if (it.length <= 80) draftText = it },
                    placeholder = { Text("Write a caption…", color = MutedText) },
                    maxLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = AmberAccent,
                        unfocusedBorderColor = StudioBorder,
                        focusedTextColor = IvoryText,
                        unfocusedTextColor = IvoryText,
                        cursorColor = AmberAccent,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("text_overlay_input"),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (dialogMode == "add") {
                            onAddText(draftText)
                        } else {
                            onUpdateSelected { it.copy(text = draftText.trim()) }
                        }
                        dialogMode = null
                    },
                    enabled = draftText.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = AmberAccent, contentColor = OnAmber),
                    modifier = Modifier.testTag("confirm_text_overlay_button"),
                ) {
                    Text(if (dialogMode == "add") "Add" else "Update")
                }
            },
            dismissButton = {
                TextButton(onClick = { dialogMode = null }) {
                    Text("Cancel", color = MutedText)
                }
            },
        )
    }
}
