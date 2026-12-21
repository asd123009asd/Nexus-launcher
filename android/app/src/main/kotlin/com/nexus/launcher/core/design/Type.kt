package com.nexus.launcher.core.design

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val NexusTypography = buildNexusTypography()

/** Explicit monospace helper reserved for tabular numeric badges, hex codes, and `/` search cues. */
val NexusMonoStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontWeight = FontWeight.Medium,
    fontSize = 11.sp,
    lineHeight = 14.sp,
    fontFeatureSettings = "tnum"
)

fun buildNexusTypography(
    fontScale: Float = 1.0f,
    weightBias: Int = 0, // -1 lighter, 0 default, +1 bolder
    letterSpacingDelta: Float = 0f
): Typography {
    val s = fontScale.coerceIn(0.85f, 1.25f)
    val ls = letterSpacingDelta.coerceIn(-0.4f, 1.2f)

    fun weight(base: FontWeight): FontWeight {
        val levels = listOf(FontWeight.Light, FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold)
        val idx = levels.indexOf(base).takeIf { it >= 0 } ?: 1
        return levels[(idx + weightBias).coerceIn(0, levels.lastIndex)]
    }

    return Typography(
        // Demo hero clock: 3.85rem (~61.6sp), SemiBold, line-height 1.0, tight tracking
        displayLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = weight(FontWeight.SemiBold),
            fontSize = (62f * s).sp,
            lineHeight = (62f * s).sp,
            letterSpacing = (-2.4f + ls).sp,
            fontFeatureSettings = "tnum"
        ),
        displayMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = weight(FontWeight.SemiBold),
            fontSize = (42f * s).sp,
            lineHeight = (44f * s).sp,
            letterSpacing = (-1.4f + ls).sp,
            fontFeatureSettings = "tnum"
        ),
        headlineMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = weight(FontWeight.SemiBold),
            fontSize = (28f * s).sp,
            lineHeight = (30f * s).sp,
            letterSpacing = (-0.6f + ls).sp,
            fontFeatureSettings = "tnum"
        ),
        titleLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = weight(FontWeight.SemiBold),
            fontSize = (18f * s).sp,
            lineHeight = (24f * s).sp,
            letterSpacing = (-0.25f + ls).sp
        ),
        titleMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = weight(FontWeight.SemiBold),
            fontSize = (14f * s).sp,
            lineHeight = (19f * s).sp,
            letterSpacing = (-0.1f + ls).sp
        ),
        bodyLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = weight(FontWeight.Normal),
            fontSize = (14f * s).sp,
            lineHeight = (20f * s).sp,
            letterSpacing = ls.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = weight(FontWeight.Normal),
            fontSize = (13f * s).sp,
            lineHeight = (18f * s).sp,
            letterSpacing = ls.sp
        ),
        labelLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = weight(FontWeight.Medium),
            fontSize = (12f * s).sp,
            lineHeight = (16f * s).sp,
            letterSpacing = ls.sp,
            fontFeatureSettings = "tnum"
        ),
        // SansSerif with tabular numerals to match Plus Jakarta Sans demo labels
        labelMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = weight(FontWeight.Normal),
            fontSize = (11f * s).sp,
            lineHeight = (14f * s).sp,
            letterSpacing = ls.sp,
            fontFeatureSettings = "tnum"
        ),
        labelSmall = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = weight(FontWeight.Medium),
            fontSize = (10f * s).sp,
            lineHeight = (13f * s).sp,
            letterSpacing = (0.1f + ls).sp,
            fontFeatureSettings = "tnum"
        )
    )
}
