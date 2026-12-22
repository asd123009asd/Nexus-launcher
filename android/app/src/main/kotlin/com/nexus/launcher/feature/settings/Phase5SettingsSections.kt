package com.nexus.launcher.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import com.nexus.launcher.core.data.AutomationEvaluation
import com.nexus.launcher.core.data.AutomationRule
import com.nexus.launcher.core.data.AutomationTriggerType
import com.nexus.launcher.core.data.FloatingUtilitiesConfig
import com.nexus.launcher.core.data.PrivacyControlsConfig
import com.nexus.launcher.core.design.NexusPrimaryButton
import com.nexus.launcher.core.design.NexusSecondaryButton
import com.nexus.launcher.core.design.NexusTokens
import com.nexus.launcher.core.permissions.WriteSettingsPermissionUiState
import com.nexus.launcher.core.plugins.NexusPluginSnapshot
import com.nexus.launcher.core.plugins.NexusPluginState
import com.nexus.launcher.core.theme.LocalNexusThemeSpec

@Composable
fun PluginsSettingsSection(
    plugins: List<NexusPluginSnapshot>,
    enabledIds: Set<String>,
    onTogglePlugin: (String, Boolean) -> Unit
) {
    val theme = LocalNexusThemeSpec.current
    SettingsSectionCard(
        title = "Built-in Plugin Modules",
        subtitle = "Trusted internal modules only · Arbitrary external code execution is blocked"
    ) {
        plugins.forEach { snapshot ->
            val enabled = snapshot.metadata.id in enabledIds
            val stateColor = when (snapshot.state) {
                NexusPluginState.ACTIVE -> theme.primary
                NexusPluginState.FAILED -> theme.accent
                else -> theme.textSecondary
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(NexusTokens.innerCardFill(theme))
                    .border(1.dp, NexusTokens.borderColor(theme), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SettingsToggleRow(
                    label = "${snapshot.metadata.name} v${snapshot.metadata.version}",
                    description = snapshot.metadata.description,
                    checked = enabled,
                    onCheckedChange = { onTogglePlugin(snapshot.metadata.id, it) }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        snapshot.metadata.requiresPermissionHint ?: "No special permissions required",
                        style = MaterialTheme.typography.labelMedium,
                        color = theme.textSecondary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        snapshot.state.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = stateColor
                    )
                }
                if (!snapshot.errorMessage.isNullOrBlank()) {
                    Text(
                        "Error: ${snapshot.errorMessage}",
                        style = MaterialTheme.typography.labelMedium,
                        color = theme.accent
                    )
                }
            }
        }
    }
}

@Composable
fun AutomationSettingsSection(
    automationEnabled: Boolean,
    rules: List<AutomationRule>,
    liveEvaluation: AutomationEvaluation,
    previewEvaluation: AutomationEvaluation,
    onToggleGlobal: (Boolean) -> Unit,
    onToggleRule: (String, Boolean) -> Unit,
    onRunNow: () -> Unit
) {
    val theme = LocalNexusThemeSpec.current
    var showPreview by remember { mutableStateOf(false) }

    SettingsSectionCard(
        title = "Automation Engine",
        subtitle = "Event-driven rules (resume, clock tick, battery) · No background daemons"
    ) {
        SettingsToggleRow(
            label = "Enable Automation Engine",
            description = "Automatically evaluate enabled rules for theme, motion, and wallpaper presets",
            checked = automationEnabled,
            onCheckedChange = onToggleGlobal
        )
        Text(
            liveEvaluation.summary,
            style = MaterialTheme.typography.labelMedium,
            color = theme.primary
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NexusSecondaryButton(
                text = if (showPreview) "Hide Preview" else "Preview Rules",
                onClick = { showPreview = !showPreview },
                modifier = Modifier.weight(1f)
            )
            NexusPrimaryButton(
                text = "Evaluate Now",
                onClick = onRunNow,
                enabled = automationEnabled,
                modifier = Modifier.weight(1f)
            )
        }
        if (showPreview) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(NexusTokens.innerCardFill(theme))
                    .border(1.dp, NexusTokens.borderColor(theme), RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Dry-Run Preview (all rules)", style = MaterialTheme.typography.labelLarge, color = theme.primary)
                Text(previewEvaluation.summary, style = MaterialTheme.typography.labelMedium, color = theme.textPrimary)
                previewEvaluation.winningRules.forEach { w ->
                    Text(
                        "• Winner: ${w.name} → ${w.actionType.label} (${w.actionParam})",
                        style = MaterialTheme.typography.labelMedium,
                        color = theme.textSecondary
                    )
                }
                previewEvaluation.conflicts.forEach { c ->
                    Text(
                        "• Conflict on ${c.actionType.label}: ${c.winnerRuleName} overrides ${c.overriddenRuleNames.joinToString()}",
                        style = MaterialTheme.typography.labelMedium,
                        color = theme.accent
                    )
                }
            }
        }
    }

    SettingsSectionCard(
        title = "Configured Rules",
        subtitle = "Higher priority number wins when two rules target the same action"
    ) {
        rules.forEach { rule ->
            val triggerDesc = when (rule.triggerType) {
                AutomationTriggerType.TIME_WINDOW -> "${rule.startHour}:00–${rule.endHour}:00"
                AutomationTriggerType.LOW_BATTERY -> "Battery ≤ ${rule.batteryThresholdPercent}% (unplugged)"
            }
            SettingsToggleRow(
                label = "${rule.name} (P${rule.priority})",
                description = "$triggerDesc → ${rule.actionType.label}: ${rule.actionParam}",
                checked = rule.enabled,
                onCheckedChange = { onToggleRule(rule.id, it) }
            )
        }
    }
}

@Composable
fun FloatingUtilitiesSettingsSection(
    config: FloatingUtilitiesConfig,
    onChange: (FloatingUtilitiesConfig) -> Unit
) {
    SettingsSectionCard(
        title = "In-Launcher Floating Utilities",
        subtitle = "No SYSTEM_ALERT_WINDOW overlay permission required"
    ) {
        SettingsToggleRow(
            label = "Floating Mini-Player",
            description = "Compact media bar on Home Screen when playback is active",
            checked = config.miniPlayerEnabled,
            onCheckedChange = { onChange(config.copy(miniPlayerEnabled = it)) }
        )
        SettingsToggleRow(
            label = "Floating Quick Actions",
            description = "Quick chips for Monitor, Alerts, Media, and Desktop Mode",
            checked = config.quickActionsEnabled,
            onCheckedChange = { onChange(config.copy(quickActionsEnabled = it)) }
        )
        SettingsToggleRow(
            label = "Floating Search Shortcut",
            checked = config.searchShortcutEnabled,
            onCheckedChange = { onChange(config.copy(searchShortcutEnabled = it)) }
        )
        SettingsToggleRow(
            label = "Floating Quick Settings Shortcut",
            checked = config.quickSettingsShortcutEnabled,
            onCheckedChange = { onChange(config.copy(quickSettingsShortcutEnabled = it)) }
        )
        SettingsToggleRow(
            label = "Clock Overlay Chip",
            checked = config.clockOverlayEnabled,
            onCheckedChange = { onChange(config.copy(clockOverlayEnabled = it)) }
        )
        SettingsToggleRow(
            label = "Compact Icon-Only Mode",
            checked = config.compactMode,
            onCheckedChange = { onChange(config.copy(compactMode = it)) }
        )
    }
}

@Composable
fun PrivacyPermissionsSection(
    privacy: PrivacyControlsConfig,
    hasNotificationAccess: Boolean,
    hasContactsPermission: Boolean,
    hasCalendarPermission: Boolean,
    writeSettingsState: WriteSettingsPermissionUiState = WriteSettingsPermissionUiState(),
    onChange: (PrivacyControlsConfig) -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onRequestContactsPermission: () -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onOpenWriteSettings: () -> Unit = {},
    onRecheckWriteSettings: () -> Unit = {},
    onOpenAppDetails: () -> Unit = {}
) {
    val theme = LocalNexusThemeSpec.current
    ModifySystemSettingsCard(
        permissionState = writeSettingsState,
        onGrantPermission = onOpenWriteSettings,
        onRecheckStatus = onRecheckWriteSettings,
        onOpenAppDetails = onOpenAppDetails
    )

    SettingsSectionCard(
        title = "Privacy & Optional Integrations",
        subtitle = "No root · No hidden collection · Local-only processing"
    ) {
        SettingsToggleRow(
            label = "Notification Center integration",
            description = if (hasNotificationAccess) "Listener access granted" else "Requires explicit Notification Access grant",
            checked = privacy.notificationsEnabled,
            onCheckedChange = { onChange(privacy.copy(notificationsEnabled = it)) }
        )
        SettingsToggleRow(
            label = "Redact sensitive notifications",
            checked = privacy.redactSensitiveContent,
            onCheckedChange = { onChange(privacy.copy(redactSensitiveContent = it)) }
        )
        SettingsToggleRow(
            label = "Media Center session reader",
            checked = privacy.mediaCenterEnabled,
            onCheckedChange = { onChange(privacy.copy(mediaCenterEnabled = it)) }
        )
        SettingsToggleRow(
            label = "Smart Search: Contacts",
            description = if (hasContactsPermission) "READ_CONTACTS granted (local search only)" else "Requires optional READ_CONTACTS consent",
            checked = privacy.contactsSearchEnabled,
            onCheckedChange = { enabled ->
                onChange(privacy.copy(contactsSearchEnabled = enabled))
                if (enabled && !hasContactsPermission) onRequestContactsPermission()
            }
        )
        SettingsToggleRow(
            label = "External Display Desktop Mode",
            checked = privacy.desktopModeEnabled,
            onCheckedChange = { onChange(privacy.copy(desktopModeEnabled = it)) }
        )

        NexusSecondaryButton(
            text = if (hasNotificationAccess) "Manage Notification Access (Granted)" else "Grant Notification Access",
            onClick = onOpenNotificationAccess,
            accentHighlight = hasNotificationAccess,
            modifier = Modifier.fillMaxWidth()
        )
        if (!hasContactsPermission) {
            NexusSecondaryButton(
                text = "Grant Optional Contacts Permission",
                onClick = onRequestContactsPermission,
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (!hasCalendarPermission) {
            NexusSecondaryButton(
                text = "Grant Optional Calendar Permission",
                onClick = onRequestCalendarPermission,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Text(
            "Security guarantees: notification text stays in volatile memory only, contacts are queried locally only when enabled, and plugins are limited to trusted built-in modules.",
            style = MaterialTheme.typography.labelMedium,
            color = theme.textSecondary
        )
    }
}
