package com.nexus.launcher

import android.app.Application
import com.nexus.launcher.core.automation.AutomationEngine
import com.nexus.launcher.core.data.AppRepository
import com.nexus.launcher.core.data.CalendarRepository
import com.nexus.launcher.core.data.ConfigBackupRepository
import com.nexus.launcher.core.data.MediaControllerRepository
import com.nexus.launcher.core.data.NexusPreferences
import com.nexus.launcher.core.data.NotificationCenterRepository
import com.nexus.launcher.core.data.Phase3Preferences
import com.nexus.launcher.core.data.Phase4Preferences
import com.nexus.launcher.core.data.Phase5Preferences
import com.nexus.launcher.core.data.SmartSearchRepository
import com.nexus.launcher.core.data.SystemMonitorHistory
import com.nexus.launcher.core.data.SystemStatusRepository
import com.nexus.launcher.core.data.WallpaperRepository
import com.nexus.launcher.core.data.WeatherRepository
import com.nexus.launcher.core.desktop.DesktopModeManager
import com.nexus.launcher.core.permissions.WriteSettingsPermissionManager
import com.nexus.launcher.core.plugins.NexusPluginManager
import com.nexus.launcher.core.widgets.AppWidgetHostManager

class NexusApplication : Application() {
    // Phase 1 & 2 singletons (preserved)
    lateinit var preferences: NexusPreferences
        private set

    lateinit var appRepository: AppRepository
        private set

    lateinit var systemStatusRepository: SystemStatusRepository
        private set

    // Phase 3 Desktop Experience singletons (preserved)
    lateinit var phase3Preferences: Phase3Preferences
        private set

    lateinit var wallpaperRepository: WallpaperRepository
        private set

    lateinit var weatherRepository: WeatherRepository
        private set

    lateinit var calendarRepository: CalendarRepository
        private set

    lateinit var mediaRepository: MediaControllerRepository
        private set

    lateinit var appWidgetHostManager: AppWidgetHostManager
        private set

    // Phase 4 Advanced Customization & Theme Engine singletons (preserved)
    lateinit var phase4Preferences: Phase4Preferences
        private set

    lateinit var configBackupRepository: ConfigBackupRepository
        private set

    // Phase 5 Advanced Features & Android Desktop Shell singletons
    lateinit var phase5Preferences: Phase5Preferences
        private set

    lateinit var systemMonitorHistory: SystemMonitorHistory
        private set

    lateinit var notificationRepository: NotificationCenterRepository
        private set

    lateinit var smartSearchRepository: SmartSearchRepository
        private set

    lateinit var desktopModeManager: DesktopModeManager
        private set

    lateinit var pluginManager: NexusPluginManager
        private set

    lateinit var automationEngine: AutomationEngine
        private set

    lateinit var writeSettingsPermissionManager: WriteSettingsPermissionManager
        private set

    override fun onCreate() {
        super.onCreate()
        preferences = NexusPreferences(applicationContext)
        appRepository = AppRepository(applicationContext)
        systemStatusRepository = SystemStatusRepository(applicationContext)

        phase3Preferences = Phase3Preferences(applicationContext)
        wallpaperRepository = WallpaperRepository(applicationContext)
        weatherRepository = WeatherRepository()
        calendarRepository = CalendarRepository(applicationContext)
        mediaRepository = MediaControllerRepository(applicationContext)
        appWidgetHostManager = AppWidgetHostManager(applicationContext)

        phase4Preferences = Phase4Preferences(applicationContext)
        configBackupRepository = ConfigBackupRepository(applicationContext)

        phase5Preferences = Phase5Preferences(applicationContext)
        systemMonitorHistory = SystemMonitorHistory()
        notificationRepository = NotificationCenterRepository(applicationContext)
        smartSearchRepository = SmartSearchRepository(applicationContext)
        desktopModeManager = DesktopModeManager(applicationContext)
        pluginManager = NexusPluginManager()
        automationEngine = AutomationEngine()
        writeSettingsPermissionManager = WriteSettingsPermissionManager(applicationContext)
    }

    @Suppress("DEPRECATION")
    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (
            level >= TRIM_MEMORY_UI_HIDDEN ||
            level == TRIM_MEMORY_RUNNING_LOW ||
            level == TRIM_MEMORY_RUNNING_CRITICAL
        ) {
            wallpaperRepository.clearThumbnailCache()
        }
        if (level >= TRIM_MEMORY_BACKGROUND) {
            mediaRepository.clearArtCache()
            appRepository.evictIcon(null)
        }
    }
}
