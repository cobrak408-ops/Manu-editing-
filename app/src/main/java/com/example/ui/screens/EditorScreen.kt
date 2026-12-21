package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FilterFrames
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.EditorTab
import com.example.ui.components.AdjustPanel
import com.example.ui.components.CropPanel
import com.example.ui.components.DrawPanel
import com.example.ui.components.EditorCanvas
import com.example.ui.components.ExportSheet
import com.example.ui.components.FilterLibraryPanel
import com.example.ui.components.FramePanel
import com.example.ui.components.TextPanel
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.IvoryText
import com.example.ui.theme.MutedText
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.OnAmber
import com.example.ui.theme.StudioBorder
import com.example.ui.theme.StudioElevated
import com.example.ui.theme.StudioSurface
import com.example.viewmodel.StudioUiState
import com.example.viewmodel.StudioViewModel

@Composable
fun EditorScreen(
    uiState: StudioUiState,
    viewModel: StudioViewModel,
    modifier: Modifier = Modifier,
) {
    BackHandler {
        if (uiState.isExportSheetOpen) {
            viewModel.closeExportSheet()
        } else {
            viewModel.closeEditor()
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
    ) {
        val isExpanded = maxWidth >= 720.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
        ) {
            // Top Darkroom Studio Toolbar
            EditorTopBar(
                canUndo = uiState.canUndo,
                canRedo = uiState.canRedo,
                isModified = uiState.editState.isModified,
                isSplitCompare = uiState.isSplitCompare,
                onBack = viewModel::closeEditor,
                onUndo = viewModel::undo,
                onRedo = viewModel::redo,
                onReset = viewModel::resetAllEdits,
                onToggleSplit = viewModel::toggleSplitCompare,
                onCompareHoldChange = viewModel::setComparingHold,
                onExport = viewModel::openExportSheet,
            )

            if (uiState.isLoadingPhoto || uiState.previewBitmap == null) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = AmberAccent)
                }
            } else if (isExpanded) {
                // Adaptive Supporting-Pane Layout for Tablets / Landscape
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .navigationBarsPadding(),
                ) {
                    EditorCanvas(
                        bitmap = uiState.previewBitmap,
                        editState = uiState.editState,
                        customFilters = uiState.customFilters,
                        activeTab = uiState.activeTab,
                        isComparingHold = uiState.isComparingHold,
                        isSplitCompare = uiState.isSplitCompare,
                        splitFraction = uiState.splitFraction,
                        brushColorArgb = uiState.brushColorArgb,
                        brushWidthFraction = uiState.brushWidthFraction,
                        brushOpacity = uiState.brushOpacity,
                        selectedTextId = uiState.selectedTextId,
                        onSplitChange = viewModel::updateSplitFraction,
                        onCropRectChange = viewModel::updateCropRect,
                        onAddStroke = viewModel::addStroke,
                        onSelectText = viewModel::selectTextOverlay,
                        onMoveText = viewModel::moveTextOverlay,
                        onContinuousEditStart = viewModel::beginContinuousEdit,
                        onContinuousEditEnd = viewModel::endContinuousEdit,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                    VerticalDivider(color = StudioBorder)
                    Column(
                        modifier = Modifier
                            .width(360.dp)
                            .fillMaxHeight()
                            .background(StudioSurface),
                    ) {
                        ToolDeckContent(
                            uiState = uiState,
                            viewModel = viewModel,
                            modifier = Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(vertical = 8.dp),
                        )
                        HorizontalDivider(color = StudioBorder)
                        EditorBottomTabRow(
                            activeTab = uiState.activeTab,
                            onSelectTab = viewModel::selectTab,
                        )
                    }
                }
            } else {
                // Classic Handheld Vertical Darkroom Layout
                EditorCanvas(
                    bitmap = uiState.previewBitmap,
                    editState = uiState.editState,
                    customFilters = uiState.customFilters,
                    activeTab = uiState.activeTab,
                    isComparingHold = uiState.isComparingHold,
                    isSplitCompare = uiState.isSplitCompare,
                    splitFraction = uiState.splitFraction,
                    brushColorArgb = uiState.brushColorArgb,
                    brushWidthFraction = uiState.brushWidthFraction,
                    brushOpacity = uiState.brushOpacity,
                    selectedTextId = uiState.selectedTextId,
                    onSplitChange = viewModel::updateSplitFraction,
                    onCropRectChange = viewModel::updateCropRect,
                    onAddStroke = viewModel::addStroke,
                    onSelectText = viewModel::selectTextOverlay,
                    onMoveText = viewModel::moveTextOverlay,
                    onContinuousEditStart = viewModel::beginContinuousEdit,
                    onContinuousEditEnd = viewModel::endContinuousEdit,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                )

                // Bottom Tool Deck Surface
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                        .background(StudioSurface)
                        .border(
                            width = 1.dp,
                            color = StudioBorder.copy(alpha = 0.7f),
                            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp),
                        )
                        .navigationBarsPadding(),
                ) {
                    ToolDeckContent(
                        uiState = uiState,
                        viewModel = viewModel,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, bottom = 6.dp),
                    )
                    HorizontalDivider(color = StudioBorder.copy(alpha = 0.65f))
                    EditorBottomTabRow(
                        activeTab = uiState.activeTab,
                        onSelectTab = viewModel::selectTab,
                    )
                }
            }
        }
    }

    if (uiState.isExportSheetOpen) {
        ExportSheet(
            options = uiState.exportOptions,
            editState = uiState.editState,
            originalWidth = uiState.originalWidth,
            originalHeight = uiState.originalHeight,
            originalEstimatedBytes = uiState.originalEstimatedBytes,
            estimatedBytes = uiState.estimatedBytes,
            estimatedWidth = uiState.estimatedWidth,
            estimatedHeight = uiState.estimatedHeight,
            estimatedQualityUsed = uiState.estimatedQualityUsed,
            estimatedDownscaledToFit = uiState.estimatedDownscaledToFit,
            isEstimatingSize = uiState.isEstimatingSize,
            activeFilterName = uiState.activeFilterPreset.name,
            isExporting = uiState.isExporting,
            onOptionsChange = viewModel::updateExportOptions,
            onSaveToGallery = viewModel::saveExportToGallery,
            onShare = viewModel::prepareShareExport,
            onDismiss = viewModel::closeExportSheet,
        )
    }
}

@Composable
private fun EditorTopBar(
    canUndo: Boolean,
    canRedo: Boolean,
    isModified: Boolean,
    isSplitCompare: Boolean,
    onBack: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onReset: () -> Unit,
    onToggleSplit: () -> Unit,
    onCompareHoldChange: (Boolean) -> Unit,
    onExport: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(ObsidianBg)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("editor_back_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back to gallery",
                tint = IvoryText,
            )
        }

        IconButton(
            onClick = onUndo,
            enabled = canUndo,
            modifier = Modifier.testTag("editor_undo_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Undo,
                contentDescription = "Undo",
                tint = if (canUndo) IvoryText else MutedText.copy(alpha = 0.35f),
                modifier = Modifier.size(21.dp),
            )
        }

        IconButton(
            onClick = onRedo,
            enabled = canRedo,
            modifier = Modifier.testTag("editor_redo_button"),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.Redo,
                contentDescription = "Redo",
                tint = if (canRedo) IvoryText else MutedText.copy(alpha = 0.35f),
                modifier = Modifier.size(21.dp),
            )
        }

        Spacer(Modifier.weight(1f))

        if (isModified) {
            IconButton(
                onClick = onReset,
                modifier = Modifier.testTag("editor_reset_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = "Reset all edits",
                    tint = MutedText,
                    modifier = Modifier.size(21.dp),
                )
            }
        }

        // Split Before/After compare toggle
        IconButton(
            onClick = onToggleSplit,
            modifier = Modifier.testTag("editor_split_compare_button"),
        ) {
            Icon(
                imageVector = Icons.Rounded.Compare,
                contentDescription = "Toggle split before and after",
                tint = if (isSplitCompare) AmberAccent else IvoryText,
                modifier = Modifier.size(21.dp),
            )
        }

        // Hold-to-compare original button
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(10.dp))
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        onCompareHoldChange(true)
                        waitForUpOrCancellation()
                        onCompareHoldChange(false)
                    }
                }
                .padding(8.dp)
                .testTag("editor_hold_compare_button"),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.Visibility,
                contentDescription = "Hold to view original",
                tint = IvoryText,
                modifier = Modifier.size(21.dp),
            )
        }

        Spacer(Modifier.width(4.dp))

        // Resize & MB / Export primary action pill
        Box(
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(20.dp))
                .background(AmberAccent)
                .clickable(onClick = onExport)
                .padding(horizontal = 13.dp, vertical = 9.dp)
                .testTag("editor_export_button"),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Download,
                    contentDescription = null,
                    tint = OnAmber,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Size & Save",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = OnAmber,
                )
            }
        }
    }
}

@Composable
private fun ToolDeckContent(
    uiState: StudioUiState,
    viewModel: StudioViewModel,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = uiState.activeTab,
        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
        label = "editor_tool_deck",
        modifier = modifier,
    ) { tab ->
        when (tab) {
            EditorTab.FILTERS -> FilterLibraryPanel(
                presets = uiState.filteredPresets,
                activePreset = uiState.activeFilterPreset,
                activeCategory = uiState.activeFilterCategory,
                intensity = uiState.editState.filterIntensity,
                thumbnails = uiState.filterThumbnails,
                showGrid = uiState.showFilterGrid,
                hasCustomFilters = uiState.customFilters.isNotEmpty(),
                onSelectCategory = viewModel::selectFilterCategory,
                onSelectPreset = viewModel::selectFilter,
                onIntensityChange = viewModel::updateFilterIntensity,
                onIntensityDragStart = viewModel::beginContinuousEdit,
                onIntensityDragEnd = viewModel::endContinuousEdit,
                onToggleGrid = viewModel::toggleFilterGrid,
                onSaveCustomLook = viewModel::saveCurrentLookAsCustomFilter,
                onDeleteCustomLook = viewModel::deleteCustomFilter,
            )

            EditorTab.ADJUST -> AdjustPanel(
                adjustments = uiState.editState.adjustments,
                activeParam = uiState.activeAdjustment,
                onSelectParam = viewModel::selectAdjustment,
                onValueChange = viewModel::updateAdjustment,
                onResetParam = viewModel::resetAdjustment,
                onDragStart = viewModel::beginContinuousEdit,
                onDragEnd = viewModel::endContinuousEdit,
            )

            EditorTab.CROP -> CropPanel(
                crop = uiState.editState.crop,
                onSelectAspect = viewModel::selectCropAspect,
                onRotateLeft = { viewModel.rotateBy(-90) },
                onRotateRight = { viewModel.rotateBy(90) },
                onFlipHorizontal = viewModel::flipHorizontal,
                onFlipVertical = viewModel::flipVertical,
                onStraightenChange = viewModel::updateStraighten,
                onResetCrop = viewModel::resetCrop,
                onDragStart = viewModel::beginContinuousEdit,
                onDragEnd = viewModel::endContinuousEdit,
            )

            EditorTab.DRAW -> DrawPanel(
                brushColorArgb = uiState.brushColorArgb,
                brushWidthFraction = uiState.brushWidthFraction,
                brushOpacity = uiState.brushOpacity,
                strokeCount = uiState.editState.strokes.size,
                onSelectColor = viewModel::setBrushColor,
                onWidthChange = viewModel::setBrushWidth,
                onOpacityChange = viewModel::setBrushOpacity,
                onUndoStroke = viewModel::undoStroke,
                onClearStrokes = viewModel::clearStrokes,
            )

            EditorTab.TEXT -> TextPanel(
                selectedItem = uiState.editState.textItems.firstOrNull { it.id == uiState.selectedTextId },
                itemCount = uiState.editState.textItems.size,
                onAddText = viewModel::addTextOverlay,
                onUpdateSelected = viewModel::updateSelectedText,
                onDeleteSelected = viewModel::deleteSelectedText,
                onDragStart = viewModel::beginContinuousEdit,
                onDragEnd = viewModel::endContinuousEdit,
            )

            EditorTab.FRAME -> FramePanel(
                frame = uiState.editState.frame,
                onSelectStyle = viewModel::selectFrameStyle,
                onSelectColor = viewModel::setFrameColor,
                onCornerRadiusChange = viewModel::setFrameCornerRadius,
                onCaptionChange = viewModel::setFrameCaption,
                onDragStart = viewModel::beginContinuousEdit,
                onDragEnd = viewModel::endContinuousEdit,
            )
        }
    }
}

@Composable
private fun EditorBottomTabRow(
    activeTab: EditorTab,
    onSelectTab: (EditorTab) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(StudioElevated)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        EditorTab.entries.forEach { tab ->
            val selected = tab == activeTab
            Column(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (selected) AmberContainer else Color.Transparent)
                    .clickable { onSelectTab(tab) }
                    .padding(vertical = 8.dp)
                    .testTag("editor_tab_${tab.name.lowercase()}"),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(
                    imageVector = tabIcon(tab),
                    contentDescription = tab.label,
                    tint = if (selected) AmberAccent else MutedText,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (selected) AmberAccent else MutedText,
                    maxLines = 1,
                )
            }
        }
    }
}

private fun tabIcon(tab: EditorTab): ImageVector = when (tab) {
    EditorTab.FILTERS -> Icons.Rounded.AutoAwesome
    EditorTab.ADJUST -> Icons.Rounded.Tune
    EditorTab.CROP -> Icons.Rounded.Crop
    EditorTab.DRAW -> Icons.Rounded.Brush
    EditorTab.TEXT -> Icons.Rounded.TextFields
    EditorTab.FRAME -> Icons.Rounded.FilterFrames
}
