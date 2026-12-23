package com.nexus.launcher.feature.home

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import com.nexus.launcher.core.data.AppCategory
import com.nexus.launcher.core.data.BackupPreview
import com.nexus.launcher.core.data.BuiltInWidgetKind
import com.nexus.launcher.core.data.DockAdvancedConfig
import com.nexus.launcher.core.data.DrawerSortOrder
import com.nexus.launcher.core.data.ExtractedPalette
import com.nexus.launcher.core.data.FloatingUtilitiesConfig
import com.nexus.launcher.core.data.GestureConfig
import com.nexus.launcher.core.data.HomeLayoutConfig
import com.nexus.launcher.core.data.LauncherWidgetConfig
import com.nexus.launcher.core.data.MonitorRefreshInterval
import com.nexus.launcher.core.data.PrivacyControlsConfig
import com.nexus.launcher.core.data.QuickTileId
import com.nexus.launcher.core.data.SmartSearchResult
import com.nexus.launcher.core.data.WallpaperCropMode
import com.nexus.launcher.core.data.WallpaperTarget
import com.nexus.launcher.core.data.WeatherLocationConfig
import com.nexus.launcher.core.design.ResolvedAppearance
import com.nexus.launcher.core.motion.MotionConfig
import com.nexus.launcher.core.theme.NexusThemeSpec
import com.nexus.launcher.core.theme.ThemeMode

@Immutable
data class HomeNavigationActions(
    val onOpenDrawer: () -> Unit,
    val onCloseDrawer: () -> Unit,
    val onOpenControlCenter: () -> Unit,
    val onCloseControlCenter: () -> Unit,
    val onOpenWallpaperEngine: () -> Unit,
    val onCloseWallpaperEngine: () -> Unit,
    val onOpenSettingsCenter: () -> Unit,
    val onCloseSettingsCenter: () -> Unit,
    val onOpenSystemMonitor: () -> Unit,
    val onCloseSystemMonitor: () -> Unit,
    val onOpenNotificationCenter: () -> Unit,
    val onCloseNotificationCenter: () -> Unit,
    val onOpenMediaCenter: () -> Unit,
    val onCloseMediaCenter: () -> Unit,
    val onOpenDesktopMode: () -> Unit,
    val onCloseDesktopMode: () -> Unit,
    val onSetEditMode: (Boolean) -> Unit,
    val onDismissMessage: () -> Unit
)

@Immutable
data class HomeDrawerAndDockActions(
    val onLoadIcon: suspend (String) -> ImageBitmap?,
    val onGetCachedIcon: (String) -> ImageBitmap? = { null },
    val onToggleClockFormat: () -> Unit,
    val onSearchQueryChange: (String) -> Unit,
    val onSubmitSearch: (String) -> Unit,
    val onClearSearchHistory: () -> Unit,
    val onCategoryChange: (AppCategory) -> Unit,
    val onSortChange: (DrawerSortOrder) -> Unit,
    val onToggleShowHidden: () -> Unit,
    val onToggleFavorite: (String) -> Unit,
    val onToggleDockPin: (String) -> Unit,
    val onToggleHidden: (String) -> Unit,
    val onReorderDock: (Int, Int) -> Unit,
    val onUpdateDockStyle: (Float?, Int?, Int?, Int?, Int?, Boolean?) -> Unit,
    val onUpdateDrawerLayout: (Int?, Int?, Boolean?) -> Unit,
    val onLaunchApp: (String) -> Unit,
    val onOpenAppInfo: (String) -> Unit,
    val onSetDefaultLauncher: () -> Unit,
    val onDismissDefaultBanner: () -> Unit,
    val onBuildSmartSearch: (String) -> List<SmartSearchResult>,
    val onSmartResultClick: (SmartSearchResult) -> Unit
)

@Immutable
data class HomeSystemControlActions(
    val onToggleControlCenterExpanded: () -> Unit,
    val onToggleDarkTheme: () -> Unit,
    val onBrightnessChange: (Float) -> Unit,
    val onVolumeChange: (Int) -> Unit,
    val onMoveQuickTile: (QuickTileId, Int) -> Unit,
    val onToggleQuickTileVisibility: (QuickTileId) -> Unit,
    val onOpenTileAction: (QuickTileId) -> Unit,
    val onOpenWriteSettings: () -> Unit,
    val onRecheckWriteSettings: () -> Unit,
    val onOpenSystemSettings: () -> Unit,
    val onOpenAppDetails: () -> Unit,
    val onOpenBatterySettings: () -> Unit,
    val onRefreshDiagnostics: () -> Unit
)

@Immutable
data class HomeWidgetAndMediaActions(
    val onAddBuiltInWidget: (BuiltInWidgetKind) -> Unit,
    val onAddAndroidAppWidget: () -> Unit,
    val onUpdateWidget: (LauncherWidgetConfig) -> Unit,
    val onRemoveWidget: (String) -> Unit,
    val onMoveWidget: (Int, Int) -> Unit,
    val onSaveWeatherLocation: (WeatherLocationConfig) -> Unit,
    val onRefreshWeather: () -> Unit,
    val onRequestCalendarPermission: () -> Unit,
    val onRequestMediaAccess: () -> Unit,
    val onMediaPrev: () -> Unit,
    val onMediaToggle: () -> Unit,
    val onMediaNext: () -> Unit,
    val onMediaSeekTo: (Long) -> Unit
)

@Immutable
data class HomeWallpaperActions(
    val onLoadWallpaperPreview: suspend (String) -> Bitmap?,
    val onSelectWallpaperKey: (String) -> Unit,
    val onPickLocalPhoto: () -> Unit,
    val onToggleFavoriteWallpaper: (String) -> Unit,
    val onApplyWallpaper: (String, WallpaperTarget, WallpaperCropMode) -> Unit,
    val onApplyPalette: (ExtractedPalette) -> Unit,
    val onResetPalette: () -> Unit
)

@Immutable
data class HomeCustomizationActions(
    val onSelectThemeMode: (ThemeMode) -> Unit,
    val onApplyThemePreset: (NexusThemeSpec) -> Unit,
    val onUpdateCustomThemeSpec: (NexusThemeSpec) -> Unit,
    val onSaveCustomTheme: (String, NexusThemeSpec) -> Unit,
    val onDeleteSavedTheme: (String) -> Unit,
    val onApplyExtractedPaletteFromSettings: () -> Unit,
    val onImportThemeJson: () -> Unit,
    val onExportThemeJson: () -> Unit,
    val onUpdateAppearance: (ResolvedAppearance) -> Unit,
    val onUpdateHomeLayout: (HomeLayoutConfig) -> Unit,
    val onRestoreDefaultLayout: () -> Unit,
    val onUpdateDockAdvanced: (DockAdvancedConfig) -> Unit,
    val onToggleDockLabels: (Boolean) -> Unit,
    val onUpdateMotion: (MotionConfig) -> Unit,
    val onUpdateGestures: (GestureConfig) -> Unit,
    val onExportBackup: () -> Unit,
    val onImportBackup: () -> Unit,
    val onConfirmRestoreBackup: (BackupPreview) -> Unit,
    val onDismissBackupPreview: () -> Unit,
    val onResetAllPhase4: () -> Unit
)

@Immutable
data class HomeShellPhase5Actions(
    val onSelectMonitorRefresh: (MonitorRefreshInterval) -> Unit,
    val onRefreshSystemStatus: () -> Unit,
    val onToggleGroupNotifications: (Boolean) -> Unit,
    val onOpenNotification: (String) -> Unit,
    val onDismissNotification: (String) -> Unit,
    val onClearAllNotifications: () -> Unit,
    val onToggleDesktopAutoLaunch: (Boolean) -> Unit,
    val onRefreshDisplays: () -> Unit,
    val onLaunchDesktopPresentation: (Int) -> Unit,
    val onStopDesktopPresentation: () -> Unit,
    val onTogglePlugin: (String, Boolean) -> Unit,
    val onToggleAutomationGlobal: (Boolean) -> Unit,
    val onToggleAutomationRule: (String, Boolean) -> Unit,
    val onEvaluateAutomationNow: () -> Unit,
    val onUpdateFloatingUtilities: (FloatingUtilitiesConfig) -> Unit,
    val onUpdatePrivacyControls: (PrivacyControlsConfig) -> Unit,
    val onRequestContactsPermission: () -> Unit
)

@Immutable
data class HomeScreenActions(
    val navigation: HomeNavigationActions,
    val drawerAndDock: HomeDrawerAndDockActions,
    val systemControl: HomeSystemControlActions,
    val widgetsAndMedia: HomeWidgetAndMediaActions,
    val wallpaper: HomeWallpaperActions,
    val customization: HomeCustomizationActions,
    val shellPhase5: HomeShellPhase5Actions
)
