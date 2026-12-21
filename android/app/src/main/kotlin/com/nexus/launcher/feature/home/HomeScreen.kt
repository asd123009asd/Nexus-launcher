package com.nexus.launcher.feature.home

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexus.launcher.core.data.AppCategory
import com.nexus.launcher.core.data.BackupPreview
import com.nexus.launcher.core.data.BuiltInWidgetKind
import com.nexus.launcher.core.data.DockAdvancedConfig
import com.nexus.launcher.core.data.DockPosition
import com.nexus.launcher.core.data.DrawerSortOrder
import com.nexus.launcher.core.data.ExtractedPalette
import com.nexus.launcher.core.data.FloatingUtilitiesConfig
import com.nexus.launcher.core.data.GestureAction
import com.nexus.launcher.core.data.GestureBinding
import com.nexus.launcher.core.data.GestureConfig
import com.nexus.launcher.core.data.GestureSlot
import com.nexus.launcher.core.data.HomeLayoutConfig
import com.nexus.launcher.core.data.LaunchableApp
import com.nexus.launcher.core.data.LauncherWidgetConfig
import com.nexus.launcher.core.data.MonitorRefreshInterval
import com.nexus.launcher.core.data.PrivacyControlsConfig
import com.nexus.launcher.core.data.QuickTileId
import com.nexus.launcher.core.data.SmartSearchResult
import com.nexus.launcher.core.data.WallpaperCropMode
import com.nexus.launcher.core.data.WallpaperTarget
import com.nexus.launcher.core.data.WeatherLocationConfig
import com.nexus.launcher.core.design.LocalNexusAppearance
import com.nexus.launcher.core.design.ResolvedAppearance
import com.nexus.launcher.core.motion.MotionConfig
import com.nexus.launcher.core.theme.LocalNexusThemeSpec
import com.nexus.launcher.core.theme.NexusThemeSpec
import com.nexus.launcher.core.theme.ThemeMode
import com.nexus.launcher.core.widgets.AppWidgetHostManager
import com.nexus.launcher.feature.appdrawer.AppDrawerOverlay
import com.nexus.launcher.feature.controlcenter.ControlCenterOverlay
import com.nexus.launcher.feature.desktop.DesktopModeOverlay
import com.nexus.launcher.feature.home.components.DefaultLauncherCard
import com.nexus.launcher.feature.home.components.FloatingDock
import com.nexus.launcher.feature.home.components.FloatingStatusBar
import com.nexus.launcher.feature.home.components.HomeEditSheet
import com.nexus.launcher.feature.media.MediaCenterOverlay
import com.nexus.launcher.feature.monitor.SystemMonitorOverlay
import com.nexus.launcher.feature.notifications.NotificationCenterOverlay
import com.nexus.launcher.feature.settings.SettingsCenterOverlay
import com.nexus.launcher.feature.utilities.FloatingUtilitiesLayer
import com.nexus.launcher.feature.wallpaper.WallpaperEngineOverlay
import com.nexus.launcher.feature.widgets.WidgetBoard
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    appWidgetHostManager: AppWidgetHostManager,
    onLoadIcon: suspend (String) -> ImageBitmap?,
    onLoadWallpaperPreview: suspend (String) -> Bitmap?,
    onToggleClockFormat: () -> Unit,
    onOpenDrawer: () -> Unit,
    onCloseDrawer: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onCloseControlCenter: () -> Unit,
    onOpenWallpaperEngine: () -> Unit,
    onCloseWallpaperEngine: () -> Unit,
    onOpenSettingsCenter: () -> Unit,
    onCloseSettingsCenter: () -> Unit,
    onSetEditMode: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: (String) -> Unit,
    onClearSearchHistory: () -> Unit,
    onCategoryChange: (AppCategory) -> Unit,
    onSortChange: (DrawerSortOrder) -> Unit,
    onToggleShowHidden: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onToggleDockPin: (String) -> Unit,
    onToggleHidden: (String) -> Unit,
    onReorderDock: (Int, Int) -> Unit,
    onUpdateDockStyle: (Float?, Int?, Int?, Int?, Int?, Boolean?) -> Unit,
    onUpdateDrawerLayout: (Int?, Int?, Boolean?) -> Unit,
    onLaunchApp: (String) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onDismissDefaultBanner: () -> Unit,
    onToggleControlCenterExpanded: () -> Unit,
    onToggleDarkTheme: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onMoveQuickTile: (QuickTileId, Int) -> Unit,
    onToggleQuickTileVisibility: (QuickTileId) -> Unit,
    onOpenTileAction: (QuickTileId) -> Unit,
    onOpenWriteSettings: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onOpenAppDetails: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onRefreshDiagnostics: () -> Unit,
    onAddBuiltInWidget: (BuiltInWidgetKind) -> Unit,
    onAddAndroidAppWidget: () -> Unit,
    onUpdateWidget: (LauncherWidgetConfig) -> Unit,
    onRemoveWidget: (String) -> Unit,
    onMoveWidget: (Int, Int) -> Unit,
    onSaveWeatherLocation: (WeatherLocationConfig) -> Unit,
    onRefreshWeather: () -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onRequestMediaAccess: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaToggle: () -> Unit,
    onMediaNext: () -> Unit,
    onSelectWallpaperKey: (String) -> Unit,
    onPickLocalPhoto: () -> Unit,
    onToggleFavoriteWallpaper: (String) -> Unit,
    onApplyWallpaper: (String, WallpaperTarget, WallpaperCropMode) -> Unit,
    onApplyPalette: (ExtractedPalette) -> Unit,
    onResetPalette: () -> Unit,
    // Phase 4 callbacks
    onSelectThemeMode: (ThemeMode) -> Unit,
    onApplyThemePreset: (NexusThemeSpec) -> Unit,
    onUpdateCustomThemeSpec: (NexusThemeSpec) -> Unit,
    onSaveCustomTheme: (String, NexusThemeSpec) -> Unit,
    onDeleteSavedTheme: (String) -> Unit,
    onApplyExtractedPaletteFromSettings: () -> Unit,
    onImportThemeJson: () -> Unit,
    onExportThemeJson: () -> Unit,
    onUpdateAppearance: (ResolvedAppearance) -> Unit,
    onUpdateHomeLayout: (HomeLayoutConfig) -> Unit,
    onRestoreDefaultLayout: () -> Unit,
    onUpdateDockAdvanced: (DockAdvancedConfig) -> Unit,
    onToggleDockLabels: (Boolean) -> Unit,
    onUpdateMotion: (MotionConfig) -> Unit,
    onUpdateGestures: (GestureConfig) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onConfirmRestoreBackup: (BackupPreview) -> Unit,
    onDismissBackupPreview: () -> Unit,
    onResetAllPhase4: () -> Unit,
    // Phase 5 callbacks
    onOpenSystemMonitor: () -> Unit,
    onCloseSystemMonitor: () -> Unit,
    onSelectMonitorRefresh: (MonitorRefreshInterval) -> Unit,
    onRefreshSystemStatus: () -> Unit,
    onOpenNotificationCenter: () -> Unit,
    onCloseNotificationCenter: () -> Unit,
    onToggleGroupNotifications: (Boolean) -> Unit,
    onOpenNotification: (String) -> Unit,
    onDismissNotification: (String) -> Unit,
    onClearAllNotifications: () -> Unit,
    onOpenMediaCenter: () -> Unit,
    onCloseMediaCenter: () -> Unit,
    onMediaSeekTo: (Long) -> Unit,
    onOpenDesktopMode: () -> Unit,
    onCloseDesktopMode: () -> Unit,
    onToggleDesktopAutoLaunch: (Boolean) -> Unit,
    onRefreshDisplays: () -> Unit,
    onLaunchDesktopPresentation: (Int) -> Unit,
    onStopDesktopPresentation: () -> Unit,
    onTogglePlugin: (String, Boolean) -> Unit,
    onToggleAutomationGlobal: (Boolean) -> Unit,
    onToggleAutomationRule: (String, Boolean) -> Unit,
    onEvaluateAutomationNow: () -> Unit,
    onUpdateFloatingUtilities: (FloatingUtilitiesConfig) -> Unit,
    onUpdatePrivacyControls: (PrivacyControlsConfig) -> Unit,
    onRequestContactsPermission: () -> Unit,
    onBuildSmartSearch: (String) -> List<SmartSearchResult>,
    onSmartResultClick: (SmartSearchResult) -> Unit,
    onDismissMessage: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalNexusThemeSpec.current
    val appearance = LocalNexusAppearance.current
    val layout = state.phase4.homeLayout
    val gestures = state.phase4.gestures
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val edgeGuardPx = with(density) { 48.dp.toPx() }
    var cumulativeDragY by remember { mutableFloatStateOf(0f) }
    var dragStartedInSystemEdge by remember { mutableStateOf(false) }

    fun executeGesture(binding: GestureBinding) {
        when (binding.action) {
            GestureAction.OPEN_DRAWER, GestureAction.OPEN_SEARCH -> onOpenDrawer()
            GestureAction.OPEN_CONTROL_CENTER -> onOpenControlCenter()
            GestureAction.OPEN_SETTINGS -> onOpenSettingsCenter()
            GestureAction.OPEN_WALLPAPERS -> onOpenWallpaperEngine()
            GestureAction.OPEN_EDIT_MODE -> onSetEditMode(true)
            GestureAction.NEXT_PAGE -> scope.launch {
                pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(2))
            }
            GestureAction.PREV_PAGE -> scope.launch {
                pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
            }
            GestureAction.LAUNCH_APP -> {
                if (binding.targetPackage.isNotBlank()) onLaunchApp(binding.targetPackage)
            }
            GestureAction.NONE -> Unit
        }
    }

    val timePattern = if (state.settings.clock24Hour) "HH:mm" else "h:mm"
    val timeText = remember(state.now, timePattern) {
        state.now.format(DateTimeFormatter.ofPattern(timePattern))
    }
    val periodText = remember(state.now, state.settings.clock24Hour) {
        if (state.settings.clock24Hour) "" else state.now.format(DateTimeFormatter.ofPattern("a"))
    }
    val shortDate = remember(state.now) {
        state.now.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
    }
    val fullDate = remember(state.now) {
        state.now.format(DateTimeFormatter.ofPattern("EEEE, MMMM d"))
    }

    val favoriteApps = remember(state.allApps, state.settings.favoritePackages, state.settings.hiddenPackages) {
        state.allApps.filter {
            it.packageName in state.settings.favoritePackages && it.packageName !in state.settings.hiddenPackages
        }
    }

    val anyOverlayOpen = state.isDrawerOpen || state.isControlCenterOpen ||
        state.isWallpaperEngineOpen || state.isSettingsOpen ||
        state.isSystemMonitorOpen || state.isNotificationCenterOpen ||
        state.isMediaCenterOpen || state.isDesktopModeOpen

    val dockBottomExtraPadding = when (layout.dockPosition) {
        DockPosition.BOTTOM -> 0.dp
        DockPosition.FLOATING_HIGH -> 18.dp
        DockPosition.COMPACT -> 0.dp
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        theme.background.copy(alpha = appearance.backgroundDim.coerceIn(0f, 0.78f)),
                        theme.background.copy(alpha = (appearance.backgroundDim * 0.45f).coerceIn(0f, 0.5f)),
                        theme.background.copy(alpha = (appearance.backgroundDim + 0.34f).coerceIn(0.25f, 0.88f))
                    )
                )
            )
            .pointerInput(anyOverlayOpen, state.isEditMode, gestures, edgeGuardPx) {
                if (anyOverlayOpen || state.isEditMode) return@pointerInput
                detectVerticalDragGestures(
                    onDragStart = { start ->
                        cumulativeDragY = 0f
                        // Avoid stealing Android system navigation edge gestures (top shade / bottom home bar).
                        dragStartedInSystemEdge = start.y < edgeGuardPx || start.y > (size.height - edgeGuardPx)
                    },
                    onVerticalDrag = { _, dragAmount ->
                        if (!dragStartedInSystemEdge) cumulativeDragY += dragAmount
                    },
                    onDragEnd = {
                        if (!dragStartedInSystemEdge) {
                            when {
                                cumulativeDragY < -110f -> executeGesture(gestures.bindingFor(GestureSlot.SWIPE_UP))
                                cumulativeDragY > 110f -> executeGesture(gestures.bindingFor(GestureSlot.SWIPE_DOWN))
                            }
                        }
                        cumulativeDragY = 0f
                        dragStartedInSystemEdge = false
                    }
                )
            }
            .combinedClickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
                onDoubleClick = {
                    if (!anyOverlayOpen) executeGesture(gestures.bindingFor(GestureSlot.DOUBLE_TAP))
                },
                onLongClick = {
                    if (!anyOverlayOpen) executeGesture(gestures.bindingFor(GestureSlot.LONG_PRESS))
                }
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .displayCutoutPadding()
                .padding(horizontal = layout.pageMarginDp.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(modifier = Modifier.clickable(onClick = onOpenControlCenter)) {
                FloatingStatusBar(
                    dateLabel = shortDate,
                    status = state.status,
                    isDefaultHome = state.isDefaultLauncher
                )
            }

            HorizontalPager(
                state = pagerState,
                userScrollEnabled = gestures.bindingFor(GestureSlot.SWIPE_LEFT).action != GestureAction.NONE ||
                    gestures.bindingFor(GestureSlot.SWIPE_RIGHT).action != GestureAction.NONE,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
                when (page) {
                    0 -> HeroClockHomePage(
                        timeText = timeText,
                        periodText = periodText,
                        fullDate = fullDate,
                        showDefaultBanner = !state.isDefaultLauncher && !state.settings.dismissDefaultBanner,
                        onToggleClockFormat = onToggleClockFormat,
                        onOpenDrawer = onOpenDrawer,
                        onOpenControlCenter = onOpenControlCenter,
                        onOpenWallpaperEngine = onOpenWallpaperEngine,
                        onOpenSettingsCenter = onOpenSettingsCenter,
                        onSetDefaultLauncher = onSetDefaultLauncher,
                        onDismissDefaultBanner = onDismissDefaultBanner
                    )

                    1 -> WidgetBoard(
                        now = state.now,
                        widgets = state.desktopSettings.widgets,
                        status = state.status,
                        weatherState = state.weatherState,
                        weatherLocation = state.desktopSettings.weatherLocation,
                        hasCalendarPermission = state.hasCalendarPermission,
                        upcomingEvents = state.upcomingEvents,
                        mediaState = state.mediaState,
                        appWidgetHostManager = appWidgetHostManager,
                        isEditMode = state.isEditMode,
                        onAddBuiltInWidget = onAddBuiltInWidget,
                        onAddAndroidAppWidget = onAddAndroidAppWidget,
                        onUpdateWidget = onUpdateWidget,
                        onRemoveWidget = onRemoveWidget,
                        onMoveWidget = onMoveWidget,
                        onSaveWeatherLocation = onSaveWeatherLocation,
                        onRefreshWeather = onRefreshWeather,
                        onRequestCalendarPermission = onRequestCalendarPermission,
                        onRequestMediaAccess = onRequestMediaAccess,
                        onMediaPrev = onMediaPrev,
                        onMediaToggle = onMediaToggle,
                        onMediaNext = onMediaNext
                    )

                    else -> FavoritesHomePage(
                        favorites = favoriteApps,
                        layout = layout,
                        onLoadIcon = onLoadIcon,
                        onLaunchApp = onLaunchApp,
                        onRemoveFavorite = onToggleFavorite,
                        onOpenDrawer = onOpenDrawer
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = dockBottomExtraPadding),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val toastMessage = state.errorMessage ?: state.infoMessage
                if (toastMessage != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(theme.surface.copy(alpha = 0.94f))
                            .border(1.dp, theme.border, RoundedCornerShape(16.dp))
                            .clickable(onClick = onDismissMessage)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = toastMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = theme.textPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "OK",
                            style = MaterialTheme.typography.labelLarge,
                            color = theme.primary
                        )
                    }
                }

                // Phase 5 In-Launcher Floating Utilities (no SYSTEM_ALERT_WINDOW needed)
                FloatingUtilitiesLayer(
                    config = state.phase5.floatingUtilities,
                    timeText = timeText,
                    mediaState = state.mediaState,
                    unreadNotificationCount = state.notificationFeed.items.size,
                    onOpenSearch = onOpenDrawer,
                    onOpenControlCenter = onOpenControlCenter,
                    onOpenMonitor = onOpenSystemMonitor,
                    onOpenNotifications = onOpenNotificationCenter,
                    onOpenMedia = onOpenMediaCenter,
                    onOpenDesktop = onOpenDesktopMode,
                    onMediaToggle = onMediaToggle,
                    onMediaNext = onMediaNext
                )

                // Page Indicator (Home · Widgets · Favorites)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(3) { idx ->
                        val active = pagerState.currentPage == idx
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (active) 22.dp else 6.dp)
                                .clip(CircleShape)
                                .background(if (active) theme.primary else theme.textPrimary.copy(alpha = 0.25f))
                        )
                    }
                }

                FloatingDock(
                    items = state.dockItems,
                    opacity = state.settings.dockOpacity,
                    iconSizeDp = state.settings.dockIconSizeDp,
                    spacingDp = state.settings.dockSpacingDp,
                    dockHeightDp = state.settings.dockHeightDp,
                    cornerRadiusDp = state.settings.dockCornerRadiusDp,
                    showLabels = state.settings.showDockLabels,
                    onAppClick = onLaunchApp,
                    onReorder = onReorderDock,
                    onOpenDrawer = onOpenDrawer,
                    advanced = state.phase4.dockAdvanced
                )
            }
        }

        // Home Edit Mode Sheet
        AnimatedVisibility(
            visible = state.isEditMode,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 }),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            HomeEditSheet(
                settings = state.settings,
                onUpdateDockStyle = onUpdateDockStyle,
                onUpdateDrawerLayout = onUpdateDrawerLayout,
                onDone = { onSetEditMode(false) },
                modifier = Modifier
                    .navigationBarsPadding()
                    .padding(14.dp)
            )
        }

        // Phase 3 Floating Control Center Overlay
        ControlCenterOverlay(
            visible = state.isControlCenterOpen,
            status = state.status,
            desktopSettings = state.desktopSettings,
            onClose = onCloseControlCenter,
            onToggleExpanded = onToggleControlCenterExpanded,
            onToggleDarkTheme = onToggleDarkTheme,
            onBrightnessChange = onBrightnessChange,
            onVolumeChange = onVolumeChange,
            onMoveTile = onMoveQuickTile,
            onToggleTileVisibility = onToggleQuickTileVisibility,
            onOpenTileAction = onOpenTileAction,
            onOpenWriteSettings = onOpenWriteSettings,
            onOpenSystemSettings = onOpenSystemSettings,
            onOpenWallpapers = onOpenWallpaperEngine,
            onOpenSettingsCenter = onOpenSettingsCenter
        )

        // Phase 3 Wallpaper Engine Overlay
        WallpaperEngineOverlay(
            visible = state.isWallpaperEngineOpen,
            activeKey = state.desktopSettings.activeWallpaperKey,
            localKeys = state.localWallpaperKeys,
            favoriteKeys = state.desktopSettings.favoriteWallpapers,
            historyKeys = state.desktopSettings.wallpaperHistory,
            previewPalette = state.previewPalette,
            appliedPalette = state.desktopSettings.customPalette,
            onLoadPreview = onLoadWallpaperPreview,
            onSelectKey = onSelectWallpaperKey,
            onPickLocalPhoto = onPickLocalPhoto,
            onToggleFavorite = onToggleFavoriteWallpaper,
            onApplyWallpaper = onApplyWallpaper,
            onApplyPalette = onApplyPalette,
            onResetPalette = onResetPalette,
            onClose = onCloseWallpaperEngine
        )

        // Phase 4 & 5 Desktop-Inspired Settings Center
        SettingsCenterOverlay(
            visible = state.isSettingsOpen,
            phase4 = state.phase4,
            phase5 = state.phase5,
            plugins = state.plugins,
            automationLiveEval = state.automationLiveEval,
            automationPreviewEval = state.automationPreviewEval,
            hasNotificationAccess = state.notificationFeed.hasPermission || state.mediaState.hasPermission,
            hasContactsPermission = state.hasContactsPermission,
            hasCalendarPermission = state.hasCalendarPermission,
            showDockLabels = state.settings.showDockLabels,
            extractedPalette = state.previewPalette ?: state.desktopSettings.customPalette,
            installedApps = state.allApps,
            pendingBackup = state.pendingBackupPreview,
            initialCategory = state.settingsInitialCategory,
            onSelectThemeMode = onSelectThemeMode,
            onApplyThemePreset = onApplyThemePreset,
            onUpdateCustomThemeSpec = onUpdateCustomThemeSpec,
            onSaveCustomTheme = onSaveCustomTheme,
            onDeleteSavedTheme = onDeleteSavedTheme,
            onApplyExtractedPalette = onApplyExtractedPaletteFromSettings,
            onImportThemeJson = onImportThemeJson,
            onExportThemeJson = onExportThemeJson,
            onUpdateAppearance = onUpdateAppearance,
            onUpdateHomeLayout = onUpdateHomeLayout,
            onRestoreDefaultLayout = onRestoreDefaultLayout,
            onUpdateDockAdvanced = onUpdateDockAdvanced,
            onToggleDockLabels = onToggleDockLabels,
            onUpdateMotion = onUpdateMotion,
            onUpdateGestures = onUpdateGestures,
            onTogglePlugin = onTogglePlugin,
            onToggleAutomationGlobal = onToggleAutomationGlobal,
            onToggleAutomationRule = onToggleAutomationRule,
            onEvaluateAutomationNow = onEvaluateAutomationNow,
            onUpdateFloatingUtilities = onUpdateFloatingUtilities,
            onUpdatePrivacyControls = onUpdatePrivacyControls,
            onOpenNotificationAccess = onRequestMediaAccess,
            onRequestContactsPermission = onRequestContactsPermission,
            onRequestCalendarPermission = onRequestCalendarPermission,
            onExportBackup = onExportBackup,
            onImportBackup = onImportBackup,
            onConfirmRestoreBackup = onConfirmRestoreBackup,
            onDismissBackupPreview = onDismissBackupPreview,
            onResetAll = onResetAllPhase4,
            diagnostics = state.diagnostics,
            onRefreshDiagnostics = onRefreshDiagnostics,
            onSetDefaultLauncher = onSetDefaultLauncher,
            onOpenAppDetails = onOpenAppDetails,
            onOpenBatterySettings = onOpenBatterySettings,
            onOpenSystemSettings = onOpenSystemSettings,
            onClose = onCloseSettingsCenter
        )

        // Phase 5 Advanced System Monitor
        SystemMonitorOverlay(
            visible = state.isSystemMonitorOpen,
            status = state.status,
            memoryHistory = state.memoryHistory,
            refreshInterval = state.phase5.monitorRefresh,
            onSelectRefreshInterval = onSelectMonitorRefresh,
            onRefreshNow = onRefreshSystemStatus,
            onClose = onCloseSystemMonitor
        )

        // Phase 5 Privacy-First Notification Center
        NotificationCenterOverlay(
            visible = state.isNotificationCenterOpen,
            feed = state.notificationFeed,
            groupedByApp = state.phase5.groupNotificationsByApp,
            redactSensitive = state.phase5.privacy.redactSensitiveContent,
            onToggleGrouped = onToggleGroupNotifications,
            onToggleEnabled = { enabled ->
                onUpdatePrivacyControls(state.phase5.privacy.copy(notificationsEnabled = enabled))
            },
            onToggleRedact = { redact ->
                onUpdatePrivacyControls(state.phase5.privacy.copy(redactSensitiveContent = redact))
            },
            onOpenPermissionSettings = onRequestMediaAccess,
            onOpenNotification = onOpenNotification,
            onDismissNotification = onDismissNotification,
            onClearAll = onClearAllNotifications,
            onClose = onCloseNotificationCenter
        )

        // Phase 5 Media Center
        MediaCenterOverlay(
            visible = state.isMediaCenterOpen,
            mediaState = state.mediaState,
            enabledByUser = state.phase5.privacy.mediaCenterEnabled,
            onRequestMediaAccess = onRequestMediaAccess,
            onPrev = onMediaPrev,
            onTogglePlayPause = onMediaToggle,
            onNext = onMediaNext,
            onSeekTo = onMediaSeekTo,
            onClose = onCloseMediaCenter
        )

        // Phase 5 External Display Desktop Mode
        DesktopModeOverlay(
            visible = state.isDesktopModeOpen,
            desktopState = state.desktopModeState,
            autoLaunch = state.phase5.desktopPresentationAutoLaunch,
            onToggleEnabled = { enabled ->
                onUpdatePrivacyControls(state.phase5.privacy.copy(desktopModeEnabled = enabled))
            },
            onToggleAutoLaunch = onToggleDesktopAutoLaunch,
            onRefreshDisplays = onRefreshDisplays,
            onLaunchOnDisplay = onLaunchDesktopPresentation,
            onStopPresentation = onStopDesktopPresentation,
            onClose = onCloseDesktopMode
        )

        // Phase 2 & 5 Full-screen Application Drawer + Smart Search
        val smartResults = remember(state.searchQuery, state.allApps, state.phase5.privacy.contactsSearchEnabled, state.hasContactsPermission) {
            onBuildSmartSearch(state.searchQuery)
        }
        AppDrawerOverlay(
            visible = state.isDrawerOpen,
            apps = state.allApps,
            settings = state.settings,
            searchQuery = state.searchQuery,
            selectedCategory = state.selectedCategory,
            showHiddenOnly = state.showHiddenOnly,
            onSearchQueryChange = onSearchQueryChange,
            onSubmitSearch = onSubmitSearch,
            onClearSearchHistory = onClearSearchHistory,
            onCategoryChange = onCategoryChange,
            onSortChange = onSortChange,
            onToggleShowHidden = onToggleShowHidden,
            onLoadIcon = onLoadIcon,
            onLaunchApp = { app -> onLaunchApp(app.packageName) },
            onToggleFavorite = onToggleFavorite,
            onToggleDock = onToggleDockPin,
            onToggleHidden = onToggleHidden,
            onOpenAppInfo = onOpenAppInfo,
            smartSearchResults = smartResults,
            onSmartResultClick = onSmartResultClick,
            onClose = onCloseDrawer
        )
    }
}

@Composable
private fun HeroClockHomePage(
    timeText: String,
    periodText: String,
    fullDate: String,
    showDefaultBanner: Boolean,
    onToggleClockFormat: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenWallpaperEngine: () -> Unit,
    onOpenSettingsCenter: () -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onDismissDefaultBanner: () -> Unit
) {
    val theme = LocalNexusThemeSpec.current
    val appearance = LocalNexusAppearance.current
    val chipShape = RoundedCornerShape(appearance.cornerRadiusDp.coerceIn(12, 22).dp)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Start
    ) {
        Column(
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggleClockFormat
            )
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayLarge,
                    color = theme.textPrimary
                )
                if (periodText.isNotEmpty()) {
                    Text(
                        text = periodText,
                        style = MaterialTheme.typography.titleLarge,
                        color = theme.textSecondary,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = fullDate,
                style = MaterialTheme.typography.bodyLarge,
                color = theme.textSecondary
            )
        }

        Spacer(modifier = Modifier.height(22.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(chipShape)
                .background(theme.surface.copy(alpha = appearance.surfaceOpacity))
                .border(appearance.borderThicknessDp.dp, theme.border, chipShape)
                .clickable(onClick = onOpenDrawer)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Rounded.Search, contentDescription = null, tint = theme.primary, modifier = Modifier.size(18.dp))
            Text("Search applications", style = MaterialTheme.typography.bodyMedium, color = theme.textSecondary)
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HeroShortcutButton(Icons.Rounded.Tune, "Controls", onOpenControlCenter, Modifier.weight(1f))
            HeroShortcutButton(Icons.Rounded.Wallpaper, "Walls", onOpenWallpaperEngine, Modifier.weight(1f))
            HeroShortcutButton(Icons.Rounded.Settings, "Settings", onOpenSettingsCenter, Modifier.weight(1f))
        }

        AnimatedVisibility(
            visible = showDefaultBanner,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            DefaultLauncherCard(
                onSetDefault = onSetDefaultLauncher,
                onDismiss = onDismissDefaultBanner,
                modifier = Modifier.padding(top = 18.dp)
            )
        }
    }
}

@Composable
private fun HeroShortcutButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalNexusThemeSpec.current
    val appearance = LocalNexusAppearance.current
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(theme.surface.copy(alpha = appearance.surfaceOpacity))
            .border(1.dp, theme.border, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = theme.primary, modifier = Modifier.size(15.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, color = theme.textPrimary, maxLines = 1)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoritesHomePage(
    favorites: List<LaunchableApp>,
    layout: HomeLayoutConfig,
    onLoadIcon: suspend (String) -> ImageBitmap?,
    onLaunchApp: (String) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    onOpenDrawer: () -> Unit
) {
    val theme = LocalNexusThemeSpec.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Favorites", style = MaterialTheme.typography.titleLarge, color = theme.textPrimary)
            Text("${favorites.size} pinned", style = MaterialTheme.typography.labelMedium, color = theme.textSecondary)
        }

        if (favorites.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(theme.surface.copy(alpha = 0.78f))
                    .border(1.dp, theme.border, RoundedCornerShape(22.dp))
                    .clickable(onClick = onOpenDrawer)
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("No favorite apps yet", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                Text(
                    "Swipe up to open the App Drawer and long-press any app to pin it here.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = theme.textSecondary
                )
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(layout.gridColumns.coerceIn(3, 6)),
                horizontalArrangement = Arrangement.spacedBy(layout.horizontalSpacingDp.dp),
                verticalArrangement = Arrangement.spacedBy(layout.verticalSpacingDp.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(favorites, key = { it.packageName }) { app ->
                    var icon by remember(app.packageName) { mutableStateOf<ImageBitmap?>(null) }
                    LaunchedEffect(app.packageName) { icon = onLoadIcon(app.packageName) }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .combinedClickable(
                                onClick = { onLaunchApp(app.packageName) },
                                onLongClick = { onRemoveFavorite(app.packageName) }
                            )
                            .padding(vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(layout.iconSizeDp.dp)
                                .clip(RoundedCornerShape((layout.iconSizeDp * 0.30f).dp))
                                .background(theme.elevatedSurface)
                                .border(1.dp, theme.border, RoundedCornerShape((layout.iconSizeDp * 0.30f).dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            val loadedIcon = icon
                            if (loadedIcon != null) {
                                Image(
                                    bitmap = loadedIcon,
                                    contentDescription = app.label,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = app.label.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = theme.textPrimary
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = app.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = theme.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}
