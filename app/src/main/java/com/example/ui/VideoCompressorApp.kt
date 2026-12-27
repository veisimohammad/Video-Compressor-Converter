package com.example.ui

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ui.model.AppUiState
import com.example.ui.model.SelectedVideo
import com.example.ui.navigation.AppRoutes
import com.example.ui.navigation.TopLevelDestination
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.ConfigureScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PreviewScreen
import com.example.ui.screens.QueueScreen
import com.example.ui.screens.ResultScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.state.MainViewModel

@Composable
fun VideoCompressorApp(
    uiState: AppUiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
) {
    val navController = rememberNavController()
    val context = LocalContext.current
    val videoPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            val selectedVideos = uris.map { uri ->
                try {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                } catch (_: SecurityException) {
                    // A provider may return a temporary grant only.
                }
                var displayName = uri.lastPathSegment ?: "video"
                var sizeBytes: Long? = null
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIndex >= 0) displayName = cursor.getString(nameIndex) ?: displayName
                        if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) sizeBytes = cursor.getLong(sizeIndex)
                    }
                }
                SelectedVideo(uri.toString(), displayName, sizeBytes)
            }
            viewModel.setSelectedVideos(selectedVideos)
            if (navController.currentDestination?.route == AppRoutes.HOME) navController.navigate(AppRoutes.CONFIGURE)
        }
    }
    val onPickVideo: () -> Unit = { videoPicker.launch(arrayOf("video/*")) }
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: AppRoutes.HOME
    val isTopLevelRoute = TopLevelDestination.entries.any { it.route == currentRoute }

    val navigateTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (isTopLevelRoute && !useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        windowInsets = WindowInsets.navigationBars,
                    ) {
                        TopLevelDestination.entries.forEach { destination ->
                            val selected = currentRoute == destination.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTopLevel(destination.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                        contentDescription = stringResource(destination.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(destination.labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        maxLines = 1,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.testTag(destination.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isTopLevelRoute && useNavRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ) {
                        TopLevelDestination.entries.forEach { destination ->
                            val selected = currentRoute == destination.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTopLevel(destination.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) destination.selectedIcon else destination.unselectedIcon,
                                        contentDescription = stringResource(destination.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(destination.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                    )
                                },
                                modifier = Modifier.testTag(destination.testTag),
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = AppRoutes.HOME,
                    modifier = Modifier.weight(1f),
                    enterTransition = {
                        fadeIn(animationSpec = tween(220)) +
                            slideIntoContainer(
                                AnimatedContentTransitionScope.SlideDirection.Start,
                                animationSpec = tween(220),
                            )
                    },
                    exitTransition = {
                        fadeOut(animationSpec = tween(180))
                    },
                    popEnterTransition = {
                        fadeIn(animationSpec = tween(220))
                    },
                    popExitTransition = {
                        fadeOut(animationSpec = tween(180)) +
                            slideOutOfContainer(
                                AnimatedContentTransitionScope.SlideDirection.End,
                                animationSpec = tween(220),
                            )
                    },
                ) {
                    composable(AppRoutes.HOME) {
                        HomeScreen(
                            uiState = uiState,
                            onToggleLanguage = viewModel::toggleLanguage,
                            onCycleTheme = viewModel::cycleThemeMode,
                            onSelectPreset = viewModel::selectPreset,
                            onOpenConfigure = { navController.navigate(AppRoutes.CONFIGURE) },
                            onPickVideo = onPickVideo,
                            onOpenQueue = { navigateTopLevel(AppRoutes.QUEUE) },
                        )
                    }
                    composable(AppRoutes.QUEUE) {
                        QueueScreen(
                            uiState = uiState,
                            onFilterChange = viewModel::setQueueFilter,
                            onOpenConfigure = { navController.navigate(AppRoutes.CONFIGURE) },
                        )
                    }
                    composable(AppRoutes.HISTORY) {
                        HistoryScreen(
                            uiState = uiState,
                            onOpenConfigure = { navController.navigate(AppRoutes.CONFIGURE) },
                        )
                    }
                    composable(AppRoutes.SETTINGS) {
                        SettingsScreen(
                            uiState = uiState,
                            onLanguageChange = viewModel::setLanguage,
                            onThemeChange = viewModel::setThemeMode,
                            onDefaultPresetChange = viewModel::setDefaultPreset,
                            onOpenAbout = { navController.navigate(AppRoutes.ABOUT) },
                        )
                    }
                    composable(AppRoutes.ABOUT) {
                        AboutScreen(onBack = { navController.popBackStack() })
                    }
                    composable(AppRoutes.CONFIGURE) {
                        ConfigureScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onSelectPreset = viewModel::selectPreset,
                            onSelectOutputMode = viewModel::setOutputMode,
                            onTargetSizeChange = viewModel::setTargetSizeMb,
                            onResolutionChange = viewModel::setResolutionCap,
                            onBitrateChange = viewModel::setBitrateMbps,
                            onFpsChange = viewModel::setFps,
                            onCodecChange = viewModel::setCodec,
                            onKeepAudioChange = viewModel::setKeepAudio,
                            onPickVideo = onPickVideo,
                            onOpenPreview = { navController.navigate(AppRoutes.PREVIEW) },
                            onOpenResult = {
                                viewModel.startCompression(context, uiState)
                                navController.navigate(AppRoutes.RESULT)
                            },
                        )
                    }
                    composable(AppRoutes.PREVIEW) {
                        PreviewScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onTogglePlay = viewModel::togglePreviewPlayback,
                            onSeek = viewModel::setPreviewProgress,
                            onStartCompression = {
                                viewModel.startCompression(context, uiState)
                                navController.navigate(AppRoutes.RESULT)
                            },
                        )
                    }
                    composable(AppRoutes.RESULT) {
                        ResultScreen(
                            uiState = uiState,
                            onBack = { navController.popBackStack() },
                            onDividerChange = viewModel::setCompareDividerFraction,
                            onOpenOutput = { rawUri ->
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(Uri.parse(rawUri), "video/mp4")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                runCatching { context.startActivity(intent) }
                            },
                            onShareOutput = { rawUri ->
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "video/mp4"
                                    putExtra(Intent.EXTRA_STREAM, Uri.parse(rawUri))
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(intent, null))
                            },
                            onDone = {
                                navController.navigate(AppRoutes.HOME) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        inclusive = true
                                    }
                                    launchSingleTop = true
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
