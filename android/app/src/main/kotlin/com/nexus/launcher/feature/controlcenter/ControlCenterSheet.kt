package com.nexus.launcher.feature.controlcenter

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PhoneAndroid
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexus.launcher.core.data.DesktopExperienceSettings
import com.nexus.launcher.core.data.DeviceStatus
import com.nexus.launcher.core.data.QuickTileId
import com.nexus.launcher.core.design.NexusCloseButton
import com.nexus.launcher.core.design.NexusSlider
import com.nexus.launcher.core.design.NexusTokens
import com.nexus.launcher.core.design.ResolvedAppearance
import com.nexus.launcher.core.motion.LocalNexusMotion
import com.nexus.launcher.core.motion.MotionEngine
import com.nexus.launcher.core.permissions.WriteSettingsPermissionState
import com.nexus.launcher.core.permissions.WriteSettingsPermissionUiState
import com.nexus.launcher.core.theme.LocalNexusThemeSpec
import com.nexus.launcher.core.theme.ThemeMode
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Top-anchored floating glass Control Center matching `demo-control-center.png`:
 * - Translucent panel (`30dp` radius) over dimmed scrim (`black/0.56`)
 * - 2x2 quick-toggle grid (`accent @ 0.18` bg + `accent @ 0.42` border when active)
 * - Grouped Brightness & Media Volume sliders (`NexusSlider`)
 * - Segmented Theme Mode selector (Amoled / Dark / Light)
 * - Compact Appearance sliders card (Radius / Blur / Opacity)
 * - 3-column Device footer strip (Model / RAM / OS) + expandable API telemetry
 */
@Composable
fun ControlCenterOverlay(
    visible: Boolean,
    status: DeviceStatus,
    writeSettingsState: WriteSettingsPermissionUiState = WriteSettingsPermissionUiState(),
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
    onSelectThemeMode: (ThemeMode) -> Unit = {},
    activeThemeMode: ThemeMode = ThemeMode.AMOLED_BLACK,
    appearance: ResolvedAppearance = ResolvedAppearance(),
    onUpdateAppearance: (ResolvedAppearance) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val motion = LocalNexusMotion.current
    val theme = LocalNexusThemeSpec.current
    val borderColor = NexusTokens.borderColor(theme)
    val innerFill = NexusTokens.innerCardFill(theme)

    AnimatedVisibility(
        visible = visible,
        enter = MotionEngine.panelEnter(motion.config, motion.systemScale),
        exit = MotionEngine.panelExit(motion.config, motion.systemScale),
        modifier = modifier
    ) {
        var customizingTiles by remember { mutableStateOf(false) }
        val scrollState = rememberScrollState()
        val orderedTiles = desktopSettings.quickTileOrder
        val visibleTiles = orderedTiles.filterNot { it in desktopSettings.hiddenQuickTiles }
        val panelShape = RoundedCornerShape(NexusTokens.PanelCornerRadius)
        val panelBrush = remember(theme) { NexusTokens.panelSurfaceBrush(theme, 0.91f) }
        val panelBorderBrush = remember(theme) { NexusTokens.glassBorderBrush(theme, accentTint = true) }
        val cardBorderBrush = remember(theme) { NexusTokens.glassBorderBrush(theme, accentTint = false) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(NexusTokens.scrimColor(theme))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose
                ),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .padding(horizontal = NexusTokens.PanelOuterPadding, vertical = 10.dp)
                    .heightIn(max = 760.dp)
                    .clip(panelShape)
                    .background(panelBrush)
                    .border(1.dp, panelBorderBrush, panelShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = false
                    ) {}
                    .verticalScroll(scrollState)
                    .padding(NexusTokens.PanelInnerPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Control Center",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = MaterialTheme.typography.titleLarge.fontSize),
                            color = theme.textPrimary
                        )
                        Text(
                            text = "Quick settings · Appearance · Device",
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.textSecondary
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { customizingTiles = !customizingTiles }, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = "Customize tiles",
                                tint = if (customizingTiles) theme.primary else theme.textSecondary,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        IconButton(onClick = onToggleExpanded, modifier = Modifier.size(32.dp)) {
                            Icon(
                                imageVector = if (desktopSettings.controlCenterExpanded) {
                                    Icons.Rounded.ExpandLess
                                } else {
                                    Icons.Rounded.ExpandMore
                                },
                                contentDescription = "Expand or collapse dashboard",
                                tint = theme.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        NexusCloseButton(onClick = onClose, contentDescription = "Close control center")
                    }
                }

                // Quick Settings 2-column Grid
                if (customizingTiles) {
                    Text(
                        text = "Reorder or hide Quick Settings tiles",
                        style = MaterialTheme.typography.labelMedium,
                        color = theme.primary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        orderedTiles.forEachIndexed { idx, tile ->
                            val isHidden = tile in desktopSettings.hiddenQuickTiles
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(innerFill)
                                    .border(1.dp, borderColor, RoundedCornerShape(14.dp))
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
                                        tint = if (isHidden) theme.textSecondary else theme.primary,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = tile.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isHidden) theme.textSecondary else theme.textPrimary
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = { onMoveTile(tile, -1) },
                                        enabled = idx > 0,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Move earlier", tint = theme.textPrimary, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(
                                        onClick = { onMoveTile(tile, 1) },
                                        enabled = idx < orderedTiles.lastIndex,
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Move later", tint = theme.textPrimary, modifier = Modifier.size(16.dp))
                                    }
                                    IconButton(onClick = { onToggleTileVisibility(tile) }, modifier = Modifier.size(32.dp)) {
                                        Icon(
                                            imageVector = if (isHidden) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                            contentDescription = if (isHidden) "Show tile" else "Hide tile",
                                            tint = if (isHidden) theme.textSecondary else theme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        visibleTiles.chunked(2).forEach { rowTiles ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                }

                // Grouped Brightness & Volume Sliders Card (matching demo-control-center.png)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(innerFill)
                        .border(1.dp, cardBorderBrush, RoundedCornerShape(18.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val canWriteSystem = writeSettingsState.isGranted || status.canWriteSystemSettings
                    val displayedBrightness = when {
                        canWriteSystem && desktopSettings.windowBrightness < 0f ->
                            status.systemBrightnessNormalized ?: 0.7f
                        desktopSettings.windowBrightness >= 0f ->
                            desktopSettings.windowBrightness
                        else -> status.systemBrightnessNormalized ?: 0.7f
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Brightness6, contentDescription = null, tint = theme.textSecondary, modifier = Modifier.size(15.dp))
                            Text(
                                text = if (canWriteSystem) "Brightness" else "Launcher brightness",
                                style = MaterialTheme.typography.labelLarge,
                                color = theme.textPrimary
                            )
                        }
                        if (!canWriteSystem) {
                            val chipLabel = when (writeSettingsState.state) {
                                WriteSettingsPermissionState.REQUESTING -> "Opening…"
                                WriteSettingsPermissionState.UNAVAILABLE -> "Retry access"
                                else -> "System access"
                            }
                            Text(
                                text = chipLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = theme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(NexusTokens.ChipCornerRadius))
                                    .background(NexusTokens.activeTileFill(theme))
                                    .border(1.dp, NexusTokens.activeTileBorder(theme), RoundedCornerShape(NexusTokens.ChipCornerRadius))
                                    .clickable(onClick = onOpenWriteSettings)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        } else {
                            Text(
                                text = "${(displayedBrightness * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = theme.textSecondary
                            )
                        }
                    }
                    NexusSlider(
                        value = displayedBrightness,
                        onValueChange = onBrightnessChange,
                        valueRange = 0.08f..1f,
                        contentDescriptionLabel = "Brightness"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = theme.textSecondary, modifier = Modifier.size(15.dp))
                            Text(
                                text = "Volume",
                                style = MaterialTheme.typography.labelLarge,
                                color = theme.textPrimary
                            )
                        }
                        Text(
                            text = "${((status.mediaVolume.toFloat() / status.mediaMaxVolume.coerceAtLeast(1)) * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = theme.textSecondary
                        )
                    }
                    NexusSlider(
                        value = status.mediaVolume.toFloat(),
                        onValueChange = { onVolumeChange(it.roundToInt()) },
                        valueRange = 0f..status.mediaMaxVolume.coerceAtLeast(1).toFloat(),
                        contentDescriptionLabel = "Media volume"
                    )
                }

                // Segmented Theme Mode Selector (Amoled / Dark / Light) matching demo
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = theme.textSecondary, modifier = Modifier.size(13.dp))
                        Text(
                            text = "Theme Mode",
                            style = MaterialTheme.typography.labelMedium,
                            color = theme.textSecondary
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(innerFill)
                            .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        val quickModes = listOf(
                            ThemeMode.AMOLED_BLACK to "Amoled",
                            ThemeMode.DEEP_DARK to "Dark",
                            ThemeMode.MATERIAL_LIGHT to "Light"
                        )
                        quickModes.forEach { (mode, label) ->
                            val selected = activeThemeMode == mode ||
                                (mode == ThemeMode.DEEP_DARK && activeThemeMode == ThemeMode.MATERIAL_DARK)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (selected) theme.primary else theme.surface.copy(alpha = 0f))
                                    .clickable { onSelectThemeMode(mode) }
                                    .padding(vertical = 7.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                    ),
                                    color = if (selected) NexusTokens.onAccent(theme) else theme.textSecondary
                                )
                            }
                        }
                    }
                }

                // Compact Appearance Card matching demo sliders
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(innerFill)
                        .border(1.dp, cardBorderBrush, RoundedCornerShape(18.dp))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Appearance",
                        style = MaterialTheme.typography.labelMedium,
                        color = theme.textSecondary
                    )
                    CompactAppearanceSlider(
                        label = "Corner Radius",
                        value = appearance.cornerRadiusDp.toFloat(),
                        range = 10f..28f,
                        onChange = { onUpdateAppearance(appearance.copy(cornerRadiusDp = it.roundToInt(), borderRadiusDp = it.roundToInt())) }
                    )
                    CompactAppearanceSlider(
                        label = "Blur",
                        value = appearance.blurIntensityDp.toFloat(),
                        range = 0f..32f,
                        onChange = { onUpdateAppearance(appearance.copy(blurIntensityDp = it.roundToInt())) }
                    )
                    CompactAppearanceSlider(
                        label = "Opacity",
                        value = appearance.surfaceOpacity,
                        range = 0.42f..0.96f,
                        onChange = { onUpdateAppearance(appearance.copy(surfaceOpacity = it)) }
                    )
                }

                // Expandable System Dashboard (measured Android API readings only)
                AnimatedVisibility(visible = desktopSettings.controlCenterExpanded) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(innerFill)
                            .border(1.dp, cardBorderBrush, RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "System Dashboard",
                                style = MaterialTheme.typography.titleMedium,
                                color = theme.textPrimary
                            )
                            Text(
                                text = "Measured APIs",
                                style = MaterialTheme.typography.labelSmall,
                                color = theme.primary
                            )
                        }

                        val ramText = if (status.availableRamMb != null && status.totalRamMb != null) {
                            String.format(Locale.US, "%.1f / %.1f GB free", status.availableRamMb / 1024f, status.totalRamMb / 1024f)
                        } else "Unavailable"
                        val storageText = if (status.availableStorageGb != null && status.totalStorageGb != null) {
                            String.format(Locale.US, "%.1f / %.0f GB free", status.availableStorageGb, status.totalStorageGb)
                        } else "Unavailable"
                        val tempText = status.batteryTempCelsius?.let { String.format(Locale.US, "%.1f °C", it) } ?: "Unavailable"

                        DashboardRow("Battery", "${status.batteryPercent}% · ${if (status.isCharging) "Charging" else "Discharging"}")
                        DashboardRow("Battery temp", tempText)
                        DashboardRow("Memory (RAM)", ramText)
                        DashboardRow("Internal storage", storageText)
                        DashboardRow("Device", status.deviceModel)
                        DashboardRow("Android", "Android ${status.androidVersion}")
                        DashboardRow("CPU ABI", status.cpuAbi)

                        Text(
                            text = "Real-time CPU frequency and GPU telemetry are not exposed by unprivileged Android APIs.",
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.textSecondary
                        )
                    }
                }

                // 3-column Device footer strip matching demo-control-center.png
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DeviceFooterCell(
                        icon = Icons.Rounded.PhoneAndroid,
                        label = "Model",
                        value = status.deviceModel,
                        modifier = Modifier.weight(1f)
                    )
                    DeviceFooterCell(
                        icon = Icons.Rounded.Memory,
                        label = "RAM",
                        value = status.totalRamMb?.let { String.format(Locale.US, "%.0f GB", it / 1024f) } ?: "N/A",
                        modifier = Modifier.weight(1f)
                    )
                    DeviceFooterCell(
                        icon = Icons.Rounded.Settings,
                        label = "OS",
                        value = "Android ${status.androidVersion}",
                        modifier = Modifier.weight(1f)
                    )
                }

                // Bottom action row (Walls · NEXUS · System)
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
private fun CompactAppearanceSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    val theme = LocalNexusThemeSpec.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = theme.textSecondary,
            modifier = Modifier.weight(0.95f)
        )
        NexusSlider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            contentDescriptionLabel = label,
            modifier = Modifier.weight(1.25f)
        )
    }
}

@Composable
private fun DeviceFooterCell(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val theme = LocalNexusThemeSpec.current
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = theme.textSecondary, modifier = Modifier.size(11.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = theme.textSecondary)
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = theme.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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
    val theme = LocalNexusThemeSpec.current
    val active = when (tile) {
        QuickTileId.WIFI -> status.wifiConnected
        QuickTileId.BLUETOOTH -> status.bluetoothEnabled == true
        QuickTileId.AIRPLANE -> status.airplaneModeOn
        QuickTileId.DARK_MODE -> darkThemeEnabled
        QuickTileId.ROTATION -> status.autoRotateOn
        QuickTileId.BATTERY -> status.isCharging
    }
    val titleText = if (tile == QuickTileId.BATTERY) "${status.batteryPercent}%" else tile.label
    val subtitle = when (tile) {
        QuickTileId.WIFI -> if (status.wifiConnected) "Connected" else "Open Panel"
        QuickTileId.BLUETOOTH -> when (status.bluetoothEnabled) {
            true -> "Ready"
            false -> "Off"
            null -> "Settings"
        }
        QuickTileId.AIRPLANE -> if (status.airplaneModeOn) "On" else "Off"
        QuickTileId.DARK_MODE -> if (darkThemeEnabled) "Dark active" else "Light active"
        QuickTileId.ROTATION -> if (status.autoRotateOn) "Auto" else "Locked"
        QuickTileId.BATTERY -> if (status.isCharging) "Charging" else "Battery"
    }

    val motion = LocalNexusMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = MotionEngine.tileScaleSpec(motion.config, motion.systemScale),
        label = "quickTileScale"
    )
    val durMs = (MotionEngine.effectiveDurationMs(motion.config, motion.systemScale) * 0.65f)
        .toInt()
        .coerceIn(0, 180)
    val iconTint by animateColorAsState(
        targetValue = if (active) theme.primary else theme.textSecondary,
        animationSpec = tween(durMs, easing = MotionEngine.HyprlandEasing),
        label = "quickTileTint"
    )
    val shape = RoundedCornerShape(NexusTokens.TileCornerRadius)
    val activeBrush = remember(theme) { NexusTokens.activeTileBrush(theme) }
    val activeBorderBrush = remember(theme) { NexusTokens.glassBorderBrush(theme, accentTint = true) }

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .then(
                if (active) Modifier.background(activeBrush)
                else Modifier.background(NexusTokens.innerCardFill(theme))
            )
            .then(
                if (active) Modifier.border(1.dp, activeBorderBrush, shape)
                else Modifier.border(1.dp, NexusTokens.borderColor(theme), shape)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 11.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = tileIcon(tile, status),
            contentDescription = tile.label,
            tint = iconTint,
            modifier = Modifier.size(18.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = titleText,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = theme.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) theme.primary else theme.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DashboardRow(label: String, value: String) {
    val theme = LocalNexusThemeSpec.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = theme.textSecondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
            color = theme.textPrimary,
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
    val theme = LocalNexusThemeSpec.current
    val shape = RoundedCornerShape(14.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(NexusTokens.innerCardFill(theme))
            .border(1.dp, NexusTokens.borderColor(theme), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = theme.primary, modifier = Modifier.size(15.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = theme.textPrimary,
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
