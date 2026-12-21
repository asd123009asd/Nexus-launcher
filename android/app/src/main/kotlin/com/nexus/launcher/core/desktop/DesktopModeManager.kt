package com.nexus.launcher.core.desktop

import android.app.Activity
import android.content.Context
import android.hardware.display.DisplayManager
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.Display
import com.nexus.launcher.core.data.DesktopModeState
import com.nexus.launcher.core.data.ExternalDisplayInfo
import com.nexus.launcher.core.data.LaunchableApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Detects external displays using Android's public DisplayManager API and manages
 * an optional Presentation-based desktop-inspired launcher shell.
 *
 * Limitations:
 * - Does NOT replace Android's system desktop mode.
 * - Does NOT provide unrestricted freeform window management for third-party apps.
 */
class DesktopModeManager(private val context: Context) {
    private val displayManager = context.getSystemService(DisplayManager::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private var presentation: NexusDesktopPresentation? = null
    private var enabledByUser: Boolean = true
    private var isListening: Boolean = false

    private val _state = MutableStateFlow(DesktopModeState())
    val state: StateFlow<DesktopModeState> = _state.asStateFlow()

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = refreshDisplays()
        override fun onDisplayRemoved(displayId: Int) {
            if (_state.value.activePresentationDisplayId == displayId) {
                dismissPresentation()
            }
            refreshDisplays()
        }
        override fun onDisplayChanged(displayId: Int) = refreshDisplays()
    }

    fun startListening() {
        if (isListening || displayManager == null) return
        displayManager.registerDisplayListener(displayListener, handler)
        isListening = true
        refreshDisplays()
    }

    fun stopListening() {
        if (!isListening || displayManager == null) return
        dismissPresentation()
        runCatching { displayManager.unregisterDisplayListener(displayListener) }
        isListening = false
    }

    fun setEnabledByUser(enabled: Boolean) {
        enabledByUser = enabled
        if (!enabled) dismissPresentation()
        refreshDisplays()
    }

    fun refreshDisplays() {
        val presentationDisplays = runCatching {
            displayManager?.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION).orEmpty()
        }.getOrDefault(emptyArray())

        val allNonDefault = runCatching {
            displayManager?.displays.orEmpty().filter { it.displayId != Display.DEFAULT_DISPLAY }
        }.getOrDefault(emptyList())

        val presentationIds = presentationDisplays.map { it.displayId }.toSet()
        val infos = allNonDefault.map { d ->
            val metrics = DisplayMetrics()
            @Suppress("DEPRECATION")
            d.getRealMetrics(metrics)
            ExternalDisplayInfo(
                displayId = d.displayId,
                name = d.name?.takeIf { it.isNotBlank() } ?: "External Display ${d.displayId}",
                widthPx = metrics.widthPixels.coerceAtLeast(1),
                heightPx = metrics.heightPixels.coerceAtLeast(1),
                refreshRateHz = d.refreshRate,
                isPresentationSupported = d.displayId in presentationIds ||
                    (d.flags and Display.FLAG_PRESENTATION) != 0
            )
        }

        val statusMsg = when {
            !enabledByUser -> "Desktop Mode is disabled in Privacy & Permissions."
            infos.isEmpty() -> "No external display connected. Connect an HDMI/USB-C or supported wireless display."
            infos.any { it.isPresentationSupported } ->
                "${infos.size} external display(s) detected · Ready for desktop shell."
            else -> "External display detected, but Android reports Presentation is unsupported on this output."
        }

        _state.update {
            it.copy(
                isEnabledByUser = enabledByUser,
                connectedDisplays = infos,
                statusMessage = statusMsg
            )
        }
    }

    fun showPresentationOn(
        activityContext: Context,
        displayId: Int,
        apps: List<LaunchableApp>,
        onLaunchApp: (String) -> Unit
    ): Result<Unit> = runCatching {
        if (!enabledByUser) error("Enable Desktop Mode first in Privacy & Permissions.")
        if (activityContext is Activity && (activityContext.isFinishing || activityContext.isDestroyed)) {
            error("Host activity is closing.")
        }
        val display = displayManager?.getDisplay(displayId)
            ?: error("Selected external display is no longer connected.")
        dismissPresentation()
        val p = NexusDesktopPresentation(
            outerContext = activityContext,
            display = display,
            apps = apps,
            onLaunchApp = onLaunchApp
        )
        p.show()
        presentation = p
        _state.update {
            it.copy(
                activePresentationDisplayId = displayId,
                isPresentationShowing = true,
                statusMessage = "Desktop shell active on ${display.name ?: "Display $displayId"}."
            )
        }
    }

    fun dismissPresentation() {
        runCatching { presentation?.dismiss() }
        presentation = null
        _state.update {
            it.copy(
                activePresentationDisplayId = null,
                isPresentationShowing = false
            )
        }
    }
}
