package com.nexus.launcher.core.common

import android.app.Activity
import android.app.role.RoleManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import java.util.Locale

/**
 * Documented-API compatibility helpers for Android 14–16+ and OEM ROMs such as OPPO ColorOS.
 *
 * Guidelines enforced here:
 * - Never calls undocumented privileged APIs or requests hidden/restricted permissions.
 * - Never attempts to bypass battery optimization or disable the stock OEM launcher.
 * - Never assumes a marketing OS name (e.g., ColorOS 17) maps to a specific Android API level.
 * - Returns null / "Unknown" when an OS marketing version cannot be reliably detected.
 */
object OemCompatibilityHelper {

    data class IntentLaunchOutcome(
        val launched: Boolean,
        val usedFallback: Boolean = false,
        val errorMessage: String? = null
    )

    /**
     * Attempts [primary], then each intent in [fallbacks] in order, gracefully handling
     * [ActivityNotFoundException] and [SecurityException] when an OEM removes, renames, or
     * restricts a Settings activity.
     */
    fun launchIntentWithFallback(
        context: Context,
        primary: Intent,
        fallbacks: List<Intent> = listOf(Intent(Settings.ACTION_SETTINGS)),
        onError: ((String) -> Unit)? = null
    ): IntentLaunchOutcome {
        val candidates = listOf(primary) + fallbacks
        val needsNewTask = context !is Activity

        var lastError: String? = null
        candidates.forEachIndexed { index, rawIntent ->
            val candidate = Intent(rawIntent).apply {
                if (needsNewTask) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(candidate)
                return IntentLaunchOutcome(launched = true, usedFallback = index > 0)
            } catch (_: ActivityNotFoundException) {
                lastError = "Requested system screen is unavailable on this device."
            } catch (_: SecurityException) {
                lastError = "Access to the requested system screen was restricted by the OS."
            } catch (err: Exception) {
                lastError = err.message ?: "Unable to open the requested system screen."
            }
        }

        val finalMessage = lastError ?: "No compatible system screen was found."
        onError?.invoke(finalMessage)
        return IntentLaunchOutcome(launched = false, errorMessage = finalMessage)
    }

    /** Fallback chain for choosing the default Home launcher without touching stock launcher state. */
    fun createHomeSettingsFallbacks(): List<Intent> = listOf(
        Intent(Settings.ACTION_HOME_SETTINGS),
        Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
        Intent(Settings.ACTION_SETTINGS)
    )

    /** Fallback chain to open this app's own App Info screen (where ColorOS exposes battery & auto-launch). */
    fun createAppDetailsIntent(context: Context): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }

    /** Opens the standard user-controlled Battery Optimization list (does NOT request exemption). */
    fun createBatteryOptimizationListIntent(): Intent =
        Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)

    /** Opens battery usage summary with safe fallback to main Settings. */
    fun createBatteryUsageIntent(): Intent = Intent(Intent.ACTION_POWER_USAGE_SUMMARY)

    /** Opens Notification Access settings so the user can review or re-enable NotificationListenerService. */
    fun createNotificationAccessIntent(): Intent =
        Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)

    /** Opens Write Settings permission screen scoped to this package (resolved dynamically). */
    fun createWriteSettingsIntent(context: Context): Intent =
        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }

    /** Fallback chain when package-scoped Modify System Settings is unavailable on OEM/ColorOS builds. */
    fun createWriteSettingsFallbacks(context: Context): List<Intent> = listOf(
        Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS),
        createAppDetailsIntent(context),
        Intent(Settings.ACTION_SETTINGS)
    )

    /**
     * Opens the best available Home role/selector intent. Uses RoleManager when available and not
     * already held, falling back to Home Settings or System Settings on restricted OEM builds.
     */
    fun createBestDefaultLauncherIntent(context: Context): Pair<Intent, List<Intent>> {
        val roleManager = context.getSystemService(RoleManager::class.java)
        if (roleManager != null &&
            roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
            !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
        ) {
            return roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME) to
                createHomeSettingsFallbacks()
        }
        return Intent(Settings.ACTION_HOME_SETTINGS) to listOf(
            Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
    }

    /**
     * Read-only check using standard PowerManager API. Never requests battery optimization exemption.
     */
    fun isIgnoringBatteryOptimizations(context: Context): Boolean? = runCatching {
        context.getSystemService(PowerManager::class.java)
            ?.isIgnoringBatteryOptimizations(context.packageName)
    }.getOrNull()

    fun isOppoOrOplusDevice(): Boolean {
        val manufacturer = Build.MANUFACTURER.orEmpty().lowercase(Locale.ROOT)
        val brand = Build.BRAND.orEmpty().lowercase(Locale.ROOT)
        return manufacturer.contains("oppo") ||
            manufacturer.contains("oplus") ||
            manufacturer.contains("oneplus") ||
            manufacturer.contains("realme") ||
            brand.contains("oppo") ||
            brand.contains("oplus") ||
            brand.contains("oneplus") ||
            brand.contains("realme")
    }

    /**
     * Attempts read-only detection of ColorOS marketing version from standard read-only build
     * properties exposed on OPlus/OPPO firmware, or a clearly labeled pattern in [Build.DISPLAY].
     *
     * Returns null when the version cannot be reliably determined (UI should display "Unknown").
     * Never infers ColorOS version from Android SDK_INT.
     */
    fun detectColorOsVersion(): String? {
        val propCandidates = listOf(
            "ro.build.version.oplusrom.display",
            "ro.build.version.oplusrom",
            "ro.build.version.opporom"
        )
        for (key in propCandidates) {
            val value = readSystemPropertySafely(key)
            if (!value.isNullOrBlank()) {
                val cleaned = value.trim()
                return if (cleaned.startsWith("ColorOS", ignoreCase = true) ||
                    cleaned.startsWith("V", ignoreCase = true)
                ) {
                    cleaned
                } else {
                    "ColorOS $cleaned"
                }
            }
        }

        val display = Build.DISPLAY.orEmpty()
        val regex = Regex("""(?i)(ColorOS\s*V?\d+(?:\.\d+)*)""")
        return regex.find(display)?.groupValues?.getOrNull(1)?.trim()
    }

    /**
     * Reads Android's documented Secure navigation_mode setting when accessible:
     * 0 = 3-button, 1 = 2-button, 2 = Gesture navigation.
     */
    fun detectNavigationModeLabel(context: Context): String = runCatching {
        when (Settings.Secure.getInt(context.contentResolver, "navigation_mode", -1)) {
            0 -> "3-Button"
            1 -> "2-Button"
            2 -> "Gesture"
            else -> "Unknown"
        }
    }.getOrDefault("Unknown")

    private fun readSystemPropertySafely(key: String): String? = runCatching {
        val cls = Class.forName("android.os.SystemProperties")
        val method = cls.getMethod("get", String::class.java, String::class.java)
        (method.invoke(null, key, "") as? String)?.takeIf { it.isNotBlank() }
    }.getOrNull()
}
