package com.nexus.launcher.core.data

import androidx.compose.runtime.Immutable
import com.nexus.launcher.core.motion.AnimationPreset
import com.nexus.launcher.core.theme.ThemeMode

/**
 * Telemetry provenance label required for honest reporting.
 * Never fabricate CPU/GPU frequency, GPU utilization, or power draw.
 */
enum class TelemetrySource(val badge: String) {
    ACTUAL("ACTUAL"),
    ESTIMATE("ESTIMATE"),
    UNAVAILABLE("UNAVAILABLE")
}

enum class MonitorRefreshInterval(val label: String, val intervalMs: Long?) {
    FAST("5s", 5_000L),
    BALANCED("10s", 10_000L),
    DEFAULT("20s", 20_000L),
    BATTERY_SAVER("60s", 60_000L),
    PAUSED("Paused", null)
}

@Immutable
data class MemorySample(
    val timestampMillis: Long,
    val usedPercent: Float,
    val usedMb: Long,
    val totalMb: Long
)

@Immutable
data class LauncherNotificationItem(
    val key: String,
    val packageName: String,
    val appLabel: String,
    val title: String,
    val body: String,
    val postTimeMillis: Long,
    val groupKey: String,
    val isClearable: Boolean,
    val isOngoing: Boolean,
    val category: String = "",
    val hasContentIntent: Boolean = false
)

@Immutable
data class NotificationFeedState(
    val hasPermission: Boolean = false,
    val isConnected: Boolean = false,
    val isEnabledByUser: Boolean = true,
    val items: List<LauncherNotificationItem> = emptyList(),
    val lastUpdatedMillis: Long = 0L
)

@Immutable
data class ExternalDisplayInfo(
    val displayId: Int,
    val name: String,
    val widthPx: Int,
    val heightPx: Int,
    val refreshRateHz: Float,
    val isPresentationSupported: Boolean
)

@Immutable
data class DesktopModeState(
    val isEnabledByUser: Boolean = true,
    val connectedDisplays: List<ExternalDisplayInfo> = emptyList(),
    val activePresentationDisplayId: Int? = null,
    val isPresentationShowing: Boolean = false,
    val statusMessage: String = "No external display connected."
)

enum class SmartSearchKind(val label: String) {
    APP("App"),
    CONTACT("Contact"),
    SETTING("Setting"),
    SHORTCUT("Shortcut"),
    RECENT("Recent")
}

@Immutable
data class SmartSearchResult(
    val id: String,
    val kind: SmartSearchKind,
    val title: String,
    val subtitle: String,
    val targetId: String,
    val score: Int
)

enum class AutomationTriggerType(val label: String) {
    TIME_WINDOW("Time window"),
    LOW_BATTERY("Low battery")
}

enum class AutomationActionType(val label: String) {
    SET_THEME_MODE("Set theme mode"),
    SET_ANIMATION_PRESET("Set animation preset"),
    ENABLE_COMPACT_LAYOUT("Toggle compact grid"),
    SWITCH_WALLPAPER_PRESET("Switch wallpaper preset"),
    SHOW_WIDGET_HINT("Highlight widget")
}

@Immutable
data class AutomationRule(
    val id: String,
    val name: String,
    val enabled: Boolean = false,
    val priority: Int = 10, // Higher priority wins conflicts
    val triggerType: AutomationTriggerType,
    val startHour: Int = 22,
    val endHour: Int = 6,
    val batteryThresholdPercent: Int = 20,
    val actionType: AutomationActionType,
    val actionParam: String = ""
)

@Immutable
data class AutomationConflict(
    val actionType: AutomationActionType,
    val winnerRuleName: String,
    val overriddenRuleNames: List<String>
)

@Immutable
data class AutomationEvaluation(
    val matchedRules: List<AutomationRule> = emptyList(),
    val winningRules: List<AutomationRule> = emptyList(),
    val conflicts: List<AutomationConflict> = emptyList(),
    val summary: String = "No automation rules active right now."
)

@Immutable
data class FloatingUtilitiesConfig(
    val miniPlayerEnabled: Boolean = true,
    val searchShortcutEnabled: Boolean = false,
    val quickSettingsShortcutEnabled: Boolean = false,
    val clockOverlayEnabled: Boolean = false,
    val quickActionsEnabled: Boolean = true,
    val compactMode: Boolean = false,
    val quickActionIds: List<String> = listOf("monitor", "notifications", "media", "desktop")
)

@Immutable
data class PrivacyControlsConfig(
    val notificationsEnabled: Boolean = false,
    val redactSensitiveContent: Boolean = true,
    val mediaCenterEnabled: Boolean = true,
    val contactsSearchEnabled: Boolean = false,
    val desktopModeEnabled: Boolean = true,
    val automationEnabled: Boolean = false
)

@Immutable
data class Phase5Settings(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val monitorRefresh: MonitorRefreshInterval = MonitorRefreshInterval.DEFAULT,
    val groupNotificationsByApp: Boolean = true,
    val enabledPluginIds: Set<String> = DEFAULT_PLUGIN_IDS,
    val automationRules: List<AutomationRule> = defaultAutomationRules(),
    val floatingUtilities: FloatingUtilitiesConfig = FloatingUtilitiesConfig(),
    val privacy: PrivacyControlsConfig = PrivacyControlsConfig(),
    val desktopPresentationAutoLaunch: Boolean = false
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 5
        val DEFAULT_PLUGIN_IDS: Set<String> = setOf(
            "nexus.plugin.monitor",
            "nexus.plugin.notifications",
            "nexus.plugin.media",
            "nexus.plugin.desktop",
            "nexus.plugin.search",
            "nexus.plugin.automation"
        )
    }
}

fun defaultAutomationRules(): List<AutomationRule> = listOf(
    AutomationRule(
        id = "rule_night_amoled",
        name = "Night AMOLED Mode",
        enabled = false,
        priority = 20,
        triggerType = AutomationTriggerType.TIME_WINDOW,
        startHour = 21,
        endHour = 6,
        actionType = AutomationActionType.SET_THEME_MODE,
        actionParam = ThemeMode.AMOLED_BLACK.name
    ),
    AutomationRule(
        id = "rule_day_material",
        name = "Daylight Material Dark",
        enabled = false,
        priority = 10,
        triggerType = AutomationTriggerType.TIME_WINDOW,
        startHour = 7,
        endHour = 19,
        actionType = AutomationActionType.SET_THEME_MODE,
        actionParam = ThemeMode.DEEP_DARK.name
    ),
    AutomationRule(
        id = "rule_low_battery_motion",
        name = "Low Battery Performance Motion",
        enabled = false,
        priority = 30,
        triggerType = AutomationTriggerType.LOW_BATTERY,
        batteryThresholdPercent = 20,
        actionType = AutomationActionType.SET_ANIMATION_PRESET,
        actionParam = AnimationPreset.PERFORMANCE.name
    ),
    AutomationRule(
        id = "rule_evening_wallpaper",
        name = "Evening Dusk Wallpaper",
        enabled = false,
        priority = 15,
        triggerType = AutomationTriggerType.TIME_WINDOW,
        startHour = 19,
        endHour = 23,
        actionType = AutomationActionType.SWITCH_WALLPAPER_PRESET,
        actionParam = WallpaperPresetId.VIOLET_HORIZON.name
    )
)
