package com.nexus.launcher.feature.home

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexus.launcher.core.data.DeviceStatus
import com.nexus.launcher.core.data.DockPosition
import com.nexus.launcher.core.data.GestureAction
import com.nexus.launcher.core.data.GestureBinding
import com.nexus.launcher.core.data.GestureSlot
import com.nexus.launcher.core.data.HomeLayoutConfig
import com.nexus.launcher.core.data.LaunchableApp
import com.nexus.launcher.core.data.MediaPlaybackState
import com.nexus.launcher.core.data.WeatherUiState
import com.nexus.launcher.core.design.LocalNexusAppearance
import com.nexus.launcher.core.design.NexusMonoStyle
import com.nexus.launcher.core.design.NexusProgressBar
import com.nexus.launcher.core.design.NexusTokens
import com.nexus.launcher.core.theme.LocalNexusThemeSpec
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
import com.nexus.launcher.feature.settings.SettingsCenterActions
import com.nexus.launcher.feature.settings.SettingsCenterData
import com.nexus.launcher.feature.settings.SettingsCenterOverlay
import com.nexus.launcher.feature.utilities.FloatingUtilitiesLayer
import com.nexus.launcher.feature.wallpaper.WallpaperEngineOverlay
import com.nexus.launcher.feature.widgets.WidgetBoard
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val HOME_TIME_24H: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val HOME_TIME_12H: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm")
private val HOME_PERIOD_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("a")
private val HOME_SHORT_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE, MMM d")
private val HOME_FULL_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, MMMM d")

@Immutable
private data class HomeClockLabels(
    val timeText: String,
    val periodText: String,
    val shortDate: String,
    val fullDate: String
)

@Composable
private fun rememberHomeClockLabels(
    now: LocalDateTime,
    clock24Hour: Boolean
): HomeClockLabels {
    val timeText = remember(now, clock24Hour) {
        now.format(if (clock24Hour) HOME_TIME_24H else HOME_TIME_12H)
    }
    val periodText = remember(now, clock24Hour) {
        if (clock24Hour) "" else now.format(HOME_PERIOD_FMT)
    }
    val shortDate = remember(now) {
        now.format(HOME_SHORT_DATE_FMT)
    }
    val fullDate = remember(now) {
        now.format(HOME_FULL_DATE_FMT)
    }
    return HomeClockLabels(
        timeText = timeText,
        periodText = periodText,
        shortDate = shortDate,
        fullDate = fullDate
    )
}

@OptIn(ExperimentalFoundationApi::class)
private fun executeHomeGesture(
    binding: GestureBinding,
    scope: CoroutineScope,
    pagerState: PagerState,
    actions: HomeScreenActions
) {
    when (binding.action) {
        GestureAction.OPEN_DRAWER, GestureAction.OPEN_SEARCH -> actions.navigation.onOpenDrawer()
        GestureAction.OPEN_CONTROL_CENTER -> actions.navigation.onOpenControlCenter()
        GestureAction.OPEN_SETTINGS -> actions.navigation.onOpenSettingsCenter()
        GestureAction.OPEN_WALLPAPERS -> actions.navigation.onOpenWallpaperEngine()
        GestureAction.OPEN_EDIT_MODE -> actions.navigation.onSetEditMode(true)
        GestureAction.NEXT_PAGE -> scope.launch {
            pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceAtMost(2))
        }
        GestureAction.PREV_PAGE -> scope.launch {
            pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceAtLeast(0))
        }
        GestureAction.LAUNCH_APP -> {
            if (binding.targetPackage.isNotBlank()) actions.drawerAndDock.onLaunchApp(binding.targetPackage)
        }
        GestureAction.NONE -> Unit
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    state: HomeUiState,
    appWidgetHostManager: AppWidgetHostManager,
    actions: HomeScreenActions,
    modifier: Modifier = Modifier
) {
    val theme = LocalNexusThemeSpec.current
    val appearance = LocalNexusAppearance.current
    val gestures = state.phase4.gestures
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val edgeGuardPx = with(density) { 48.dp.toPx() }
    var cumulativeDragY by remember { mutableFloatStateOf(0f) }
    var dragStartedInSystemEdge by remember { mutableStateOf(false) }

    val clockLabels = rememberHomeClockLabels(
        now = state.now,
        clock24Hour = state.settings.clock24Hour
    )

    val anyOverlayOpen = state.isDrawerOpen || state.isControlCenterOpen ||
        state.isWallpaperEngineOpen || state.isSettingsOpen ||
        state.isSystemMonitorOpen || state.isNotificationCenterOpen ||
        state.isMediaCenterOpen || state.isDesktopModeOpen

    // Faithful demo wallpaper scrim: clean dim overlay so Obsidian Ridges & custom walls stay vivid.
    val dimOverlay = NexusTokens.wallpaperDimOverlay(theme, appearance.backgroundDim)
    val bottomFeather = remember(theme.isDark, theme.background) {
        if (theme.isDark) {
            Brush.verticalGradient(
                colors = listOf(Color.Transparent, Color.Transparent, theme.background.copy(alpha = 0.22f))
            )
        } else {
            null
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(if (dimOverlay != Color.Transparent) Modifier.background(dimOverlay) else Modifier)
            .then(if (bottomFeather != null) Modifier.background(bottomFeather) else Modifier)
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
                                cumulativeDragY < -110f -> executeHomeGesture(
                                    binding = gestures.bindingFor(GestureSlot.SWIPE_UP),
                                    scope = scope,
                                    pagerState = pagerState,
                                    actions = actions
                                )
                                cumulativeDragY > 110f -> executeHomeGesture(
                                    binding = gestures.bindingFor(GestureSlot.SWIPE_DOWN),
                                    scope = scope,
                                    pagerState = pagerState,
                                    actions = actions
                                )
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
                    if (!anyOverlayOpen) {
                        executeHomeGesture(
                            binding = gestures.bindingFor(GestureSlot.DOUBLE_TAP),
                            scope = scope,
                            pagerState = pagerState,
                            actions = actions
                        )
                    }
                },
                onLongClick = {
                    if (!anyOverlayOpen) {
                        executeHomeGesture(
                            binding = gestures.bindingFor(GestureSlot.LONG_PRESS),
                            scope = scope,
                            pagerState = pagerState,
                            actions = actions
                        )
                    }
                }
            )
    ) {
        HomeMainCanvas(
            state = state,
            appWidgetHostManager = appWidgetHostManager,
            pagerState = pagerState,
            scope = scope,
            clockLabels = clockLabels,
            actions = actions
        )

        HomeEditSheetHost(
            state = state,
            actions = actions,
            modifier = Modifier.align(Alignment.BottomCenter)
        )

        HomePrimaryOverlays(
            state = state,
            actions = actions
        )

        HomeSecondaryOverlays(
            state = state,
            actions = actions
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeMainCanvas(
    state: HomeUiState,
    appWidgetHostManager: AppWidgetHostManager,
    pagerState: PagerState,
    scope: CoroutineScope,
    clockLabels: HomeClockLabels,
    actions: HomeScreenActions
) {
    val layout = state.phase4.homeLayout
    val gestures = state.phase4.gestures
    val readyWeatherTemp = (state.weatherState as? WeatherUiState.Ready)?.snapshot?.temperatureC?.toInt()
    val favoriteApps = remember(state.allApps, state.settings.favoritePackages, state.settings.hiddenPackages) {
        state.allApps.filter {
            it.packageName in state.settings.favoritePackages && it.packageName !in state.settings.hiddenPackages
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .displayCutoutPadding()
            .padding(horizontal = layout.pageMarginDp.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        FloatingStatusBar(
            timeLabel = clockLabels.timeText,
            dateLabel = clockLabels.shortDate,
            status = state.status,
            unreadNotificationCount = state.notificationFeed.items.size,
            weatherTempC = readyWeatherTemp,
            isDefaultHome = state.isDefaultLauncher,
            onOpenNotifications = actions.navigation.onOpenNotificationCenter,
            onOpenControlCenter = actions.navigation.onOpenControlCenter
        )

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
                    timeText = clockLabels.timeText,
                    periodText = clockLabels.periodText,
                    fullDate = clockLabels.fullDate,
                    status = state.status,
                    weatherState = state.weatherState,
                    mediaState = state.mediaState,
                    showDefaultBanner = !state.isDefaultLauncher && !state.settings.dismissDefaultBanner,
                    onToggleClockFormat = actions.drawerAndDock.onToggleClockFormat,
                    onOpenDrawer = actions.navigation.onOpenDrawer,
                    onOpenWidgetsPage = { scope.launch { pagerState.animateScrollToPage(1) } },
                    onOpenMediaCenter = actions.navigation.onOpenMediaCenter,
                    onRequestMediaAccess = actions.widgetsAndMedia.onRequestMediaAccess,
                    onMediaPrev = actions.widgetsAndMedia.onMediaPrev,
                    onMediaToggle = actions.widgetsAndMedia.onMediaToggle,
                    onMediaNext = actions.widgetsAndMedia.onMediaNext,
                    onSetDefaultLauncher = actions.drawerAndDock.onSetDefaultLauncher,
                    onDismissDefaultBanner = actions.drawerAndDock.onDismissDefaultBanner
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
                    onAddBuiltInWidget = actions.widgetsAndMedia.onAddBuiltInWidget,
                    onAddAndroidAppWidget = actions.widgetsAndMedia.onAddAndroidAppWidget,
                    onUpdateWidget = actions.widgetsAndMedia.onUpdateWidget,
                    onRemoveWidget = actions.widgetsAndMedia.onRemoveWidget,
                    onMoveWidget = actions.widgetsAndMedia.onMoveWidget,
                    onSaveWeatherLocation = actions.widgetsAndMedia.onSaveWeatherLocation,
                    onRefreshWeather = actions.widgetsAndMedia.onRefreshWeather,
                    onRequestCalendarPermission = actions.widgetsAndMedia.onRequestCalendarPermission,
                    onRequestMediaAccess = actions.widgetsAndMedia.onRequestMediaAccess,
                    onMediaPrev = actions.widgetsAndMedia.onMediaPrev,
                    onMediaToggle = actions.widgetsAndMedia.onMediaToggle,
                    onMediaNext = actions.widgetsAndMedia.onMediaNext
                )

                else -> FavoritesHomePage(
                    favorites = favoriteApps,
                    layout = layout,
                    onGetCachedIcon = actions.drawerAndDock.onGetCachedIcon,
                    onLoadIcon = actions.drawerAndDock.onLoadIcon,
                    onLaunchApp = actions.drawerAndDock.onLaunchApp,
                    onRemoveFavorite = actions.drawerAndDock.onToggleFavorite,
                    onOpenDrawer = actions.navigation.onOpenDrawer
                )
            }
        }

        HomeBottomShelf(
            state = state,
            layout = layout,
            timeText = clockLabels.timeText,
            pagerState = pagerState,
            scope = scope,
            actions = actions
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeBottomShelf(
    state: HomeUiState,
    layout: HomeLayoutConfig,
    timeText: String,
    pagerState: PagerState,
    scope: CoroutineScope,
    actions: HomeScreenActions
) {
    val theme = LocalNexusThemeSpec.current
    val dockBottomExtraPadding = when (layout.dockPosition) {
        DockPosition.BOTTOM -> 0.dp
        DockPosition.FLOATING_HIGH -> 18.dp
        DockPosition.COMPACT -> 0.dp
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp, bottom = dockBottomExtraPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        val toastMessage = state.errorMessage ?: state.infoMessage
        if (toastMessage != null) {
            HomeStatusBanner(
                message = toastMessage,
                onDismiss = actions.navigation.onDismissMessage
            )
        }

        // Phase 5 In-Launcher Floating Utilities (no SYSTEM_ALERT_WINDOW needed)
        FloatingUtilitiesLayer(
            config = state.phase5.floatingUtilities,
            timeText = timeText,
            mediaState = state.mediaState,
            unreadNotificationCount = state.notificationFeed.items.size,
            onOpenSearch = actions.navigation.onOpenDrawer,
            onOpenControlCenter = actions.navigation.onOpenControlCenter,
            onOpenMonitor = actions.navigation.onOpenSystemMonitor,
            onOpenNotifications = actions.navigation.onOpenNotificationCenter,
            onOpenMedia = actions.navigation.onOpenMediaCenter,
            onOpenDesktop = actions.navigation.onOpenDesktopMode,
            onMediaToggle = actions.widgetsAndMedia.onMediaToggle,
            onMediaNext = actions.widgetsAndMedia.onMediaNext
        )

        HomePageIndicator(
            currentPage = pagerState.currentPage,
            onSelectPage = { idx -> scope.launch { pagerState.animateScrollToPage(idx) } }
        )

        FloatingDock(
            items = state.dockItems,
            opacity = state.settings.dockOpacity,
            iconSizeDp = state.settings.dockIconSizeDp,
            spacingDp = state.settings.dockSpacingDp,
            dockHeightDp = state.settings.dockHeightDp,
            cornerRadiusDp = state.settings.dockCornerRadiusDp,
            showLabels = state.settings.showDockLabels,
            onAppClick = actions.drawerAndDock.onLaunchApp,
            onReorder = actions.drawerAndDock.onReorderDock,
            onOpenDrawer = actions.navigation.onOpenDrawer,
            advanced = state.phase4.dockAdvanced
        )

        // Subtle home gesture indicator pill matching demo bottom anchor
        Box(
            modifier = Modifier
                .padding(top = 2.dp)
                .width(108.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(theme.textPrimary.copy(alpha = if (theme.isDark) 0.22f else 0.18f))
        )
    }
}

@Composable
private fun HomeStatusBanner(
    message: String,
    onDismiss: () -> Unit
) {
    val theme = LocalNexusThemeSpec.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(NexusTokens.panelBackground(theme, 0.94f))
            .border(1.dp, NexusTokens.borderColor(theme), RoundedCornerShape(16.dp))
            .clickable(onClick = onDismiss)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = message,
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

@Composable
private fun HomePageIndicator(
    currentPage: Int,
    onSelectPage: (Int) -> Unit
) {
    val theme = LocalNexusThemeSpec.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(3) { idx ->
            val active = currentPage == idx
            Box(
                modifier = Modifier
                    .height(6.dp)
                    .width(if (active) 22.dp else 6.dp)
                    .clip(CircleShape)
                    .background(
                        if (active) theme.primary
                        else theme.textPrimary.copy(alpha = 0.24f)
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { onSelectPage(idx) }
            )
        }
    }
}

@Composable
private fun HomeEditSheetHost(
    state: HomeUiState,
    actions: HomeScreenActions,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = state.isEditMode,
        enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
        exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 }),
        modifier = modifier
    ) {
        HomeEditSheet(
            settings = state.settings,
            onUpdateDockStyle = actions.drawerAndDock.onUpdateDockStyle,
            onUpdateDrawerLayout = actions.drawerAndDock.onUpdateDrawerLayout,
            onDone = { actions.navigation.onSetEditMode(false) },
            modifier = Modifier
                .navigationBarsPadding()
                .padding(14.dp)
        )
    }
}

@Composable
private fun HomePrimaryOverlays(
    state: HomeUiState,
    actions: HomeScreenActions
) {
    // Phase 3 Floating Control Center Overlay
    ControlCenterOverlay(
        visible = state.isControlCenterOpen,
        status = state.status,
        writeSettingsState = state.writeSettingsState,
        desktopSettings = state.desktopSettings,
        onClose = actions.navigation.onCloseControlCenter,
        onToggleExpanded = actions.systemControl.onToggleControlCenterExpanded,
        onToggleDarkTheme = actions.systemControl.onToggleDarkTheme,
        onBrightnessChange = actions.systemControl.onBrightnessChange,
        onVolumeChange = actions.systemControl.onVolumeChange,
        onMoveTile = actions.systemControl.onMoveQuickTile,
        onToggleTileVisibility = actions.systemControl.onToggleQuickTileVisibility,
        onOpenTileAction = actions.systemControl.onOpenTileAction,
        onOpenWriteSettings = actions.systemControl.onOpenWriteSettings,
        onOpenSystemSettings = actions.systemControl.onOpenSystemSettings,
        onOpenWallpapers = actions.navigation.onOpenWallpaperEngine,
        onOpenSettingsCenter = actions.navigation.onOpenSettingsCenter,
        onSelectThemeMode = actions.customization.onSelectThemeMode,
        activeThemeMode = state.phase4.themeMode,
        appearance = state.phase4.appearance,
        onUpdateAppearance = actions.customization.onUpdateAppearance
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
        onLoadPreview = actions.wallpaper.onLoadWallpaperPreview,
        onSelectKey = actions.wallpaper.onSelectWallpaperKey,
        onPickLocalPhoto = actions.wallpaper.onPickLocalPhoto,
        onToggleFavorite = actions.wallpaper.onToggleFavoriteWallpaper,
        onApplyWallpaper = actions.wallpaper.onApplyWallpaper,
        onApplyPalette = actions.wallpaper.onApplyPalette,
        onResetPalette = actions.wallpaper.onResetPalette,
        onClose = actions.navigation.onCloseWallpaperEngine
    )

    // Phase 4 & 5 Desktop-Inspired Settings Center
    HomeSettingsOverlayHost(
        state = state,
        actions = actions
    )
}

@Composable
private fun HomeSettingsOverlayHost(
    state: HomeUiState,
    actions: HomeScreenActions
) {
    val settingsData = SettingsCenterData(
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
        diagnostics = state.diagnostics,
        writeSettingsState = state.writeSettingsState
    )
    val settingsActions = remember(actions) {
        SettingsCenterActions(
            onSelectThemeMode = actions.customization.onSelectThemeMode,
            onApplyThemePreset = actions.customization.onApplyThemePreset,
            onUpdateCustomThemeSpec = actions.customization.onUpdateCustomThemeSpec,
            onSaveCustomTheme = actions.customization.onSaveCustomTheme,
            onDeleteSavedTheme = actions.customization.onDeleteSavedTheme,
            onApplyExtractedPalette = actions.customization.onApplyExtractedPaletteFromSettings,
            onImportThemeJson = actions.customization.onImportThemeJson,
            onExportThemeJson = actions.customization.onExportThemeJson,
            onUpdateAppearance = actions.customization.onUpdateAppearance,
            onUpdateHomeLayout = actions.customization.onUpdateHomeLayout,
            onRestoreDefaultLayout = actions.customization.onRestoreDefaultLayout,
            onUpdateDockAdvanced = actions.customization.onUpdateDockAdvanced,
            onToggleDockLabels = actions.customization.onToggleDockLabels,
            onUpdateMotion = actions.customization.onUpdateMotion,
            onUpdateGestures = actions.customization.onUpdateGestures,
            onTogglePlugin = actions.shellPhase5.onTogglePlugin,
            onToggleAutomationGlobal = actions.shellPhase5.onToggleAutomationGlobal,
            onToggleAutomationRule = actions.shellPhase5.onToggleAutomationRule,
            onEvaluateAutomationNow = actions.shellPhase5.onEvaluateAutomationNow,
            onUpdateFloatingUtilities = actions.shellPhase5.onUpdateFloatingUtilities,
            onUpdatePrivacyControls = actions.shellPhase5.onUpdatePrivacyControls,
            onOpenNotificationAccess = actions.widgetsAndMedia.onRequestMediaAccess,
            onRequestContactsPermission = actions.shellPhase5.onRequestContactsPermission,
            onRequestCalendarPermission = actions.widgetsAndMedia.onRequestCalendarPermission,
            onExportBackup = actions.customization.onExportBackup,
            onImportBackup = actions.customization.onImportBackup,
            onConfirmRestoreBackup = actions.customization.onConfirmRestoreBackup,
            onDismissBackupPreview = actions.customization.onDismissBackupPreview,
            onResetAll = actions.customization.onResetAllPhase4,
            onOpenWriteSettings = actions.systemControl.onOpenWriteSettings,
            onRecheckWriteSettings = actions.systemControl.onRecheckWriteSettings,
            onRefreshDiagnostics = actions.systemControl.onRefreshDiagnostics,
            onSetDefaultLauncher = actions.drawerAndDock.onSetDefaultLauncher,
            onOpenAppDetails = actions.systemControl.onOpenAppDetails,
            onOpenBatterySettings = actions.systemControl.onOpenBatterySettings,
            onOpenSystemSettings = actions.systemControl.onOpenSystemSettings,
            onClose = actions.navigation.onCloseSettingsCenter
        )
    }

    SettingsCenterOverlay(
        visible = state.isSettingsOpen,
        data = settingsData,
        actions = settingsActions,
        initialCategory = state.settingsInitialCategory
    )
}

@Composable
private fun HomeSecondaryOverlays(
    state: HomeUiState,
    actions: HomeScreenActions
) {
    // Phase 5 Advanced System Monitor
    SystemMonitorOverlay(
        visible = state.isSystemMonitorOpen,
        status = state.status,
        memoryHistory = state.memoryHistory,
        refreshInterval = state.phase5.monitorRefresh,
        onSelectRefreshInterval = actions.shellPhase5.onSelectMonitorRefresh,
        onRefreshNow = actions.shellPhase5.onRefreshSystemStatus,
        onClose = actions.navigation.onCloseSystemMonitor
    )

    // Phase 5 Privacy-First Notification Center
    NotificationCenterOverlay(
        visible = state.isNotificationCenterOpen,
        feed = state.notificationFeed,
        groupedByApp = state.phase5.groupNotificationsByApp,
        redactSensitive = state.phase5.privacy.redactSensitiveContent,
        onToggleGrouped = actions.shellPhase5.onToggleGroupNotifications,
        onToggleEnabled = { enabled ->
            actions.shellPhase5.onUpdatePrivacyControls(
                state.phase5.privacy.copy(notificationsEnabled = enabled)
            )
        },
        onToggleRedact = { redact ->
            actions.shellPhase5.onUpdatePrivacyControls(
                state.phase5.privacy.copy(redactSensitiveContent = redact)
            )
        },
        onOpenPermissionSettings = actions.widgetsAndMedia.onRequestMediaAccess,
        onOpenNotification = actions.shellPhase5.onOpenNotification,
        onDismissNotification = actions.shellPhase5.onDismissNotification,
        onClearAll = actions.shellPhase5.onClearAllNotifications,
        onClose = actions.navigation.onCloseNotificationCenter
    )

    // Phase 5 Media Center
    MediaCenterOverlay(
        visible = state.isMediaCenterOpen,
        mediaState = state.mediaState,
        enabledByUser = state.phase5.privacy.mediaCenterEnabled,
        onRequestMediaAccess = actions.widgetsAndMedia.onRequestMediaAccess,
        onPrev = actions.widgetsAndMedia.onMediaPrev,
        onTogglePlayPause = actions.widgetsAndMedia.onMediaToggle,
        onNext = actions.widgetsAndMedia.onMediaNext,
        onSeekTo = actions.widgetsAndMedia.onMediaSeekTo,
        onClose = actions.navigation.onCloseMediaCenter
    )

    // Phase 5 External Display Desktop Mode
    DesktopModeOverlay(
        visible = state.isDesktopModeOpen,
        desktopState = state.desktopModeState,
        autoLaunch = state.phase5.desktopPresentationAutoLaunch,
        onToggleEnabled = { enabled ->
            actions.shellPhase5.onUpdatePrivacyControls(
                state.phase5.privacy.copy(desktopModeEnabled = enabled)
            )
        },
        onToggleAutoLaunch = actions.shellPhase5.onToggleDesktopAutoLaunch,
        onRefreshDisplays = actions.shellPhase5.onRefreshDisplays,
        onLaunchOnDisplay = actions.shellPhase5.onLaunchDesktopPresentation,
        onStopPresentation = actions.shellPhase5.onStopDesktopPresentation,
        onClose = actions.navigation.onCloseDesktopMode
    )

    // Phase 2 & 5 Full-screen Application Drawer + Smart Search
    HomeAppDrawerHost(
        state = state,
        actions = actions
    )
}

@Composable
private fun HomeAppDrawerHost(
    state: HomeUiState,
    actions: HomeScreenActions
) {
    val smartResults = remember(
        state.searchQuery,
        state.allApps,
        state.phase5.privacy.contactsSearchEnabled,
        state.hasContactsPermission
    ) {
        actions.drawerAndDock.onBuildSmartSearch(state.searchQuery)
    }

    AppDrawerOverlay(
        visible = state.isDrawerOpen,
        apps = state.allApps,
        settings = state.settings,
        searchQuery = state.searchQuery,
        selectedCategory = state.selectedCategory,
        showHiddenOnly = state.showHiddenOnly,
        onSearchQueryChange = actions.drawerAndDock.onSearchQueryChange,
        onSubmitSearch = actions.drawerAndDock.onSubmitSearch,
        onClearSearchHistory = actions.drawerAndDock.onClearSearchHistory,
        onCategoryChange = actions.drawerAndDock.onCategoryChange,
        onSortChange = actions.drawerAndDock.onSortChange,
        onToggleShowHidden = actions.drawerAndDock.onToggleShowHidden,
        onLoadIcon = actions.drawerAndDock.onLoadIcon,
        onGetCachedIcon = actions.drawerAndDock.onGetCachedIcon,
        onLaunchApp = { app -> actions.drawerAndDock.onLaunchApp(app.packageName) },
        onToggleFavorite = actions.drawerAndDock.onToggleFavorite,
        onToggleDock = actions.drawerAndDock.onToggleDockPin,
        onToggleHidden = actions.drawerAndDock.onToggleHidden,
        onOpenAppInfo = actions.drawerAndDock.onOpenAppInfo,
        smartSearchResults = smartResults,
        onSmartResultClick = actions.drawerAndDock.onSmartResultClick,
        onClose = actions.navigation.onCloseDrawer
    )
}

/**
 * Reconstructed Page 0 matching `demo-home.png`:
 * Top-aligned Hero Clock + date/accent line + glass search pill,
 * vivid open wallpaper space in the middle,
 * and a compact glass widget strip (Weather + Battery + Music player) anchored above the dock.
 */
@Composable
private fun HeroClockHomePage(
    timeText: String,
    periodText: String,
    fullDate: String,
    status: DeviceStatus,
    weatherState: WeatherUiState,
    mediaState: MediaPlaybackState,
    showDefaultBanner: Boolean,
    onToggleClockFormat: () -> Unit,
    onOpenDrawer: () -> Unit,
    onOpenWidgetsPage: () -> Unit,
    onOpenMediaCenter: () -> Unit,
    onRequestMediaAccess: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaToggle: () -> Unit,
    onMediaNext: () -> Unit,
    onSetDefaultLauncher: () -> Unit,
    onDismissDefaultBanner: () -> Unit
) {
    val theme = LocalNexusThemeSpec.current
    val appearance = LocalNexusAppearance.current
    val searchShape = RoundedCornerShape(NexusTokens.SearchCornerRadius)
    val widgetBgBrush = remember(theme, appearance.surfaceOpacity) {
        NexusTokens.cardSurfaceBrush(theme, appearance.surfaceOpacity)
    }
    val glassBorderBrush = remember(theme) {
        NexusTokens.glassBorderBrush(theme, accentTint = false)
    }
    val searchBorderBrush = remember(theme) {
        NexusTokens.glassBorderBrush(theme, accentTint = true)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 18.dp, bottom = 4.dp),
        horizontalAlignment = Alignment.Start
    ) {
        // Hero Clock Block (top-aligned, crisp tabular digits)
        Column(
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onToggleClockFormat
            )
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.displayLarge,
                    color = theme.textPrimary
                )
                if (periodText.isNotEmpty()) {
                    Text(
                        text = periodText,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                        color = theme.textSecondary,
                        modifier = Modifier.padding(bottom = 10.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = fullDate,
                    style = MaterialTheme.typography.bodyMedium,
                    color = theme.textSecondary
                )
                val accentSummary = when (weatherState) {
                    is WeatherUiState.Ready -> "${weatherState.snapshot.temperatureC.toInt()}° ${weatherState.snapshot.locationLabel}"
                    else -> null
                }
                if (accentSummary != null) {
                    Text(
                        text = "·",
                        style = MaterialTheme.typography.bodyMedium,
                        color = theme.textSecondary
                    )
                    Text(
                        text = accentSummary,
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = theme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Rounded glass search pill with mono `/` cue matching demo
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(searchShape)
                .background(widgetBgBrush)
                .border(appearance.borderThicknessDp.dp, searchBorderBrush, searchShape)
                .semantics { contentDescription = "Search applications" }
                .clickable(onClick = onOpenDrawer)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = theme.textSecondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Search apps, shortcuts, settings",
                style = MaterialTheme.typography.bodyMedium,
                color = theme.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "/",
                style = NexusMonoStyle,
                color = theme.textSecondary.copy(alpha = 0.72f)
            )
        }

        AnimatedVisibility(
            visible = showDefaultBanner,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            DefaultLauncherCard(
                onSetDefault = onSetDefaultLauncher,
                onDismiss = onDismissDefaultBanner,
                modifier = Modifier.padding(top = 12.dp)
            )
        }

        // Open negative space over wallpaper middle
        Spacer(modifier = Modifier.weight(1f))

        // Anchored Home Widget Preview Stack matching demo Page 0 (Weather + Battery + Music)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(NexusTokens.WidgetGap)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(NexusTokens.WidgetGap)
            ) {
                HomeWeatherMiniCard(
                    weatherState = weatherState,
                    bgBrush = widgetBgBrush,
                    borderBrush = glassBorderBrush,
                    onClick = onOpenWidgetsPage,
                    modifier = Modifier.weight(1f)
                )
                HomeBatteryMiniCard(
                    status = status,
                    bgBrush = widgetBgBrush,
                    borderBrush = glassBorderBrush,
                    modifier = Modifier.weight(1f)
                )
            }
            HomeMusicMiniCard(
                mediaState = mediaState,
                bgBrush = widgetBgBrush,
                borderBrush = glassBorderBrush,
                onOpenMediaCenter = onOpenMediaCenter,
                onRequestMediaAccess = onRequestMediaAccess,
                onPrev = onMediaPrev,
                onTogglePlayPause = onMediaToggle,
                onNext = onMediaNext
            )
        }
    }
}

@Composable
private fun HomeWeatherMiniCard(
    weatherState: WeatherUiState,
    bgBrush: Brush,
    borderBrush: Brush,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalNexusThemeSpec.current
    val shape = RoundedCornerShape(NexusTokens.CardCornerRadius)

    Column(
        modifier = modifier
            .height(106.dp)
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderBrush, shape)
            .clickable(onClick = onClick)
            .padding(NexusTokens.WidgetPadding),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        when (weatherState) {
            is WeatherUiState.Ready -> {
                val snap = weatherState.snapshot
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = null,
                        tint = theme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = snap.conditionLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = "${snap.temperatureC.toInt()}°",
                        style = MaterialTheme.typography.headlineMedium,
                        color = theme.textPrimary
                    )
                    Text(
                        text = "${snap.humidityPercent}% RH",
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.textSecondary
                    )
                }
                Text(
                    text = snap.locationLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            WeatherUiState.Loading -> {
                Text("Weather", style = MaterialTheme.typography.labelLarge, color = theme.textSecondary)
                Text("Loading...", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                NexusProgressBar(progress = 0.45f)
            }
            else -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = null,
                        tint = theme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Open-Meteo",
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.textSecondary
                    )
                }
                Text(
                    text = "Set city",
                    style = MaterialTheme.typography.titleLarge,
                    color = theme.textPrimary
                )
                Text(
                    text = "Tap to configure weather",
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun HomeBatteryMiniCard(
    status: DeviceStatus,
    bgBrush: Brush,
    borderBrush: Brush,
    modifier: Modifier = Modifier
) {
    val theme = LocalNexusThemeSpec.current
    val shape = RoundedCornerShape(NexusTokens.CardCornerRadius)

    Column(
        modifier = modifier
            .height(106.dp)
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderBrush, shape)
            .padding(NexusTokens.WidgetPadding),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (status.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryFull,
                contentDescription = null,
                tint = theme.primary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (status.isCharging) "Charging" else "On battery",
                style = MaterialTheme.typography.labelSmall,
                color = theme.textSecondary,
                maxLines = 1
            )
        }
        Text(
            text = "${status.batteryPercent}%",
            style = MaterialTheme.typography.headlineMedium,
            color = theme.textPrimary
        )
        NexusProgressBar(
            progress = (status.batteryPercent / 100f).coerceIn(0f, 1f),
            height = 5.dp
        )
    }
}

@Composable
private fun HomeMusicMiniCard(
    mediaState: MediaPlaybackState,
    bgBrush: Brush,
    borderBrush: Brush,
    onOpenMediaCenter: () -> Unit,
    onRequestMediaAccess: () -> Unit,
    onPrev: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit
) {
    val theme = LocalNexusThemeSpec.current
    val shape = RoundedCornerShape(NexusTokens.CardCornerRadius)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgBrush)
            .border(1.dp, borderBrush, shape)
            .clickable(
                onClick = if (mediaState.hasPermission) onOpenMediaCenter else onRequestMediaAccess
            )
            .padding(NexusTokens.WidgetPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f).padding(end = 10.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = when {
                        !mediaState.hasPermission -> "Media controls"
                        !mediaState.hasActiveSession -> "Nothing playing"
                        else -> mediaState.title
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = theme.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        !mediaState.hasPermission -> "Tap to allow Notification Access"
                        !mediaState.hasActiveSession -> "Start playback in any media app"
                        else -> listOf(mediaState.artist, mediaState.album).filter { it.isNotBlank() }.joinToString(" · ")
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = theme.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (mediaState.hasActiveSession) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onPrev),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipPrevious,
                            contentDescription = "Previous track",
                            tint = theme.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(theme.primary)
                            .clickable(onClick = onTogglePlayPause),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (mediaState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (mediaState.isPlaying) "Pause" else "Play",
                            tint = NexusTokens.onAccent(theme),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onNext),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Next track",
                            tint = theme.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(theme.primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = theme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (mediaState.hasActiveSession && mediaState.durationMs > 0L) {
            val progress = (mediaState.positionMs.toFloat() / mediaState.durationMs.toFloat()).coerceIn(0f, 1f)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatCompactMs(mediaState.positionMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.textSecondary
                )
                NexusProgressBar(
                    progress = progress,
                    height = 4.dp,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = formatCompactMs(mediaState.durationMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.textSecondary
                )
            }
        }
    }
}

private fun formatCompactMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    return String.format(Locale.US, "%d:%02d", totalSec / 60L, totalSec % 60L)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FavoritesHomePage(
    favorites: List<LaunchableApp>,
    layout: HomeLayoutConfig,
    onGetCachedIcon: (String) -> ImageBitmap? = { null },
    onLoadIcon: suspend (String) -> ImageBitmap?,
    onLaunchApp: (String) -> Unit,
    onRemoveFavorite: (String) -> Unit,
    onOpenDrawer: () -> Unit
) {
    val theme = LocalNexusThemeSpec.current
    val appearance = LocalNexusAppearance.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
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
                    .clip(RoundedCornerShape(NexusTokens.CardCornerRadius))
                    .background(NexusTokens.widgetSurface(theme, appearance.surfaceOpacity))
                    .border(1.dp, NexusTokens.borderColor(theme), RoundedCornerShape(NexusTokens.CardCornerRadius))
                    .clickable(onClick = onOpenDrawer)
                    .padding(20.dp),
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
                items(
                    items = favorites,
                    key = { it.packageName },
                    contentType = { "favorite_app" }
                ) { app ->
                    var icon by remember(app.packageName) { mutableStateOf(onGetCachedIcon(app.packageName)) }
                    LaunchedEffect(app.packageName) {
                        if (icon == null) {
                            icon = onLoadIcon(app.packageName)
                        }
                    }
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
                                .background(NexusTokens.innerCardFill(theme))
                                .border(1.dp, NexusTokens.borderColor(theme), RoundedCornerShape((layout.iconSizeDp * 0.30f).dp)),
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
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.textSecondary,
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
