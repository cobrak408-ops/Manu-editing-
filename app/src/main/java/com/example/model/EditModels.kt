package com.example.model

import androidx.annotation.DrawableRes
import kotlin.math.abs

enum class StudioDestination {
    HOME,
    EDITOR,
}

enum class EditorTab(val label: String) {
    FILTERS("Filters"),
    ADJUST("Adjust"),
    CROP("Crop"),
    DRAW("Draw"),
    TEXT("Text"),
    FRAME("Frame"),
}

enum class FilterCategory(val label: String) {
    ALL("All"),
    CLASSIC("Classic"),
    COLOR("Color"),
    FILM("Film"),
    MOOD("Mood"),
    CUSTOM("Saved"),
}

data class FilterPreset(
    val id: String,
    val name: String,
    val category: FilterCategory,
    val description: String,
    /** 4x5 Android ColorMatrix array (20 floats) representing full 100% strength look */
    val colorMatrix: FloatArray,
    /** Additional subtle effects blended proportionally by filter intensity (0..1) */
    val extraWarmth: Float = 0f,
    val extraFade: Float = 0f,
    val extraVignette: Float = 0f,
    val extraGrain: Float = 0f,
    val accentHex: Long = 0xFFF5A623,
    val isCustom: Boolean = false,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is FilterPreset) return false
        return id == other.id &&
            name == other.name &&
            category == other.category &&
            colorMatrix.contentEquals(other.colorMatrix) &&
            extraWarmth == other.extraWarmth &&
            extraFade == other.extraFade &&
            extraVignette == other.extraVignette &&
            extraGrain == other.extraGrain &&
            isCustom == other.isCustom
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + name.hashCode()
        result = 31 * result + category.hashCode()
        result = 31 * result + colorMatrix.contentHashCode()
        result = 31 * result + isCustom.hashCode()
        return result
    }
}

enum class AdjustmentParam(
    val label: String,
    val min: Float,
    val max: Float,
    val defaultValue: Float = 0f,
    val unit: String = "",
) {
    EXPOSURE("Exposure", -100f, 100f),
    BRIGHTNESS("Brightness", -100f, 100f),
    CONTRAST("Contrast", -100f, 100f),
    SATURATION("Saturation", -100f, 100f),
    VIBRANCE("Vibrance", -100f, 100f),
    WARMTH("Warmth", -100f, 100f),
    TINT("Tint", -100f, 100f),
    HIGHLIGHTS("Highlights", -100f, 100f),
    SHADOWS("Shadows", -100f, 100f),
    FADE("Fade", 0f, 100f),
    VIGNETTE("Vignette", 0f, 100f),
    GRAIN("Grain", 0f, 100f),
    BLUR("Soft Blur", 0f, 100f),
}

data class Adjustments(
    val exposure: Float = 0f,
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val saturation: Float = 0f,
    val vibrance: Float = 0f,
    val warmth: Float = 0f,
    val tint: Float = 0f,
    val highlights: Float = 0f,
    val shadows: Float = 0f,
    val fade: Float = 0f,
    val vignette: Float = 0f,
    val grain: Float = 0f,
    val blur: Float = 0f,
) {
    fun get(param: AdjustmentParam): Float = when (param) {
        AdjustmentParam.EXPOSURE -> exposure
        AdjustmentParam.BRIGHTNESS -> brightness
        AdjustmentParam.CONTRAST -> contrast
        AdjustmentParam.SATURATION -> saturation
        AdjustmentParam.VIBRANCE -> vibrance
        AdjustmentParam.WARMTH -> warmth
        AdjustmentParam.TINT -> tint
        AdjustmentParam.HIGHLIGHTS -> highlights
        AdjustmentParam.SHADOWS -> shadows
        AdjustmentParam.FADE -> fade
        AdjustmentParam.VIGNETTE -> vignette
        AdjustmentParam.GRAIN -> grain
        AdjustmentParam.BLUR -> blur
    }

    fun set(param: AdjustmentParam, value: Float): Adjustments {
        val clamped = value.coerceIn(param.min, param.max)
        return when (param) {
            AdjustmentParam.EXPOSURE -> copy(exposure = clamped)
            AdjustmentParam.BRIGHTNESS -> copy(brightness = clamped)
            AdjustmentParam.CONTRAST -> copy(contrast = clamped)
            AdjustmentParam.SATURATION -> copy(saturation = clamped)
            AdjustmentParam.VIBRANCE -> copy(vibrance = clamped)
            AdjustmentParam.WARMTH -> copy(warmth = clamped)
            AdjustmentParam.TINT -> copy(tint = clamped)
            AdjustmentParam.HIGHLIGHTS -> copy(highlights = clamped)
            AdjustmentParam.SHADOWS -> copy(shadows = clamped)
            AdjustmentParam.FADE -> copy(fade = clamped)
            AdjustmentParam.VIGNETTE -> copy(vignette = clamped)
            AdjustmentParam.GRAIN -> copy(grain = clamped)
            AdjustmentParam.BLUR -> copy(blur = clamped)
        }
    }

    val isModified: Boolean
        get() = AdjustmentParam.entries.any { abs(get(it) - it.defaultValue) > 0.4f }
}

enum class CropAspect(val label: String, val ratio: Float?) {
    FREE("Free", null),
    SQUARE("1:1", 1f),
    PORTRAIT_4_5("4:5", 4f / 5f),
    PORTRAIT_3_4("3:4", 3f / 4f),
    LANDSCAPE_4_3("4:3", 4f / 3f),
    WIDE_16_9("16:9", 16f / 9f),
}

data class CropState(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f,
    val rotationDegrees: Int = 0,
    val straightenDegrees: Float = 0f,
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val aspect: CropAspect = CropAspect.FREE,
) {
    val isModified: Boolean
        get() = left > 0.005f || top > 0.005f || right < 0.995f || bottom < 0.995f ||
            rotationDegrees % 360 != 0 || abs(straightenDegrees) > 0.2f ||
            flipHorizontal || flipVertical
}

data class StrokePoint(val x: Float, val y: Float)

data class DrawingStroke(
    val id: String,
    val points: List<StrokePoint>,
    val colorArgb: Long,
    val widthFraction: Float,
    val opacity: Float = 1f,
)

enum class TextFontStyle(val label: String) {
    DISPLAY("Studio"),
    CLEAN("Clean"),
    MONO("Mono"),
    SERIF("Editorial"),
}

data class TextOverlayItem(
    val id: String,
    val text: String,
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.5f,
    val scale: Float = 1f,
    val rotationDegrees: Float = 0f,
    val colorArgb: Long = 0xFFFFFFFF,
    val hasPillBackground: Boolean = false,
    val fontStyle: TextFontStyle = TextFontStyle.DISPLAY,
)

enum class FrameStyle(val label: String) {
    NONE("None"),
    THIN("Thin"),
    GALLERY("Gallery"),
    POLAROID("Polaroid"),
    CINEMA("Cinema"),
}

data class FrameState(
    val style: FrameStyle = FrameStyle.NONE,
    val colorArgb: Long = 0xFFF7F5EE,
    val cornerRadiusFraction: Float = 0f,
    val caption: String = "",
) {
    val isModified: Boolean
        get() = style != FrameStyle.NONE || cornerRadiusFraction > 0.005f
}

data class PhotoEditState(
    val filterId: String = "original",
    val filterIntensity: Float = 0.85f,
    val adjustments: Adjustments = Adjustments(),
    val crop: CropState = CropState(),
    val strokes: List<DrawingStroke> = emptyList(),
    val textItems: List<TextOverlayItem> = emptyList(),
    val frame: FrameState = FrameState(),
) {
    val isModified: Boolean
        get() = (filterId != "original" && filterIntensity > 0.01f) ||
            adjustments.isModified ||
            crop.isModified ||
            strokes.isNotEmpty() ||
            textItems.isNotEmpty() ||
            frame.isModified
}

sealed interface PhotoSource {
    val stableKey: String
    val displayTitle: String

    data class Sample(
        val id: String,
        @param:DrawableRes val resId: Int,
        override val displayTitle: String,
        val subtitle: String,
    ) : PhotoSource {
        override val stableKey: String get() = "sample:$id"
    }

    data class GalleryUri(
        val uriString: String,
        override val displayTitle: String,
    ) : PhotoSource {
        override val stableKey: String get() = "uri:$uriString"
    }
}

data class RecentProject(
    val id: String,
    val title: String,
    val sourceKey: String,
    val filterName: String,
    val editState: PhotoEditState,
    val lastModifiedMillis: Long,
    val thumbFilePath: String? = null,
)

enum class ExportFormat(val label: String, val extension: String, val mimeType: String) {
    JPEG("JPEG", "jpg", "image/jpeg"),
    WEBP("WEBP", "webp", "image/webp"),
    PNG("PNG", "png", "image/png"),
}

enum class ExportScale(val label: String, val maxDimension: Int?) {
    ORIGINAL("Original", null),
    HD_1920("1920 px", 1920),
    HD_1280("1280 px", 1280),
    WEB_1080("1080 px", 1080),
    SMALL_720("720 px", 720),
    CUSTOM("Custom", null),
}

enum class TargetSizePreset(val label: String, val maxKilobytes: Int?) {
    NONE("No Limit", null),
    MB_2("2 MB", 2048),
    MB_1("1 MB", 1024),
    KB_500("500 KB", 500),
    KB_250("250 KB", 250),
    KB_100("100 KB", 100),
    CUSTOM("Custom", null),
}

data class ExportOptions(
    val format: ExportFormat = ExportFormat.JPEG,
    val quality: Int = 90,
    val scale: ExportScale = ExportScale.ORIGINAL,
    val scalePercent: Int = 100,
    val customWidth: Int? = null,
    val customHeight: Int? = null,
    val lockAspectRatio: Boolean = true,
    val targetSizePreset: TargetSizePreset = TargetSizePreset.NONE,
    val customTargetKb: Int = 500,
) {
    val activeTargetKb: Int?
        get() = when (targetSizePreset) {
            TargetSizePreset.NONE -> null
            TargetSizePreset.CUSTOM -> customTargetKb.coerceIn(30, 10240)
            else -> targetSizePreset.maxKilobytes
        }
}
