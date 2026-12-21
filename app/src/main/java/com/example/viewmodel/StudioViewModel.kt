package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FilterCatalog
import com.example.data.SampleGallery
import com.example.data.StudioStorage
import com.example.engine.ImageProcessor
import com.example.model.AdjustmentParam
import com.example.model.CropAspect
import com.example.model.CropState
import com.example.model.DrawingStroke
import com.example.model.EditorTab
import com.example.model.ExportOptions
import com.example.model.FilterCategory
import com.example.model.FilterPreset
import com.example.model.FrameState
import com.example.model.FrameStyle
import com.example.model.PhotoEditState
import com.example.model.PhotoSource
import com.example.model.RecentProject
import com.example.model.StudioDestination
import com.example.model.TextFontStyle
import com.example.model.TextOverlayItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.min

data class StudioUiState(
    val destination: StudioDestination = StudioDestination.HOME,
    val isLoadingPhoto: Boolean = false,
    val errorMessage: String? = null,
    val activeSource: PhotoSource? = null,
    val activeProjectId: String? = null,
    val previewBitmap: Bitmap? = null,
    val thumbnailBitmap: Bitmap? = null,
    val originalWidth: Int = 0,
    val originalHeight: Int = 0,
    val editState: PhotoEditState = PhotoEditState(),
    val undoStack: List<PhotoEditState> = emptyList(),
    val redoStack: List<PhotoEditState> = emptyList(),
    val activeTab: EditorTab = EditorTab.FILTERS,
    val activeAdjustment: AdjustmentParam = AdjustmentParam.EXPOSURE,
    val activeFilterCategory: FilterCategory = FilterCategory.ALL,
    val showFilterGrid: Boolean = false,
    val filterThumbnails: Map<String, Bitmap> = emptyMap(),
    val homeShowcaseThumbnails: Map<String, Bitmap> = emptyMap(),
    val customFilters: List<FilterPreset> = emptyList(),
    val recentProjects: List<RecentProject> = emptyList(),
    val isComparingHold: Boolean = false,
    val isSplitCompare: Boolean = false,
    val splitFraction: Float = 0.5f,
    // Draw tool state
    val brushColorArgb: Long = 0xFFF5A623,
    val brushWidthFraction: Float = 0.016f,
    val brushOpacity: Float = 1f,
    // Text tool state
    val selectedTextId: String? = null,
    // Export / Resize & MB Low Maker state
    val isExportSheetOpen: Boolean = false,
    val isExporting: Boolean = false,
    val isEstimatingSize: Boolean = false,
    val exportOptions: ExportOptions = ExportOptions(),
    val originalEstimatedBytes: Long = 0L,
    val estimatedBytes: Long = 0L,
    val estimatedWidth: Int = 0,
    val estimatedHeight: Int = 0,
    val estimatedQualityUsed: Int = 90,
    val estimatedDownscaledToFit: Boolean = false,
    val pendingShareUri: Uri? = null,
    val snackbarMessage: String? = null,
) {
    val allFilters: List<FilterPreset>
        get() = FilterCatalog.builtInFilters + customFilters

    val activeFilterPreset: FilterPreset
        get() = FilterCatalog.findById(editState.filterId, customFilters)

    val filteredPresets: List<FilterPreset>
        get() = when (activeFilterCategory) {
            FilterCategory.ALL -> allFilters
            FilterCategory.CUSTOM -> customFilters
            else -> allFilters.filter { it.category == activeFilterCategory }
        }

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()
}

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val storage = StudioStorage(application)
    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    private var pendingUndoSnapshot: PhotoEditState? = null
    private var estimateJob: kotlinx.coroutines.Job? = null

    init {
        loadInitialStudioData()
    }

    private fun loadInitialStudioData() {
        viewModelScope.launch {
            val (custom, recent) = withContext(Dispatchers.IO) {
                storage.loadCustomFilters() to storage.loadRecentProjects()
            }
            _uiState.update { it.copy(customFilters = custom, recentProjects = recent) }
            generateHomeFilterShowcase()
        }
    }

    private fun generateHomeFilterShowcase() {
        viewModelScope.launch {
            val showcase = withContext(Dispatchers.Default) {
                val sample = SampleGallery.samples.firstOrNull() ?: return@withContext emptyMap()
                val decoded = ImageProcessor.decodeSource(getApplication(), sample, maxPreviewPx = 420)
                    ?: return@withContext emptyMap()
                val targetIds = listOf("grayscale", "sepia", "high_contrast", "vintage", "vibrant", "cine", "noir")
                buildMap {
                    FilterCatalog.builtInFilters
                        .filter { it.id in targetIds }
                        .forEach { preset ->
                            put(preset.id, ImageProcessor.renderFilterThumbnail(decoded.thumbnail, preset, 1f))
                        }
                }
            }
            _uiState.update { it.copy(homeShowcaseThumbnails = showcase) }
        }
    }

    fun openPhoto(
        source: PhotoSource,
        initialFilterId: String = "original",
        initialFilterIntensity: Float = 0.85f,
        initialState: PhotoEditState? = null,
        existingProjectId: String? = null,
        initialTab: EditorTab = EditorTab.FILTERS,
        openExportAfterLoad: Boolean = false,
    ) {
        _uiState.update {
            it.copy(
                destination = StudioDestination.EDITOR,
                isLoadingPhoto = true,
                errorMessage = null,
                activeSource = source,
                activeProjectId = existingProjectId ?: UUID.randomUUID().toString(),
                activeTab = initialTab,
                isComparingHold = false,
                isSplitCompare = false,
                selectedTextId = null,
                undoStack = emptyList(),
                redoStack = emptyList(),
                editState = initialState ?: PhotoEditState(
                    filterId = initialFilterId,
                    filterIntensity = if (initialFilterId == "original") 1f else initialFilterIntensity,
                ),
            )
        }

        viewModelScope.launch {
            val decoded = withContext(Dispatchers.IO) {
                ImageProcessor.decodeSource(getApplication(), source, maxPreviewPx = 1440)
            }
            if (decoded == null) {
                _uiState.update {
                    it.copy(
                        isLoadingPhoto = false,
                        errorMessage = "Could not load this image. Please try another photo.",
                        destination = StudioDestination.HOME,
                    )
                }
                return@launch
            }

            _uiState.update {
                it.copy(
                    isLoadingPhoto = false,
                    previewBitmap = decoded.preview,
                    thumbnailBitmap = decoded.thumbnail,
                    originalWidth = decoded.originalWidth,
                    originalHeight = decoded.originalHeight,
                )
            }
            rebuildFilterThumbnails(decoded.thumbnail, _uiState.value.allFilters)
            if (openExportAfterLoad) {
                openExportSheet()
            }
        }
    }

    fun reopenRecentProject(project: RecentProject) {
        val source = SampleGallery.findByKey(project.sourceKey) ?: return
        openPhoto(
            source = source,
            initialState = project.editState,
            existingProjectId = project.id,
            initialTab = EditorTab.FILTERS,
        )
    }

    fun deleteRecentProject(projectId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = storage.deleteRecentProject(projectId)
            _uiState.update { it.copy(recentProjects = updated) }
        }
    }

    fun closeEditor() {
        val current = _uiState.value
        if (current.activeSource != null && current.previewBitmap != null && current.editState.isModified) {
            persistCurrentProjectSnapshot(current)
        }
        _uiState.update {
            it.copy(
                destination = StudioDestination.HOME,
                isComparingHold = false,
                isSplitCompare = false,
                isExportSheetOpen = false,
                selectedTextId = null,
            )
        }
    }

    private fun persistCurrentProjectSnapshot(state: StudioUiState) {
        val source = state.activeSource ?: return
        val thumbSrc = state.thumbnailBitmap ?: return
        val projectId = state.activeProjectId ?: UUID.randomUUID().toString()
        val presetName = state.activeFilterPreset.name
        viewModelScope.launch(Dispatchers.IO) {
            val renderedThumb = runCatching {
                ImageProcessor.renderFullBitmap(
                    source = thumbSrc,
                    state = state.editState,
                    customFilters = state.customFilters,
                    includeFrame = true,
                    includeOverlays = true,
                    applyCrop = true,
                )
            }.getOrNull()
            val project = RecentProject(
                id = projectId,
                title = source.displayTitle,
                sourceKey = source.stableKey,
                filterName = presetName,
                editState = state.editState,
                lastModifiedMillis = System.currentTimeMillis(),
            )
            val updated = storage.saveRecentProject(project, renderedThumb)
            _uiState.update { it.copy(recentProjects = updated) }
        }
    }

    private fun rebuildFilterThumbnails(thumb: Bitmap, presets: List<FilterPreset>) {
        viewModelScope.launch {
            val thumbs = withContext(Dispatchers.Default) {
                buildMap {
                    presets.forEach { preset ->
                        put(preset.id, ImageProcessor.renderFilterThumbnail(thumb, preset, 1f))
                    }
                }
            }
            _uiState.update { it.copy(filterThumbnails = thumbs) }
        }
    }

    // ---- Navigation & Tabs ----

    fun selectTab(tab: EditorTab) {
        _uiState.update {
            it.copy(
                activeTab = tab,
                isSplitCompare = if (tab == EditorTab.CROP || tab == EditorTab.DRAW) false else it.isSplitCompare,
            )
        }
    }

    fun selectFilterCategory(category: FilterCategory) {
        _uiState.update { it.copy(activeFilterCategory = category) }
    }

    fun toggleFilterGrid() {
        _uiState.update { it.copy(showFilterGrid = !it.showFilterGrid) }
    }

    fun selectAdjustment(param: AdjustmentParam) {
        _uiState.update { it.copy(activeAdjustment = param) }
    }

    // ---- Undo / Redo ----

    fun beginContinuousEdit() {
        if (pendingUndoSnapshot == null) {
            pendingUndoSnapshot = _uiState.value.editState
        }
    }

    fun endContinuousEdit() {
        val snapshot = pendingUndoSnapshot ?: return
        pendingUndoSnapshot = null
        if (snapshot != _uiState.value.editState) {
            _uiState.update {
                it.copy(
                    undoStack = (it.undoStack + snapshot).takeLast(40),
                    redoStack = emptyList(),
                )
            }
        }
    }

    private fun commitStateChange(transform: (PhotoEditState) -> PhotoEditState) {
        _uiState.update { current ->
            val next = transform(current.editState)
            if (next == current.editState) current
            else current.copy(
                editState = next,
                undoStack = (current.undoStack + current.editState).takeLast(40),
                redoStack = emptyList(),
            )
        }
    }

    fun undo() {
        _uiState.update { current ->
            val previous = current.undoStack.lastOrNull() ?: return@update current
            current.copy(
                editState = previous,
                undoStack = current.undoStack.dropLast(1),
                redoStack = (current.redoStack + current.editState).takeLast(40),
            )
        }
    }

    fun redo() {
        _uiState.update { current ->
            val next = current.redoStack.lastOrNull() ?: return@update current
            current.copy(
                editState = next,
                undoStack = (current.undoStack + current.editState).takeLast(40),
                redoStack = current.redoStack.dropLast(1),
            )
        }
    }

    fun resetAllEdits() {
        commitStateChange { PhotoEditState() }
        showSnackbar("All edits reset")
    }

    // ---- Filter Library Actions ----

    fun selectFilter(presetId: String) {
        commitStateChange { state ->
            val targetIntensity = if (presetId == "original") {
                1f
            } else if (state.filterId == "original") {
                0.85f
            } else {
                state.filterIntensity.coerceAtLeast(0.25f)
            }
            state.copy(
                filterId = presetId,
                filterIntensity = targetIntensity,
            )
        }
    }

    fun updateFilterIntensity(intensity: Float) {
        val clamped = intensity.coerceIn(0f, 1f)
        _uiState.update { it.copy(editState = it.editState.copy(filterIntensity = clamped)) }
    }

    fun saveCurrentLookAsCustomFilter(name: String) {
        val cleanName = name.trim().take(20)
        if (cleanName.isBlank()) return
        val current = _uiState.value
        val bakedMatrix = ImageProcessor.buildCombinedColorMatrix(current.editState, current.customFilters)
        val newPreset = FilterPreset(
            id = "custom_${UUID.randomUUID().toString().take(8)}",
            name = cleanName,
            category = FilterCategory.CUSTOM,
            description = "Saved from ${current.activeFilterPreset.name}",
            colorMatrix = bakedMatrix,
            extraVignette = ImageProcessor.effectiveVignette(current.editState, current.customFilters),
            extraGrain = ImageProcessor.effectiveGrain(current.editState, current.customFilters),
            accentHex = 0xFFF5A623,
            isCustom = true,
        )
        val updated = current.customFilters + newPreset
        viewModelScope.launch(Dispatchers.IO) {
            storage.saveCustomFilters(updated)
        }
        val thumb = current.thumbnailBitmap
        if (thumb != null) {
            val newThumb = ImageProcessor.renderFilterThumbnail(thumb, newPreset, 1f)
            _uiState.update {
                it.copy(
                    customFilters = updated,
                    activeFilterCategory = FilterCategory.CUSTOM,
                    filterThumbnails = it.filterThumbnails + (newPreset.id to newThumb),
                    editState = it.editState.copy(filterId = newPreset.id, filterIntensity = 1f),
                    snackbarMessage = "Saved \"$cleanName\" to Filter Library",
                )
            }
        } else {
            _uiState.update {
                it.copy(
                    customFilters = updated,
                    snackbarMessage = "Saved \"$cleanName\" to Filter Library",
                )
            }
        }
    }

    fun deleteCustomFilter(presetId: String) {
        val updated = _uiState.value.customFilters.filterNot { it.id == presetId }
        viewModelScope.launch(Dispatchers.IO) { storage.saveCustomFilters(updated) }
        _uiState.update { current ->
            current.copy(
                customFilters = updated,
                filterThumbnails = current.filterThumbnails - presetId,
                editState = if (current.editState.filterId == presetId) {
                    current.editState.copy(filterId = "original", filterIntensity = 1f)
                } else current.editState,
            )
        }
    }

    // ---- Manual Adjustments ----

    fun updateAdjustment(param: AdjustmentParam, value: Float) {
        _uiState.update { current ->
            current.copy(
                editState = current.editState.copy(
                    adjustments = current.editState.adjustments.set(param, value),
                ),
            )
        }
    }

    fun resetAdjustment(param: AdjustmentParam) {
        commitStateChange { state ->
            state.copy(adjustments = state.adjustments.set(param, param.defaultValue))
        }
    }

    // ---- Compare Controls ----

    fun setComparingHold(active: Boolean) {
        _uiState.update { it.copy(isComparingHold = active) }
    }

    fun toggleSplitCompare() {
        _uiState.update { it.copy(isSplitCompare = !it.isSplitCompare, splitFraction = 0.5f) }
    }

    fun updateSplitFraction(fraction: Float) {
        _uiState.update { it.copy(splitFraction = fraction.coerceIn(0.05f, 0.95f)) }
    }

    // ---- Crop & Transform ----

    fun selectCropAspect(aspect: CropAspect) {
        val bmp = _uiState.value.previewBitmap ?: return
        val rotated = _uiState.value.editState.crop.rotationDegrees % 180 != 0
        val imgW = if (rotated) bmp.height.toFloat() else bmp.width.toFloat()
        val imgH = if (rotated) bmp.width.toFloat() else bmp.height.toFloat()
        val imgRatio = imgW / imgH
        val targetRatio = aspect.ratio

        commitStateChange { state ->
            if (targetRatio == null) {
                state.copy(crop = state.crop.copy(aspect = aspect))
            } else {
                val (left, top, right, bottom) = if (imgRatio > targetRatio) {
                    val cropW = (targetRatio / imgRatio).coerceIn(0.1f, 1f)
                    val margin = (1f - cropW) / 2f
                    listOf(margin, 0f, 1f - margin, 1f)
                } else {
                    val cropH = (imgRatio / targetRatio).coerceIn(0.1f, 1f)
                    val margin = (1f - cropH) / 2f
                    listOf(0f, margin, 1f, 1f - margin)
                }
                state.copy(
                    crop = state.crop.copy(
                        left = left,
                        top = top,
                        right = right,
                        bottom = bottom,
                        aspect = aspect,
                    )
                )
            }
        }
    }

    fun updateCropRect(left: Float, top: Float, right: Float, bottom: Float) {
        val minSize = 0.18f
        val safeL = left.coerceIn(0f, 1f - minSize)
        val safeT = top.coerceIn(0f, 1f - minSize)
        val safeR = right.coerceIn(safeL + minSize, 1f)
        val safeB = bottom.coerceIn(safeT + minSize, 1f)
        _uiState.update { current ->
            current.copy(
                editState = current.editState.copy(
                    crop = current.editState.crop.copy(left = safeL, top = safeT, right = safeR, bottom = safeB)
                )
            )
        }
    }

    fun rotateBy(deltaDegrees: Int) {
        commitStateChange { state ->
            val next = ((state.crop.rotationDegrees + deltaDegrees) % 360 + 360) % 360
            state.copy(crop = state.crop.copy(rotationDegrees = next))
        }
    }

    fun flipHorizontal() {
        commitStateChange { state ->
            state.copy(crop = state.crop.copy(flipHorizontal = !state.crop.flipHorizontal))
        }
    }

    fun flipVertical() {
        commitStateChange { state ->
            state.copy(crop = state.crop.copy(flipVertical = !state.crop.flipVertical))
        }
    }

    fun updateStraighten(degrees: Float) {
        _uiState.update { current ->
            current.copy(
                editState = current.editState.copy(
                    crop = current.editState.crop.copy(straightenDegrees = degrees.coerceIn(-45f, 45f))
                )
            )
        }
    }

    fun resetCrop() {
        commitStateChange { it.copy(crop = CropState()) }
    }

    // ---- Drawing Brush ----

    fun setBrushColor(colorArgb: Long) {
        _uiState.update { it.copy(brushColorArgb = colorArgb) }
    }

    fun setBrushWidth(widthFraction: Float) {
        _uiState.update { it.copy(brushWidthFraction = widthFraction.coerceIn(0.005f, 0.055f)) }
    }

    fun setBrushOpacity(opacity: Float) {
        _uiState.update { it.copy(brushOpacity = opacity.coerceIn(0.15f, 1f)) }
    }

    fun addStroke(stroke: DrawingStroke) {
        if (stroke.points.isEmpty()) return
        commitStateChange { state -> state.copy(strokes = state.strokes + stroke) }
    }

    fun undoStroke() {
        if (_uiState.value.editState.strokes.isEmpty()) return
        commitStateChange { state -> state.copy(strokes = state.strokes.dropLast(1)) }
    }

    fun clearStrokes() {
        if (_uiState.value.editState.strokes.isEmpty()) return
        commitStateChange { state -> state.copy(strokes = emptyList()) }
    }

    // ---- Text Overlays ----

    fun addTextOverlay(text: String) {
        val clean = text.trim()
        if (clean.isBlank()) return
        val item = TextOverlayItem(
            id = UUID.randomUUID().toString(),
            text = clean,
            xFraction = 0.5f,
            yFraction = 0.5f,
            scale = 1f,
            colorArgb = 0xFFFFFFFF,
            fontStyle = TextFontStyle.DISPLAY,
        )
        commitStateChange { state -> state.copy(textItems = state.textItems + item) }
        _uiState.update { it.copy(selectedTextId = item.id) }
    }

    fun selectTextOverlay(id: String?) {
        _uiState.update { it.copy(selectedTextId = id) }
    }

    fun updateSelectedText(transform: (TextOverlayItem) -> TextOverlayItem) {
        val selectedId = _uiState.value.selectedTextId ?: return
        _uiState.update { current ->
            current.copy(
                editState = current.editState.copy(
                    textItems = current.editState.textItems.map { item ->
                        if (item.id == selectedId) transform(item) else item
                    }
                )
            )
        }
    }

    fun moveTextOverlay(id: String, xFraction: Float, yFraction: Float) {
        _uiState.update { current ->
            current.copy(
                editState = current.editState.copy(
                    textItems = current.editState.textItems.map { item ->
                        if (item.id == id) item.copy(
                            xFraction = xFraction.coerceIn(0.06f, 0.94f),
                            yFraction = yFraction.coerceIn(0.06f, 0.94f),
                        ) else item
                    }
                )
            )
        }
    }

    fun deleteSelectedText() {
        val selectedId = _uiState.value.selectedTextId ?: return
        commitStateChange { state ->
            state.copy(textItems = state.textItems.filterNot { it.id == selectedId })
        }
        _uiState.update { current ->
            current.copy(selectedTextId = current.editState.textItems.lastOrNull()?.id)
        }
    }

    // ---- Frame / Matte ----

    fun selectFrameStyle(style: FrameStyle) {
        commitStateChange { state ->
            state.copy(frame = state.frame.copy(style = style))
        }
    }

    fun setFrameColor(colorArgb: Long) {
        commitStateChange { state ->
            state.copy(frame = state.frame.copy(colorArgb = colorArgb))
        }
    }

    fun setFrameCornerRadius(fraction: Float) {
        _uiState.update { current ->
            current.copy(
                editState = current.editState.copy(
                    frame = current.editState.frame.copy(cornerRadiusFraction = fraction.coerceIn(0f, 0.14f))
                )
            )
        }
    }

    fun setFrameCaption(caption: String) {
        _uiState.update { current ->
            current.copy(
                editState = current.editState.copy(
                    frame = current.editState.frame.copy(caption = caption.take(40))
                )
            )
        }
    }

    // ---- Export, Resize & MB Low Maker ----

    fun openExportSheet() {
        val current = _uiState.value
        val (baseW, baseH) = ImageProcessor.computeBaseCroppedDimensions(
            current.originalWidth.coerceAtLeast(1),
            current.originalHeight.coerceAtLeast(1),
            current.editState,
        )
        val seededOptions = if (current.exportOptions.customWidth == null || current.exportOptions.customHeight == null) {
            current.exportOptions.copy(customWidth = baseW, customHeight = baseH)
        } else {
            current.exportOptions
        }
        _uiState.update {
            it.copy(
                isExportSheetOpen = true,
                exportOptions = seededOptions,
                estimatedWidth = baseW,
                estimatedHeight = baseH,
            )
        }
        scheduleSizeEstimate()
    }

    fun closeExportSheet() {
        estimateJob?.cancel()
        _uiState.update { it.copy(isExportSheetOpen = false, isEstimatingSize = false) }
    }

    fun updateExportOptions(options: ExportOptions) {
        _uiState.update { it.copy(exportOptions = options) }
        scheduleSizeEstimate()
    }

    private fun scheduleSizeEstimate() {
        estimateJob?.cancel()
        val current = _uiState.value
        val preview = current.previewBitmap ?: return
        val options = current.exportOptions
        val editState = current.editState
        val customFilters = current.customFilters
        val origW = current.originalWidth.coerceAtLeast(preview.width)
        val origH = current.originalHeight.coerceAtLeast(preview.height)

        _uiState.update { it.copy(isEstimatingSize = true) }
        estimateJob = viewModelScope.launch {
            kotlinx.coroutines.delay(140)
            val result = withContext(Dispatchers.Default) {
                val (targetW, targetH) = ImageProcessor.computeOutputDimensions(origW, origH, editState, options)
                val rendered = ImageProcessor.renderFullBitmap(
                    source = preview,
                    state = editState,
                    customFilters = customFilters,
                    includeFrame = true,
                    includeOverlays = true,
                    applyCrop = true,
                )
                // Baseline size estimate (at high quality JPEG)
                val baseline = ImageProcessor.resizeAndCompress(
                    rendered = rendered,
                    targetW = rendered.width,
                    targetH = rendered.height,
                    options = ExportOptions(format = com.example.model.ExportFormat.JPEG, quality = 95),
                )
                val scaleToOrig = (origW.toFloat() / preview.width.coerceAtLeast(1)).coerceAtLeast(1f)
                val origEstBytes = (baseline.bytes.size.toDouble() * scaleToOrig * scaleToOrig * 0.85).toLong()
                    .coerceAtLeast(baseline.bytes.size.toLong())

                // Estimate at actual target dimensions (capped at 1440px preview speed, extrapolated if larger)
                val maxSampleDim = kotlin.math.max(targetW, targetH).coerceAtMost(1440)
                val ratio = maxSampleDim.toFloat() / kotlin.math.max(targetW, targetH).coerceAtLeast(1)
                val sampleW = kotlin.math.max(1, (targetW * ratio).toInt())
                val sampleH = kotlin.math.max(1, (targetH * ratio).toInt())

                val compressed = ImageProcessor.resizeAndCompress(
                    rendered = rendered,
                    targetW = sampleW,
                    targetH = sampleH,
                    options = options,
                )
                if (rendered !== preview) rendered.recycle()
                val extrapolationFactor = if (options.activeTargetKb != null || ratio >= 0.99f) {
                    1.0
                } else {
                    (1.0 / (ratio * ratio)).coerceIn(1.0, 6.0)
                }
                Triple(
                    origEstBytes,
                    compressed,
                    (compressed.bytes.size * extrapolationFactor).toLong(),
                )
            }
            val (origBytes, compressed, estBytes) = result
            val (finalW, finalH) = if (compressed.downscaledToFit) {
                compressed.width to compressed.height
            } else {
                ImageProcessor.computeOutputDimensions(origW, origH, editState, options)
            }
            _uiState.update {
                it.copy(
                    isEstimatingSize = false,
                    originalEstimatedBytes = origBytes,
                    estimatedBytes = estBytes,
                    estimatedWidth = finalW,
                    estimatedHeight = finalH,
                    estimatedQualityUsed = compressed.qualityUsed,
                    estimatedDownscaledToFit = compressed.downscaledToFit,
                )
            }
        }
    }

    fun saveExportToGallery() {
        val current = _uiState.value
        val source = current.activeSource ?: return
        _uiState.update { it.copy(isExporting = true) }

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val (targetW, targetH) = ImageProcessor.computeOutputDimensions(
                    current.originalWidth.coerceAtLeast(1),
                    current.originalHeight.coerceAtLeast(1),
                    current.editState,
                    current.exportOptions,
                )
                val decodeCap = maxOf(targetW, targetH).coerceIn(640, 3200)
                val base = ImageProcessor.decodeExportSource(
                    getApplication(),
                    source,
                    decodeCap,
                ) ?: return@withContext Result.failure<Pair<Uri, ImageProcessor.CompressedResult>>(
                    IllegalStateException("Could not decode source image")
                )
                val rendered = ImageProcessor.renderFullBitmap(
                    source = base,
                    state = current.editState,
                    customFilters = current.customFilters,
                    includeFrame = true,
                    includeOverlays = true,
                    applyCrop = true,
                )
                val compressed = ImageProcessor.resizeAndCompress(
                    rendered = rendered,
                    targetW = targetW,
                    targetH = targetH,
                    options = current.exportOptions,
                )
                val saveResult = ImageProcessor.saveBytesToGallery(
                    getApplication(),
                    compressed,
                    "luma_${source.displayTitle}",
                )
                if (rendered !== base) rendered.recycle()
                if (base !== current.previewBitmap) base.recycle()
                saveResult.map { it to compressed }
            }
            persistCurrentProjectSnapshot(current)
            val info = result.getOrNull()?.second
            _uiState.update {
                it.copy(
                    isExporting = false,
                    isExportSheetOpen = result.isFailure,
                    snackbarMessage = if (result.isSuccess && info != null) {
                        "Saved to Pictures/Luma · ${ImageProcessor.formatBytes(info.bytes.size.toLong())} (${info.width} × ${info.height} px)"
                    } else {
                        "Export failed: ${result.exceptionOrNull()?.message ?: "Unknown error"}"
                    },
                )
            }
        }
    }

    fun prepareShareExport() {
        val current = _uiState.value
        val source = current.activeSource ?: return
        _uiState.update { it.copy(isExporting = true) }

        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val (targetW, targetH) = ImageProcessor.computeOutputDimensions(
                    current.originalWidth.coerceAtLeast(1),
                    current.originalHeight.coerceAtLeast(1),
                    current.editState,
                    current.exportOptions,
                )
                val decodeCap = min(maxOf(targetW, targetH), 2048).coerceAtLeast(640)
                val base = ImageProcessor.decodeExportSource(getApplication(), source, decodeCap)
                    ?: return@withContext Result.failure(IllegalStateException("Could not decode image"))
                val rendered = ImageProcessor.renderFullBitmap(
                    source = base,
                    state = current.editState,
                    customFilters = current.customFilters,
                    includeFrame = true,
                    includeOverlays = true,
                    applyCrop = true,
                )
                val compressed = ImageProcessor.resizeAndCompress(
                    rendered = rendered,
                    targetW = min(targetW, rendered.width),
                    targetH = min(targetH, rendered.height),
                    options = current.exportOptions,
                )
                val uriResult = ImageProcessor.createShareUriFromBytes(getApplication(), compressed)
                if (rendered !== base) rendered.recycle()
                if (base !== current.previewBitmap) base.recycle()
                uriResult
            }
            _uiState.update {
                it.copy(
                    isExporting = false,
                    isExportSheetOpen = false,
                    pendingShareUri = result.getOrNull(),
                    snackbarMessage = if (result.isFailure) "Could not prepare image to share" else it.snackbarMessage,
                )
            }
        }
    }

    fun consumePendingShare() {
        _uiState.update { it.copy(pendingShareUri = null) }
    }

    fun showSnackbar(message: String) {
        _uiState.update { it.copy(snackbarMessage = message) }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
