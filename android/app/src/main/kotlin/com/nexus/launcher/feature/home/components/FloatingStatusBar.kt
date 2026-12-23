package com.nexus.launcher.feature.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nexus.launcher.core.data.DeviceStatus
import com.nexus.launcher.core.design.LocalNexusAppearance
import com.nexus.launcher.core.design.NexusTokens
import com.nexus.launcher.core.theme.LocalNexusThemeSpec

/**
 * Dual floating translucent glass status islands matching the original demo (`PhoneLauncher.tsx`):
 * - Left island: `time · date · bell unreadCount` (opens Notification Center)
 * - Right island: `[temp] · wifi · battery%` (opens Control Center)
 */
@Composable
fun FloatingStatusBar(
    timeLabel: String,
    dateLabel: String,
    status: DeviceStatus,
    unreadNotificationCount: Int = 0,
    weatherTempC: Int? = null,
    isDefaultHome: Boolean = true,
    onOpenNotifications: () -> Unit = {},
    onOpenControlCenter: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val theme = LocalNexusThemeSpec.current
    val appearance = LocalNexusAppearance.current
    val islandShape = RoundedCornerShape(NexusTokens.StatusCornerRadius)
    val glassBgBrush = remember(theme, appearance.surfaceOpacity) {
        NexusTokens.dockSurfaceBrush(theme, appearance.surfaceOpacity)
    }
    val leftBorderBrush = remember(theme, unreadNotificationCount > 0) {
        NexusTokens.glassBorderBrush(theme, accentTint = unreadNotificationCount > 0)
    }
    val rightBorderBrush = remember(theme) {
        NexusTokens.glassBorderBrush(theme, accentTint = false)
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left island → Notifications
        Row(
            modifier = Modifier
                .clip(islandShape)
                .background(glassBgBrush)
                .border(1.dp, leftBorderBrush, islandShape)
                .semantics { contentDescription = "Open notification center" }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onOpenNotifications
                )
                .padding(horizontal = 12.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = timeLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
                color = theme.textPrimary
            )
            Text(
                text = "·",
                style = MaterialTheme.typography.labelMedium,
                color = theme.textSecondary
            )
            Text(
                text = dateLabel,
                style = MaterialTheme.typography.labelMedium,
                color = theme.textSecondary
            )
            if (unreadNotificationCount > 0 || isDefaultHome) {
                Text(
                    text = "·",
                    style = MaterialTheme.typography.labelMedium,
                    color = theme.textSecondary
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = null,
                        tint = if (unreadNotificationCount > 0) theme.primary else theme.textSecondary,
                        modifier = Modifier.size(12.dp)
                    )
                    if (unreadNotificationCount > 0) {
                        Text(
                            text = unreadNotificationCount.toString(),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                            color = theme.textPrimary
                        )
                    }
                }
            }
        }

        // Right island → Control Center
        Row(
            modifier = Modifier
                .clip(islandShape)
                .background(glassBgBrush)
                .border(1.dp, rightBorderBrush, islandShape)
                .semantics { contentDescription = "Open control center" }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onOpenControlCenter
                )
                .padding(horizontal = 12.dp, vertical = 7.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (weatherTempC != null) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = null,
                        tint = theme.textSecondary,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "${weatherTempC}°",
                        style = MaterialTheme.typography.labelMedium,
                        color = theme.textSecondary
                    )
                }
            }
            if (status.wifiConnected) {
                Icon(
                    imageVector = Icons.Rounded.Wifi,
                    contentDescription = "Wi-Fi connected",
                    tint = theme.textSecondary,
                    modifier = Modifier.size(13.dp)
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = if (status.isCharging) {
                        Icons.Rounded.BatteryChargingFull
                    } else {
                        Icons.Rounded.BatteryFull
                    },
                    contentDescription = if (status.isCharging) "Charging" else "Battery level",
                    tint = theme.primary,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = "${status.batteryPercent}%",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                    color = theme.textPrimary
                )
            }
        }
    }
}
