package com.nexus.launcher.core.permissions

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import com.nexus.launcher.core.common.OemCompatibilityHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lifecycle state for the Android `WRITE_SETTINGS` (Modify System Settings) special app access.
 */
enum class WriteSettingsPermissionState(val label: String) {
    NOT_REQUIRED("Not Required"),
    NOT_GRANTED("Not Granted"),
    REQUESTING("Opening Settings…"),
    GRANTED("Granted"),
    UNAVAILABLE("Settings Unavailable")
}

data class WriteSettingsPermissionUiState(
    val state: WriteSettingsPermissionState = WriteSettingsPermissionState.NOT_GRANTED,
    val isGranted: Boolean = false,
    val packageName: String = "",
    val androidRelease: String = Build.VERSION.RELEASE ?: "Unknown",
    val sdkInt: Int = Build.VERSION.SDK_INT,
    val colorOsVersion: String? = null,
    val isOppoOrColorOs: Boolean = false,
    val launchError: String? = null,
    val usedFallbackScreen: Boolean = false,
    val lastCheckedMillis: Long = 0L
)

/**
 * Centralized, lifecycle-aware manager for Android's `WRITE_SETTINGS` special app access.
 *
 * Design guarantees:
 * - Always resolves the runtime package name via `context.packageName` (supports `.debug` and release builds).
 * - Never fakes a granted state; always verifies `Settings.System.canWrite(context)` dynamically.
 * - Debounces repeated Settings launches to prevent accidental launch loops on slider drags or rapid taps.
 * - Handles ColorOS / OEM Activity resolution edge cases via a multi-step documented fallback chain.
 */
class WriteSettingsPermissionManager(context: Context) {
    private val appContext: Context = context.applicationContext
    private val isOppoOrOplus: Boolean = OemCompatibilityHelper.isOppoOrOplusDevice()
    private val detectedColorOs: String? = OemCompatibilityHelper.detectColorOsVersion()

    private var lastLaunchAttemptUptimeMs: Long = 0L
    private var requestInFlight: Boolean = false

    private val _state = MutableStateFlow(buildUiState(error = null, usedFallback = false, requesting = false))
    val state: StateFlow<WriteSettingsPermissionUiState> = _state.asStateFlow()

    fun isWritePermissionGranted(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return true
        return runCatching { Settings.System.canWrite(appContext) }.getOrDefault(false)
    }

    fun refresh(fromResume: Boolean = false): WriteSettingsPermissionUiState {
        if (fromResume) {
            requestInFlight = false
        }
        val granted = isWritePermissionGranted()
        val current = _state.value
        val next = buildUiState(
            error = if (granted || fromResume) null else current.launchError,
            usedFallback = if (granted || fromResume) false else current.usedFallbackScreen,
            requesting = if (granted || fromResume) false else requestInFlight
        )
        _state.value = next
        return next
    }

    /**
     * Ordered intent chain for opening Modify System Settings using the dynamic runtime [Context.getPackageName].
     */
    fun buildIntentChain(context: Context): List<Intent> {
        val pkgName = context.packageName
        return listOf(
            Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                data = Uri.fromParts("package", pkgName, null)
            },
            Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS),
            OemCompatibilityHelper.createAppDetailsIntent(context),
            Intent(Settings.ACTION_SETTINGS)
        )
    }

    /**
     * Opens the Modify System Settings screen safely with duplicate-launch debouncing and OEM fallbacks.
     * Should only be invoked from an explicit user action (button/card tap).
     */
    fun openSettings(
        hostContext: Context,
        launchWithActivityResult: ((Intent) -> Unit)? = null
    ): OemCompatibilityHelper.IntentLaunchOutcome {
        val refreshed = refresh(fromResume = false)
        if (refreshed.isGranted) {
            return OemCompatibilityHelper.IntentLaunchOutcome(launched = false)
        }

        val now = SystemClock.uptimeMillis()
        if (now - lastLaunchAttemptUptimeMs < LAUNCH_DEBOUNCE_MS) {
            return OemCompatibilityHelper.IntentLaunchOutcome(launched = false)
        }
        lastLaunchAttemptUptimeMs = now

        val candidates = buildIntentChain(hostContext)
        val needsNewTask = hostContext !is Activity
        var lastError: String? = null

        candidates.forEachIndexed { index, rawIntent ->
            val candidate = Intent(rawIntent)
            val canUseActivityResult = launchWithActivityResult != null && hostContext is Activity
            if (!canUseActivityResult && needsNewTask) {
                candidate.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                if (canUseActivityResult) {
                    launchWithActivityResult?.invoke(candidate)
                } else {
                    hostContext.startActivity(candidate)
                }
                requestInFlight = true
                _state.value = buildUiState(
                    error = null,
                    usedFallback = index > 0,
                    requesting = true
                )
                return OemCompatibilityHelper.IntentLaunchOutcome(
                    launched = true,
                    usedFallback = index > 0
                )
            } catch (_: ActivityNotFoundException) {
                lastError = "Modify System Settings screen was not found on this device."
            } catch (_: SecurityException) {
                lastError = "The OS blocked direct access to Modify System Settings."
            } catch (err: Exception) {
                lastError = err.message ?: "Unable to open Modify System Settings."
            }
        }

        requestInFlight = false
        val finalError = lastError ?: "Modify System Settings is unavailable on this device."
        _state.value = buildUiState(
            error = finalError,
            usedFallback = false,
            requesting = false,
            unavailable = true
        )
        return OemCompatibilityHelper.IntentLaunchOutcome(
            launched = false,
            usedFallback = false,
            errorMessage = finalError
        )
    }

    private fun buildUiState(
        error: String?,
        usedFallback: Boolean,
        requesting: Boolean,
        unavailable: Boolean = false
    ): WriteSettingsPermissionUiState {
        val granted = isWritePermissionGranted()
        val resolvedState = when {
            Build.VERSION.SDK_INT < Build.VERSION_CODES.M -> WriteSettingsPermissionState.NOT_REQUIRED
            granted -> WriteSettingsPermissionState.GRANTED
            unavailable -> WriteSettingsPermissionState.UNAVAILABLE
            requesting -> WriteSettingsPermissionState.REQUESTING
            else -> WriteSettingsPermissionState.NOT_GRANTED
        }
        return WriteSettingsPermissionUiState(
            state = resolvedState,
            isGranted = granted,
            packageName = appContext.packageName,
            androidRelease = Build.VERSION.RELEASE ?: "Unknown",
            sdkInt = Build.VERSION.SDK_INT,
            colorOsVersion = detectedColorOs,
            isOppoOrColorOs = isOppoOrOplus,
            launchError = error,
            usedFallbackScreen = usedFallback,
            lastCheckedMillis = System.currentTimeMillis()
        )
    }

    private companion object {
        const val LAUNCH_DEBOUNCE_MS = 850L
    }
}
