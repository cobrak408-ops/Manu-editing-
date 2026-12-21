package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.FilterCatalog
import com.example.data.SampleGallery
import com.example.model.EditorTab
import com.example.model.FilterPreset
import com.example.model.PhotoSource
import com.example.model.RecentProject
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
import com.example.ui.theme.StudioSurface
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    showcaseThumbnails: Map<String, Bitmap>,
    recentProjects: List<RecentProject>,
    customFilterCount: Int,
    onPickPhoto: () -> Unit,
    onPickResizePhoto: () -> Unit,
    onOpenSample: (PhotoSource.Sample, String, EditorTab) -> Unit,
    onReopenProject: (RecentProject) -> Unit,
    onDeleteProject: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val showcasePresets = remember {
        val ids = listOf("grayscale", "sepia", "high_contrast", "vintage", "vibrant", "cine", "noir")
        ids.mapNotNull { id -> FilterCatalog.builtInFilters.firstOrNull { it.id == id } }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .drawBehind {
                // Warm darkroom ambient safelight glow in upper corner
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(AmberAccent.copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.08f),
                        radius = size.width * 0.72f,
                    ),
                    radius = size.width * 0.72f,
                    center = Offset(size.width * 0.85f, size.height * 0.08f),
                )
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(26.dp),
        ) {
            // Top Brand Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(top = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.dp, StudioBorder, RoundedCornerShape(12.dp)),
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.ic_luma_art),
                                contentDescription = "Luma logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Column {
                            Text(
                                text = "Luma",
                                style = MaterialTheme.typography.headlineMedium,
                                color = IvoryText,
                            )
                            Text(
                                text = "DARKROOM STUDIO",
                                fontFamily = JetBrainsMonoFamily,
                                fontSize = 10.sp,
                                letterSpacing = 1.6.sp,
                                color = AmberAccent,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(StudioCard)
                            .border(1.dp, StudioBorder, RoundedCornerShape(20.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    ) {
                        Text(
                            text = "${FilterCatalog.builtInFilters.size + customFilterCount} LOOKS",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = IvoryText.copy(alpha = 0.85f),
                        )
                    }
                }
            }

            // Hero Editorial Launch Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .height(238.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .border(1.dp, StudioBorder, RoundedCornerShape(24.dp))
                        .clickable(onClick = onPickPhoto)
                        .testTag("hero_open_photo_card"),
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_sample_coastal),
                        contentDescription = "Coastal sunset hero banner",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    // Deep editorial scrim for crisp typography
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        ObsidianBg.copy(alpha = 0.10f),
                                        ObsidianBg.copy(alpha = 0.42f),
                                        ObsidianBg.copy(alpha = 0.90f),
                                    ),
                                )
                            ),
                    )

                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(16.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(ObsidianBg.copy(alpha = 0.62f))
                            .border(1.dp, IvoryText.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(AmberAccent),
                        )
                        Text(
                            text = "NON-DESTRUCTIVE",
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 10.sp,
                            letterSpacing = 1.sp,
                            color = IvoryText,
                        )
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(20.dp),
                    ) {
                        Text(
                            text = "Craft every frame.",
                            style = MaterialTheme.typography.headlineMedium,
                            color = IvoryText,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Preset filters, live intensity blending, and precision color grading right on device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = IvoryText.copy(alpha = 0.78f),
                            maxLines = 2,
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Button(
                                onClick = onPickPhoto,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = AmberAccent,
                                    contentColor = OnAmber,
                                ),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("open_photo_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(
                                    text = "Open Photo",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(ObsidianBg.copy(alpha = 0.72f))
                                    .border(1.dp, IvoryText.copy(alpha = 0.28f), RoundedCornerShape(14.dp))
                                    .clickable(onClick = onPickResizePhoto)
                                    .padding(horizontal = 14.dp)
                                    .testTag("home_resize_mb_button"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Compress,
                                        contentDescription = null,
                                        tint = IvoryText,
                                        modifier = Modifier.size(17.dp),
                                    )
                                    Text(
                                        text = "Resize & MB",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = IvoryText,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Filter Library Showcase Section
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = AmberAccent,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Filter Library",
                                style = MaterialTheme.typography.titleLarge,
                                color = IvoryText,
                            )
                        }
                        Text(
                            text = "Try a look",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedText,
                        )
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(showcasePresets, key = { it.id }) { preset ->
                            HomeFilterShowcaseCard(
                                preset = preset,
                                bitmap = showcaseThumbnails[preset.id],
                                onClick = {
                                    onOpenSample(SampleGallery.samples.first(), preset.id, EditorTab.FILTERS)
                                },
                            )
                        }
                    }
                }
            }

            // Studio Sample Photos
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PhotoLibrary,
                                contentDescription = null,
                                tint = IvoryText.copy(alpha = 0.8f),
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Studio Samples",
                                style = MaterialTheme.typography.titleLarge,
                                color = IvoryText,
                            )
                        }
                        Text(
                            text = "Tap to edit",
                            style = MaterialTheme.typography.labelMedium,
                            color = MutedText,
                        )
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        items(SampleGallery.samples, key = { it.id }) { sample ->
                            SamplePhotoCard(
                                sample = sample,
                                onClick = { onOpenSample(sample, "original", EditorTab.FILTERS) },
                            )
                        }
                    }
                }
            }

            // Recent Non-Destructive Projects
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = IvoryText.copy(alpha = 0.8f),
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "Recent Edits",
                            style = MaterialTheme.typography.titleLarge,
                            color = IvoryText,
                        )
                    }

                    if (recentProjects.isEmpty()) {
                        Surface(
                            color = StudioSurface,
                            shape = RoundedCornerShape(18.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(AmberContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = AmberAccent,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Your darkroom awaits",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = IvoryText,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "Edited photos save automatically so you can revisit and adjust filters anytime.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MutedText,
                                    )
                                }
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier.navigationBarsPadding(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            recentProjects.forEach { project ->
                                RecentProjectRow(
                                    project = project,
                                    onClick = { onReopenProject(project) },
                                    onDelete = { onDeleteProject(project.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeFilterShowcaseCard(
    preset: FilterPreset,
    bitmap: Bitmap?,
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .width(114.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(StudioElevated)
            .border(1.dp, StudioBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag("home_filter_${preset.id}"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.05f)
                .background(StudioCard),
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = "${preset.name} preset preview",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Image(
                    painter = painterResource(id = R.drawable.img_sample_coastal),
                    contentDescription = preset.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Tiny color dot signature
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(Color(preset.accentHex))
                    .border(1.dp, ObsidianBg.copy(alpha = 0.6f), CircleShape),
            )
        }
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)) {
            Text(
                text = preset.name,
                style = MaterialTheme.typography.titleSmall,
                color = IvoryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = preset.category.label,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 9.sp,
                color = MutedText,
            )
        }
    }
}

@Composable
private fun SamplePhotoCard(
    sample: PhotoSource.Sample,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .width(168.dp)
            .height(210.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, StudioBorder, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag("sample_card_${sample.id}"),
    ) {
        Image(
            painter = painterResource(id = sample.resId),
            contentDescription = sample.displayTitle,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, ObsidianBg.copy(alpha = 0.86f)),
                        startY = 120f,
                    )
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(14.dp),
        ) {
            Text(
                text = sample.displayTitle,
                style = MaterialTheme.typography.titleMedium,
                color = IvoryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = sample.subtitle,
                fontFamily = JetBrainsMonoFamily,
                fontSize = 10.sp,
                color = IvoryText.copy(alpha = 0.72f),
            )
        }
    }
}

@Composable
private fun RecentProjectRow(
    project: RecentProject,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val thumbBitmap = remember(project.thumbFilePath) {
        project.thumbFilePath?.let { path ->
            val file = File(path)
            if (file.exists()) runCatching { BitmapFactory.decodeFile(path) }.getOrNull() else null
        }
    }
    val dateLabel = remember(project.lastModifiedMillis) {
        SimpleDateFormat("MMM d · h:mm a", Locale.getDefault()).format(Date(project.lastModifiedMillis))
    }

    Surface(
        color = StudioElevated,
        shape = RoundedCornerShape(16.dp),
        border = androidx.compose.foundation.BorderStroke(1.dp, StudioBorder),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("recent_project_${project.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(StudioCard),
                contentAlignment = Alignment.Center,
            ) {
                if (thumbBitmap != null) {
                    Image(
                        bitmap = thumbBitmap.asImageBitmap(),
                        contentDescription = project.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        tint = MutedText,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = project.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = IvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(AmberContainer)
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = project.filterName,
                            fontFamily = JetBrainsMonoFamily,
                            fontSize = 9.sp,
                            color = AmberAccent,
                        )
                    }
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MutedText,
                    )
                }
            }

            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_project_${project.id}"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete project ${project.title}",
                    tint = MutedText,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
