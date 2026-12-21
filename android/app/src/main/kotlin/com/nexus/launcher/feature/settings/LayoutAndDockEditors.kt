package com.nexus.launcher.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import com.nexus.launcher.core.data.DockAdvancedConfig
import com.nexus.launcher.core.data.DockBackgroundStyle
import com.nexus.launcher.core.data.DockPosition
import com.nexus.launcher.core.data.DockPreset
import com.nexus.launcher.core.data.HomeLayoutConfig
import com.nexus.launcher.core.theme.LocalNexusThemeSpec
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun HomeLayoutEditorSection(
    layout: HomeLayoutConfig,
    onChange: (HomeLayoutConfig) -> Unit,
    onRestoreDefaults: () -> Unit
) {
    val theme = LocalNexusThemeSpec.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Live mini layout preview
        SettingsSectionCard(
            title = "Home Screen Preview",
            subtitle = "${layout.gridColumns} cols × ${layout.gridRows} rows · ${layout.pageMarginDp}dp margin"
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(theme.background)
                    .border(1.dp, theme.border, RoundedCornerShape(16.dp))
                    .padding(horizontal = (layout.pageMarginDp / 2).dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy((layout.verticalSpacingDp / 2).dp)
            ) {
                repeat(minOf(3, layout.gridRows)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy((layout.horizontalSpacingDp / 2).dp, Alignment.CenterHorizontally)
                    ) {
                        repeat(layout.gridColumns) {
                            Box(
                                modifier = Modifier
                                    .size((layout.iconSizeDp * 0.42f).dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(theme.elevatedSurface)
                                    .border(1.dp, theme.border, RoundedCornerShape(8.dp))
                            )
                        }
                    }
                }
            }
        }

        SettingsSectionCard(title = "Grid & Spacing") {
            SettingsSliderRow("Grid columns", "${layout.gridColumns}", layout.gridColumns.toFloat(), 3f..6f) {
                onChange(layout.copy(gridColumns = it.roundToInt()))
            }
            SettingsSliderRow("Grid rows", "${layout.gridRows}", layout.gridRows.toFloat(), 3f..6f) {
                onChange(layout.copy(gridRows = it.roundToInt()))
            }
            SettingsSliderRow("Icon size", "${layout.iconSizeDp}dp", layout.iconSizeDp.toFloat(), 36f..64f) {
                onChange(layout.copy(iconSizeDp = it.roundToInt()))
            }
            SettingsSliderRow("Widget scale", String.format(Locale.US, "%.2fx", layout.widgetScale), layout.widgetScale, 0.85f..1.15f) {
                onChange(layout.copy(widgetScale = it))
            }
            SettingsSliderRow("Horizontal spacing", "${layout.horizontalSpacingDp}dp", layout.horizontalSpacingDp.toFloat(), 4f..24f) {
                onChange(layout.copy(horizontalSpacingDp = it.roundToInt()))
            }
            SettingsSliderRow("Vertical spacing", "${layout.verticalSpacingDp}dp", layout.verticalSpacingDp.toFloat(), 4f..28f) {
                onChange(layout.copy(verticalSpacingDp = it.roundToInt()))
            }
            SettingsSliderRow("Page margins", "${layout.pageMarginDp}dp", layout.pageMarginDp.toFloat(), 8f..32f) {
                onChange(layout.copy(pageMarginDp = it.roundToInt()))
            }
            SettingsSliderRow("Widget padding", "${layout.widgetPaddingDp}dp", layout.widgetPaddingDp.toFloat(), 8f..24f) {
                onChange(layout.copy(widgetPaddingDp = it.roundToInt()))
            }
        }

        SettingsSectionCard(title = "Dock Position") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DockPosition.entries.forEach { pos ->
                    SelectableOptionChip(
                        label = pos.label,
                        selected = layout.dockPosition == pos,
                        onClick = { onChange(layout.copy(dockPosition = pos)) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Button(
                onClick = onRestoreDefaults,
                colors = ButtonDefaults.buttonColors(
                    containerColor = theme.elevatedSurface,
                    contentColor = theme.textPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Restore Default Layout")
            }
        }
    }
}

@Composable
fun DockEditorSection(
    config: DockAdvancedConfig,
    showLabels: Boolean,
    onChange: (DockAdvancedConfig) -> Unit,
    onToggleLabels: (Boolean) -> Unit
) {
    val theme = LocalNexusThemeSpec.current
    val dockShape = RoundedCornerShape(config.cornerRadiusDp.dp)
    val bgAlpha = when (config.backgroundStyle) {
        DockBackgroundStyle.MINIMAL -> 0f
        DockBackgroundStyle.OUTLINE -> config.transparency * 0.35f
        DockBackgroundStyle.GLASS -> config.transparency
        DockBackgroundStyle.SOLID -> (config.transparency + 0.14f).coerceAtMost(0.98f)
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Live Dock Preview
        SettingsSectionCard(title = "Dock Preview", subtitle = "${config.preset.label} · ${config.backgroundStyle.label}") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(theme.background)
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(config.heightDp.dp.coerceAtMost(84.dp))
                        .shadow((config.shadowIntensity * 12f).dp, dockShape)
                        .clip(dockShape)
                        .background(theme.surface.copy(alpha = bgAlpha))
                        .then(
                            if (config.borderEnabled && config.borderThicknessDp > 0f) {
                                Modifier.border(config.borderThicknessDp.dp, theme.border, dockShape)
                            } else Modifier
                        )
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(config.iconSpacingDp.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(5) { idx ->
                        Box(
                            modifier = Modifier
                                .size((config.iconSizeDp * 0.82f).dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (idx == 4) theme.primary.copy(alpha = 0.25f) else theme.elevatedSurface)
                                .border(1.dp, if (idx == 4) theme.primary.copy(alpha = 0.5f) else theme.border, RoundedCornerShape(12.dp))
                        )
                    }
                }
            }
        }

        // Editable Presets
        SettingsSectionCard(title = "Dock Presets", subtitle = "All presets remain completely editable below.") {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DockPreset.entries.forEach { preset ->
                    SelectableOptionChip(
                        label = preset.label,
                        selected = config.preset == preset,
                        onClick = { onChange(config.withPreset(preset)) }
                    )
                }
            }
        }

        SettingsSectionCard(title = "Background Style") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DockBackgroundStyle.entries.forEach { style ->
                    SelectableOptionChip(
                        label = style.label,
                        selected = config.backgroundStyle == style,
                        onClick = { onChange(config.copy(backgroundStyle = style)) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        SettingsSectionCard(title = "Geometry & Effects") {
            SettingsSliderRow("Transparency", "${(config.transparency * 100).roundToInt()}%", config.transparency, 0.05f..0.98f) {
                onChange(config.copy(transparency = it))
            }
            SettingsSliderRow("Dock blur", "${config.blurIntensityDp}dp", config.blurIntensityDp.toFloat(), 0f..32f) {
                onChange(config.copy(blurIntensityDp = it.roundToInt()))
            }
            SettingsSliderRow("Corner radius", "${config.cornerRadiusDp}dp", config.cornerRadiusDp.toFloat(), 6f..38f) {
                onChange(config.copy(cornerRadiusDp = it.roundToInt()))
            }
            SettingsSliderRow("Dock height", "${config.heightDp}dp", config.heightDp.toFloat(), 56f..96f) {
                onChange(config.copy(heightDp = it.roundToInt()))
            }
            SettingsSliderRow("Icon size", "${config.iconSizeDp}dp", config.iconSizeDp.toFloat(), 36f..58f) {
                onChange(config.copy(iconSizeDp = it.roundToInt()))
            }
            SettingsSliderRow("Icon spacing", "${config.iconSpacingDp}dp", config.iconSpacingDp.toFloat(), 4f..22f) {
                onChange(config.copy(iconSpacingDp = it.roundToInt()))
            }
            SettingsToggleRow(
                label = "Border outline",
                checked = config.borderEnabled,
                onCheckedChange = { onChange(config.copy(borderEnabled = it)) }
            )
            if (config.borderEnabled) {
                SettingsSliderRow("Border width", String.format(Locale.US, "%.1fdp", config.borderThicknessDp), config.borderThicknessDp, 0.5f..2.5f) {
                    onChange(config.copy(borderThicknessDp = it))
                }
            }
            SettingsSliderRow("Shadow intensity", "${(config.shadowIntensity * 100).roundToInt()}%", config.shadowIntensity, 0f..1f) {
                onChange(config.copy(shadowIntensity = it))
            }
            SettingsToggleRow(
                label = "Bounce animation",
                description = "Spring press and drag-reorder feedback.",
                checked = config.bounceAnimation,
                onCheckedChange = { onChange(config.copy(bounceAnimation = it)) }
            )
            SettingsToggleRow(
                label = "Show dock labels",
                checked = showLabels,
                onCheckedChange = onToggleLabels
            )
        }
    }
}
