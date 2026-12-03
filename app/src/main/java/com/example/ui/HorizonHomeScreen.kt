package com.example.ui

import android.app.Activity
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.model.BackdropStyle
import com.example.model.ConsoleMenu
import com.example.model.LauncherOverlay
import com.example.model.LauncherUiState
import com.example.model.OrientationMode
import com.example.ui.components.ConsoleBackdrop
import com.example.ui.components.ConsoleCardRail
import com.example.ui.components.ConsoleHeroStage
import com.example.ui.components.ConsoleTopBar
import com.example.ui.overlays.AddManualMenuDialog
import com.example.ui.overlays.AddToHomeOverlay
import com.example.ui.overlays.AppOptionsSheet
import com.example.ui.overlays.ConsoleControlCenterOverlay
import com.example.ui.overlays.ConsoleLibraryOverlay
import com.example.ui.overlays.ConsoleSearchOverlay
import com.example.ui.overlays.ConsoleSettingsOverlay
import com.example.ui.overlays.EditManualMenuDialog
import com.example.ui.theme.ConsoleError
import com.example.ui.theme.ConsoleIceCyan
import com.example.ui.theme.ConsoleObsidian
import com.example.ui.theme.ConsoleSurfaceElevated
import com.example.ui.theme.ConsoleTextPrimary
import com.example.ui.theme.ConsoleTextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val HOLD_TO_SETTINGS_MS = 1100L

@Composable
fun HorizonHomeScreen(
    viewModel: LauncherViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val activeOverlay by viewModel.activeOverlay.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val libraryFilter by viewModel.libraryFilter.collectAsStateWithLifecycle()

    var showAddMenuDialog by remember { mutableStateOf(false) }
    var editingMenu by remember { mutableStateOf<ConsoleMenu?>(null) }
    var holdProgress by remember { mutableFloatStateOf(0f) }

    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    // Apply user's selected screen orientation (Landscape / Auto / Portrait)
    val orientationMode = (uiState as? LauncherUiState.Ready)?.settings?.orientationMode
    LaunchedEffect(orientationMode) {
        val activity = context as? Activity ?: return@LaunchedEffect
        val target = when (orientationMode) {
            OrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            OrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            OrientationMode.AUTO, null -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
        }
        if (activity.requestedOrientation != target) {
            activity.requestedOrientation = target
        }
    }

    // As a real Android home launcher, Back on the root home screen stays on Home
    BackHandler(enabled = activeOverlay is LauncherOverlay.None && !showAddMenuDialog && editingMenu == null) {
        viewModel.resetFocusToHome()
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(ConsoleObsidian)
    ) {
        val isCompactHeight = maxHeight < 520.dp

        when (val state = uiState) {
            LauncherUiState.Loading -> {
                ConsoleBackdrop(
                    backdropStyle = BackdropStyle.HORIZON_BLUE,
                    customWallpaperUri = null,
                    focusedAccentArgb = null,
                    particlesEnabled = true,
                    dynamicAccentGlow = false
                )
                Column(
                    modifier = Modifier.align(Alignment.Center),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    CircularProgressIndicator(color = ConsoleIceCyan)
                    Text(
                        text = "Memuat konsol…",
                        style = MaterialTheme.typography.titleMedium,
                        color = ConsoleTextSecondary
                    )
                }
            }

            is LauncherUiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.titleMedium,
                        color = ConsoleError
                    )
                }
            }

            is LauncherUiState.Ready -> {
                ConsoleBackdrop(
                    backdropStyle = state.settings.backdropStyle,
                    customWallpaperUri = state.settings.customWallpaperUri,
                    focusedAccentArgb = state.focusedApp?.accentColorArgb,
                    particlesEnabled = state.settings.particlesEnabled,
                    dynamicAccentGlow = state.settings.dynamicAccentGlow
                )

                // Main PS5 Dashboard Stage — touch & hold open area for ~1.1s opens Settings
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(activeOverlay) {
                            if (activeOverlay !is LauncherOverlay.None) return@pointerInput
                            val touchSlop = viewConfiguration.touchSlop
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = true)
                                val startPos = down.position
                                var active = true
                                val holdJob = coroutineScope.launch {
                                    val startTime = System.currentTimeMillis()
                                    delay(160L)
                                    while (active) {
                                        val elapsed = System.currentTimeMillis() - startTime
                                        val fraction = (elapsed.toFloat() / HOLD_TO_SETTINGS_MS).coerceIn(0f, 1f)
                                        holdProgress = fraction
                                        if (fraction >= 1f) {
                                            active = false
                                            holdProgress = 0f
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            viewModel.openOverlay(LauncherOverlay.Settings)
                                            break
                                        }
                                        delay(16L)
                                    }
                                }

                                try {
                                    while (active) {
                                        val event = awaitPointerEvent(PointerEventPass.Main)
                                        val change = event.changes.firstOrNull { it.id == down.id }
                                        if (change == null || !change.pressed) {
                                            break
                                        }
                                        if ((change.position - startPos).getDistance() > touchSlop) {
                                            break
                                        }
                                    }
                                } finally {
                                    active = false
                                    holdJob.cancel()
                                    holdProgress = 0f
                                }
                            }
                        }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                            .padding(bottom = if (isCompactHeight) 8.dp else 14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            ConsoleTopBar(
                                menus = state.menus,
                                activeMenu = state.activeMenu,
                                telemetry = state.telemetry,
                                isCompactHeight = isCompactHeight,
                                onSelectMenu = viewModel::selectMenu,
                                onLongPressCustomMenu = { editingMenu = it },
                                onAddManualMenu = { showAddMenuDialog = true },
                                onOpenSearch = { viewModel.openOverlay(LauncherOverlay.Search) },
                                onOpenControlCenter = { viewModel.openOverlay(LauncherOverlay.ControlCenter) }
                            )

                            if (!isCompactHeight) {
                                Spacer(modifier = Modifier.height(2.dp))
                            }

                            ConsoleCardRail(
                                apps = state.shelfApps,
                                focusedApp = state.focusedApp,
                                showAppNames = state.settings.showAppNamesOnShelf,
                                isCompactHeight = isCompactHeight,
                                loadIcon = viewModel::loadIcon,
                                onFocusApp = { viewModel.focusApp(it.packageName) },
                                onLaunchApp = viewModel::launchApp,
                                onLongPressApp = { viewModel.openOverlay(LauncherOverlay.AppOptions(it)) },
                                onOpenAddToHome = { viewModel.openOverlay(LauncherOverlay.AddToMenu) },
                                onOpenLibrary = { viewModel.openOverlay(LauncherOverlay.Library) }
                            )
                        }

                        ConsoleHeroStage(
                            activeMenuTitle = state.activeMenu.title,
                            focusedApp = state.focusedApp,
                            totalAppsCount = state.allApps.size,
                            telemetry = state.telemetry,
                            isCompactHeight = isCompactHeight,
                            loadIcon = viewModel::loadIcon,
                            onLaunchApp = viewModel::launchApp,
                            onOpenOptions = { viewModel.openOverlay(LauncherOverlay.AppOptions(it)) },
                            onSetDefaultLauncher = viewModel::openDefaultLauncherChooser,
                            onOpenAddToHome = { viewModel.openOverlay(LauncherOverlay.AddToMenu) },
                            onOpenLibrary = { viewModel.openOverlay(LauncherOverlay.Library) }
                        )
                    }

                    // Visual feedback pill when touching and holding the page to open Settings
                    AnimatedVisibility(
                        visible = holdProgress > 0.05f,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 20.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(ConsoleSurfaceElevated.copy(alpha = 0.92f))
                                .border(1.dp, ConsoleIceCyan.copy(alpha = 0.65f), RoundedCornerShape(50))
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                progress = { holdProgress },
                                color = ConsoleIceCyan,
                                trackColor = Color.White.copy(alpha = 0.16f),
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(R.string.hold_progress_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = ConsoleTextPrimary
                            )
                        }
                    }
                }

                // Dialogs for creating & managing manual top menus
                if (showAddMenuDialog) {
                    AddManualMenuDialog(
                        onConfirm = viewModel::addCustomMenu,
                        onDismiss = { showAddMenuDialog = false }
                    )
                }

                val menuToEdit = editingMenu
                if (menuToEdit != null) {
                    EditManualMenuDialog(
                        menu = menuToEdit,
                        onRename = { newTitle -> viewModel.renameCustomMenu(menuToEdit.id, newTitle) },
                        onDelete = { viewModel.deleteCustomMenu(menuToEdit.id) },
                        onDismiss = { editingMenu = null }
                    )
                }

                // Animated Overlays (AddToMenu, Library, Search, Control Center, Settings)
                AnimatedVisibility(
                    visible = activeOverlay is LauncherOverlay.AddToMenu,
                    enter = fadeIn() + slideInVertically { it / 12 },
                    exit = fadeOut() + slideOutVertically { it / 12 }
                ) {
                    AddToHomeOverlay(
                        activeMenuTitle = state.activeMenu.title,
                        allApps = state.allApps,
                        loadIcon = viewModel::loadIcon,
                        onToggleAppInMenu = viewModel::toggleAppInActiveMenu,
                        onClose = viewModel::closeOverlay
                    )
                }

                AnimatedVisibility(
                    visible = activeOverlay is LauncherOverlay.Library,
                    enter = fadeIn() + slideInVertically { it / 12 },
                    exit = fadeOut() + slideOutVertically { it / 12 }
                ) {
                    ConsoleLibraryOverlay(
                        allApps = state.allApps,
                        filter = libraryFilter,
                        loadIcon = viewModel::loadIcon,
                        onSelectFilter = viewModel::selectLibraryFilter,
                        onLaunchApp = viewModel::launchApp,
                        onLongPressApp = { viewModel.openOverlay(LauncherOverlay.AppOptions(it)) },
                        onUnhideApp = { viewModel.setAppHidden(it, hidden = false) },
                        onClose = viewModel::closeOverlay
                    )
                }

                AnimatedVisibility(
                    visible = activeOverlay is LauncherOverlay.Search,
                    enter = fadeIn() + slideInVertically { it / 12 },
                    exit = fadeOut() + slideOutVertically { it / 12 }
                ) {
                    ConsoleSearchOverlay(
                        allApps = state.allApps,
                        query = searchQuery,
                        loadIcon = viewModel::loadIcon,
                        onQueryChange = viewModel::updateSearchQuery,
                        onLaunchApp = viewModel::launchApp,
                        onClose = viewModel::closeOverlay
                    )
                }

                AnimatedVisibility(
                    visible = activeOverlay is LauncherOverlay.ControlCenter,
                    enter = fadeIn() + slideInVertically { it / 10 },
                    exit = fadeOut() + slideOutVertically { it / 10 }
                ) {
                    ConsoleControlCenterOverlay(
                        telemetry = state.telemetry,
                        totalAppsCount = state.allApps.size,
                        orientationMode = state.settings.orientationMode,
                        onToggleLandscapeMode = {
                            val next = if (state.settings.orientationMode == OrientationMode.LANDSCAPE) {
                                OrientationMode.AUTO
                            } else {
                                OrientationMode.LANDSCAPE
                            }
                            viewModel.updateOrientationMode(next)
                        },
                        onOpenSystemSetting = viewModel::openSystemSetting,
                        onSetDefaultLauncher = viewModel::openDefaultLauncherChooser,
                        onClose = viewModel::closeOverlay
                    )
                }

                AnimatedVisibility(
                    visible = activeOverlay is LauncherOverlay.Settings,
                    enter = fadeIn() + slideInVertically { it / 10 },
                    exit = fadeOut() + slideOutVertically { it / 10 }
                ) {
                    ConsoleSettingsOverlay(
                        settings = state.settings,
                        hiddenCount = state.allApps.count { it.isHidden },
                        onSelectOrientationMode = viewModel::updateOrientationMode,
                        onSelectBackdropStyle = viewModel::updateBackdropStyle,
                        onCustomWallpaperPicked = viewModel::updateCustomWallpaper,
                        onToggleParticles = viewModel::setParticlesEnabled,
                        onToggleDynamicGlow = viewModel::setDynamicAccentGlow,
                        onToggleShowNames = viewModel::setShowAppNamesOnShelf,
                        onClearHiddenApps = viewModel::clearAllHidden,
                        onSetDefaultLauncher = viewModel::openDefaultLauncherChooser,
                        onClose = viewModel::closeOverlay
                    )
                }

                val optionsOverlay = activeOverlay as? LauncherOverlay.AppOptions
                if (optionsOverlay != null) {
                    AppOptionsSheet(
                        app = optionsOverlay.app,
                        activeMenuTitle = state.activeMenu.title,
                        onToggleInMenu = { viewModel.toggleAppInActiveMenu(optionsOverlay.app) },
                        onTogglePin = { viewModel.togglePin(optionsOverlay.app) },
                        onSetCategory = { cat -> viewModel.setAppCategory(optionsOverlay.app, cat) },
                        onToggleHide = {
                            viewModel.setAppHidden(optionsOverlay.app, !optionsOverlay.app.isHidden)
                        },
                        onOpenAppInfo = { viewModel.openAppInfo(optionsOverlay.app.packageName) },
                        onDismiss = viewModel::closeOverlay
                    )
                }
            }
        }
    }
}
