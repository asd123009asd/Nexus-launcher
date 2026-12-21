package com.nexus.launcher.core.data

import androidx.compose.runtime.Immutable
import com.nexus.launcher.core.design.ResolvedAppearance
import com.nexus.launcher.core.motion.MotionConfig
import com.nexus.launcher.core.theme.NexusThemeSpec
import com.nexus.launcher.core.theme.SavedCustomTheme
import com.nexus.launcher.core.theme.ThemeMode
import com.nexus.launcher.core.theme.ThemePresets

enum class DockPosition(val label: String) {
    BOTTOM("Bottom"),
    FLOATING_HIGH("Elevated"),
    COMPACT("Compact Edge")
}

@Immutable
data class HomeLayoutConfig(
    val gridColumns: Int = 4, // 3..6
    val gridRows: Int = 5,    // 3..6
    val iconSizeDp: Int = 50, // 36..64
    val widgetScale: Float = 1.0f, // 0.85f..1.15f
    val horizontalSpacingDp: Int = 12,
    val verticalSpacingDp: Int = 14,
    val pageMarginDp: Int = 18,
    val dockPosition: DockPosition = DockPosition.BOTTOM,
    val widgetPaddingDp: Int = 14
)

enum class DockPreset(val label: String, val description: String) {
    FLOATING_GLASS("Floating Glass", "Translucent blur pill with hairline border"),
    MINIMAL("Minimal", "Zero clutter transparent icon strip"),
    AMOLED("AMOLED", "True dark matte surface with crisp rim"),
    MATERIAL_EXPRESSIVE("Material Expressive", "Tall rounded container with vibrant bounce"),
    END4_INSPIRED("end4-inspired", "Architectural desktop dock with subtle glow")
}

enum class DockBackgroundStyle(val label: String) {
    GLASS("Glass"),
    SOLID("Solid"),
    OUTLINE("Outline"),
    MINIMAL("Minimal")
}

@Immutable
data class DockAdvancedConfig(
    val preset: DockPreset = DockPreset.FLOATING_GLASS,
    val transparency: Float = 0.78f,
    val blurIntensityDp: Int = 16,
    val cornerRadiusDp: Int = 28,
    val heightDp: Int = 72,
    val iconSizeDp: Int = 48,
    val iconSpacingDp: Int = 10,
    val backgroundStyle: DockBackgroundStyle = DockBackgroundStyle.GLASS,
    val borderEnabled: Boolean = true,
    val borderThicknessDp: Float = 1.0f,
    val shadowIntensity: Float = 0.35f,
    val bounceAnimation: Boolean = true
) {
    fun withPreset(next: DockPreset): DockAdvancedConfig = when (next) {
        DockPreset.FLOATING_GLASS -> copy(
            preset = next,
            transparency = 0.76f,
            blurIntensityDp = 18,
            cornerRadiusDp = 28,
            heightDp = 72,
            iconSizeDp = 48,
            iconSpacingDp = 10,
            backgroundStyle = DockBackgroundStyle.GLASS,
            borderEnabled = true,
            borderThicknessDp = 1.0f,
            shadowIntensity = 0.35f,
            bounceAnimation = true
        )
        DockPreset.MINIMAL -> copy(
            preset = next,
            transparency = 0.08f,
            blurIntensityDp = 0,
            cornerRadiusDp = 20,
            heightDp = 64,
            iconSizeDp = 46,
            iconSpacingDp = 12,
            backgroundStyle = DockBackgroundStyle.MINIMAL,
            borderEnabled = false,
            borderThicknessDp = 0f,
            shadowIntensity = 0f,
            bounceAnimation = false
        )
        DockPreset.AMOLED -> copy(
            preset = next,
            transparency = 0.94f,
            blurIntensityDp = 6,
            cornerRadiusDp = 22,
            heightDp = 70,
            iconSizeDp = 46,
            iconSpacingDp = 10,
            backgroundStyle = DockBackgroundStyle.SOLID,
            borderEnabled = true,
            borderThicknessDp = 1.0f,
            shadowIntensity = 0.15f,
            bounceAnimation = true
        )
        DockPreset.MATERIAL_EXPRESSIVE -> copy(
            preset = next,
            transparency = 0.86f,
            blurIntensityDp = 14,
            cornerRadiusDp = 34,
            heightDp = 80,
            iconSizeDp = 50,
            iconSpacingDp = 12,
            backgroundStyle = DockBackgroundStyle.SOLID,
            borderEnabled = true,
            borderThicknessDp = 1.2f,
            shadowIntensity = 0.45f,
            bounceAnimation = true
        )
        DockPreset.END4_INSPIRED -> copy(
            preset = next,
            transparency = 0.68f,
            blurIntensityDp = 22,
            cornerRadiusDp = 18,
            heightDp = 68,
            iconSizeDp = 44,
            iconSpacingDp = 11,
            backgroundStyle = DockBackgroundStyle.OUTLINE,
            borderEnabled = true,
            borderThicknessDp = 1.2f,
            shadowIntensity = 0.4f,
            bounceAnimation = true
        )
    }
}

enum class GestureSlot(val label: String) {
    SWIPE_UP("Swipe Up"),
    SWIPE_DOWN("Swipe Down"),
    DOUBLE_TAP("Double Tap"),
    LONG_PRESS("Long Press"),
    SWIPE_LEFT("Horizontal Swipe Left"),
    SWIPE_RIGHT("Horizontal Swipe Right")
}

enum class GestureAction(val label: String) {
    OPEN_DRAWER("Open App Drawer"),
    OPEN_SEARCH("Open Search"),
    OPEN_CONTROL_CENTER("Open Control Center"),
    OPEN_SETTINGS("Open Settings Center"),
    OPEN_WALLPAPERS("Open Wallpaper Engine"),
    OPEN_EDIT_MODE("Customize Home Mode"),
    NEXT_PAGE("Next Home Page"),
    PREV_PAGE("Previous Home Page"),
    LAUNCH_APP("Launch Selected App"),
    NONE("No Action")
}

@Immutable
data class GestureBinding(
    val action: GestureAction = GestureAction.NONE,
    val targetPackage: String = ""
)

@Immutable
data class GestureConfig(
    val bindings: Map<GestureSlot, GestureBinding> = defaultGestureBindings()
) {
    fun bindingFor(slot: GestureSlot): GestureBinding =
        bindings[slot] ?: GestureBinding(GestureAction.NONE)
}

fun defaultGestureBindings(): Map<GestureSlot, GestureBinding> = mapOf(
    GestureSlot.SWIPE_UP to GestureBinding(GestureAction.OPEN_DRAWER),
    GestureSlot.SWIPE_DOWN to GestureBinding(GestureAction.OPEN_CONTROL_CENTER),
    GestureSlot.DOUBLE_TAP to GestureBinding(GestureAction.OPEN_SEARCH),
    GestureSlot.LONG_PRESS to GestureBinding(GestureAction.OPEN_EDIT_MODE),
    GestureSlot.SWIPE_LEFT to GestureBinding(GestureAction.NEXT_PAGE),
    GestureSlot.SWIPE_RIGHT to GestureBinding(GestureAction.PREV_PAGE)
)

@Immutable
data class Phase4Settings(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    // Theme Engine
    val themeMode: ThemeMode = ThemeMode.AMOLED_BLACK,
    val manualColorOverride: Boolean = false,
    val customThemeSpec: NexusThemeSpec = ThemePresets.AmoledBlack,
    val savedCustomThemes: List<SavedCustomTheme> = emptyList(),
    // Appearance Editor
    val appearance: ResolvedAppearance = ResolvedAppearance(),
    // Home Layout Editor
    val homeLayout: HomeLayoutConfig = HomeLayoutConfig(),
    // Dock Editor (style presets & effects; ordered app list remains in Phase 1/2 NexusPreferences)
    val dockAdvanced: DockAdvancedConfig = DockAdvancedConfig(),
    // Animation Engine
    val motion: MotionConfig = MotionConfig(),
    // Gesture Editor
    val gestures: GestureConfig = GestureConfig()
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 4
    }
}
