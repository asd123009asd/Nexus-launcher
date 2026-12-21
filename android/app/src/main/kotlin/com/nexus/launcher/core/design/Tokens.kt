package com.nexus.launcher.core.design

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object NexusTokens {
    val BackgroundAmoled = Color(0xFF050507)
    val Surface = Color(0xFF101116)
    val ElevatedSurface = Color(0xFF191B23)

    val TextPrimary = Color(0xFFF5F5FA)
    val TextSecondary = Color(0xFFA3A5B3)

    val DefaultPrimaryAccent = Color(0xFF82B8E0)
    val DefaultSecondaryAccent = Color(0xFF8E9BFF)

    val HairlineBorder = Color(0xFFF5F5FA).copy(alpha = 0.09f)
    val GlassSurface = Surface.copy(alpha = 0.72f)
    val GlassDock = Surface.copy(alpha = 0.78f)
    val ScrimBottom = BackgroundAmoled.copy(alpha = 0.68f)

    val HorizontalPadding = 18.dp
    val StatusCornerRadius = 20.dp
    val CardCornerRadius = 22.dp
    val DockCornerRadius = 28.dp
    val IconCornerRadius = 16.dp
    val DockIconSize = 48.dp
}
