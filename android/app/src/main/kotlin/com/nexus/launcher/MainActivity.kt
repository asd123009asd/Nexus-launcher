package com.nexus.launcher

import android.Manifest
import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nexus.launcher.core.common.OemCompatibilityHelper
import com.nexus.launcher.core.data.QuickTileId
import com.nexus.launcher.core.design.NexusLauncherTheme
import com.nexus.launcher.feature.home.HomeCustomizationActions
import com.nexus.launcher.feature.home.HomeDrawerAndDockActions
import com.nexus.launcher.feature.home.HomeNavigationActions
import com.nexus.launcher.feature.home.HomeScreen
import com.nexus.launcher.feature.home.HomeScreenActions
import com.nexus.launcher.feature.home.HomeShellPhase5Actions
import com.nexus.launcher.feature.home.HomeSystemControlActions
import com.nexus.launcher.feature.home.HomeViewModel
import com.nexus.launcher.feature.home.HomeWallpaperActions
import com.nexus.launcher.feature.home.HomeWidgetAndMediaActions

class MainActivity : ComponentActivity() {
    private val viewModel: HomeViewModel by viewModels()
    private var pendingAppWidgetId: Int = -1

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_HOME)) {
            viewModel.returnToHomeScreen()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemStatusBar()

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                val state = viewModel.uiState.value
                when {
                    state.isDrawerOpen -> viewModel.closeDrawer()
                    state.isSystemMonitorOpen -> viewModel.closeSystemMonitor()
                    state.isNotificationCenterOpen -> viewModel.closeNotificationCenter()
                    state.isMediaCenterOpen -> viewModel.closeMediaCenter()
                    state.isDesktopModeOpen -> viewModel.closeDesktopMode()
                    state.isSettingsOpen -> viewModel.closeSettingsCenter()
                    state.isWallpaperEngineOpen -> viewModel.closeWallpaperEngine()
                    state.isControlCenterOpen -> viewModel.closeControlCenter()
                    state.isEditMode -> viewModel.setEditMode(false)
                    else -> Unit // Root launcher stays home on back press.
                }
            }
        })

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val lifecycleOwner = LocalLifecycleOwner.current
            val app = application as NexusApplication

            val launcherRoleRequest = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) { viewModel.refreshDefaultStatus() }

            val photoPicker = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.PickVisualMedia()
            ) { uri -> if (uri != null) viewModel.importWallpaperUri(uri) }

            val calendarPermissionRequest = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { viewModel.refreshCalendar() }

            val contactsPermissionRequest = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { viewModel.refreshContactsPermission() }

            // Phase 4 Storage Access Framework launchers for Backup & Theme JSON
            val exportBackupLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/json")
            ) { uri -> if (uri != null) viewModel.exportBackupToUri(uri) }

            val importBackupLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri -> if (uri != null) viewModel.previewBackupFromUri(uri) }

            val exportThemeLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.CreateDocument("application/json")
            ) { uri -> if (uri != null) viewModel.exportActiveThemeToUri(uri) }

            val importThemeLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.OpenDocument()
            ) { uri -> if (uri != null) viewModel.importThemeFromUri(uri) }

            val writeSettingsLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) { viewModel.refreshWriteSettingsPermission(fromResume = true) }

            val widgetConfigureLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) { result ->
                val id = pendingAppWidgetId
                pendingAppWidgetId = -1
                if (result.resultCode == Activity.RESULT_OK && id >= 0) {
                    viewModel.addBoundAndroidAppWidget(id)
                } else if (id >= 0) {
                    app.appWidgetHostManager.deleteWidgetId(id)
                }
            }

            val widgetPickLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.StartActivityForResult()
            ) { result ->
                val dataId = result.data?.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1) ?: -1
                val id = if (dataId >= 0) dataId else pendingAppWidgetId
                if (result.resultCode == Activity.RESULT_OK && id >= 0) {
                    val configIntent = app.appWidgetHostManager.createConfigureIntent(id)
                    if (configIntent != null) {
                        pendingAppWidgetId = id
                        runCatching { widgetConfigureLauncher.launch(configIntent) }
                            .onFailure {
                                pendingAppWidgetId = -1
                                viewModel.addBoundAndroidAppWidget(id)
                            }
                    } else {
                        pendingAppWidgetId = -1
                        viewModel.addBoundAndroidAppWidget(id)
                    }
                } else if (id >= 0) {
                    pendingAppWidgetId = -1
                    app.appWidgetHostManager.deleteWidgetId(id)
                }
            }

            LaunchedEffect(
                state.phase5.desktopPresentationAutoLaunch,
                state.phase5.privacy.desktopModeEnabled,
                state.desktopModeState.connectedDisplays,
                state.allApps
            ) {
                if (
                    state.phase5.desktopPresentationAutoLaunch &&
                    state.phase5.privacy.desktopModeEnabled &&
                    !state.desktopModeState.isPresentationShowing &&
                    state.allApps.isNotEmpty()
                ) {
                    val supported = state.desktopModeState.connectedDisplays.firstOrNull { it.isPresentationSupported }
                    if (supported != null) {
                        app.desktopModeManager.showPresentationOn(
                            activityContext = this@MainActivity,
                            displayId = supported.displayId,
                            apps = state.allApps,
                            onLaunchApp = viewModel::launchApp
                        )
                    }
                }
            }

            LaunchedEffect(state.desktopSettings.windowBrightness) {
                val attrs = window.attributes
                attrs.screenBrightness = if (state.desktopSettings.windowBrightness < 0f) {
                    WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                } else {
                    state.desktopSettings.windowBrightness.coerceIn(0.08f, 1f)
                }
                window.attributes = attrs
            }

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_START -> {
                            app.appWidgetHostManager.startListening()
                            app.desktopModeManager.startListening()
                            viewModel.setForeground(true)
                        }
                        Lifecycle.Event.ON_STOP -> {
                            viewModel.setForeground(false)
                            app.appWidgetHostManager.stopListening()
                            app.desktopModeManager.stopListening()
                        }
                        Lifecycle.Event.ON_RESUME -> {
                            viewModel.refreshDefaultStatus()
                            viewModel.refreshWriteSettingsPermission(fromResume = true)
                            viewModel.refreshCalendar()
                            viewModel.refreshMedia()
                            viewModel.refreshNotifications()
                            viewModel.refreshContactsPermission()
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            val homeActions = rememberHomeScreenActions(
                app = app,
                launcherRoleRequest = launcherRoleRequest,
                photoPicker = photoPicker,
                calendarPermissionRequest = calendarPermissionRequest,
                contactsPermissionRequest = contactsPermissionRequest,
                exportBackupLauncher = exportBackupLauncher,
                importBackupLauncher = importBackupLauncher,
                exportThemeLauncher = exportThemeLauncher,
                importThemeLauncher = importThemeLauncher,
                writeSettingsLauncher = writeSettingsLauncher,
                widgetPickLauncher = widgetPickLauncher
            )

            NexusLauncherTheme(
                amoledBlack = state.settings.amoledBlack,
                useDynamicColor = state.settings.useDynamicColor,
                darkTheme = state.desktopSettings.darkThemeEnabled,
                customPalette = state.desktopSettings.customPalette,
                themeMode = state.phase4.themeMode,
                activeThemeSpec = state.phase4.customThemeSpec,
                appearance = state.phase4.appearance,
                motionConfig = state.phase4.motion
            ) {
                HomeScreen(
                    state = state,
                    appWidgetHostManager = app.appWidgetHostManager,
                    actions = homeActions
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hideSystemStatusBar()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemStatusBar()
        }
    }

    override fun onStop() {
        super.onStop()
        showSystemStatusBar()
    }

    private fun hideSystemStatusBar() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.statusBars())
    }

    private fun showSystemStatusBar() {
        WindowCompat.getInsetsController(window, window.decorView)
            .show(WindowInsetsCompat.Type.statusBars())
    }

    @Composable
    private fun rememberHomeScreenActions(
        app: NexusApplication,
        launcherRoleRequest: ActivityResultLauncher<Intent>,
        photoPicker: ActivityResultLauncher<PickVisualMediaRequest>,
        calendarPermissionRequest: ActivityResultLauncher<String>,
        contactsPermissionRequest: ActivityResultLauncher<String>,
        exportBackupLauncher: ActivityResultLauncher<String>,
        importBackupLauncher: ActivityResultLauncher<Array<String>>,
        exportThemeLauncher: ActivityResultLauncher<String>,
        importThemeLauncher: ActivityResultLauncher<Array<String>>,
        writeSettingsLauncher: ActivityResultLauncher<Intent>,
        widgetPickLauncher: ActivityResultLauncher<Intent>
    ): HomeScreenActions = remember(
        app,
        launcherRoleRequest,
        photoPicker,
        calendarPermissionRequest,
        contactsPermissionRequest,
        exportBackupLauncher,
        importBackupLauncher,
        exportThemeLauncher,
        importThemeLauncher,
        writeSettingsLauncher,
        widgetPickLauncher
    ) {
        HomeScreenActions(
            navigation = HomeNavigationActions(
                onOpenDrawer = viewModel::openDrawer,
                onCloseDrawer = viewModel::closeDrawer,
                onOpenControlCenter = viewModel::openControlCenter,
                onCloseControlCenter = viewModel::closeControlCenter,
                onOpenWallpaperEngine = viewModel::openWallpaperEngine,
                onCloseWallpaperEngine = viewModel::closeWallpaperEngine,
                onOpenSettingsCenter = { viewModel.openSettingsCenter() },
                onCloseSettingsCenter = viewModel::closeSettingsCenter,
                onOpenSystemMonitor = viewModel::openSystemMonitor,
                onCloseSystemMonitor = viewModel::closeSystemMonitor,
                onOpenNotificationCenter = viewModel::openNotificationCenter,
                onCloseNotificationCenter = viewModel::closeNotificationCenter,
                onOpenMediaCenter = viewModel::openMediaCenter,
                onCloseMediaCenter = viewModel::closeMediaCenter,
                onOpenDesktopMode = viewModel::openDesktopMode,
                onCloseDesktopMode = viewModel::closeDesktopMode,
                onSetEditMode = viewModel::setEditMode,
                onDismissMessage = viewModel::clearError
            ),
            drawerAndDock = HomeDrawerAndDockActions(
                onLoadIcon = viewModel::loadIconBitmap,
                onGetCachedIcon = viewModel::getCachedIcon,
                onToggleClockFormat = viewModel::toggleClockFormat,
                onSearchQueryChange = viewModel::updateSearchQuery,
                onSubmitSearch = viewModel::submitSearch,
                onClearSearchHistory = viewModel::clearSearchHistory,
                onCategoryChange = viewModel::setCategory,
                onSortChange = viewModel::setSortOrder,
                onToggleShowHidden = viewModel::toggleShowHiddenOnly,
                onToggleFavorite = viewModel::toggleFavorite,
                onToggleDockPin = viewModel::toggleDockPin,
                onToggleHidden = viewModel::toggleHidden,
                onReorderDock = viewModel::reorderDock,
                onUpdateDockStyle = viewModel::updateDockStyle,
                onUpdateDrawerLayout = viewModel::updateDrawerLayout,
                onLaunchApp = viewModel::launchApp,
                onOpenAppInfo = viewModel::openAppInfo,
                onSetDefaultLauncher = {
                    val (primary, fallbacks) = OemCompatibilityHelper.createBestDefaultLauncherIntent(this@MainActivity)
                    runCatching { launcherRoleRequest.launch(primary) }
                        .onFailure {
                            OemCompatibilityHelper.launchIntentWithFallback(
                                context = this@MainActivity,
                                primary = fallbacks.first(),
                                fallbacks = fallbacks.drop(1),
                                onError = viewModel::showMessage
                            )
                        }
                },
                onDismissDefaultBanner = viewModel::dismissDefaultBanner,
                onBuildSmartSearch = viewModel::buildSmartSearchResults,
                onSmartResultClick = viewModel::handleSmartSearchResult
            ),
            systemControl = HomeSystemControlActions(
                onToggleControlCenterExpanded = viewModel::toggleControlCenterExpanded,
                onToggleDarkTheme = viewModel::toggleDarkTheme,
                onBrightnessChange = viewModel::setBrightness,
                onVolumeChange = viewModel::setMediaVolume,
                onMoveQuickTile = viewModel::moveQuickTile,
                onToggleQuickTileVisibility = viewModel::toggleQuickTileVisibility,
                onOpenTileAction = { tile ->
                    val (primary, fallbacks) = when (tile) {
                        QuickTileId.WIFI -> app.systemStatusRepository.createInternetPanelIntent() to
                            listOf(Intent(Settings.ACTION_WIFI_SETTINGS), Intent(Settings.ACTION_SETTINGS))
                        QuickTileId.BLUETOOTH -> app.systemStatusRepository.createBluetoothSettingsIntent() to
                            listOf(Intent(Settings.ACTION_SETTINGS))
                        QuickTileId.AIRPLANE -> app.systemStatusRepository.createAirplaneSettingsIntent() to
                            listOf(Intent(Settings.ACTION_WIRELESS_SETTINGS), Intent(Settings.ACTION_SETTINGS))
                        QuickTileId.ROTATION -> app.systemStatusRepository.createDisplaySettingsIntent() to
                            listOf(Intent(Settings.ACTION_SETTINGS))
                        QuickTileId.BATTERY -> OemCompatibilityHelper.createBatteryUsageIntent() to
                            listOf(Intent(Settings.ACTION_SETTINGS))
                        QuickTileId.DARK_MODE -> null to emptyList()
                    }
                    if (primary != null) {
                        OemCompatibilityHelper.launchIntentWithFallback(
                            context = this@MainActivity,
                            primary = primary,
                            fallbacks = fallbacks,
                            onError = viewModel::showMessage
                        )
                    }
                },
                onOpenWriteSettings = {
                    viewModel.requestWriteSettingsPermission(this@MainActivity) { intent ->
                        writeSettingsLauncher.launch(intent)
                    }
                },
                onRecheckWriteSettings = {
                    viewModel.refreshWriteSettingsPermission(fromResume = false)
                },
                onOpenSystemSettings = {
                    OemCompatibilityHelper.launchIntentWithFallback(
                        context = this@MainActivity,
                        primary = Intent(Settings.ACTION_SETTINGS),
                        fallbacks = emptyList(),
                        onError = viewModel::showMessage
                    )
                },
                onOpenAppDetails = {
                    OemCompatibilityHelper.launchIntentWithFallback(
                        context = this@MainActivity,
                        primary = OemCompatibilityHelper.createAppDetailsIntent(this@MainActivity),
                        fallbacks = listOf(Intent(Settings.ACTION_SETTINGS)),
                        onError = viewModel::showMessage
                    )
                },
                onOpenBatterySettings = {
                    OemCompatibilityHelper.launchIntentWithFallback(
                        context = this@MainActivity,
                        primary = OemCompatibilityHelper.createAppDetailsIntent(this@MainActivity),
                        fallbacks = listOf(
                            OemCompatibilityHelper.createBatteryOptimizationListIntent(),
                            OemCompatibilityHelper.createBatteryUsageIntent(),
                            Intent(Settings.ACTION_SETTINGS)
                        ),
                        onError = viewModel::showMessage
                    )
                },
                onRefreshDiagnostics = viewModel::refreshDiagnostics
            ),
            widgetsAndMedia = HomeWidgetAndMediaActions(
                onAddBuiltInWidget = viewModel::addBuiltInWidget,
                onAddAndroidAppWidget = {
                    val id = app.appWidgetHostManager.allocateWidgetId()
                    pendingAppWidgetId = id
                    runCatching {
                        widgetPickLauncher.launch(app.appWidgetHostManager.createPickIntent(id))
                    }.onFailure {
                        pendingAppWidgetId = -1
                        app.appWidgetHostManager.deleteWidgetId(id)
                        viewModel.showMessage("Widget picker unavailable on this device.")
                    }
                },
                onUpdateWidget = viewModel::updateWidget,
                onRemoveWidget = viewModel::removeWidget,
                onMoveWidget = viewModel::moveWidget,
                onSaveWeatherLocation = viewModel::saveWeatherLocation,
                onRefreshWeather = { viewModel.refreshWeather(force = true) },
                onRequestCalendarPermission = {
                    calendarPermissionRequest.launch(Manifest.permission.READ_CALENDAR)
                },
                onRequestMediaAccess = {
                    OemCompatibilityHelper.launchIntentWithFallback(
                        context = this@MainActivity,
                        primary = OemCompatibilityHelper.createNotificationAccessIntent(),
                        fallbacks = listOf(
                            OemCompatibilityHelper.createAppDetailsIntent(this@MainActivity),
                            Intent(Settings.ACTION_SETTINGS)
                        ),
                        onError = viewModel::showMessage
                    )
                },
                onMediaPrev = viewModel::mediaPrevious,
                onMediaToggle = viewModel::mediaTogglePlayPause,
                onMediaNext = viewModel::mediaNext,
                onMediaSeekTo = viewModel::mediaSeekTo
            ),
            wallpaper = HomeWallpaperActions(
                onLoadWallpaperPreview = viewModel::loadWallpaperPreview,
                onSelectWallpaperKey = viewModel::extractPalettePreview,
                onPickLocalPhoto = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onToggleFavoriteWallpaper = viewModel::toggleFavoriteWallpaper,
                onApplyWallpaper = viewModel::applyWallpaper,
                onApplyPalette = viewModel::applyExtractedPalette,
                onResetPalette = viewModel::resetCustomPalette
            ),
            customization = HomeCustomizationActions(
                onSelectThemeMode = viewModel::selectThemeMode,
                onApplyThemePreset = viewModel::applyThemePreset,
                onUpdateCustomThemeSpec = viewModel::updateCustomThemeSpec,
                onSaveCustomTheme = viewModel::saveCustomTheme,
                onDeleteSavedTheme = viewModel::deleteSavedTheme,
                onApplyExtractedPaletteFromSettings = {
                    val latest = viewModel.uiState.value
                    val pal = latest.previewPalette ?: latest.desktopSettings.customPalette
                    if (pal != null) viewModel.applyExtractedPalette(pal)
                },
                onImportThemeJson = { importThemeLauncher.launch(arrayOf("application/json", "*/*")) },
                onExportThemeJson = { exportThemeLauncher.launch("nexus-theme.json") },
                onUpdateAppearance = viewModel::updateAppearance,
                onUpdateHomeLayout = viewModel::updateHomeLayout,
                onRestoreDefaultLayout = viewModel::restoreDefaultLayout,
                onUpdateDockAdvanced = viewModel::updateDockAdvanced,
                onToggleDockLabels = viewModel::toggleDockLabels,
                onUpdateMotion = viewModel::updateMotion,
                onUpdateGestures = viewModel::updateGestures,
                onExportBackup = { exportBackupLauncher.launch("nexus-launcher-backup-v1.json") },
                onImportBackup = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) },
                onConfirmRestoreBackup = viewModel::confirmRestoreBackup,
                onDismissBackupPreview = viewModel::dismissBackupPreview,
                onResetAllPhase4 = viewModel::resetAllPhase4Defaults
            ),
            shellPhase5 = HomeShellPhase5Actions(
                onSelectMonitorRefresh = viewModel::selectMonitorRefresh,
                onRefreshSystemStatus = viewModel::refreshSystemStatus,
                onToggleGroupNotifications = viewModel::toggleGroupNotifications,
                onOpenNotification = viewModel::openNotification,
                onDismissNotification = viewModel::dismissNotification,
                onClearAllNotifications = viewModel::clearAllNotifications,
                onToggleDesktopAutoLaunch = viewModel::setDesktopAutoLaunch,
                onRefreshDisplays = app.desktopModeManager::refreshDisplays,
                onLaunchDesktopPresentation = { displayId ->
                    app.desktopModeManager.showPresentationOn(
                        activityContext = this@MainActivity,
                        displayId = displayId,
                        apps = viewModel.uiState.value.allApps,
                        onLaunchApp = viewModel::launchApp
                    ).onFailure { err ->
                        viewModel.showMessage(err.message ?: "Unable to launch desktop shell.")
                    }
                },
                onStopDesktopPresentation = app.desktopModeManager::dismissPresentation,
                onTogglePlugin = viewModel::togglePlugin,
                onToggleAutomationGlobal = viewModel::toggleAutomationGlobal,
                onToggleAutomationRule = viewModel::toggleAutomationRule,
                onEvaluateAutomationNow = viewModel::evaluateAutomationNow,
                onUpdateFloatingUtilities = viewModel::updateFloatingUtilities,
                onUpdatePrivacyControls = viewModel::updatePrivacyControls,
                onRequestContactsPermission = {
                    contactsPermissionRequest.launch(Manifest.permission.READ_CONTACTS)
                }
            )
        )
    }
}
