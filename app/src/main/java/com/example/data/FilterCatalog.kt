package com.example.data

import android.graphics.ColorMatrix
import com.example.model.FilterCategory
import com.example.model.FilterPreset

object FilterCatalog {

    val identityMatrix: FloatArray = floatArrayOf(
        1f, 0f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f, 0f,
        0f, 0f, 1f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f,
    )

    private fun compose(vararg builders: ColorMatrix.() -> Unit): FloatArray {
        val result = ColorMatrix()
        builders.forEach { block ->
            val step = ColorMatrix()
            step.block()
            result.postConcat(step)
        }
        return result.array.copyOf()
    }

    private fun scaleContrast(matrix: ColorMatrix, contrast: Float, offset: Float = 0f) {
        val t = (1f - contrast) * 128f + offset
        matrix.set(
            floatArrayOf(
                contrast, 0f, 0f, 0f, t,
                0f, contrast, 0f, 0f, t,
                0f, 0f, contrast, 0f, t,
                0f, 0f, 0f, 1f, 0f,
            )
        )
    }

    private fun channelMix(
        matrix: ColorMatrix,
        rR: Float = 1f, rG: Float = 0f, rB: Float = 0f, rOff: Float = 0f,
        gR: Float = 0f, gG: Float = 1f, gB: Float = 0f, gOff: Float = 0f,
        bR: Float = 0f, bG: Float = 0f, bB: Float = 1f, bOff: Float = 0f,
    ) {
        matrix.set(
            floatArrayOf(
                rR, rG, rB, 0f, rOff,
                gR, gG, gB, 0f, gOff,
                bR, bG, bB, 0f, bOff,
                0f, 0f, 0f, 1f, 0f,
            )
        )
    }

    val builtInFilters: List<FilterPreset> = listOf(
        FilterPreset(
            id = "original",
            name = "Original",
            category = FilterCategory.CLASSIC,
            description = "Unfiltered natural camera rendition",
            colorMatrix = identityMatrix.copyOf(),
            accentHex = 0xFF8B8A93,
        ),
        FilterPreset(
            id = "grayscale",
            name = "Grayscale",
            category = FilterCategory.CLASSIC,
            description = "Balanced neutral monochrome luminance",
            colorMatrix = compose(
                { setSaturation(0f) },
                { scaleContrast(this, 1.08f, 2f) },
            ),
            accentHex = 0xFFD4D4DC,
        ),
        FilterPreset(
            id = "sepia",
            name = "Sepia",
            category = FilterCategory.CLASSIC,
            description = "Warm archival darkroom print tone",
            colorMatrix = compose(
                {
                    channelMix(
                        this,
                        rR = 0.393f, rG = 0.769f, rB = 0.189f, rOff = 8f,
                        gR = 0.349f, gG = 0.686f, gB = 0.168f, gOff = 2f,
                        bR = 0.272f, bG = 0.534f, bB = 0.131f, bOff = -6f,
                    )
                },
                { scaleContrast(this, 1.04f) },
            ),
            extraVignette = 24f,
            accentHex = 0xFFD49A5E,
        ),
        FilterPreset(
            id = "high_contrast",
            name = "High Contrast",
            category = FilterCategory.CLASSIC,
            description = "Deep ink blacks and crisp luminous highlights",
            colorMatrix = compose(
                { setSaturation(1.06f) },
                { scaleContrast(this, 1.38f, -2f) },
            ),
            extraVignette = 16f,
            accentHex = 0xFFF4F3EE,
        ),
        FilterPreset(
            id = "vintage",
            name = "Vintage",
            category = FilterCategory.FILM,
            description = "Soft faded 70s film with warm amber shadows",
            colorMatrix = compose(
                { setSaturation(0.76f) },
                {
                    channelMix(
                        this,
                        rR = 1.05f, rG = 0.04f, rB = 0f, rOff = 14f,
                        gR = 0.01f, gG = 0.99f, gB = 0.02f, gOff = 9f,
                        bR = -0.02f, bG = 0.03f, bB = 0.86f, bOff = 12f,
                    )
                },
                { scaleContrast(this, 0.92f, 4f) },
            ),
            extraFade = 28f,
            extraVignette = 32f,
            extraGrain = 24f,
            accentHex = 0xFFE5A158,
        ),
        FilterPreset(
            id = "vibrant",
            name = "Vibrant",
            category = FilterCategory.COLOR,
            description = "Punchy vivid saturation and sunlit clarity",
            colorMatrix = compose(
                { setSaturation(1.48f) },
                { scaleContrast(this, 1.12f, 2f) },
                {
                    channelMix(
                        this,
                        rR = 1.03f, rOff = 2f,
                        gG = 1.02f,
                        bB = 1.04f, bOff = 2f,
                    )
                },
            ),
            accentHex = 0xFFFF6E7F,
        ),
        FilterPreset(
            id = "portra",
            name = "Portra",
            category = FilterCategory.FILM,
            description = "Soft golden skin tones and creamy pastel whites",
            colorMatrix = compose(
                { setSaturation(0.94f) },
                {
                    channelMix(
                        this,
                        rR = 1.04f, rG = 0.02f, rOff = 8f,
                        gG = 1.01f, gOff = 5f,
                        bB = 0.96f, bOff = 2f,
                    )
                },
                { scaleContrast(this, 0.96f, 6f) },
            ),
            extraFade = 12f,
            extraGrain = 12f,
            accentHex = 0xFFF2C29B,
        ),
        FilterPreset(
            id = "velvia",
            name = "Velvia",
            category = FilterCategory.COLOR,
            description = "Rich emerald greens and sapphire slide color",
            colorMatrix = compose(
                { setSaturation(1.38f) },
                { scaleContrast(this, 1.22f, -4f) },
                {
                    channelMix(
                        this,
                        rR = 1.02f,
                        gG = 1.06f, gB = -0.02f,
                        bG = 0.02f, bB = 1.08f,
                    )
                },
            ),
            accentHex = 0xFF47C59E,
        ),
        FilterPreset(
            id = "cine",
            name = "Cine",
            category = FilterCategory.MOOD,
            description = "Teal cinema shadows paired with warm highlights",
            colorMatrix = compose(
                { setSaturation(0.90f) },
                { scaleContrast(this, 1.18f, -6f) },
                {
                    channelMix(
                        this,
                        rR = 1.02f, rG = 0.02f, rB = -0.04f, rOff = -2f,
                        gR = -0.02f, gG = 1.02f, gB = 0.03f, gOff = 4f,
                        bR = -0.06f, bG = 0.06f, bB = 1.12f, bOff = 12f,
                    )
                },
            ),
            extraVignette = 22f,
            accentHex = 0xFF4FA8C9,
        ),
        FilterPreset(
            id = "noir",
            name = "Noir",
            category = FilterCategory.MOOD,
            description = "Dramatic silver-screen black and white",
            colorMatrix = compose(
                {
                    channelMix(
                        this,
                        rR = 0.36f, rG = 0.52f, rB = 0.12f,
                        gR = 0.36f, gG = 0.52f, gB = 0.12f,
                        bR = 0.36f, bG = 0.52f, bB = 0.12f,
                    )
                },
                { scaleContrast(this, 1.48f, -12f) },
            ),
            extraVignette = 42f,
            extraGrain = 26f,
            accentHex = 0xFF7D7E8A,
        ),
        FilterPreset(
            id = "nordic",
            name = "Nordic",
            category = FilterCategory.COLOR,
            description = "Airy cool winter light and muted slate hues",
            colorMatrix = compose(
                { setSaturation(0.68f) },
                { scaleContrast(this, 1.05f, 8f) },
                {
                    channelMix(
                        this,
                        rR = 0.94f, rOff = -4f,
                        gG = 0.99f, gOff = 2f,
                        bB = 1.12f, bOff = 14f,
                    )
                },
            ),
            extraFade = 14f,
            accentHex = 0xFF9AC0E0,
        ),
        FilterPreset(
            id = "matte",
            name = "Matte",
            category = FilterCategory.FILM,
            description = "Lifted charcoal blacks with editorial restraint",
            colorMatrix = compose(
                { setSaturation(0.84f) },
                { scaleContrast(this, 0.88f, 18f) },
                {
                    channelMix(
                        this,
                        rR = 1.02f, rOff = 4f,
                        gG = 1.00f, gOff = 3f,
                        bB = 0.96f, bOff = 6f,
                    )
                },
            ),
            extraFade = 34f,
            accentHex = 0xFFA69888,
        ),
    )

    fun findById(id: String, customFilters: List<FilterPreset>): FilterPreset {
        return builtInFilters.firstOrNull { it.id == id }
            ?: customFilters.firstOrNull { it.id == id }
            ?: builtInFilters.first()
    }

    /** Linearly interpolate between identity matrix and target preset matrix by [intensity] (0..1) */
    fun interpolateMatrix(target: FloatArray, intensity: Float): FloatArray {
        val t = intensity.coerceIn(0f, 1f)
        val out = FloatArray(20)
        for (i in 0 until 20) {
            out[i] = identityMatrix[i] + (target[i] - identityMatrix[i]) * t
        }
        return out
    }
}
