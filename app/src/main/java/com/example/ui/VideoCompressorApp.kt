package com.example.ui

import com.example.R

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
import android.Manifest
import android.app.Activity
import android.app.RecoverableSecurityException
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.net.Uri
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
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
import com.example.ui.model.DeviceVideo
import com.example.ui.navigation.AppRoutes
import com.example.ui.navigation.TopLevelDestination
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.ConfigureScreen
import com.example.ui.screens.DeviceVideosScreen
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
    val libraryPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        if (grants.values.any { it }) {
            viewModel.loadDeviceVideos(context)
            navController.navigate("device_videos")
        }
    }
    val deleteIntentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) viewModel.refreshDeviceVideos(context)
    }
    val openDeviceLibrary: () -> Unit = {
        val permissions = when {
            Build.VERSION.SDK_INT >= 34 -> arrayOf(
                Manifest.permission.READ_MEDIA_VIDEO,
                Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED,
            )
            Build.VERSION.SDK_INT >= 33 -> arrayOf(Manifest.permission.READ_MEDIA_VIDEO)
            Build.VERSION.SDK_INT >= 29 -> arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
            else -> arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE,
            )
        }
        val hasReadAccess = if (Build.VERSION.SDK_INT >= 34) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VIDEO) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, permissions.first()) == PackageManager.PERMISSION_GRANTED
        }
        val hasWriteAccess = Build.VERSION.SDK_INT >= 29 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) == PackageManager.PERMISSION_GRANTED
        val hasAccess = hasReadAccess && hasWriteAccess
        if (hasAccess) {
            viewModel.loadDeviceVideos(context)
            navController.navigate("device_videos")
        } else {
            libraryPermissionLauncher.launch(permissions)
        }
    }
    val deleteDeviceVideo: (DeviceVideo) -> Unit = { video ->
        val uri = Uri.parse(video.uri)
        try {
            if (Build.VERSION.SDK_INT >= 30) {
                val request = MediaStore.createDeleteRequest(context.contentResolver, listOf(uri))
                deleteIntentLauncher.launch(IntentSenderRequest.Builder(request.intentSender).build())
            } else {
                try {
                    context.contentResolver.delete(uri, null, null)
                    viewModel.refreshDeviceVideos(context)
                } catch (securityError: SecurityException) {
                    if (Build.VERSION.SDK_INT == 29 && securityError is RecoverableSecurityException) {
                        deleteIntentLauncher.launch(
                            IntentSenderRequest.Builder(
                                securityError.userAction.actionIntent.intentSender,
                            ).build(),
                        )
                    } else {
                        throw securityError
                    }
                }
            }
        } catch (_: Exception) {
            viewModel.refreshDeviceVideos(context)
        }
    }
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
                            onOpenDeviceVideos = openDeviceLibrary,
                        )
                    }
                    composable("device_videos") {
                        DeviceVideosScreen(
                            videos = uiState.deviceVideos,
                            isLoading = uiState.isLoadingDeviceVideos,
                            error = uiState.deviceVideosError,
                            onBack = { navController.popBackStack() },
                            onRefresh = { viewModel.loadDeviceVideos(context) },
                            onSelect = { video ->
                                viewModel.setSelectedVideos(
                                    listOf(SelectedVideo(video.uri, video.displayName, video.sizeBytes)),
                                )
                                navController.navigate(AppRoutes.CONFIGURE)
                            },
                            onDelete = deleteDeviceVideo,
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
                            onOpenOutput = { outputUri ->
                                try {
                                    context.startActivity(
                                        Intent(Intent.ACTION_VIEW).apply {
                                            setDataAndType(Uri.parse(outputUri), "video/mp4")
                                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                        },
                                    )
                                } catch (_: Exception) {
                                    viewModel.showMessage(R.string.history_open_failed)
                                }
                            },
                            onDeleteEntry = viewModel::deleteHistoryEntry,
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
                            onCancelCompression = viewModel::cancelCompression,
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
