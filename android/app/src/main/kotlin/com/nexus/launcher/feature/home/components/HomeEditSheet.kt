package com.nexus.launcher.feature.home.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.nexus.launcher.core.data.LauncherSettings
import com.nexus.launcher.core.design.NexusCloseButton
import com.nexus.launcher.core.design.NexusSlider
import com.nexus.launcher.core.design.NexusTokens
import com.nexus.launcher.core.theme.LocalNexusThemeSpec
import kotlin.math.roundToInt

@Composable
fun HomeEditSheet(
    settings: LauncherSettings,
    onUpdateDockStyle: (
        opacity: Float?,
        iconSizeDp: Int?,
        spacingDp: Int?,
        heightDp: Int?,
        cornerRadiusDp: Int?,
        showLabels: Boolean?
    ) -> Unit,
    onUpdateDrawerLayout: (columns: Int?, iconSizeDp: Int?, showLabels: Boolean?) -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalNexusThemeSpec.current
    val shape = RoundedCornerShape(NexusTokens.SheetCornerRadius)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(NexusTokens.panelBackground(theme, 0.94f))
            .border(1.dp, NexusTokens.borderColor(theme), shape)
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Customize Home & Dock",
                    style = MaterialTheme.typography.titleMedium,
                    color = theme.textPrimary
                )
                Text(
                    text = "Long-press dock icons to reorder them",
                    style = MaterialTheme.typography.labelMedium,
                    color = theme.textSecondary
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onDone,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = theme.primary,
                        contentColor = NexusTokens.onAccent(theme)
                    )
                ) {
                    Text("Done", style = MaterialTheme.typography.labelLarge)
                }
                NexusCloseButton(onClick = onDone, contentDescription = "Close editor")
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(NexusTokens.innerCardFill(theme))
                .border(1.dp, NexusTokens.borderColor(theme), RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CompactSlider("Dock icon size", "${settings.dockIconSizeDp}dp", settings.dockIconSizeDp.toFloat(), 36f..58f) {
                onUpdateDockStyle(null, it.roundToInt(), null, null, null, null)
            }
            CompactSlider("Dock spacing", "${settings.dockSpacingDp}dp", settings.dockSpacingDp.toFloat(), 4f..22f) {
                onUpdateDockStyle(null, null, it.roundToInt(), null, null, null)
            }
            CompactSlider("Dock height", "${settings.dockHeightDp}dp", settings.dockHeightDp.toFloat(), 60f..96f) {
                onUpdateDockStyle(null, null, null, it.roundToInt(), null, null)
            }
            CompactSlider("Dock radius", "${settings.dockCornerRadiusDp}dp", settings.dockCornerRadiusDp.toFloat(), 8f..36f) {
                onUpdateDockStyle(null, null, null, null, it.roundToInt(), null)
            }
            CompactSlider("Dock opacity", "${(settings.dockOpacity * 100).roundToInt()}%", settings.dockOpacity, 0.35f..0.96f) {
                onUpdateDockStyle(it, null, null, null, null, null)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Dock labels", style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
            Switch(
                checked = settings.showDockLabels,
                onCheckedChange = { onUpdateDockStyle(null, null, null, null, null, it) }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Drawer 5 columns", style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
            Switch(
                checked = settings.drawerColumns == 5,
                onCheckedChange = { onUpdateDrawerLayout(if (it) 5 else 4, null, null) }
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Drawer labels", style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
            Switch(
                checked = settings.showDrawerLabels,
                onCheckedChange = { onUpdateDrawerLayout(null, null, it) }
            )
        }
    }
}

@Composable
private fun CompactSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val theme = LocalNexusThemeSpec.current
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = theme.textPrimary)
            Text(valueText, style = MaterialTheme.typography.labelMedium, color = theme.textSecondary)
        }
        NexusSlider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            contentDescriptionLabel = "$label $valueText"
        )
    }
}
