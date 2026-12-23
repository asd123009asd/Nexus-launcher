package com.nexus.launcher.core.design

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.nexus.launcher.core.theme.NexusThemeSpec

/**
 * Centralized design tokens reconstructed from the original NEXUS Launcher demo
 * (`src/index.css` and `src/data/catalog.ts`) as the single visual source of truth.
 *
 * Theme-sensitive surfaces should prefer the helper functions (`panelColor`, `glassSurface`,
 * `innerCardFill`, `activeTileFill`, `activeTileBorder`, `borderColor`, `dimOverlay`) so all
 * six ThemeModes (AMOLED_BLACK, DEEP_DARK, MATERIAL_DARK, MATERIAL_LIGHT, DYNAMIC_WALLPAPER,
 * and CUSTOM) render faithfully without hardcoded dark colors.
 */
object NexusTokens {
    // Palette anchors (AMOLED default)
    val BackgroundAmoled = Color(0xFF050507)
    val Surface = Color(0xFF101116)
    val ElevatedSurface = Color(0xFF191B23)

    // Deep Dark palette anchors
    val BackgroundDeepDark = Color(0xFF0B0D12)
    val SurfaceDeepDark = Color(0xFF141720)
    val ElevatedDeepDark = Color(0xFF1E222E)

    // Light palette anchors
    val BackgroundLight = Color(0xFFF3F4F8)
    val SurfaceLight = Color(0xFFFFFFFF)
    val ElevatedLight = Color(0xFFEAECEF)

    // Floating overlay panel surfaces (exact demo tones)
    val DrawerBgAmoled = Color(0xFF07070A)
    val DrawerBgDark = Color(0xFF0E1118)
    val DrawerBgLight = Color(0xFFF6F7FA)

    val PanelBgAmoled = Color(0xFF0C0D12)
    val PanelBgDark = Color(0xFF12151E)
    val PanelBgLight = Color(0xFFF8F9FC)

    val TextPrimary = Color(0xFFF5F5FA)
    val TextSecondary = Color(0xFFA3A5B3)
    val TextPrimaryLight = Color(0xFF11131A)
    val TextSecondaryLight = Color(0xFF5C6170)

    // Obsidian Ridges default accent pair
    val DefaultPrimaryAccent = Color(0xFF82B8E0)
    val DefaultSecondaryAccent = Color(0xFF8E9BFF)

    // Default opacity / dim / alpha constants from demo
    const val DefaultSurfaceOpacity = 0.72f
    const val DefaultDockOpacity = 0.76f
    const val DefaultWidgetOpacity = 0.74f
    const val DefaultWallpaperDim = 0.16f

    const val ActiveTileBgAlpha = 0.18f
    const val ActiveTileBorderAlpha = 0.42f
    const val DrawerTriggerBgAlpha = 0.16f
    const val DrawerTriggerBorderAlpha = 0.34f
    const val InnerCardAlphaDark = 0.06f
    const val InnerCardAlphaLight = 0.05f
    const val BorderAlphaDark = 0.10f
    const val BorderAlphaLight = 0.09f
    const val ScrimAlphaDark = 0.56f
    const val ScrimAlphaLight = 0.28f

    // Legacy static tokens kept for compatibility with callers not yet passing theme
    val HairlineBorder = Color(0xFFF5F5FA).copy(alpha = 0.095f)
    val GlassSurface = Surface.copy(alpha = DefaultSurfaceOpacity)
    val GlassDock = Surface.copy(alpha = DefaultDockOpacity)
    val ScrimBottom = BackgroundAmoled.copy(alpha = 0.68f)

    // Geometry & spacing tokens matching demo proportions
    val HorizontalPadding = 16.dp
    val StatusCornerRadius = 20.dp
    val SearchCornerRadius = 24.dp
    val CardCornerRadius = 22.dp
    val PanelCornerRadius = 30.dp
    val SheetCornerRadius = 26.dp
    val DockCornerRadius = 28.dp
    val TileCornerRadius = 18.dp
    val ChipCornerRadius = 10.dp
    val IconCornerRadius = 16.dp
    val DockIconSize = 48.dp
    val SliderTrackHeight = 4.dp
    val SliderThumbSize = 16.dp
    val ProgressTrackHeight = 5.dp
    val WidgetGap = 10.dp
    val WidgetPadding = 14.dp
    val PanelOuterPadding = 14.dp
    val PanelInnerPadding = 16.dp

    // Theme-aware color helpers
    fun glassSurface(theme: NexusThemeSpec, opacity: Float = DefaultSurfaceOpacity): Color {
        val alpha = if (theme.isDark) opacity.coerceAtLeast(0.42f) else opacity.coerceAtLeast(0.68f)
        return theme.surface.copy(alpha = alpha.coerceIn(0f, 0.98f))
    }

    fun dockSurface(theme: NexusThemeSpec, opacity: Float = DefaultDockOpacity): Color {
        val alpha = if (theme.isDark) opacity.coerceAtLeast(0.42f) else opacity.coerceAtLeast(0.72f)
        return theme.surface.copy(alpha = alpha.coerceIn(0f, 0.98f))
    }

    fun widgetSurface(theme: NexusThemeSpec, opacity: Float = DefaultWidgetOpacity): Color {
        val alpha = if (theme.isDark) opacity.coerceAtLeast(0.38f) else opacity.coerceAtLeast(0.72f)
        return theme.surface.copy(alpha = alpha.coerceIn(0f, 0.98f))
    }

    fun drawerBackground(theme: NexusThemeSpec, alpha: Float = 0.94f): Color = when {
        !theme.isDark -> DrawerBgLight.copy(alpha = alpha)
        theme.id == "amoled_black" -> DrawerBgAmoled.copy(alpha = alpha)
        else -> theme.background.copy(alpha = alpha)
    }

    fun panelBackground(theme: NexusThemeSpec, alpha: Float = 0.91f): Color = when {
        !theme.isDark -> PanelBgLight.copy(alpha = alpha.coerceAtLeast(0.92f))
        theme.id == "amoled_black" -> PanelBgAmoled.copy(alpha = alpha)
        else -> theme.surface.copy(alpha = alpha)
    }

    fun innerCardFill(theme: NexusThemeSpec): Color =
        if (theme.isDark) Color(0xFFF5F5FA).copy(alpha = InnerCardAlphaDark)
        else Color(0xFF11131A).copy(alpha = InnerCardAlphaLight)

    fun borderColor(theme: NexusThemeSpec): Color = theme.border

    fun scrimColor(theme: NexusThemeSpec): Color =
        if (theme.isDark) Color.Black.copy(alpha = ScrimAlphaDark)
        else Color(0xFF11131A).copy(alpha = ScrimAlphaLight)

    fun wallpaperDimOverlay(theme: NexusThemeSpec, dim: Float = DefaultWallpaperDim): Color {
        val clamped = dim.coerceIn(0f, 0.78f)
        if (theme.isDark) {
            return if (clamped <= 0.01f) Color.Transparent else theme.background.copy(alpha = clamped)
        }
        val lightAlpha = (0.48f + clamped * 0.40f).coerceIn(0.35f, 0.84f)
        return theme.background.copy(alpha = lightAlpha)
    }

    /**
     * Lightweight GPU-friendly frosted glass sheen using vertical/diagonal gradients instead
     * of expensive full-screen RenderEffect blur passes (optimal for 120Hz AMOLED rendering).
     */
    fun panelSurfaceBrush(theme: NexusThemeSpec, alpha: Float = 0.90f): Brush {
        val base = panelBackground(theme, alpha)
        val topHighlight = if (theme.isDark) {
            theme.elevatedSurface.copy(alpha = (alpha + 0.04f).coerceAtMost(0.96f))
        } else {
            Color.White.copy(alpha = (alpha + 0.05f).coerceAtMost(0.98f))
        }
        return Brush.verticalGradient(colors = listOf(topHighlight, base))
    }

    fun cardSurfaceBrush(theme: NexusThemeSpec, opacity: Float = DefaultWidgetOpacity): Brush {
        val base = widgetSurface(theme, opacity)
        val topSheen = if (theme.isDark) {
            theme.elevatedSurface.copy(alpha = (opacity * 0.92f).coerceIn(0.34f, 0.95f))
        } else {
            Color.White.copy(alpha = opacity.coerceIn(0.74f, 0.98f))
        }
        return Brush.verticalGradient(colors = listOf(topSheen, base))
    }

    fun dockSurfaceBrush(theme: NexusThemeSpec, opacity: Float = DefaultDockOpacity): Brush {
        val base = dockSurface(theme, opacity)
        val sheen = if (theme.isDark) {
            theme.elevatedSurface.copy(alpha = (opacity + 0.08f).coerceIn(0.45f, 0.97f))
        } else {
            Color.White.copy(alpha = opacity.coerceIn(0.76f, 0.98f))
        }
        return Brush.verticalGradient(colors = listOf(sheen, base))
    }

    /** Subtle Hyprland-inspired luminous top-edge hairline border with controlled accent fade. */
    fun glassBorderBrush(theme: NexusThemeSpec, accentTint: Boolean = false): Brush {
        val topColor = when {
            accentTint -> theme.primary.copy(alpha = if (theme.isDark) 0.44f else 0.36f)
            theme.isDark -> Color.White.copy(alpha = 0.16f)
            else -> Color(0xFF11131A).copy(alpha = 0.14f)
        }
        val midColor = if (accentTint) theme.secondary.copy(alpha = 0.18f) else theme.border
        val bottomColor = if (theme.isDark) Color.White.copy(alpha = 0.05f) else Color(0xFF11131A).copy(alpha = 0.06f)
        return Brush.verticalGradient(colors = listOf(topColor, midColor, bottomColor))
    }

    fun activeTileBrush(theme: NexusThemeSpec): Brush = Brush.verticalGradient(
        colors = listOf(
            theme.primary.copy(alpha = ActiveTileBgAlpha + 0.05f),
            theme.secondary.copy(alpha = ActiveTileBgAlpha - 0.04f)
        )
    )

    fun activeTileFill(theme: NexusThemeSpec): Color = theme.primary.copy(alpha = ActiveTileBgAlpha)
    fun activeTileBorder(theme: NexusThemeSpec): Color = theme.primary.copy(alpha = ActiveTileBorderAlpha)

    fun progressTrack(theme: NexusThemeSpec): Color =
        if (theme.isDark) Color.White.copy(alpha = 0.10f)
        else Color(0xFF11131A).copy(alpha = 0.10f)

    fun onAccent(theme: NexusThemeSpec): Color =
        if (theme.primary.luminanceSafe() > 0.42f) BackgroundAmoled else Color.White
}

private fun Color.luminanceSafe(): Float =
    0.2126f * red + 0.7152f * green + 0.0722f * blue
