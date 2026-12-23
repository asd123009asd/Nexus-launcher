package com.nexus.launcher.feature.home

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nexus.launcher.NexusApplication
import com.nexus.launcher.core.common.DefaultLauncherHelper
import com.nexus.launcher.core.data.AppCategory
import com.nexus.launcher.core.data.AutomationActionType
import com.nexus.launcher.core.data.AutomationEvaluation
import com.nexus.launcher.core.data.BackupPayload
import com.nexus.launcher.core.data.BackupPreview
import com.nexus.launcher.core.data.BuiltInWidgetKind
import com.nexus.launcher.core.data.DesktopExperienceSettings
import com.nexus.launcher.core.data.DesktopModeState
import com.nexus.launcher.core.data.DeviceDiagnosticsCollector
import com.nexus.launcher.core.data.DeviceDiagnosticsReport
import com.nexus.launcher.core.data.DeviceStatus
import com.nexus.launcher.core.data.DockAdvancedConfig
import com.nexus.launcher.core.data.DrawerSortOrder
import com.nexus.launcher.core.data.ExtractedPalette
import com.nexus.launcher.core.data.FloatingUtilitiesConfig
import com.nexus.launcher.core.data.GestureConfig
import com.nexus.launcher.core.data.HomeLayoutConfig
import com.nexus.launcher.core.data.LaunchableApp
import com.nexus.launcher.core.data.LauncherSettings
import com.nexus.launcher.core.data.LauncherWidgetConfig
import com.nexus.launcher.core.data.MediaPlaybackState
import com.nexus.launcher.core.data.MemorySample
import com.nexus.launcher.core.data.MonitorRefreshInterval
import com.nexus.launcher.core.data.NotificationFeedState
import com.nexus.launcher.core.data.PackageChangeReceiver
import com.nexus.launcher.core.data.Phase4Settings
import com.nexus.launcher.core.data.Phase5Settings
import com.nexus.launcher.core.data.PrivacyControlsConfig
import com.nexus.launcher.core.data.QuickTileId
import com.nexus.launcher.core.data.SmartSearchResult
import com.nexus.launcher.core.data.UpcomingCalendarEvent
import com.nexus.launcher.core.data.WallpaperCropMode
import com.nexus.launcher.core.data.WallpaperPresetId
import com.nexus.launcher.core.data.WallpaperTarget
import com.nexus.launcher.core.data.WeatherLocationConfig
import com.nexus.launcher.core.data.WeatherUiState
import com.nexus.launcher.core.data.SystemStatusRepository
import com.nexus.launcher.core.design.ResolvedAppearance
import com.nexus.launcher.core.motion.AnimationPreset
import com.nexus.launcher.core.motion.MotionConfig
import com.nexus.launcher.core.permissions.WriteSettingsPermissionUiState
import com.nexus.launcher.core.plugins.NexusPluginSnapshot
import com.nexus.launcher.core.theme.NexusThemeSpec
import com.nexus.launcher.core.theme.SavedCustomTheme
import com.nexus.launcher.core.theme.ThemeMode
import com.nexus.launcher.core.theme.ThemePresets
import com.nexus.launcher.feature.settings.SettingsCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.util.UUID

@Immutable
data class DockAppItem(
    val app: LaunchableApp,
    val icon: ImageBitmap?
)

@Immutable
data class HomeUiState(
    // Preserved Phase 1 & 2 state
    val now: LocalDateTime = LocalDateTime.now(),
    val status: DeviceStatus = DeviceStatus(),
    val settings: LauncherSettings = LauncherSettings(),
    val allApps: List<LaunchableApp> = emptyList(),
    val dockItems: List<DockAppItem> = emptyList(),
    val installedCount: Int = 0,
    val isDefaultLauncher: Boolean = false,
    val isDrawerOpen: Boolean = false,
    val isEditMode: Boolean = false,
    val searchQuery: String = "",
    val selectedCategory: AppCategory = AppCategory.ALL,
    val showHiddenOnly: Boolean = false,
    val errorMessage: String? = null,
    // Phase 3 Desktop Experience state
    val desktopSettings: DesktopExperienceSettings = DesktopExperienceSettings(),
    val isControlCenterOpen: Boolean = false,
    val isWallpaperEngineOpen: Boolean = false,
    val weatherState: WeatherUiState = WeatherUiState.Unconfigured,
    val hasCalendarPermission: Boolean = false,
    val upcomingEvents: List<UpcomingCalendarEvent> = emptyList(),
    val mediaState: MediaPlaybackState = MediaPlaybackState(),
    val localWallpaperKeys: List<String> = emptyList(),
    val previewPalette: ExtractedPalette? = null,
    val infoMessage: String? = null,
    // Phase 4 Advanced Customization & Theme Engine state
    val phase4: Phase4Settings = Phase4Settings(),
    val isSettingsOpen: Boolean = false,
    val settingsInitialCategory: SettingsCategory = SettingsCategory.THEMES,
    val pendingBackupPreview: BackupPreview? = null,
    // Phase 5 Advanced Features & Android Desktop Shell state
    val phase5: Phase5Settings = Phase5Settings(),
    val isSystemMonitorOpen: Boolean = false,
    val isNotificationCenterOpen: Boolean = false,
    val isMediaCenterOpen: Boolean = false,
    val isDesktopModeOpen: Boolean = false,
    val memoryHistory: List<MemorySample> = emptyList(),
    val notificationFeed: NotificationFeedState = NotificationFeedState(),
    val desktopModeState: DesktopModeState = DesktopModeState(),
    val plugins: List<NexusPluginSnapshot> = emptyList(),
    val automationLiveEval: AutomationEvaluation = AutomationEvaluation(),
    val automationPreviewEval: AutomationEvaluation = AutomationEvaluation(),
    val hasContactsPermission: Boolean = false,
    // ColorOS / OEM Compatibility & Runtime Diagnostics
    val diagnostics: DeviceDiagnosticsReport = DeviceDiagnosticsReport(),
    val writeSettingsState: WriteSettingsPermissionUiState = WriteSettingsPermissionUiState()
)

class HomeViewModel(application: Application) : AndroidViewModel(application) {
    private val nexusApp = application as NexusApplication
    private val appRepository = nexusApp.appRepository
    private val statusRepository = nexusApp.systemStatusRepository
    private val preferences = nexusApp.preferences
    private val phase3Prefs = nexusApp.phase3Preferences
    private val phase4Prefs = nexusApp.phase4Preferences
    private val phase5Prefs = nexusApp.phase5Preferences
    private val backupRepository = nexusApp.configBackupRepository
    private val wallpaperRepository = nexusApp.wallpaperRepository
    private val weatherRepository = nexusApp.weatherRepository
    private val calendarRepository = nexusApp.calendarRepository
    private val mediaRepository = nexusApp.mediaRepository
    private val monitorHistory = nexusApp.systemMonitorHistory
    private val notificationRepository = nexusApp.notificationRepository
    private val smartSearchRepository = nexusApp.smartSearchRepository
    val desktopModeManager = nexusApp.desktopModeManager
    private val pluginManager = nexusApp.pluginManager
    private val automationEngine = nexusApp.automationEngine
    private val writeSettingsManager = nexusApp.writeSettingsPermissionManager
    val appWidgetHostManager = nexusApp.appWidgetHostManager

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private var lastWeatherLocation: WeatherLocationConfig? = null
    private var clockJob: Job? = null
    @Volatile
    private var isForeground: Boolean = true

    private val packageReceiver = PackageChangeReceiver { pkg ->
        appRepository.evictIcon(pkg)
        loadApps()
    }

    init {
        packageReceiver.register(application)
        refreshDefaultStatus()
        refreshSystemStatus()
        refreshLocalWallpapers()
        refreshCalendar()
        refreshMedia()
        refreshContactsPermission()
        refreshWriteSettingsPermission(fromResume = false)
        refreshDiagnostics()
        observeSettings()
        observePhase3Settings()
        observePhase4Settings()
        observePhase5State()
        startClockLoop()
        loadApps()
    }

    override fun onCleared() {
        clockJob?.cancel()
        clockJob = null
        packageReceiver.unregister(getApplication())
        super.onCleared()
    }

    private fun observeSettings() {
        viewModelScope.launch {
            preferences.settings.collectLatest { settings ->
                _uiState.update { it.copy(settings = settings) }
                val apps = _uiState.value.allApps
                if (apps.isNotEmpty()) {
                    populateDock(apps, settings.dockPackagesOrdered)
                }
            }
        }
    }

    private fun observePhase3Settings() {
        viewModelScope.launch {
            phase3Prefs.settings.collectLatest { desktop ->
                _uiState.update { it.copy(desktopSettings = desktop) }
                if (desktop.weatherLocation != lastWeatherLocation) {
                    lastWeatherLocation = desktop.weatherLocation
                    refreshWeather(force = false)
                }
            }
        }
    }

    private fun observePhase4Settings() {
        viewModelScope.launch {
            phase4Prefs.settings.collectLatest { phase4 ->
                _uiState.update { it.copy(phase4 = phase4) }
            }
        }
    }

    private fun observePhase5State() {
        viewModelScope.launch {
            phase5Prefs.settings.collectLatest { p5 ->
                _uiState.update { it.copy(phase5 = p5) }
                pluginManager.applyEnabledIds(p5.enabledPluginIds)
                notificationRepository.updatePrivacySettings(
                    enabled = p5.privacy.notificationsEnabled,
                    redact = p5.privacy.redactSensitiveContent
                )
                desktopModeManager.setEnabledByUser(p5.privacy.desktopModeEnabled)
                refreshAutomationEvaluations(apply = false)
            }
        }
        viewModelScope.launch {
            monitorHistory.samples.collectLatest { samples ->
                _uiState.update { it.copy(memoryHistory = samples) }
            }
        }
        viewModelScope.launch {
            notificationRepository.state.collectLatest { feed ->
                _uiState.update { it.copy(notificationFeed = feed) }
            }
        }
        viewModelScope.launch {
            desktopModeManager.state.collectLatest { ds ->
                _uiState.update { it.copy(desktopModeState = ds) }
            }
        }
        viewModelScope.launch {
            pluginManager.snapshots.collectLatest { snaps ->
                _uiState.update { it.copy(plugins = snaps) }
            }
        }
        viewModelScope.launch {
            writeSettingsManager.state.collectLatest { ws ->
                _uiState.update { it.copy(writeSettingsState = ws) }
            }
        }
    }

    fun setForeground(foreground: Boolean) {
        if (isForeground == foreground && (if (foreground) clockJob?.isActive == true else clockJob == null)) {
            return
        }
        isForeground = foreground
        if (foreground) {
            refreshSystemStatus()
            refreshMedia()
            startClockLoop()
        } else {
            clockJob?.cancel()
            clockJob = null
        }
    }

    private fun startClockLoop() {
        clockJob?.cancel()
        clockJob = viewModelScope.launch {
            while (isActive && isForeground) {
                val p5 = _uiState.value.phase5
                val now = LocalDateTime.now()
                val shouldPollTelemetry = p5.monitorRefresh != MonitorRefreshInterval.PAUSED
                val readMedia = p5.privacy.mediaCenterEnabled
                val fallbackMediaAccess = if (!readMedia) {
                    withContext(Dispatchers.IO) { mediaRepository.hasNotificationListenerAccess() }
                } else {
                    false
                }
                val (updatedStatus, updatedMedia) = withContext(Dispatchers.IO) {
                    val status = if (shouldPollTelemetry) statusRepository.readCurrentStatus() else null
                    val media = if (readMedia) mediaRepository.readPlaybackState() else null
                    status to media
                }
                if (updatedStatus != null) {
                    monitorHistory.record(updatedStatus)
                }
                val resolvedMedia = updatedMedia ?: MediaPlaybackState(hasPermission = fallbackMediaAccess)
                _uiState.update {
                    it.copy(
                        now = now,
                        status = updatedStatus ?: it.status,
                        mediaState = resolvedMedia
                    )
                }
                refreshAutomationEvaluations(apply = p5.privacy.automationEnabled)
                val waitMs = p5.monitorRefresh.intervalMs ?: 20_000L
                delay(waitMs)
            }
        }
    }

    fun loadApps() {
        viewModelScope.launch {
            val installed = appRepository.loadLaunchableApps()
            _uiState.update { it.copy(allApps = installed, installedCount = installed.size) }
            populateDock(installed, _uiState.value.settings.dockPackagesOrdered)
        }
    }

    fun getCachedIcon(packageName: String): ImageBitmap? =
        appRepository.getCachedIcon(packageName)

    suspend fun loadIconBitmap(packageName: String): ImageBitmap? =
        appRepository.loadIconBitmap(packageName)

    private suspend fun populateDock(installed: List<LaunchableApp>, orderedDock: List<String>) {
        val dockApps = appRepository.selectDockApps(installed, orderedDock)
        val items = dockApps.map { app ->
            DockAppItem(
                app = app,
                icon = appRepository.loadIconBitmap(app.packageName)
            )
        }
        _uiState.update { it.copy(dockItems = items) }
    }

    fun refreshDefaultStatus() {
        _uiState.update {
            it.copy(isDefaultLauncher = DefaultLauncherHelper.isDefaultLauncher(getApplication()))
        }
    }

    fun refreshSystemStatus() {
        viewModelScope.launch {
            val status = withContext(Dispatchers.IO) { statusRepository.readCurrentStatus() }
            monitorHistory.record(status)
            _uiState.update { it.copy(status = status) }
        }
    }

    fun refreshMedia() {
        val enabled = _uiState.value.phase5.privacy.mediaCenterEnabled
        viewModelScope.launch {
            val media = withContext(Dispatchers.IO) {
                if (enabled) {
                    mediaRepository.readPlaybackState()
                } else {
                    MediaPlaybackState(hasPermission = mediaRepository.hasNotificationListenerAccess())
                }
            }
            _uiState.update { it.copy(mediaState = media) }
        }
    }

    fun refreshContactsPermission() {
        _uiState.update { it.copy(hasContactsPermission = smartSearchRepository.hasContactsPermission()) }
    }

    fun refreshNotifications() {
        notificationRepository.refreshFromActiveService()
    }

    fun refreshDiagnostics() {
        viewModelScope.launch {
            val report = withContext(Dispatchers.IO) {
                DeviceDiagnosticsCollector.collect(getApplication(), nexusApp)
            }
            _uiState.update { it.copy(diagnostics = report) }
        }
    }

    fun refreshWriteSettingsPermission(fromResume: Boolean = false) {
        val ws = writeSettingsManager.refresh(fromResume = fromResume)
        if (ws.isGranted && _uiState.value.desktopSettings.windowBrightness >= 0f) {
            viewModelScope.launch { phase3Prefs.setWindowBrightness(-1f) }
        }
        refreshSystemStatus()
        refreshDiagnostics()
    }

    fun requestWriteSettingsPermission(
        hostContext: Context,
        launchWithActivityResult: ((Intent) -> Unit)? = null
    ) {
        val outcome = writeSettingsManager.openSettings(
            hostContext = hostContext,
            launchWithActivityResult = launchWithActivityResult
        )
        if (!outcome.launched && outcome.errorMessage != null) {
            _uiState.update { it.copy(errorMessage = outcome.errorMessage) }
        } else if (outcome.launched && outcome.usedFallback) {
            _uiState.update {
                it.copy(infoMessage = "Opened OEM settings fallback. Select NEXUS Launcher under Modify system settings.")
            }
        }
    }

    fun refreshCalendar() {
        viewModelScope.launch {
            val granted = calendarRepository.hasCalendarPermission()
            val events = if (granted) calendarRepository.loadUpcomingEvents(3) else emptyList()
            _uiState.update { it.copy(hasCalendarPermission = granted, upcomingEvents = events) }
        }
    }

    fun refreshWeather(force: Boolean = true) {
        val loc = _uiState.value.desktopSettings.weatherLocation
        if (!loc.isConfigured) {
            _uiState.update { it.copy(weatherState = WeatherUiState.Unconfigured) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(weatherState = WeatherUiState.Loading) }
            _uiState.update { it.copy(weatherState = weatherRepository.fetchWeather(loc, force = force)) }
        }
    }

    fun refreshLocalWallpapers() {
        _uiState.update { it.copy(localWallpaperKeys = wallpaperRepository.listLocalWallpapers()) }
    }

    // ---- Overlay navigation ----
    private fun clearAllOverlays(state: HomeUiState): HomeUiState = state.copy(
        isDrawerOpen = false,
        isEditMode = false,
        isControlCenterOpen = false,
        isWallpaperEngineOpen = false,
        isSettingsOpen = false,
        isSystemMonitorOpen = false,
        isNotificationCenterOpen = false,
        isMediaCenterOpen = false,
        isDesktopModeOpen = false
    )

    fun openDrawer() { _uiState.update { clearAllOverlays(it).copy(isDrawerOpen = true) } }
    fun closeDrawer() { _uiState.update { it.copy(isDrawerOpen = false, searchQuery = "", showHiddenOnly = false) } }

    fun openControlCenter() {
        refreshSystemStatus()
        _uiState.update { clearAllOverlays(it).copy(isControlCenterOpen = true) }
    }
    fun closeControlCenter() { _uiState.update { it.copy(isControlCenterOpen = false) } }

    fun openWallpaperEngine() {
        refreshLocalWallpapers()
        _uiState.update { clearAllOverlays(it).copy(isWallpaperEngineOpen = true) }
    }
    fun closeWallpaperEngine() { _uiState.update { it.copy(isWallpaperEngineOpen = false) } }

    fun openSettingsCenter(category: SettingsCategory = SettingsCategory.THEMES) {
        if (category == SettingsCategory.DIAGNOSTICS) refreshDiagnostics()
        _uiState.update {
            clearAllOverlays(it).copy(isSettingsOpen = true, settingsInitialCategory = category)
        }
    }
    fun returnToHomeScreen() {
        _uiState.update { clearAllOverlays(it).copy(searchQuery = "", showHiddenOnly = false) }
    }
    fun closeSettingsCenter() { _uiState.update { it.copy(isSettingsOpen = false) } }

    fun openSystemMonitor() {
        refreshSystemStatus()
        _uiState.update { clearAllOverlays(it).copy(isSystemMonitorOpen = true) }
    }
    fun closeSystemMonitor() { _uiState.update { it.copy(isSystemMonitorOpen = false) } }

    fun openNotificationCenter() {
        refreshNotifications()
        _uiState.update { clearAllOverlays(it).copy(isNotificationCenterOpen = true) }
    }
    fun closeNotificationCenter() { _uiState.update { it.copy(isNotificationCenterOpen = false) } }

    fun openMediaCenter() {
        refreshMedia()
        _uiState.update { clearAllOverlays(it).copy(isMediaCenterOpen = true) }
    }
    fun closeMediaCenter() { _uiState.update { it.copy(isMediaCenterOpen = false) } }

    fun openDesktopMode() {
        desktopModeManager.refreshDisplays()
        _uiState.update { clearAllOverlays(it).copy(isDesktopModeOpen = true) }
    }
    fun closeDesktopMode() { _uiState.update { it.copy(isDesktopModeOpen = false) } }

    fun setEditMode(enabled: Boolean) {
        _uiState.update { clearAllOverlays(it).copy(isEditMode = enabled) }
    }

    // ---- Phase 1 & 2 Controls (preserved) ----
    fun updateSearchQuery(query: String) { _uiState.update { it.copy(searchQuery = query) } }
    fun submitSearch(query: String) { viewModelScope.launch { preferences.recordSearch(query) } }
    fun clearSearchHistory() { viewModelScope.launch { preferences.clearSearchHistory() } }
    fun setCategory(category: com.nexus.launcher.core.data.AppCategory) { _uiState.update { it.copy(selectedCategory = category) } }
    fun toggleShowHiddenOnly() { _uiState.update { it.copy(showHiddenOnly = !it.showHiddenOnly) } }
    fun setSortOrder(order: DrawerSortOrder) { viewModelScope.launch { preferences.setSortOrder(order) } }
    fun toggleClockFormat() { viewModelScope.launch { preferences.setClock24Hour(!_uiState.value.settings.clock24Hour) } }
    fun dismissDefaultBanner() { viewModelScope.launch { preferences.setDismissDefaultBanner(true) } }

    fun toggleFavorite(packageName: String) {
        viewModelScope.launch {
            val current = _uiState.value.settings.favoritePackages
            preferences.setFavorites(if (packageName in current) current - packageName else current + packageName)
        }
    }

    fun toggleHidden(packageName: String) {
        viewModelScope.launch {
            val current = _uiState.value.settings.hiddenPackages
            preferences.setHiddenPackages(if (packageName in current) current - packageName else current + packageName)
        }
    }

    fun toggleDockPin(packageName: String) {
        viewModelScope.launch {
            val current = _uiState.value.dockItems.map { it.app.packageName }.toMutableList()
            if (packageName in current) current.remove(packageName)
            else {
                if (current.size >= 5) current.removeAt(current.lastIndex)
                current.add(packageName)
            }
            preferences.setDockPackagesOrdered(current)
        }
    }

    fun reorderDock(fromIndex: Int, toIndex: Int) {
        val currentItems = _uiState.value.dockItems.toMutableList()
        if (fromIndex !in currentItems.indices || toIndex !in currentItems.indices || fromIndex == toIndex) return
        val moved = currentItems.removeAt(fromIndex)
        currentItems.add(toIndex, moved)
        _uiState.update { it.copy(dockItems = currentItems) }
        viewModelScope.launch { preferences.setDockPackagesOrdered(currentItems.map { it.app.packageName }) }
    }

    fun updateDockStyle(
        opacity: Float? = null,
        iconSizeDp: Int? = null,
        spacingDp: Int? = null,
        heightDp: Int? = null,
        cornerRadiusDp: Int? = null,
        showLabels: Boolean? = null
    ) {
        viewModelScope.launch {
            preferences.updateDockStyle(opacity, iconSizeDp, spacingDp, heightDp, cornerRadiusDp, showLabels)
            val currentAdv = _uiState.value.phase4.dockAdvanced
            phase4Prefs.setDockAdvanced(
                currentAdv.copy(
                    transparency = opacity ?: currentAdv.transparency,
                    iconSizeDp = iconSizeDp ?: currentAdv.iconSizeDp,
                    iconSpacingDp = spacingDp ?: currentAdv.iconSpacingDp,
                    heightDp = heightDp ?: currentAdv.heightDp,
                    cornerRadiusDp = cornerRadiusDp ?: currentAdv.cornerRadiusDp
                )
            )
        }
    }

    fun updateDrawerLayout(columns: Int? = null, iconSizeDp: Int? = null, showLabels: Boolean? = null) {
        viewModelScope.launch { preferences.updateDrawerLayout(columns, iconSizeDp, showLabels) }
    }

    fun launchApp(packageName: String) {
        if (appRepository.launchApp(packageName)) {
            _uiState.update { it.copy(isDrawerOpen = false) }
            viewModelScope.launch { preferences.recordLaunchedApp(packageName) }
        } else {
            _uiState.update { it.copy(errorMessage = "Unable to launch application.") }
        }
    }

    fun openAppInfo(packageName: String) {
        if (!appRepository.openAppInfo(packageName)) {
            _uiState.update { it.copy(errorMessage = "Unable to open application info.") }
        }
    }

    // ---- Phase 3 Control Center ----
    fun toggleControlCenterExpanded() {
        viewModelScope.launch {
            phase3Prefs.setControlCenterExpanded(!_uiState.value.desktopSettings.controlCenterExpanded)
        }
    }

    fun toggleDarkTheme() {
        viewModelScope.launch {
            val nextDark = !_uiState.value.desktopSettings.darkThemeEnabled
            phase3Prefs.setDarkThemeEnabled(nextDark)
            phase4Prefs.setThemeMode(
                if (nextDark) ThemeMode.AMOLED_BLACK else ThemeMode.MATERIAL_LIGHT,
                manualOverride = false
            )
        }
    }

    fun setBrightness(normalized: Float) {
        val clamped = normalized.coerceIn(0.08f, 1f)
        val ws = writeSettingsManager.refresh(fromResume = false)
        if (!ws.isGranted) {
            // Smooth window-only fallback without triggering repeated Settings navigation prompts.
            viewModelScope.launch { phase3Prefs.setWindowBrightness(clamped) }
            return
        }
        when (val result = statusRepository.setSystemBrightness(clamped)) {
            is SystemStatusRepository.SystemBrightnessWriteResult.Success -> {
                viewModelScope.launch { phase3Prefs.setWindowBrightness(-1f) }
                refreshSystemStatus()
            }
            is SystemStatusRepository.SystemBrightnessWriteResult.MissingPermission -> {
                writeSettingsManager.refresh(fromResume = false)
                viewModelScope.launch { phase3Prefs.setWindowBrightness(clamped) }
            }
            is SystemStatusRepository.SystemBrightnessWriteResult.SecurityDenied -> {
                writeSettingsManager.refresh(fromResume = false)
                viewModelScope.launch { phase3Prefs.setWindowBrightness(clamped) }
                _uiState.update {
                    it.copy(errorMessage = "${result.message} Falling back to launcher brightness.")
                }
            }
            is SystemStatusRepository.SystemBrightnessWriteResult.Failed -> {
                viewModelScope.launch { phase3Prefs.setWindowBrightness(clamped) }
                _uiState.update {
                    it.copy(infoMessage = "${result.message} Adjusted launcher brightness instead.")
                }
            }
        }
    }

    fun setMediaVolume(value: Int) {
        statusRepository.setMediaVolume(value)
        refreshSystemStatus()
    }

    fun moveQuickTile(tile: QuickTileId, delta: Int) {
        val list = _uiState.value.desktopSettings.quickTileOrder.toMutableList()
        val from = list.indexOf(tile)
        val to = (from + delta).coerceIn(0, list.lastIndex)
        if (from == -1 || from == to) return
        list.removeAt(from)
        list.add(to, tile)
        viewModelScope.launch { phase3Prefs.setQuickTileOrder(list) }
    }

    fun toggleQuickTileVisibility(tile: QuickTileId) {
        val current = _uiState.value.desktopSettings.hiddenQuickTiles
        viewModelScope.launch {
            phase3Prefs.setHiddenQuickTiles(if (tile in current) current - tile else current + tile)
        }
    }

    // ---- Phase 3 Widgets ----
    fun addBuiltInWidget(kind: BuiltInWidgetKind) {
        val newWidget = LauncherWidgetConfig(
            id = "w_${UUID.randomUUID().toString().take(8)}",
            kind = kind,
            spanColumns = if (kind == BuiltInWidgetKind.BATTERY || kind == BuiltInWidgetKind.SYSTEM_MONITOR) 1 else 2,
            heightDp = kind.defaultHeightDp,
            use24Hour = _uiState.value.settings.clock24Hour
        )
        viewModelScope.launch { phase3Prefs.setWidgets(_uiState.value.desktopSettings.widgets + newWidget) }
    }

    fun addBoundAndroidAppWidget(appWidgetId: Int) {
        val newWidget = LauncherWidgetConfig(
            id = "aw_$appWidgetId",
            kind = BuiltInWidgetKind.APP_WIDGET,
            spanColumns = 2,
            heightDp = 180,
            bgOpacity = 0.4f,
            paddingDp = 8,
            appWidgetId = appWidgetId
        )
        viewModelScope.launch { phase3Prefs.setWidgets(_uiState.value.desktopSettings.widgets + newWidget) }
    }

    fun updateWidget(updated: LauncherWidgetConfig) {
        val list = _uiState.value.desktopSettings.widgets.map { if (it.id == updated.id) updated else it }
        if (updated.kind == BuiltInWidgetKind.APP_WIDGET && updated.appWidgetId >= 0) {
            appWidgetHostManager.updateWidgetSize(
                updated.appWidgetId,
                widthDp = if (updated.spanColumns == 2) 340 else 160,
                heightDp = updated.heightDp
            )
        }
        viewModelScope.launch { phase3Prefs.setWidgets(list) }
    }

    fun removeWidget(id: String) {
        val target = _uiState.value.desktopSettings.widgets.firstOrNull { it.id == id }
        if (target?.kind == BuiltInWidgetKind.APP_WIDGET && target.appWidgetId >= 0) {
            appWidgetHostManager.deleteWidgetId(target.appWidgetId)
        }
        viewModelScope.launch {
            phase3Prefs.setWidgets(_uiState.value.desktopSettings.widgets.filterNot { it.id == id })
        }
    }

    fun moveWidget(fromIndex: Int, toIndex: Int) {
        val list = _uiState.value.desktopSettings.widgets.toMutableList()
        if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) return
        val moved = list.removeAt(fromIndex)
        list.add(toIndex, moved)
        viewModelScope.launch { phase3Prefs.setWidgets(list) }
    }

    fun saveWeatherLocation(config: WeatherLocationConfig) {
        viewModelScope.launch { phase3Prefs.setWeatherLocation(config) }
    }

    fun mediaTogglePlayPause() { mediaRepository.togglePlayPause(); refreshMedia() }
    fun mediaNext() { mediaRepository.skipToNext(); refreshMedia() }
    fun mediaPrevious() { mediaRepository.skipToPrevious(); refreshMedia() }
    fun mediaSeekTo(positionMs: Long) { mediaRepository.seekTo(positionMs); refreshMedia() }

    // ---- Phase 5 Actions ----
    fun selectMonitorRefresh(interval: MonitorRefreshInterval) {
        viewModelScope.launch { phase5Prefs.setMonitorRefresh(interval) }
    }

    fun toggleGroupNotifications(grouped: Boolean) {
        viewModelScope.launch { phase5Prefs.setGroupNotificationsByApp(grouped) }
    }

    fun dismissNotification(key: String) { notificationRepository.dismissNotification(key) }
    fun clearAllNotifications() { notificationRepository.clearAllClearable() }
    fun openNotification(key: String) { notificationRepository.openNotification(key) }

    fun togglePlugin(pluginId: String, enabled: Boolean) {
        val current = _uiState.value.phase5.enabledPluginIds
        val next = if (enabled) current + pluginId else current - pluginId
        viewModelScope.launch { phase5Prefs.setEnabledPluginIds(next) }
    }

    fun toggleAutomationGlobal(enabled: Boolean) {
        val p = _uiState.value.phase5.privacy.copy(automationEnabled = enabled)
        viewModelScope.launch {
            phase5Prefs.setPrivacyControls(p)
            if (enabled) refreshAutomationEvaluations(apply = true)
        }
    }

    fun toggleAutomationRule(ruleId: String, enabled: Boolean) {
        val updated = _uiState.value.phase5.automationRules.map {
            if (it.id == ruleId) it.copy(enabled = enabled) else it
        }
        viewModelScope.launch { phase5Prefs.setAutomationRules(updated) }
    }

    fun evaluateAutomationNow() {
        refreshAutomationEvaluations(apply = true)
        _uiState.update { it.copy(infoMessage = it.automationLiveEval.summary) }
    }

    private fun refreshAutomationEvaluations(apply: Boolean) {
        val state = _uiState.value
        val live = automationEngine.evaluate(
            rules = state.phase5.automationRules,
            now = state.now,
            batteryPercent = state.status.batteryPercent,
            isCharging = state.status.isCharging,
            includeDisabledForPreview = false
        )
        val preview = automationEngine.evaluate(
            rules = state.phase5.automationRules,
            now = state.now,
            batteryPercent = state.status.batteryPercent,
            isCharging = state.status.isCharging,
            includeDisabledForPreview = true
        )
        _uiState.update { it.copy(automationLiveEval = live, automationPreviewEval = preview) }

        if (apply && state.phase5.privacy.automationEnabled) {
            viewModelScope.launch {
                live.winningRules.forEach { rule ->
                    when (rule.actionType) {
                        AutomationActionType.SET_THEME_MODE -> {
                            if (!state.phase4.manualColorOverride) {
                                ThemeMode.entries.firstOrNull { it.name == rule.actionParam }?.let { mode ->
                                    if (state.phase4.themeMode != mode) phase4Prefs.setThemeMode(mode)
                                }
                            }
                        }
                        AutomationActionType.SET_ANIMATION_PRESET -> {
                            AnimationPreset.entries.firstOrNull { it.name == rule.actionParam }?.let { preset ->
                                if (state.phase4.motion.preset != preset) {
                                    phase4Prefs.setMotion(state.phase4.motion.withPreset(preset))
                                }
                            }
                        }
                        AutomationActionType.SWITCH_WALLPAPER_PRESET -> {
                            WallpaperPresetId.entries.firstOrNull { it.name == rule.actionParam }?.let { preset ->
                                val key = "preset:${preset.name}"
                                if (state.desktopSettings.activeWallpaperKey != key) {
                                    phase3Prefs.setActiveWallpaper(key)
                                }
                            }
                        }
                        else -> Unit
                    }
                }
            }
        }
    }

    fun updateFloatingUtilities(config: FloatingUtilitiesConfig) {
        viewModelScope.launch { phase5Prefs.setFloatingUtilities(config) }
    }

    fun updatePrivacyControls(privacy: PrivacyControlsConfig) {
        viewModelScope.launch { phase5Prefs.setPrivacyControls(privacy) }
    }

    fun setDesktopAutoLaunch(enabled: Boolean) {
        viewModelScope.launch { phase5Prefs.setDesktopAutoLaunch(enabled) }
    }

    fun buildSmartSearchResults(query: String): List<SmartSearchResult> {
        val st = _uiState.value
        return smartSearchRepository.search(
            query = query,
            apps = st.allApps,
            favorites = st.settings.favoritePackages,
            recentSearches = st.settings.recentSearches,
            includeContacts = st.phase5.privacy.contactsSearchEnabled
        )
    }

    fun handleSmartSearchResult(result: SmartSearchResult) {
        when (result.kind) {
            com.nexus.launcher.core.data.SmartSearchKind.APP -> launchApp(result.targetId)
            com.nexus.launcher.core.data.SmartSearchKind.CONTACT -> {
                if (result.targetId.isNotBlank()) smartSearchRepository.openContactOrDial(result.targetId)
            }
            com.nexus.launcher.core.data.SmartSearchKind.RECENT -> updateSearchQuery(result.targetId)
            com.nexus.launcher.core.data.SmartSearchKind.SHORTCUT -> when (result.targetId) {
                "open_monitor" -> openSystemMonitor()
                "open_notifications" -> openNotificationCenter()
                "open_media" -> openMediaCenter()
                "open_desktop" -> openDesktopMode()
                "open_control_center" -> openControlCenter()
                "open_wallpapers" -> openWallpaperEngine()
                "open_settings" -> openSettingsCenter()
            }
            com.nexus.launcher.core.data.SmartSearchKind.SETTING -> {
                val cat = when (result.targetId.removePrefix("settings:")) {
                    "themes" -> SettingsCategory.THEMES
                    "appearance" -> SettingsCategory.APPEARANCE
                    "home" -> SettingsCategory.HOME
                    "dock" -> SettingsCategory.DOCK
                    "animation" -> SettingsCategory.ANIMATION
                    "gestures" -> SettingsCategory.GESTURES
                    "plugins" -> SettingsCategory.PLUGINS
                    "automation" -> SettingsCategory.AUTOMATION
                    "utilities" -> SettingsCategory.UTILITIES
                    "privacy" -> SettingsCategory.PRIVACY
                    "diagnostics" -> SettingsCategory.DIAGNOSTICS
                    "backup" -> SettingsCategory.BACKUP
                    else -> SettingsCategory.THEMES
                }
                openSettingsCenter(cat)
            }
        }
    }

    fun showMessage(msg: String) {
        _uiState.update { it.copy(infoMessage = msg) }
    }

    // ---- Phase 3 Wallpaper Engine (respects Phase 4 manual color lock!) ----
    suspend fun loadWallpaperPreview(key: String): Bitmap? = wallpaperRepository.loadPreviewBitmap(key)

    fun extractPalettePreview(key: String) {
        viewModelScope.launch {
            val palette = wallpaperRepository.extractPaletteForKey(key)
            _uiState.update { it.copy(previewPalette = palette) }
        }
    }

    fun importWallpaperUri(uri: Uri) {
        viewModelScope.launch {
            wallpaperRepository.importFromUri(uri)
                .onSuccess { key ->
                    refreshLocalWallpapers()
                    phase3Prefs.setActiveWallpaper(key)
                    extractPalettePreview(key)
                    _uiState.update { it.copy(infoMessage = "Imported photo into Wallpaper Engine.") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.message ?: "Failed to import photo.") }
                }
        }
    }

    fun applyWallpaper(key: String, target: WallpaperTarget, cropMode: WallpaperCropMode) {
        viewModelScope.launch {
            wallpaperRepository.applyWallpaper(key, target, cropMode)
                .onSuccess {
                    phase3Prefs.setActiveWallpaper(key)
                    // Never overwrite user's manually customized colors when changing wallpaper.
                    val locked = _uiState.value.phase4.manualColorOverride
                    val msg = if (locked) {
                        "Wallpaper applied (custom color override preserved)."
                    } else {
                        extractPalettePreview(key)
                        "Wallpaper applied."
                    }
                    _uiState.update { it.copy(infoMessage = msg) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.message ?: "Failed to apply wallpaper.") }
                }
        }
    }

    fun toggleFavoriteWallpaper(key: String) {
        viewModelScope.launch { phase3Prefs.toggleFavoriteWallpaper(key) }
    }

    fun applyExtractedPalette(palette: ExtractedPalette) {
        viewModelScope.launch {
            phase3Prefs.setCustomPalette(palette)
            phase4Prefs.setThemeMode(ThemeMode.DYNAMIC_WALLPAPER, manualOverride = false)
            _uiState.update { it.copy(infoMessage = "Applied palette: ${palette.name}.") }
        }
    }

    fun resetCustomPalette() {
        viewModelScope.launch {
            phase3Prefs.setCustomPalette(null)
            phase4Prefs.setThemeMode(ThemeMode.AMOLED_BLACK, manualOverride = false)
            _uiState.update { it.copy(infoMessage = "Reset to AMOLED Black theme.") }
        }
    }

    // ---- Phase 4 Centralized Theme, Appearance, Layout, Dock, Motion, Gestures & Backup ----
    fun selectThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            phase4Prefs.setThemeMode(mode, manualOverride = (mode == ThemeMode.CUSTOM))
            phase3Prefs.setDarkThemeEnabled(mode != ThemeMode.MATERIAL_LIGHT)
        }
    }

    fun applyThemePreset(spec: NexusThemeSpec) {
        viewModelScope.launch {
            phase4Prefs.setCustomThemeSpec(spec, markManualOverride = true)
            phase3Prefs.setDarkThemeEnabled(spec.isDark)
            _uiState.update { it.copy(infoMessage = "Applied theme: ${spec.name}.") }
        }
    }

    fun updateCustomThemeSpec(spec: NexusThemeSpec) {
        viewModelScope.launch { phase4Prefs.setCustomThemeSpec(spec, markManualOverride = true) }
    }

    fun saveCustomTheme(name: String, spec: NexusThemeSpec) {
        viewModelScope.launch {
            val saved = SavedCustomTheme(
                id = "custom_${UUID.randomUUID().toString().take(8)}",
                spec = spec.copy(id = "custom_${UUID.randomUUID().toString().take(6)}", name = name)
            )
            phase4Prefs.setSavedCustomThemes(_uiState.value.phase4.savedCustomThemes + saved)
            _uiState.update { it.copy(infoMessage = "Saved theme \"$name\".") }
        }
    }

    fun deleteSavedTheme(id: String) {
        viewModelScope.launch {
            phase4Prefs.setSavedCustomThemes(_uiState.value.phase4.savedCustomThemes.filterNot { it.id == id })
        }
    }

    fun updateAppearance(appearance: ResolvedAppearance) {
        viewModelScope.launch { phase4Prefs.setAppearance(appearance) }
    }

    fun updateHomeLayout(layout: HomeLayoutConfig) {
        viewModelScope.launch { phase4Prefs.setHomeLayout(layout) }
    }

    fun restoreDefaultLayout() {
        viewModelScope.launch {
            phase4Prefs.setHomeLayout(HomeLayoutConfig())
            _uiState.update { it.copy(infoMessage = "Restored default home layout.") }
        }
    }

    fun updateDockAdvanced(config: DockAdvancedConfig) {
        viewModelScope.launch {
            phase4Prefs.setDockAdvanced(config)
            preferences.updateDockStyle(
                opacity = config.transparency.coerceIn(0.35f, 0.96f),
                iconSizeDp = config.iconSizeDp,
                spacingDp = config.iconSpacingDp,
                heightDp = config.heightDp,
                cornerRadiusDp = config.cornerRadiusDp
            )
        }
    }

    fun toggleDockLabels(show: Boolean) {
        viewModelScope.launch { preferences.updateDockStyle(showLabels = show) }
    }

    fun updateMotion(config: MotionConfig) {
        viewModelScope.launch { phase4Prefs.setMotion(config) }
    }

    fun updateGestures(config: GestureConfig) {
        viewModelScope.launch { phase4Prefs.setGestures(config) }
    }

    fun exportBackupToUri(uri: Uri) {
        val current = _uiState.value
        val payload = BackupPayload(
            schemaVersion = Phase4Settings.CURRENT_SCHEMA_VERSION,
            exportedAtMillis = System.currentTimeMillis(),
            phase4 = current.phase4,
            dockPackagesOrdered = current.settings.dockPackagesOrdered,
            favoritePackages = current.settings.favoritePackages,
            showDockLabels = current.settings.showDockLabels,
            widgets = current.desktopSettings.widgets
        )
        viewModelScope.launch {
            backupRepository.exportBackupToUri(uri, payload)
                .onSuccess { _uiState.update { it.copy(infoMessage = "Backup exported successfully.") } }
                .onFailure { err -> _uiState.update { it.copy(errorMessage = err.message ?: "Backup export failed.") } }
        }
    }

    fun previewBackupFromUri(uri: Uri) {
        viewModelScope.launch {
            backupRepository.readAndValidateBackup(uri)
                .onSuccess { preview -> _uiState.update { it.copy(pendingBackupPreview = preview) } }
                .onFailure { err -> _uiState.update { it.copy(errorMessage = err.message ?: "Invalid backup JSON.") } }
        }
    }

    fun confirmRestoreBackup(preview: BackupPreview) {
        viewModelScope.launch {
            val p = preview.payload
            phase4Prefs.replaceAll(p.phase4)
            preferences.setDockPackagesOrdered(p.dockPackagesOrdered)
            preferences.setFavorites(p.favoritePackages)
            preferences.updateDockStyle(showLabels = p.showDockLabels)
            if (p.widgets.isNotEmpty()) {
                phase3Prefs.setWidgets(p.widgets)
            }
            _uiState.update {
                it.copy(
                    pendingBackupPreview = null,
                    infoMessage = "Restored backup (schema v${p.schemaVersion})."
                )
            }
        }
    }

    fun dismissBackupPreview() {
        _uiState.update { it.copy(pendingBackupPreview = null) }
    }

    fun exportActiveThemeToUri(uri: Uri) {
        val spec = ThemePresets.fromMode(
            _uiState.value.phase4.themeMode,
            _uiState.value.phase4.customThemeSpec,
            _uiState.value.desktopSettings.customPalette ?: _uiState.value.previewPalette
        )
        viewModelScope.launch {
            backupRepository.exportThemeToUri(uri, spec)
                .onSuccess { _uiState.update { it.copy(infoMessage = "Theme exported to JSON.") } }
                .onFailure { err -> _uiState.update { it.copy(errorMessage = err.message ?: "Theme export failed.") } }
        }
    }

    fun importThemeFromUri(uri: Uri) {
        viewModelScope.launch {
            backupRepository.importThemeFromUri(uri)
                .onSuccess { spec ->
                    phase4Prefs.setCustomThemeSpec(spec, markManualOverride = true)
                    _uiState.update { it.copy(infoMessage = "Imported theme: ${spec.name}.") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.message ?: "Invalid theme JSON.") }
                }
        }
    }

    fun resetAllPhase4Defaults() {
        viewModelScope.launch {
            phase4Prefs.resetToDefaults()
            phase3Prefs.setDarkThemeEnabled(true)
            phase3Prefs.setCustomPalette(null)
            _uiState.update { it.copy(infoMessage = "Reset all customization settings to defaults.") }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
    }
}
