package com.nexus.launcher.feature.utilities

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.nexus.launcher.core.data.FloatingUtilitiesConfig
import com.nexus.launcher.core.data.MediaPlaybackState
import com.nexus.launcher.core.design.NexusTokens
import com.nexus.launcher.core.theme.LocalNexusThemeSpec
import com.nexus.launcher.feature.media.FloatingMiniPlayer

/**
 * In-launcher floating utility strip.
 * Deliberately avoids SYSTEM_ALERT_WINDOW so no intrusive overlay permission is required.
 */
@Composable
fun FloatingUtilitiesLayer(
    config: FloatingUtilitiesConfig,
    timeText: String,
    mediaState: MediaPlaybackState,
    unreadNotificationCount: Int,
    onOpenSearch: () -> Unit,
    onOpenControlCenter: () -> Unit,
    onOpenMonitor: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenMedia: () -> Unit,
    onOpenDesktop: () -> Unit,
    onMediaToggle: () -> Unit,
    onMediaNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalNexusThemeSpec.current
    val hasAnyBar = config.clockOverlayEnabled ||
        config.searchShortcutEnabled ||
        config.quickSettingsShortcutEnabled ||
        config.quickActionsEnabled

    if (!hasAnyBar && !(config.miniPlayerEnabled && mediaState.hasActiveSession)) return

    androidx.compose.foundation.layout.Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (config.miniPlayerEnabled && mediaState.hasActiveSession) {
            FloatingMiniPlayer(
                mediaState = mediaState,
                compact = config.compactMode,
                onOpenMediaCenter = onOpenMedia,
                onTogglePlayPause = onMediaToggle,
                onNext = onMediaNext
            )
        }

        if (hasAnyBar) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (config.clockOverlayEnabled) {
                    val clockBrush = remember(theme) { NexusTokens.cardSurfaceBrush(theme, 0.85f) }
                    val clockBorder = remember(theme) { NexusTokens.glassBorderBrush(theme, accentTint = true) }
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelLarge,
                        color = theme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(clockBrush)
                            .border(1.dp, clockBorder, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
                if (config.searchShortcutEnabled) {
                    UtilityChip(Icons.Rounded.Search, "Search", config.compactMode, false, onOpenSearch)
                }
                if (config.quickSettingsShortcutEnabled) {
                    UtilityChip(Icons.Rounded.Tune, "Controls", config.compactMode, false, onOpenControlCenter)
                }
                if (config.quickActionsEnabled) {
                    config.quickActionIds.forEach { actionId ->
                        when (actionId) {
                            "monitor" -> UtilityChip(Icons.Rounded.Memory, "Monitor", config.compactMode, false, onOpenMonitor)
                            "notifications" -> UtilityChip(
                                Icons.Rounded.Notifications,
                                if (unreadNotificationCount > 0) "Alerts ($unreadNotificationCount)" else "Alerts",
                                config.compactMode,
                                unreadNotificationCount > 0,
                                onOpenNotifications
                            )
                            "media" -> UtilityChip(Icons.Rounded.MusicNote, "Media", config.compactMode, mediaState.isPlaying, onOpenMedia)
                            "desktop" -> UtilityChip(Icons.Rounded.DesktopWindows, "Desktop", config.compactMode, false, onOpenDesktop)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UtilityChip(
    icon: ImageVector,
    label: String,
    compact: Boolean,
    highlight: Boolean,
    onClick: () -> Unit
) {
    val theme = LocalNexusThemeSpec.current
    val chipBrush = remember(theme) { NexusTokens.cardSurfaceBrush(theme, 0.85f) }
    val chipBorder = remember(theme, highlight) { NexusTokens.glassBorderBrush(theme, accentTint = highlight) }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(chipBrush)
            .border(1.dp, chipBorder, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = if (compact) 6.dp else 7.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = label, tint = theme.primary, modifier = Modifier.size(14.dp))
        if (!compact) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = theme.textPrimary)
        }
    }
}
