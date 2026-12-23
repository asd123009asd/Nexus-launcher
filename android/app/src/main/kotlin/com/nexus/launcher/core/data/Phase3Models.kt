package com.nexus.launcher.core.data

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class QuickTileId(val label: String) {
    WIFI("Wi-Fi"),
    BLUETOOTH("Bluetooth"),
    AIRPLANE("Airplane"),
    DARK_MODE("Dark theme"),
    ROTATION("Rotation"),
    BATTERY("Battery")
}

enum class BuiltInWidgetKind(val label: String, val defaultHeightDp: Int) {
    CLOCK_DIGITAL("Digital Clock", 132),
    CLOCK_ANALOG("Analog Clock", 164),
    CALENDAR("Calendar", 216),
    WEATHER("Weather", 128),
    BATTERY("Battery", 104),
    SYSTEM_MONITOR("System Monitor", 142),
    MUSIC("Now Playing", 124),
    APP_WIDGET("Android Widget", 180)
}

@Immutable
data class LauncherWidgetConfig(
    val id: String,
    val kind: BuiltInWidgetKind,
    val spanColumns: Int = 2, // 1 (half width) or 2 (full width)
    val heightDp: Int = kind.defaultHeightDp,
    val bgOpacity: Float = 0.72f,
    val cornerRadiusDp: Int = 22,
    val paddingDp: Int = 14,
    val showSecondsOrSubtitle: Boolean = true,
    val use24Hour: Boolean = true,
    val appWidgetId: Int = -1,
    val labelOverride: String = ""
)

@Immutable
data class ExtractedPalette(
    val name: String,
    val dominantArgb: Long,
    val primaryAccentArgb: Long,
    val secondaryAccentArgb: Long,
    val backgroundArgb: Long,
    val surfaceArgb: Long
) {
    val dominant: Color get() = Color(dominantArgb.toInt())
    val primaryAccent: Color get() = Color(primaryAccentArgb.toInt())
    val secondaryAccent: Color get() = Color(secondaryAccentArgb.toInt())
    val background: Color get() = Color(backgroundArgb.toInt())
    val surface: Color get() = Color(surfaceArgb.toInt())
}

enum class WallpaperPresetId(
    val title: String,
    val subtitle: String,
    val startArgb: Long,
    val midArgb: Long,
    val endArgb: Long,
    val accentArgb: Long,
    val secondaryArgb: Long
) {
    OBSIDIAN_RIDGES("Obsidian Ridges", "AMOLED Minimal", 0xFF050507, 0xFF101925, 0xFF080A10, 0xFF82B8E0, 0xFF8E9BFF),
    HYPRLAND_NEON("Hyprland Neon", "end4-pC AMOLED", 0xFF040407, 0xFF141028, 0xFF060912, 0xFF9D7CF8, 0xFF62D8F5),
    MIDNIGHT_AURORA("Midnight Aurora", "Soft Cyan Glow", 0xFF04060A, 0xFF0D2834, 0xFF07090F, 0xFF6DD5C3, 0xFF7FA8F8),
    AMBER_ECLIPSE("Amber Eclipse", "Warm OLED Dusk", 0xFF060506, 0xFF281910, 0xFF0B0706, 0xFFE6B17E, 0xFFB88868),
    SAGE_GLASS("Sage Glass", "Quickshell Calm", 0xFF050706, 0xFF14241E, 0xFF060807, 0xFF8FC7A9, 0xFF7BA9C9),
    VIOLET_HORIZON("Violet Horizon", "Deep Dusk", 0xFF050408, 0xFF1F1633, 0xFF07050A, 0xFFA698F0, 0xFF82B8E0)
}

enum class WallpaperTarget {
    HOME,
    LOCK,
    BOTH
}

@Immutable
data class WeatherLocationConfig(
    val label: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null
) {
    val isConfigured: Boolean get() = latitude != null && longitude != null && label.isNotBlank()
}

@Immutable
data class DesktopExperienceSettings(
    // Control Center
    val quickTileOrder: List<QuickTileId> = QuickTileId.entries,
    val hiddenQuickTiles: Set<QuickTileId> = emptySet(),
    val controlCenterExpanded: Boolean = true,
    val darkThemeEnabled: Boolean = true,
    val windowBrightness: Float = -1f, // -1f = follow system brightness
    // Widgets
    val widgets: List<LauncherWidgetConfig> = defaultWidgets(),
    // Wallpaper & Dynamic Palette
    val activeWallpaperKey: String = "preset:${WallpaperPresetId.OBSIDIAN_RIDGES.name}",
    val favoriteWallpapers: Set<String> = emptySet(),
    val wallpaperHistory: List<String> = emptyList(),
    val customPalette: ExtractedPalette? = null,
    // Weather (explicit user-configured coordinates; never fabricated)
    val weatherLocation: WeatherLocationConfig = WeatherLocationConfig()
)

fun defaultWidgets(): List<LauncherWidgetConfig> = listOf(
    LauncherWidgetConfig(
        id = "w_clock_digital",
        kind = BuiltInWidgetKind.CLOCK_DIGITAL,
        spanColumns = 2,
        heightDp = 128,
        bgOpacity = 0.68f,
        cornerRadiusDp = 24,
        paddingDp = 16
    ),
    LauncherWidgetConfig(
        id = "w_weather",
        kind = BuiltInWidgetKind.WEATHER,
        spanColumns = 2,
        heightDp = 126,
        bgOpacity = 0.72f,
        cornerRadiusDp = 22,
        paddingDp = 14
    ),
    LauncherWidgetConfig(
        id = "w_battery",
        kind = BuiltInWidgetKind.BATTERY,
        spanColumns = 1,
        heightDp = 112,
        bgOpacity = 0.72f,
        cornerRadiusDp = 20,
        paddingDp = 13
    ),
    LauncherWidgetConfig(
        id = "w_system",
        kind = BuiltInWidgetKind.SYSTEM_MONITOR,
        spanColumns = 1,
        heightDp = 112,
        bgOpacity = 0.72f,
        cornerRadiusDp = 20,
        paddingDp = 13
    )
)
