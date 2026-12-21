package com.nexus.launcher.core.data

import android.Manifest
import android.app.WallpaperManager
import android.content.Context
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.provider.Settings
import androidx.core.content.ContextCompat
import com.nexus.launcher.BuildConfig
import com.nexus.launcher.NexusApplication
import com.nexus.launcher.core.common.DefaultLauncherHelper
import com.nexus.launcher.core.common.OemCompatibilityHelper

enum class DiagnosticStatus(val label: String) {
    GRANTED("Granted"),
    NOT_GRANTED("Not granted"),
    SUPPORTED("Supported"),
    UNSUPPORTED("Unavailable"),
    UNKNOWN("Unknown")
}

data class IntegrationDiagnosticItem(
    val label: String,
    val status: DiagnosticStatus,
    val detail: String
)

/**
 * Runtime device and compatibility diagnostics report.
 *
 * Privacy guarantee: contains NO private or persistent hardware identifiers
 * (no IMEI, Android ID, serial number, MAC address, or phone number).
 */
data class DeviceDiagnosticsReport(
    val manufacturer: String = Build.MANUFACTURER ?: "Unknown",
    val deviceModel: String = Build.MODEL ?: "Unknown",
    val androidRelease: String = Build.VERSION.RELEASE ?: "Unknown",
    val sdkInt: Int = Build.VERSION.SDK_INT,
    val buildDisplay: String = Build.DISPLAY ?: "Unknown",
    val securityPatch: String = Build.VERSION.SECURITY_PATCH.takeIf { !it.isNullOrBlank() } ?: "Unknown",
    val colorOsVersion: String = "Unknown",
    val isOppoOrOplus: Boolean = false,
    val appVersionName: String = BuildConfig.VERSION_NAME,
    val appVersionCode: Int = BuildConfig.VERSION_CODE,
    val densityDpi: Int = 0,
    val fontScale: Float = 1f,
    val orientationLabel: String = "Unknown",
    val navigationMode: String = "Unknown",
    val wallpaperSupported: Boolean? = null,
    val wallpaperAllowed: Boolean? = null,
    val ignoringBatteryOptimizations: Boolean? = null,
    val externalDisplaysCount: Int = 0,
    val presentationSupportedCount: Int = 0,
    val runtimeBlurSupported: Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S,
    val integrations: List<IntegrationDiagnosticItem> = emptyList()
)

object DeviceDiagnosticsCollector {

    fun collect(context: Context, app: NexusApplication): DeviceDiagnosticsReport {
        val config = context.resources.configuration
        val orientationLabel = when (config.orientation) {
            Configuration.ORIENTATION_PORTRAIT -> "Portrait"
            Configuration.ORIENTATION_LANDSCAPE -> "Landscape"
            else -> "Undefined"
        }

        val colorOs = OemCompatibilityHelper.detectColorOsVersion() ?: "Unknown"
        val isOppo = OemCompatibilityHelper.isOppoOrOplusDevice()
        val isDefaultHome = DefaultLauncherHelper.isDefaultLauncher(context)
        val hasNotifAccess = app.mediaRepository.hasNotificationListenerAccess()
        val notifServiceConnected = app.notificationRepository.state.value.isConnected
        val canWriteSettings = runCatching { Settings.System.canWrite(context) }.getOrDefault(false)
        val hasCalendar = ContextCompat.checkSelfPermission(
            context, Manifest.permission.READ_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED
        val hasContacts = ContextCompat.checkSelfPermission(
            context, Manifest.permission.READ_CONTACTS
        ) == PackageManager.PERMISSION_GRANTED
        val ignoringBattery = OemCompatibilityHelper.isIgnoringBatteryOptimizations(context)

        val wm = runCatching { WallpaperManager.getInstance(context) }.getOrNull()
        val wallpaperSupported = runCatching { wm?.isWallpaperSupported }.getOrNull()
        val wallpaperAllowed = runCatching { wm?.isSetWallpaperAllowed }.getOrNull()

        val displayState = app.desktopModeManager.state.value
        val externalDisplays = displayState.connectedDisplays
        val presentationSupported = externalDisplays.count { it.isPresentationSupported }
        val hasAppWidgetFeature = context.packageManager.hasSystemFeature(PackageManager.FEATURE_APP_WIDGETS)
        val blurSupported = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

        val integrations = listOf(
            IntegrationDiagnosticItem(
                label = "Default Home Launcher",
                status = if (isDefaultHome) DiagnosticStatus.GRANTED else DiagnosticStatus.NOT_GRANTED,
                detail = if (isDefaultHome) "NEXUS is selected via RoleManager/Home Settings."
                else "Optional. Switch anytime in Default Home settings without disabling the stock launcher."
            ),
            IntegrationDiagnosticItem(
                label = "Notification Access",
                status = when {
                    hasNotifAccess && notifServiceConnected -> DiagnosticStatus.GRANTED
                    hasNotifAccess && !notifServiceConnected -> DiagnosticStatus.UNKNOWN
                    else -> DiagnosticStatus.NOT_GRANTED
                },
                detail = when {
                    hasNotifAccess && notifServiceConnected -> "Granted & listener service active (local only)."
                    hasNotifAccess -> "Granted, but listener is disconnected (ColorOS may pause it after kill/reboot)."
                    else -> "Optional for Notification Center & Media Session controls."
                }
            ),
            IntegrationDiagnosticItem(
                label = "Media Session Control",
                status = if (hasNotifAccess) DiagnosticStatus.SUPPORTED else DiagnosticStatus.NOT_GRANTED,
                detail = if (hasNotifAccess) "Uses MediaSessionManager via active listener."
                else "Requires user-granted Notification Access."
            ),
            IntegrationDiagnosticItem(
                label = "Modify System Settings",
                status = if (canWriteSettings) DiagnosticStatus.GRANTED else DiagnosticStatus.NOT_GRANTED,
                detail = if (canWriteSettings) "System brightness control permitted."
                else "Optional. Without it, slider adjusts launcher window brightness only."
            ),
            IntegrationDiagnosticItem(
                label = "Calendar Read Access",
                status = if (hasCalendar) DiagnosticStatus.GRANTED else DiagnosticStatus.NOT_GRANTED,
                detail = "Optional for the Calendar & Agenda widget."
            ),
            IntegrationDiagnosticItem(
                label = "Contacts Read Access",
                status = if (hasContacts) DiagnosticStatus.GRANTED else DiagnosticStatus.NOT_GRANTED,
                detail = "Optional & local-only for Smart Search contacts."
            ),
            IntegrationDiagnosticItem(
                label = "AppWidget Hosting",
                status = if (hasAppWidgetFeature) DiagnosticStatus.SUPPORTED else DiagnosticStatus.UNSUPPORTED,
                detail = if (hasAppWidgetFeature) "Standard AppWidgetHost supported."
                else "System reports no AppWidget feature."
            ),
            IntegrationDiagnosticItem(
                label = "Wallpaper Manager",
                status = when {
                    wallpaperSupported == true && wallpaperAllowed == true -> DiagnosticStatus.SUPPORTED
                    wallpaperSupported == false || wallpaperAllowed == false -> DiagnosticStatus.UNSUPPORTED
                    else -> DiagnosticStatus.UNKNOWN
                },
                detail = when {
                    wallpaperSupported == false -> "Device reports wallpaper changes unsupported."
                    wallpaperAllowed == false -> "OEM or device policy currently restricts setting wallpaper."
                    wallpaperSupported == true && wallpaperAllowed == true -> "Setting home/lock wallpaper permitted."
                    else -> "Wallpaper capability could not be determined."
                }
            ),
            IntegrationDiagnosticItem(
                label = "External Display Shell",
                status = if (externalDisplays.isNotEmpty() && presentationSupported > 0) {
                    DiagnosticStatus.SUPPORTED
                } else {
                    DiagnosticStatus.UNSUPPORTED
                },
                detail = if (externalDisplays.isNotEmpty()) {
                    "${externalDisplays.size} external display(s) detected ($presentationSupported Presentation-capable)."
                } else {
                    "No external display currently connected."
                }
            ),
            IntegrationDiagnosticItem(
                label = "Runtime Blur (RenderEffect)",
                status = if (blurSupported) DiagnosticStatus.SUPPORTED else DiagnosticStatus.UNSUPPORTED,
                detail = if (blurSupported) "Hardware-accelerated blur available (API 31+)."
                else "Falls back to translucent frosted surface."
            ),
            IntegrationDiagnosticItem(
                label = "Background Battery Policy",
                status = when (ignoringBattery) {
                    true -> DiagnosticStatus.GRANTED
                    false -> DiagnosticStatus.NOT_GRANTED
                    null -> DiagnosticStatus.UNKNOWN
                },
                detail = when (ignoringBattery) {
                    true -> "User allowed unrestricted background activity."
                    false -> "Standard battery optimization active (NEXUS never requests bypass)."
                    null -> "Battery optimization state unavailable."
                }
            ),
            IntegrationDiagnosticItem(
                label = "Overlay & Accessibility",
                status = DiagnosticStatus.SUPPORTED,
                detail = "Not requested. NEXUS avoids SYSTEM_ALERT_WINDOW and AccessibilityService."
            )
        )

        return DeviceDiagnosticsReport(
            manufacturer = Build.MANUFACTURER ?: "Unknown",
            deviceModel = Build.MODEL ?: "Unknown",
            androidRelease = Build.VERSION.RELEASE ?: "Unknown",
            sdkInt = Build.VERSION.SDK_INT,
            buildDisplay = Build.DISPLAY ?: "Unknown",
            securityPatch = Build.VERSION.SECURITY_PATCH.takeIf { !it.isNullOrBlank() } ?: "Unknown",
            colorOsVersion = colorOs,
            isOppoOrOplus = isOppo,
            appVersionName = BuildConfig.VERSION_NAME,
            appVersionCode = BuildConfig.VERSION_CODE,
            densityDpi = config.densityDpi,
            fontScale = config.fontScale,
            orientationLabel = orientationLabel,
            navigationMode = OemCompatibilityHelper.detectNavigationModeLabel(context),
            wallpaperSupported = wallpaperSupported,
            wallpaperAllowed = wallpaperAllowed,
            ignoringBatteryOptimizations = ignoringBattery,
            externalDisplaysCount = externalDisplays.size,
            presentationSupportedCount = presentationSupported,
            runtimeBlurSupported = blurSupported,
            integrations = integrations
        )
    }
}
