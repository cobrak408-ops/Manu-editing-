package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.PhotoSource
import com.example.model.StudioDestination
import com.example.ui.screens.EditorScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.IvoryText
import com.example.ui.theme.LumaTheme
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.StudioElevated
import com.example.viewmodel.StudioViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        setContent {
            LumaTheme(darkTheme = true) {
                val studioViewModel: StudioViewModel = viewModel()
                val uiState by studioViewModel.uiState.collectAsStateWithLifecycle()
                val context = LocalContext.current
                val snackbarHostState = remember { SnackbarHostState() }

                val openExportAfterPick = remember { androidx.compose.runtime.mutableStateOf(false) }

                // Zero-permission Android Photo Picker
                val photoPickerLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.PickVisualMedia(),
                ) { uri ->
                    val shouldOpenExport = openExportAfterPick.value
                    openExportAfterPick.value = false
                    if (uri != null) {
                        studioViewModel.openPhoto(
                            source = PhotoSource.GalleryUri(
                                uriString = uri.toString(),
                                displayTitle = "Photo Edit",
                            ),
                            openExportAfterLoad = shouldOpenExport,
                        )
                    }
                }

                // Snackbar notifications
                LaunchedEffect(uiState.snackbarMessage) {
                    val msg = uiState.snackbarMessage ?: return@LaunchedEffect
                    snackbarHostState.showSnackbar(msg)
                    studioViewModel.clearSnackbar()
                }

                LaunchedEffect(uiState.errorMessage) {
                    val err = uiState.errorMessage ?: return@LaunchedEffect
                    snackbarHostState.showSnackbar(err)
                }

                // Share exported image via FileProvider
                LaunchedEffect(uiState.pendingShareUri) {
                    val uri = uiState.pendingShareUri ?: return@LaunchedEffect
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = uiState.exportOptions.format.mimeType
                        putExtra(Intent.EXTRA_STREAM, uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Share edited photo"))
                    studioViewModel.consumePendingShare()
                }

                Scaffold(
                    containerColor = ObsidianBg,
                    contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
                    snackbarHost = {
                        SnackbarHost(hostState = snackbarHostState) { data ->
                            Snackbar(
                                snackbarData = data,
                                containerColor = StudioElevated,
                                contentColor = IvoryText,
                                actionColor = AmberAccent,
                            )
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                ) { _ ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        Crossfade(
                            targetState = uiState.destination,
                            animationSpec = tween(220),
                            label = "studio_destination",
                        ) { destination ->
                            when (destination) {
                                StudioDestination.HOME -> HomeScreen(
                                    showcaseThumbnails = uiState.homeShowcaseThumbnails,
                                    recentProjects = uiState.recentProjects,
                                    customFilterCount = uiState.customFilters.size,
                                    onPickPhoto = {
                                        openExportAfterPick.value = false
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onPickResizePhoto = {
                                        openExportAfterPick.value = true
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onOpenSample = { sample, filterId, tab ->
                                        studioViewModel.openPhoto(
                                            source = sample,
                                            initialFilterId = filterId,
                                            initialTab = tab,
                                        )
                                    },
                                    onReopenProject = studioViewModel::reopenRecentProject,
                                    onDeleteProject = studioViewModel::deleteRecentProject,
                                )

                                StudioDestination.EDITOR -> EditorScreen(
                                    uiState = uiState,
                                    viewModel = studioViewModel,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
