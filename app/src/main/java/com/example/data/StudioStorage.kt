package com.example.data

import android.content.Context
import android.graphics.Bitmap
import com.example.model.Adjustments
import com.example.model.CropAspect
import com.example.model.CropState
import com.example.model.FilterCategory
import com.example.model.FilterPreset
import com.example.model.FrameState
import com.example.model.FrameStyle
import com.example.model.PhotoEditState
import com.example.model.RecentProject
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

class StudioStorage(private val context: Context) {

    private val customFiltersFile: File
        get() = File(context.filesDir, "custom_filters.json")

    private val projectsFile: File
        get() = File(context.filesDir, "recent_projects.json")

    private val thumbsDir: File
        get() = File(context.filesDir, "thumbs").apply { if (!exists()) mkdirs() }

    fun loadCustomFilters(): List<FilterPreset> {
        if (!customFiltersFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(customFiltersFile.readText())
            List(arr.length()) { index ->
                val obj = arr.getJSONObject(index)
                val matrixArr = obj.getJSONArray("matrix")
                val matrix = FloatArray(20) { matrixArr.getDouble(it).toFloat() }
                FilterPreset(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    category = FilterCategory.CUSTOM,
                    description = obj.optString("description", "Custom saved look"),
                    colorMatrix = matrix,
                    extraWarmth = obj.optDouble("extraWarmth", 0.0).toFloat(),
                    extraFade = obj.optDouble("extraFade", 0.0).toFloat(),
                    extraVignette = obj.optDouble("extraVignette", 0.0).toFloat(),
                    extraGrain = obj.optDouble("extraGrain", 0.0).toFloat(),
                    accentHex = obj.optLong("accentHex", 0xFFF5A623),
                    isCustom = true,
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveCustomFilters(filters: List<FilterPreset>) {
        runCatching {
            val arr = JSONArray()
            filters.forEach { preset ->
                val obj = JSONObject().apply {
                    put("id", preset.id)
                    put("name", preset.name)
                    put("description", preset.description)
                    put("matrix", JSONArray().apply { preset.colorMatrix.forEach { put(it.toDouble()) } })
                    put("extraWarmth", preset.extraWarmth.toDouble())
                    put("extraFade", preset.extraFade.toDouble())
                    put("extraVignette", preset.extraVignette.toDouble())
                    put("extraGrain", preset.extraGrain.toDouble())
                    put("accentHex", preset.accentHex)
                }
                arr.put(obj)
            }
            customFiltersFile.writeText(arr.toString())
        }
    }

    fun loadRecentProjects(): List<RecentProject> {
        if (!projectsFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(projectsFile.readText())
            List(arr.length()) { index ->
                val obj = arr.getJSONObject(index)
                RecentProject(
                    id = obj.getString("id"),
                    title = obj.getString("title"),
                    sourceKey = obj.getString("sourceKey"),
                    filterName = obj.optString("filterName", "Original"),
                    editState = obj.getJSONObject("editState").toEditState(),
                    lastModifiedMillis = obj.getLong("lastModifiedMillis"),
                    thumbFilePath = obj.optString("thumbFilePath").ifBlank { null },
                )
            }.sortedByDescending { it.lastModifiedMillis }
        }.getOrDefault(emptyList())
    }

    fun saveRecentProject(project: RecentProject, thumbnail: Bitmap?): List<RecentProject> {
        val current = loadRecentProjects().filterNot { it.id == project.id }.toMutableList()
        val thumbPath = thumbnail?.let { bmp ->
            runCatching {
                val file = File(thumbsDir, "${project.id}.jpg")
                FileOutputStream(file).use { out ->
                    bmp.compress(Bitmap.CompressFormat.JPEG, 82, out)
                }
                file.absolutePath
            }.getOrNull()
        } ?: project.thumbFilePath

        val updated = project.copy(thumbFilePath = thumbPath)
        current.add(0, updated)
        val trimmed = current.take(20)
        persistProjects(trimmed)
        return trimmed
    }

    fun deleteRecentProject(projectId: String): List<RecentProject> {
        val existing = loadRecentProjects()
        val target = existing.firstOrNull { it.id == projectId }
        target?.thumbFilePath?.let { path -> runCatching { File(path).delete() } }
        val updated = existing.filterNot { it.id == projectId }
        persistProjects(updated)
        return updated
    }

    private fun persistProjects(projects: List<RecentProject>) {
        runCatching {
            val arr = JSONArray()
            projects.forEach { p ->
                val obj = JSONObject().apply {
                    put("id", p.id)
                    put("title", p.title)
                    put("sourceKey", p.sourceKey)
                    put("filterName", p.filterName)
                    put("lastModifiedMillis", p.lastModifiedMillis)
                    put("thumbFilePath", p.thumbFilePath ?: "")
                    put("editState", p.editState.toJson())
                }
                arr.put(obj)
            }
            projectsFile.writeText(arr.toString())
        }
    }

    private fun PhotoEditState.toJson(): JSONObject = JSONObject().apply {
        put("filterId", filterId)
        put("filterIntensity", filterIntensity.toDouble())
        put(
            "adjustments",
            JSONObject().apply {
                put("exposure", adjustments.exposure.toDouble())
                put("brightness", adjustments.brightness.toDouble())
                put("contrast", adjustments.contrast.toDouble())
                put("saturation", adjustments.saturation.toDouble())
                put("vibrance", adjustments.vibrance.toDouble())
                put("warmth", adjustments.warmth.toDouble())
                put("tint", adjustments.tint.toDouble())
                put("highlights", adjustments.highlights.toDouble())
                put("shadows", adjustments.shadows.toDouble())
                put("fade", adjustments.fade.toDouble())
                put("vignette", adjustments.vignette.toDouble())
                put("grain", adjustments.grain.toDouble())
                put("blur", adjustments.blur.toDouble())
            },
        )
        put(
            "crop",
            JSONObject().apply {
                put("left", crop.left.toDouble())
                put("top", crop.top.toDouble())
                put("right", crop.right.toDouble())
                put("bottom", crop.bottom.toDouble())
                put("rotationDegrees", crop.rotationDegrees)
                put("straightenDegrees", crop.straightenDegrees.toDouble())
                put("flipHorizontal", crop.flipHorizontal)
                put("flipVertical", crop.flipVertical)
                put("aspect", crop.aspect.name)
            },
        )
        put(
            "frame",
            JSONObject().apply {
                put("style", frame.style.name)
                put("colorArgb", frame.colorArgb)
                put("cornerRadiusFraction", frame.cornerRadiusFraction.toDouble())
                put("caption", frame.caption)
            },
        )
    }

    private fun JSONObject.toEditState(): PhotoEditState {
        val adjObj = optJSONObject("adjustments")
        val cropObj = optJSONObject("crop")
        val frameObj = optJSONObject("frame")
        return PhotoEditState(
            filterId = optString("filterId", "original"),
            filterIntensity = optDouble("filterIntensity", 0.85).toFloat(),
            adjustments = if (adjObj != null) {
                Adjustments(
                    exposure = adjObj.optDouble("exposure", 0.0).toFloat(),
                    brightness = adjObj.optDouble("brightness", 0.0).toFloat(),
                    contrast = adjObj.optDouble("contrast", 0.0).toFloat(),
                    saturation = adjObj.optDouble("saturation", 0.0).toFloat(),
                    vibrance = adjObj.optDouble("vibrance", 0.0).toFloat(),
                    warmth = adjObj.optDouble("warmth", 0.0).toFloat(),
                    tint = adjObj.optDouble("tint", 0.0).toFloat(),
                    highlights = adjObj.optDouble("highlights", 0.0).toFloat(),
                    shadows = adjObj.optDouble("shadows", 0.0).toFloat(),
                    fade = adjObj.optDouble("fade", 0.0).toFloat(),
                    vignette = adjObj.optDouble("vignette", 0.0).toFloat(),
                    grain = adjObj.optDouble("grain", 0.0).toFloat(),
                    blur = adjObj.optDouble("blur", 0.0).toFloat(),
                )
            } else Adjustments(),
            crop = if (cropObj != null) {
                CropState(
                    left = cropObj.optDouble("left", 0.0).toFloat(),
                    top = cropObj.optDouble("top", 0.0).toFloat(),
                    right = cropObj.optDouble("right", 1.0).toFloat(),
                    bottom = cropObj.optDouble("bottom", 1.0).toFloat(),
                    rotationDegrees = cropObj.optInt("rotationDegrees", 0),
                    straightenDegrees = cropObj.optDouble("straightenDegrees", 0.0).toFloat(),
                    flipHorizontal = cropObj.optBoolean("flipHorizontal", false),
                    flipVertical = cropObj.optBoolean("flipVertical", false),
                    aspect = runCatching { CropAspect.valueOf(cropObj.optString("aspect", "FREE")) }
                        .getOrDefault(CropAspect.FREE),
                )
            } else CropState(),
            frame = if (frameObj != null) {
                FrameState(
                    style = runCatching { FrameStyle.valueOf(frameObj.optString("style", "NONE")) }
                        .getOrDefault(FrameStyle.NONE),
                    colorArgb = frameObj.optLong("colorArgb", 0xFFF7F5EE),
                    cornerRadiusFraction = frameObj.optDouble("cornerRadiusFraction", 0.0).toFloat(),
                    caption = frameObj.optString("caption", ""),
                )
            } else FrameState(),
        )
    }
}
