package com.nexus.launcher.core.design

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.nexus.launcher.core.data.ExtractedPalette
import com.nexus.launcher.core.motion.LocalNexusMotion
import com.nexus.launcher.core.motion.MotionConfig
import com.nexus.launcher.core.motion.MotionEngine
import com.nexus.launcher.core.motion.ResolvedMotion
import com.nexus.launcher.core.theme.LocalNexusThemeSpec
import com.nexus.launcher.core.theme.NexusThemeSpec
import com.nexus.launcher.core.theme.ThemeMode
import com.nexus.launcher.core.theme.ThemePresets

@Immutable
data class ResolvedAppearance(
    val backgroundOpacity: Float = 0.85f,
    val surfaceOpacity: Float = NexusTokens.DefaultSurfaceOpacity,
    val blurIntensityDp: Int = 18,
    val backgroundDim: Float = NexusTokens.DefaultWallpaperDim,
    val cornerRadiusDp: Int = 22,
    val borderRadiusDp: Int = 22,
    val borderThicknessDp: Float = 1.0f,
    val cardPaddingDp: Int = 14,
    val shadowIntensity: Float = 0.35f,
    val elevationDp: Int = 4,
    val glassEnabled: Boolean = true,
    val fontScale: Float = 1.0f,
    val fontWeightBias: Int = 0,
    val letterSpacingDelta: Float = 0f
) {
    /** Blur is gracefully disabled on Android < 12 or when intensity is zero. */
    val supportsRuntimeBlur: Boolean
        get() = glassEnabled && blurIntensityDp > 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
}

val LocalNexusAppearance = staticCompositionLocalOf { ResolvedAppearance() }

@Composable
fun NexusLauncherTheme(
    amoledBlack: Boolean = true,
    useDynamicColor: Boolean = true,
    darkTheme: Boolean = true,
    customPalette: ExtractedPalette? = null,
    themeMode: ThemeMode = if (amoledBlack) ThemeMode.AMOLED_BLACK else ThemeMode.MATERIAL_DARK,
    activeThemeSpec: NexusThemeSpec? = null,
    appearance: ResolvedAppearance = ResolvedAppearance(),
    motionConfig: MotionConfig = MotionConfig(),
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val systemAnimScale = remember(context, motionConfig.respectSystemReducedMotion) {
        MotionEngine.readSystemAnimatorScale(context)
    }

    val resolvedSpec = remember(themeMode, activeThemeSpec, customPalette, darkTheme, amoledBlack) {
        when {
            activeThemeSpec != null && themeMode == ThemeMode.CUSTOM -> activeThemeSpec
            themeMode == ThemeMode.DYNAMIC_WALLPAPER && customPalette != null -> {
                ThemePresets.fromExtractedPalette(customPalette)
            }
            else -> ThemePresets.fromMode(
                mode = if (!darkTheme && themeMode != ThemeMode.DYNAMIC_WALLPAPER) ThemeMode.MATERIAL_LIGHT else themeMode,
                customSpec = activeThemeSpec,
                extractedPalette = customPalette
            )
        }
    }

    val colorScheme = when {
        themeMode == ThemeMode.DYNAMIC_WALLPAPER &&
            customPalette == null &&
            useDynamicColor &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) {
                val dynamic = dynamicDarkColorScheme(context)
                if (amoledBlack) {
                    dynamic.copy(
                        background = NexusTokens.BackgroundAmoled,
                        surface = NexusTokens.Surface,
                        surfaceVariant = NexusTokens.ElevatedSurface,
                        onBackground = NexusTokens.TextPrimary,
                        onSurface = NexusTokens.TextPrimary
                    )
                } else dynamic
            } else {
                dynamicLightColorScheme(context)
            }
        }
        resolvedSpec.isDark -> darkColorScheme(
            primary = resolvedSpec.primary,
            onPrimary = NexusTokens.onAccent(resolvedSpec),
            secondary = resolvedSpec.secondary,
            tertiary = resolvedSpec.accent,
            background = resolvedSpec.background,
            surface = resolvedSpec.surface,
            surfaceVariant = resolvedSpec.elevatedSurface,
            onBackground = resolvedSpec.textPrimary,
            onSurface = resolvedSpec.textPrimary,
            onSurfaceVariant = resolvedSpec.textSecondary,
            outline = resolvedSpec.border
        )
        else -> lightColorScheme(
            primary = resolvedSpec.primary,
            onPrimary = NexusTokens.onAccent(resolvedSpec),
            secondary = resolvedSpec.secondary,
            tertiary = resolvedSpec.accent,
            background = resolvedSpec.background,
            surface = resolvedSpec.surface,
            surfaceVariant = resolvedSpec.elevatedSurface,
            onBackground = resolvedSpec.textPrimary,
            onSurface = resolvedSpec.textPrimary,
            onSurfaceVariant = resolvedSpec.textSecondary,
            outline = resolvedSpec.border
        )
    }

    val typography = remember(appearance.fontScale, appearance.fontWeightBias, appearance.letterSpacingDelta) {
        buildNexusTypography(
            fontScale = appearance.fontScale,
            weightBias = appearance.fontWeightBias,
            letterSpacingDelta = appearance.letterSpacingDelta
        )
    }

    val resolvedMotion = remember(motionConfig, systemAnimScale) {
        ResolvedMotion(config = motionConfig, systemScale = systemAnimScale)
    }

    CompositionLocalProvider(
        LocalNexusThemeSpec provides resolvedSpec,
        LocalNexusAppearance provides appearance,
        LocalNexusMotion provides resolvedMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
