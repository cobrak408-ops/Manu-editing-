package com.example.data

import com.example.R
import com.example.model.PhotoSource

object SampleGallery {
    val samples: List<PhotoSource.Sample> = listOf(
        PhotoSource.Sample(
            id = "coastal",
            resId = R.drawable.img_sample_coastal,
            displayTitle = "Caldera Coast",
            subtitle = "Golden Hour · 4:3",
        ),
        PhotoSource.Sample(
            id = "cafe",
            resId = R.drawable.img_sample_cafe,
            displayTitle = "Morning Espresso",
            subtitle = "Street Film · 3:4",
        ),
        PhotoSource.Sample(
            id = "alpine",
            resId = R.drawable.img_sample_alpine,
            displayTitle = "Alpine Mirror",
            subtitle = "Blue Hour · 4:3",
        ),
    )

    fun findByKey(stableKey: String): PhotoSource? {
        val sampleId = stableKey.removePrefix("sample:")
        if (stableKey.startsWith("sample:")) {
            return samples.firstOrNull { it.id == sampleId }
        }
        if (stableKey.startsWith("uri:")) {
            val uri = stableKey.removePrefix("uri:")
            return PhotoSource.GalleryUri(uriString = uri, displayTitle = "Library Photo")
        }
        return null
    }
}
