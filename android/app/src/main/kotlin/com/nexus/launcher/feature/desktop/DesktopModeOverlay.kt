package com.nexus.launcher.feature.desktop

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.nexus.launcher.core.data.DesktopModeState
import com.nexus.launcher.core.design.NexusCloseButton
import com.nexus.launcher.core.design.NexusPrimaryButton
import com.nexus.launcher.core.design.NexusSecondaryButton
import com.nexus.launcher.core.design.NexusTokens
import com.nexus.launcher.core.motion.LocalNexusMotion
import com.nexus.launcher.core.motion.MotionEngine
import com.nexus.launcher.core.theme.LocalNexusThemeSpec
import com.nexus.launcher.feature.settings.SettingsSectionCard
import com.nexus.launcher.feature.settings.SettingsToggleRow

@Composable
fun DesktopModeOverlay(
    visible: Boolean,
    desktopState: DesktopModeState,
    autoLaunch: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleAutoLaunch: (Boolean) -> Unit,
    onRefreshDisplays: () -> Unit,
    onLaunchOnDisplay: (Int) -> Unit,
    onStopPresentation: () -> Unit,
    onClose: () -> Unit,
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(NexusTokens.drawerBackground(theme, 0.97f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Desktop Mode", style = MaterialTheme.typography.titleLarge, color = theme.textPrimary)
                        Text(
                            "External display Presentation shell",
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.textSecondary
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onRefreshDisplays, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Scan displays", tint = theme.primary, modifier = Modifier.size(18.dp))
                        }
                        NexusCloseButton(onClick = onClose, contentDescription = "Close desktop mode")
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SettingsSectionCard(
                        title = "Shell Configuration",
                        subtitle = desktopState.statusMessage
                    ) {
                        SettingsToggleRow(
                            label = "Enable Desktop Mode detection",
                            description = "Listen for HDMI/USB-C or wireless secondary displays via DisplayManager",
                            checked = desktopState.isEnabledByUser,
                            onCheckedChange = onToggleEnabled
                        )
                        SettingsToggleRow(
                            label = "Auto-open on display connect",
                            description = "Launch the desktop shell automatically when a supported monitor connects",
                            checked = autoLaunch,
                            onCheckedChange = onToggleAutoLaunch
                        )
                        if (desktopState.isPresentationShowing) {
                            NexusSecondaryButton(
                                text = "Stop Active Desktop Shell",
                                onClick = onStopPresentation,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    if (desktopState.connectedDisplays.isEmpty()) {
                        SettingsSectionCard(
                            title = "No external display detected",
                            subtitle = "Compatibility note"
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Top) {
                                Icon(Icons.Rounded.DesktopWindows, contentDescription = null, tint = theme.textSecondary, modifier = Modifier.size(22.dp))
                                Text(
                                    "Connect a compatible HDMI/USB-C or wireless display to launch the independent NEXUS Presentation launcher. Devices without external display output can still preview NEXUS in landscape.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = theme.textSecondary
                                )
                            }
                        }
                    } else {
                        desktopState.connectedDisplays.forEach { display ->
                            val isActive = desktopState.activePresentationDisplayId == display.displayId
                            SettingsSectionCard(
                                title = display.name,
                                subtitle = "${display.widthPx} × ${display.heightPx} · ${display.refreshRateHz.toInt()} Hz · ID ${display.displayId}"
                            ) {
                                Text(
                                    if (display.isPresentationSupported) "Presentation API supported" else "Presentation API unavailable on this display",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (display.isPresentationSupported) theme.primary else theme.textSecondary
                                )
                                if (display.isPresentationSupported) {
                                    if (isActive) {
                                        NexusSecondaryButton(
                                            text = "Close Shell on This Display",
                                            onClick = onStopPresentation,
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    } else {
                                        NexusPrimaryButton(
                                            text = "Launch Desktop Shell",
                                            onClick = { onLaunchOnDisplay(display.displayId) },
                                            modifier = Modifier.fillMaxWidth()
                                        )
                                    }
                                }
                            }
                        }
                    }

                    SettingsSectionCard(
                        title = "Input & Android API Boundaries",
                        subtitle = "Public APIs only — no root or hidden window hacks"
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Keyboard, contentDescription = null, tint = theme.primary, modifier = Modifier.size(18.dp))
                            Text("Keyboard: Arrow keys move focus, Enter launches, Esc closes shell.", style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Mouse, contentDescription = null, tint = theme.primary, modifier = Modifier.size(18.dp))
                            Text("Mouse: Point & click any app tile or scroll vertically.", style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(NexusTokens.innerCardFill(theme))
                                .border(1.dp, NexusTokens.borderColor(theme), RoundedCornerShape(12.dp))
                                .padding(10.dp)
                        ) {
                            Text(
                                "Note: NEXUS provides an independent desktop-inspired app launcher via Android's Presentation API. It does not replace Android's system desktop mode or provide unrestricted freeform window management for third-party apps.",
                                style = MaterialTheme.typography.labelMedium,
                                color = theme.textSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }
    }
}
