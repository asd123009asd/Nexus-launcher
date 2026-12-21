package com.nexus.launcher.core.design

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val NexusTypography = buildNexusTypography()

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
        displayLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = weight(FontWeight.SemiBold),
            fontSize = (68f * s).sp,
            lineHeight = (72f * s).sp,
            letterSpacing = (-2.0f + ls).sp,
            fontFeatureSettings = "tnum"
        ),
        displayMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = weight(FontWeight.SemiBold),
            fontSize = (44f * s).sp,
            lineHeight = (48f * s).sp,
            letterSpacing = (-1.2f + ls).sp,
            fontFeatureSettings = "tnum"
        ),
        headlineMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = weight(FontWeight.SemiBold),
            fontSize = (28f * s).sp,
            lineHeight = (34f * s).sp,
            letterSpacing = (-0.5f + ls).sp,
            fontFeatureSettings = "tnum"
        ),
        titleLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = weight(FontWeight.SemiBold),
            fontSize = (20f * s).sp,
            lineHeight = (26f * s).sp,
            letterSpacing = (-0.3f + ls).sp
        ),
        titleMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = weight(FontWeight.SemiBold),
            fontSize = (15f * s).sp,
            lineHeight = (20f * s).sp,
            letterSpacing = ls.sp
        ),
        bodyLarge = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = weight(FontWeight.Normal),
            fontSize = (15f * s).sp,
            lineHeight = (22f * s).sp,
            letterSpacing = ls.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = FontFamily.SansSerif,
            fontWeight = weight(FontWeight.Normal),
            fontSize = (13f * s).sp,
            lineHeight = (19f * s).sp,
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
        labelMedium = TextStyle(
            fontFamily = FontFamily.Monospace,
            fontWeight = weight(FontWeight.Medium),
            fontSize = (11f * s).sp,
            lineHeight = (14f * s).sp,
            letterSpacing = ls.sp,
            fontFeatureSettings = "tnum"
        )
    )
}
