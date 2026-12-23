package com.nexus.launcher.core.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.nexus.launcher.core.data.ExtractedPalette
import kotlin.math.roundToInt

enum class ThemeMode(val label: String, val description: String) {
    AMOLED_BLACK("AMOLED Black", "True #050507 canvas with crisp contrast"),
    DEEP_DARK("Deep Dark", "Midnight slate tuned for low-light comfort"),
    MATERIAL_DARK("Material Dark", "Balanced neutral dark Material 3 palette"),
    MATERIAL_LIGHT("Material Light", "Clean airy daylight desktop surface"),
    DYNAMIC_WALLPAPER("Dynamic Wallpaper", "Derived from system or extracted wallpaper"),
    CUSTOM("Custom Theme", "Manual color palette preserved across wallpapers")
}

@Immutable
data class NexusThemeSpec(
    val id: String,
    val name: String,
    val isDark: Boolean,
    val primaryArgb: Long,
    val secondaryArgb: Long,
    val accentArgb: Long,
    val backgroundArgb: Long,
    val surfaceArgb: Long,
    val elevatedSurfaceArgb: Long,
    val textPrimaryArgb: Long,
    val textSecondaryArgb: Long,
    val borderArgb: Long
) {
    val primary: Color get() = Color(primaryArgb.toInt())
    val secondary: Color get() = Color(secondaryArgb.toInt())
    val accent: Color get() = Color(accentArgb.toInt())
    val background: Color get() = Color(backgroundArgb.toInt())
    val surface: Color get() = Color(surfaceArgb.toInt())
    val elevatedSurface: Color get() = Color(elevatedSurfaceArgb.toInt())
    val textPrimary: Color get() = Color(textPrimaryArgb.toInt())
    val textSecondary: Color get() = Color(textSecondaryArgb.toInt())
    val border: Color get() = Color(borderArgb.toInt())
}

@Immutable
data class SavedCustomTheme(
    val id: String,
    val spec: NexusThemeSpec,
    val createdAtMillis: Long = System.currentTimeMillis()
)

object ThemePresets {
    // Matches demo AMOLED root & Obsidian Ridges default accent (#82B8E0)
    val AmoledBlack = NexusThemeSpec(
        id = "amoled_black",
        name = "AMOLED Black",
        isDark = true,
        primaryArgb = 0xFF82B8E0,
        secondaryArgb = 0xFF8E9BFF,
        accentArgb = 0xFF82B8E0,
        backgroundArgb = 0xFF050507,
        surfaceArgb = 0xFF101116,
        elevatedSurfaceArgb = 0xFF191B23,
        textPrimaryArgb = 0xFFF5F5FA,
        textSecondaryArgb = 0xFFA3A5B3,
        borderArgb = 0x1AF5F5FA
    )

    // Matches demo .theme-dark tokens (#0B0D12 / #141720 / #1E222E)
    val DeepDark = NexusThemeSpec(
        id = "deep_dark",
        name = "Deep Dark",
        isDark = true,
        primaryArgb = 0xFF82B8E0,
        secondaryArgb = 0xFF8E9BFF,
        accentArgb = 0xFF82B8E0,
        backgroundArgb = 0xFF0B0D12,
        surfaceArgb = 0xFF141720,
        elevatedSurfaceArgb = 0xFF1E222E,
        textPrimaryArgb = 0xFFF5F5FA,
        textSecondaryArgb = 0xFFA3A5B3,
        borderArgb = 0x1AF5F5FA
    )

    val MaterialDark = NexusThemeSpec(
        id = "material_dark",
        name = "Material Dark",
        isDark = true,
        primaryArgb = 0xFFA8C7FA,
        secondaryArgb = 0xFFBBC3FF,
        accentArgb = 0xFF7DD8BE,
        backgroundArgb = 0xFF131318,
        surfaceArgb = 0xFF1D1D24,
        elevatedSurfaceArgb = 0xFF282832,
        textPrimaryArgb = 0xFFE6E6EF,
        textSecondaryArgb = 0xFFB0B2C0,
        borderArgb = 0x1FFFFFFF
    )

    // Matches demo light theme tokens (#F3F4F8 / #FFFFFF / #EAECEF)
    val MaterialLight = NexusThemeSpec(
        id = "material_light",
        name = "Material Light",
        isDark = false,
        primaryArgb = 0xFF2B6CB0,
        secondaryArgb = 0xFF5B67F1,
        accentArgb = 0xFF2B6CB0,
        backgroundArgb = 0xFFF3F4F8,
        surfaceArgb = 0xFFFFFFFF,
        elevatedSurfaceArgb = 0xFFEAECEF,
        textPrimaryArgb = 0xFF11131A,
        textSecondaryArgb = 0xFF5C6170,
        borderArgb = 0x1811131A
    )

    val NordNight = NexusThemeSpec(
        id = "nord_night",
        name = "Nord Night",
        isDark = true,
        primaryArgb = 0xFF88C0D0,
        secondaryArgb = 0xFF81A1C1,
        accentArgb = 0xFFA3BE8C,
        backgroundArgb = 0xFF0E1218,
        surfaceArgb = 0xFF1B222C,
        elevatedSurfaceArgb = 0xFF252E3B,
        textPrimaryArgb = 0xFFECEFF4,
        textSecondaryArgb = 0xFFB2BDCB,
        borderArgb = 0x22D8DEE9
    )

    val AmberDusk = NexusThemeSpec(
        id = "amber_dusk",
        name = "Amber Dusk",
        isDark = true,
        primaryArgb = 0xFFE6B17E,
        secondaryArgb = 0xFFD99A6C,
        accentArgb = 0xFFB8A3F2,
        backgroundArgb = 0xFF090706,
        surfaceArgb = 0xFF16110E,
        elevatedSurfaceArgb = 0xFF231B17,
        textPrimaryArgb = 0xFFF9F3EE,
        textSecondaryArgb = 0xFFB7A698,
        borderArgb = 0x1FFFDFC4
    )

    val SageShell = NexusThemeSpec(
        id = "sage_shell",
        name = "Sage Shell",
        isDark = true,
        primaryArgb = 0xFF8FC7A9,
        secondaryArgb = 0xFF7BA9C9,
        accentArgb = 0xFFC2D98F,
        backgroundArgb = 0xFF060908,
        surfaceArgb = 0xFF111815,
        elevatedSurfaceArgb = 0xFF1A2420,
        textPrimaryArgb = 0xFFF1F7F4,
        textSecondaryArgb = 0xFF9EB1A7,
        borderArgb = 0x1FD9F2E4
    )

    // Phase 7 Hyprland / end4-pC inspired AMOLED preset (Electric Purple · Neon Lavender · Cyan)
    val HyprlandEnd4 = NexusThemeSpec(
        id = "hyprland_end4",
        name = "Hyprland end4",
        isDark = true,
        primaryArgb = 0xFF9D7CF8,
        secondaryArgb = 0xFFC4A7FF,
        accentArgb = 0xFF62D8F5,
        backgroundArgb = 0xFF040407,
        surfaceArgb = 0xFF0D0E16,
        elevatedSurfaceArgb = 0xFF161826,
        textPrimaryArgb = 0xFFF4F3FA,
        textSecondaryArgb = 0xFF9FA3BA,
        borderArgb = 0x24C4A7FF
    )

    // Phase 7 TokyoNight / Wayland charcoal preset (Soft Blue · Cyan · Controlled Magenta)
    val CyberCharcoal = NexusThemeSpec(
        id = "cyber_charcoal",
        name = "Cyber Charcoal",
        isDark = true,
        primaryArgb = 0xFF7AA2F7,
        secondaryArgb = 0xFF7DCFFF,
        accentArgb = 0xFFBB9AF7,
        backgroundArgb = 0xFF08090E,
        surfaceArgb = 0xFF11131C,
        elevatedSurfaceArgb = 0xFF1A1E2D,
        textPrimaryArgb = 0xFFE9EEF8,
        textSecondaryArgb = 0xFF95A0BA,
        borderArgb = 0x227AA2F7
    )

    val all: List<NexusThemeSpec> = listOf(
        HyprlandEnd4,
        CyberCharcoal,
        AmoledBlack,
        DeepDark,
        MaterialDark,
        MaterialLight,
        NordNight,
        AmberDusk,
        SageShell
    )

    fun fromMode(
        mode: ThemeMode,
        customSpec: NexusThemeSpec?,
        extractedPalette: ExtractedPalette?
    ): NexusThemeSpec = when (mode) {
        ThemeMode.AMOLED_BLACK -> AmoledBlack
        ThemeMode.DEEP_DARK -> DeepDark
        ThemeMode.MATERIAL_DARK -> MaterialDark
        ThemeMode.MATERIAL_LIGHT -> MaterialLight
        ThemeMode.DYNAMIC_WALLPAPER -> if (extractedPalette != null) {
            fromExtractedPalette(extractedPalette, base = AmoledBlack)
        } else {
            AmoledBlack
        }
        ThemeMode.CUSTOM -> customSpec ?: AmoledBlack
    }

    fun fromExtractedPalette(
        palette: ExtractedPalette,
        base: NexusThemeSpec = AmoledBlack
    ): NexusThemeSpec = base.copy(
        id = "dynamic_${palette.name.lowercase().replace(' ', '_')}",
        name = palette.name,
        primaryArgb = palette.primaryAccentArgb,
        secondaryArgb = palette.secondaryAccentArgb,
        accentArgb = palette.primaryAccentArgb,
        backgroundArgb = palette.backgroundArgb,
        surfaceArgb = palette.surfaceArgb,
        elevatedSurfaceArgb = blendArgb(palette.surfaceArgb, 0xFFFFFFFF, 0.08f)
    )
}

object ThemeColorCodec {
    fun toHex(argb: Long, includeAlpha: Boolean = false): String {
        val masked = argb and 0xFFFFFFFFL
        return if (includeAlpha) {
            String.format("#%08X", masked)
        } else {
            String.format("#%06X", masked and 0xFFFFFFL)
        }
    }

    fun parseHex(raw: String): Long? {
        val cleaned = raw.trim().removePrefix("#")
        return when (cleaned.length) {
            6 -> cleaned.toLongOrNull(16)?.let { 0xFF000000L or it }
            8 -> cleaned.toLongOrNull(16)
            else -> null
        }
    }

    fun fromRgb(r: Int, g: Int, b: Int, a: Int = 255): Long {
        val ca = a.coerceIn(0, 255).toLong() shl 24
        val cr = r.coerceIn(0, 255).toLong() shl 16
        val cg = g.coerceIn(0, 255).toLong() shl 8
        val cb = b.coerceIn(0, 255).toLong()
        return ca or cr or cg or cb
    }

    fun redOf(argb: Long): Int = ((argb shr 16) and 0xFF).toInt()
    fun greenOf(argb: Long): Int = ((argb shr 8) and 0xFF).toInt()
    fun blueOf(argb: Long): Int = (argb and 0xFF).toInt()
    fun alphaOf(argb: Long): Int = ((argb shr 24) and 0xFF).toInt()

    fun hsvToArgb(hue: Float, sat: Float, value: Float, alpha: Int = 255): Long {
        val colorInt = android.graphics.Color.HSVToColor(
            alpha.coerceIn(0, 255),
            floatArrayOf(hue.coerceIn(0f, 360f), sat.coerceIn(0f, 1f), value.coerceIn(0f, 1f))
        )
        return colorInt.toLong() and 0xFFFFFFFFL
    }

    fun argbToHsv(argb: Long): FloatArray {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(argb.toInt(), hsv)
        return hsv
    }
}

private fun blendArgb(base: Long, overlay: Long, fraction: Float): Long {
    val t = fraction.coerceIn(0f, 1f)
    val r = (ThemeColorCodec.redOf(base) * (1 - t) + ThemeColorCodec.redOf(overlay) * t).roundToInt()
    val g = (ThemeColorCodec.greenOf(base) * (1 - t) + ThemeColorCodec.greenOf(overlay) * t).roundToInt()
    val b = (ThemeColorCodec.blueOf(base) * (1 - t) + ThemeColorCodec.blueOf(overlay) * t).roundToInt()
    return ThemeColorCodec.fromRgb(r, g, b)
}

val LocalNexusThemeSpec = staticCompositionLocalOf { ThemePresets.AmoledBlack }
