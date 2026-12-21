package com.nexus.launcher.feature.controlcenter

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexus.launcher.core.data.DesktopExperienceSettings
import com.nexus.launcher.core.data.DeviceStatus
import com.nexus.launcher.core.data.QuickTileId
import com.nexus.launcher.core.design.NexusTokens
import com.nexus.launcher.core.motion.LocalNexusMotion
import com.nexus.launcher.core.motion.MotionEngine
import com.nexus.launcher.core.theme.LocalNexusThemeSpec
import java.util.Locale

@Composable
fun ControlCenterOverlay(
    visible: Boolean,
    status: DeviceStatus,
    desktopSettings: DesktopExperienceSettings,
    onClose: () -> Unit,
    onToggleExpanded: () -> Unit,
    onToggleDarkTheme: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onVolumeChange: (Int) -> Unit,
    onMoveTile: (QuickTileId, Int) -> Unit,
    onToggleTileVisibility: (QuickTileId) -> Unit,
    onOpenTileAction: (QuickTileId) -> Unit,
    onOpenWriteSettings: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onOpenWallpapers: () -> Unit,
    onOpenSettingsCenter: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val motion = LocalNexusMotion.current
    val theme = LocalNexusThemeSpec.current
    AnimatedVisibility(
        visible = visible,
        enter = MotionEngine.overlayEnter(motion.config, motion.systemScale),
        exit = MotionEngine.overlayExit(motion.config, motion.systemScale),
        modifier = modifier
    ) {
        var customizingTiles by remember { mutableStateOf(false) }
        val scrollState = rememberScrollState()
        val orderedTiles = desktopSettings.quickTileOrder
        val visibleTiles = orderedTiles.filterNot { it in desktopSettings.hiddenQuickTiles }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(theme.background.copy(alpha = 0.88f))
                .clickable(onClick = onClose)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .clip(RoundedCornerShape(28.dp))
                    .background(theme.surface.copy(alpha = 0.94f))
                    .border(1.dp, theme.border, RoundedCornerShape(28.dp))
                    .clickable(enabled = false) {}
                    .verticalScroll(scrollState)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Control Center",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "end4-pC · Live Android telemetry",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { customizingTiles = !customizingTiles }) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Customize tiles",
                                tint = if (customizingTiles) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onToggleExpanded) {
                            Icon(
                                imageVector = if (desktopSettings.controlCenterExpanded) {
                                    Icons.Rounded.ExpandLess
                                } else {
                                    Icons.Rounded.ExpandMore
                                },
                                contentDescription = "Expand or collapse dashboard",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = onClose) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close control center",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Quick Settings Grid (2 columns)
                if (customizingTiles) {
                    Text(
                        text = "Reorder or hide Quick Settings tiles",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        orderedTiles.forEachIndexed { idx, tile ->
                            val isHidden = tile in desktopSettings.hiddenQuickTiles
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(NexusTokens.ElevatedSurface)
                                    .border(1.dp, NexusTokens.HairlineBorder, RoundedCornerShape(14.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = tileIcon(tile, status),
                                        contentDescription = null,
                                        tint = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = tile.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = { onMoveTile(tile, -1) },
                                        enabled = idx > 0
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Move earlier", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { onMoveTile(tile, 1) },
                                        enabled = idx < orderedTiles.lastIndex
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Move later", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = { onToggleTileVisibility(tile) }) {
                                        Icon(
                                            imageVector = if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = if (isHidden) "Show tile" else "Hide tile",
                                            tint = if (isHidden) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    visibleTiles.chunked(2).forEach { rowTiles ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            rowTiles.forEach { tile ->
                                QuickTileCard(
                                    tile = tile,
                                    status = status,
                                    darkThemeEnabled = desktopSettings.darkThemeEnabled,
                                    onClick = {
                                        if (tile == QuickTileId.DARK_MODE) onToggleDarkTheme()
                                        else onOpenTileAction(tile)
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (rowTiles.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Sliders (Brightness + Media Volume)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(NexusTokens.ElevatedSurface.copy(alpha = 0.85f))
                        .border(1.dp, NexusTokens.HairlineBorder, RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val displayedBrightness = if (desktopSettings.windowBrightness < 0f) 0.7f else desktopSettings.windowBrightness
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Brightness6, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                text = if (status.canWriteSystemSettings) "System brightness" else "Launcher brightness",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        if (!status.canWriteSystemSettings) {
                            Text(
                                text = "System access",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.clickable(onClick = onOpenWriteSettings)
                            )
                        } else {
                            Text(
                                text = "${(displayedBrightness * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Slider(
                        value = displayedBrightness,
                        onValueChange = onBrightnessChange,
                        valueRange = 0.08f..1f
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Media volume",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "${status.mediaVolume}/${status.mediaMaxVolume}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Slider(
                        value = status.mediaVolume.toFloat(),
                        onValueChange = { onVolumeChange(it.toInt()) },
                        valueRange = 0f..status.mediaMaxVolume.toFloat()
                    )
                }

                // Expandable System Dashboard (measured Android API readings only)
                AnimatedVisibility(visible = desktopSettings.controlCenterExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(NexusTokens.ElevatedSurface.copy(alpha = 0.72f))
                            .border(1.dp, NexusTokens.HairlineBorder, RoundedCornerShape(20.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "System Dashboard",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Measured APIs",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        val ramText = if (status.availableRamMb != null && status.totalRamMb != null) {
                            String.format(
                                Locale.US,
                                "%.1f / %.1f GB free",
                                status.availableRamMb / 1024f,
                                status.totalRamMb / 1024f
                            )
                        } else {
                            "Unavailable"
                        }

                        val storageText = if (status.availableStorageGb != null && status.totalStorageGb != null) {
                            String.format(
                                Locale.US,
                                "%.1f / %.0f GB free",
                                status.availableStorageGb,
                                status.totalStorageGb
                            )
                        } else {
                            "Unavailable"
                        }

                        val tempText = status.batteryTempCelsius?.let {
                            String.format(Locale.US, "%.1f °C", it)
                        } ?: "Unavailable"

                        DashboardRow("Battery", "${status.batteryPercent}% · ${if (status.isCharging) "Charging" else "Discharging"}")
                        DashboardRow("Battery temp", tempText)
                        DashboardRow("Memory (RAM)", ramText)
                        DashboardRow("Internal storage", storageText)
                        DashboardRow("Device", status.deviceModel)
                        DashboardRow("Android", "Android ${status.androidVersion}")
                        DashboardRow("CPU ABI", status.cpuAbi)

                        Text(
                            text = "Real-time CPU frequency and GPU telemetry are not exposed by unprivileged Android APIs.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Bottom action row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActionPillButton(
                        icon = Icons.Rounded.Wallpaper,
                        label = "Walls",
                        onClick = onOpenWallpapers,
                        modifier = Modifier.weight(1f)
                    )
                    ActionPillButton(
                        icon = Icons.Rounded.Tune,
                        label = "NEXUS",
                        onClick = onOpenSettingsCenter,
                        modifier = Modifier.weight(1f)
                    )
                    ActionPillButton(
                        icon = Icons.Rounded.Settings,
                        label = "System",
                        onClick = onOpenSystemSettings,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickTileCard(
    tile: QuickTileId,
    status: DeviceStatus,
    darkThemeEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = when (tile) {
        QuickTileId.WIFI -> status.wifiConnected
        QuickTileId.BLUETOOTH -> status.bluetoothEnabled == true
        QuickTileId.AIRPLANE -> status.airplaneModeOn
        QuickTileId.DARK_MODE -> darkThemeEnabled
        QuickTileId.ROTATION -> status.autoRotateOn
        QuickTileId.BATTERY -> status.isCharging
    }
    val subtitle = when (tile) {
        QuickTileId.WIFI -> if (status.wifiConnected) "Connected · Panel" else "Open Panel"
        QuickTileId.BLUETOOTH -> when (status.bluetoothEnabled) {
            true -> "On · Settings"
            false -> "Off · Settings"
            null -> "Open Settings"
        }
        QuickTileId.AIRPLANE -> if (status.airplaneModeOn) "On · Settings" else "Off · Settings"
        QuickTileId.DARK_MODE -> if (darkThemeEnabled) "Dark active" else "Light active"
        QuickTileId.ROTATION -> if (status.autoRotateOn) "Auto · Settings" else "Locked · Settings"
        QuickTileId.BATTERY -> "${status.batteryPercent}%" + if (status.isCharging) " · Charging" else ""
    }

    val shape = RoundedCornerShape(18.dp)
    val bg = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else NexusTokens.ElevatedSurface
    val borderColor = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f) else NexusTokens.HairlineBorder

    Row(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = tileIcon(tile, status),
            contentDescription = tile.label,
            tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = tile.label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DashboardRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ActionPillButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(NexusTokens.ElevatedSurface)
            .border(1.dp, NexusTokens.HairlineBorder, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun tileIcon(tile: QuickTileId, status: DeviceStatus): ImageVector = when (tile) {
    QuickTileId.WIFI -> Icons.Rounded.Wifi
    QuickTileId.BLUETOOTH -> Icons.Rounded.Bluetooth
    QuickTileId.AIRPLANE -> Icons.Rounded.AirplanemodeActive
    QuickTileId.DARK_MODE -> Icons.Rounded.DarkMode
    QuickTileId.ROTATION -> Icons.Rounded.ScreenRotation
    QuickTileId.BATTERY -> if (status.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryFull
}
