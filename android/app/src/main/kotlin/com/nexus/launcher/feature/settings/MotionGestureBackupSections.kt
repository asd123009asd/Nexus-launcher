package com.nexus.launcher.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexus.launcher.core.data.BackupPreview
import com.nexus.launcher.core.data.GestureAction
import com.nexus.launcher.core.data.GestureBinding
import com.nexus.launcher.core.data.GestureConfig
import com.nexus.launcher.core.data.GestureSlot
import com.nexus.launcher.core.data.LaunchableApp
import com.nexus.launcher.core.design.NexusPrimaryButton
import com.nexus.launcher.core.design.NexusSecondaryButton
import com.nexus.launcher.core.design.NexusTokens
import com.nexus.launcher.core.motion.AnimationPreset
import com.nexus.launcher.core.motion.LocalNexusMotion
import com.nexus.launcher.core.motion.MotionConfig
import com.nexus.launcher.core.motion.TransitionType
import com.nexus.launcher.core.theme.LocalNexusThemeSpec
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun AnimationEditorSection(
    motion: MotionConfig,
    onChange: (MotionConfig) -> Unit
) {
    val theme = LocalNexusThemeSpec.current
    val resolvedMotion = LocalNexusMotion.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsSectionCard(
            title = "Motion Presets",
            subtitle = "System animator scale: ${String.format(Locale.US, "%.2fx", resolvedMotion.systemScale)}"
        ) {
            AnimationPreset.entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { preset ->
                        SelectableOptionChip(
                            label = preset.label,
                            selected = motion.preset == preset,
                            onClick = { onChange(motion.withPreset(preset)) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            Text(
                text = motion.preset.description,
                style = MaterialTheme.typography.labelMedium,
                color = theme.textSecondary
            )
        }

        SettingsSectionCard(title = "Physics & Timing") {
            SettingsSliderRow("Duration", "${motion.durationMs}ms", motion.durationMs.toFloat(), 60f..600f) {
                onChange(motion.copy(durationMs = it.roundToInt()))
            }
            SettingsSliderRow("Spring stiffness", "${motion.stiffness.roundToInt()}", motion.stiffness, 120f..1400f) {
                onChange(motion.copy(stiffness = it))
            }
            SettingsSliderRow("Damping ratio", String.format(Locale.US, "%.2f", motion.dampingRatio), motion.dampingRatio, 0.45f..1.0f) {
                onChange(motion.copy(dampingRatio = it))
            }
            SettingsSliderRow("Animation intensity", "${(motion.intensity * 100).roundToInt()}%", motion.intensity, 0f..1.4f) {
                onChange(motion.copy(intensity = it))
            }
            Text("Transition type", style = MaterialTheme.typography.labelLarge, color = theme.textPrimary)
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                TransitionType.entries.forEach { t ->
                    SelectableOptionChip(
                        label = t.label,
                        selected = motion.transitionType == t,
                        onClick = { onChange(motion.copy(transitionType = t)) }
                    )
                }
            }
            SettingsToggleRow(
                label = "Respect system reduced motion",
                description = "Follows Android accessibility animator duration scale automatically.",
                checked = motion.respectSystemReducedMotion,
                onCheckedChange = { onChange(motion.copy(respectSystemReducedMotion = it)) }
            )
        }
    }
}

@Composable
fun GestureEditorSection(
    gestures: GestureConfig,
    installedApps: List<LaunchableApp>,
    onChange: (GestureConfig) -> Unit
) {
    val theme = LocalNexusThemeSpec.current
    var pickingAppForSlot by remember { mutableStateOf<GestureSlot?>(null) }

    SettingsSectionCard(
        title = "Launcher Gestures",
        subtitle = "System edge-back and bottom-home navigation zones are automatically excluded to prevent conflicts."
    ) {
        GestureSlot.entries.forEach { slot ->
            val current = gestures.bindingFor(slot)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(NexusTokens.innerCardFill(theme))
                    .border(1.dp, NexusTokens.borderColor(theme), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(slot.label, style = MaterialTheme.typography.labelLarge, color = theme.textPrimary)
                    Text(
                        text = if (current.action == GestureAction.LAUNCH_APP && current.targetPackage.isNotBlank()) {
                            installedApps.firstOrNull { it.packageName == current.targetPackage }?.label
                                ?: current.targetPackage
                        } else current.action.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = theme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GestureAction.entries.forEach { action ->
                        SelectableOptionChip(
                            label = action.label,
                            selected = current.action == action,
                            onClick = {
                                if (action == GestureAction.LAUNCH_APP) {
                                    pickingAppForSlot = slot
                                } else {
                                    val updated = gestures.bindings.toMutableMap()
                                    updated[slot] = GestureBinding(action = action)
                                    onChange(GestureConfig(updated))
                                }
                            }
                        )
                    }
                }
            }
        }
    }

    pickingAppForSlot?.let { slot ->
        AlertDialog(
            onDismissRequest = { pickingAppForSlot = null },
            shape = RoundedCornerShape(24.dp),
            containerColor = NexusTokens.panelBackground(theme, 0.96f),
            title = { Text("Select app for ${slot.label}", color = theme.textPrimary) },
            text = {
                Column(
                    modifier = Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    installedApps.forEach { app ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(NexusTokens.innerCardFill(theme))
                                .border(1.dp, NexusTokens.borderColor(theme), RoundedCornerShape(10.dp))
                                .clickable {
                                    val updated = gestures.bindings.toMutableMap()
                                    updated[slot] = GestureBinding(GestureAction.LAUNCH_APP, app.packageName)
                                    onChange(GestureConfig(updated))
                                    pickingAppForSlot = null
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Text(app.label, style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pickingAppForSlot = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun BackupAndRestoreSection(
    pendingBackup: BackupPreview?,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onConfirmRestore: (BackupPreview) -> Unit,
    onDismissPreview: () -> Unit,
    onResetAll: () -> Unit
) {
    val theme = LocalNexusThemeSpec.current
    var showResetConfirm by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsSectionCard(
            title = "Backup & Restore (SAF)",
            subtitle = "Exports theme, appearance, home layout, dock config, widgets, favorites, gestures, and animation settings to JSON via Android Storage Access Framework."
        ) {
            NexusPrimaryButton(
                text = "Export Configuration JSON",
                onClick = onExportBackup,
                modifier = Modifier.fillMaxWidth()
            )
            NexusSecondaryButton(
                text = "Import & Preview Backup JSON",
                onClick = onImportBackup,
                modifier = Modifier.fillMaxWidth()
            )
        }

        SettingsSectionCard(
            title = "Reset Configuration",
            subtitle = "Restores Phase 4 theme, appearance, layout, dock, animation, and gesture settings to safe defaults."
        ) {
            NexusPrimaryButton(
                text = "Reset All to Defaults",
                onClick = { showResetConfirm = true },
                containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
                contentColor = MaterialTheme.colorScheme.error,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    pendingBackup?.let { preview ->
        val p = preview.payload
        AlertDialog(
            onDismissRequest = onDismissPreview,
            shape = RoundedCornerShape(24.dp),
            containerColor = NexusTokens.panelBackground(theme, 0.96f),
            title = { Text("Restore Backup Preview", color = theme.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Schema version: v${p.schemaVersion}", style = MaterialTheme.typography.labelLarge, color = theme.textPrimary)
                    Text("Theme mode: ${p.phase4.themeMode.label}", style = MaterialTheme.typography.bodyMedium, color = theme.textSecondary)
                    Text("Saved custom themes: ${p.phase4.savedCustomThemes.size}", style = MaterialTheme.typography.bodyMedium, color = theme.textSecondary)
                    Text("Widgets: ${p.widgets.size} built-in", style = MaterialTheme.typography.bodyMedium, color = theme.textSecondary)
                    Text("Favorites: ${p.favoritePackages.size} · Dock apps: ${p.dockPackagesOrdered.size}", style = MaterialTheme.typography.bodyMedium, color = theme.textSecondary)
                    Text("Animation preset: ${p.phase4.motion.preset.label}", style = MaterialTheme.typography.bodyMedium, color = theme.textSecondary)
                    preview.warning?.let { warn ->
                        Text(warn, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error)
                    }
                    Text(
                        "Overwrite current launcher settings with this backup?",
                        style = MaterialTheme.typography.bodyMedium,
                        color = theme.textPrimary
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissPreview) { Text("Cancel") }
            },
            confirmButton = {
                NexusPrimaryButton(
                    text = "Overwrite & Restore",
                    onClick = { onConfirmRestore(preview) }
                )
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            shape = RoundedCornerShape(24.dp),
            containerColor = NexusTokens.panelBackground(theme, 0.96f),
            title = { Text("Reset NEXUS Launcher?", color = theme.textPrimary) },
            text = {
                Text("This clears your Phase 4 theme, appearance, layout, dock style, motion, and gesture customizations. Installed apps are never affected.")
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") }
            },
            confirmButton = {
                NexusPrimaryButton(
                    text = "Reset",
                    onClick = {
                        showResetConfirm = false
                        onResetAll()
                    },
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = theme.textPrimary
                )
            }
        )
    }
}
