package com.nexus.launcher.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexus.launcher.core.design.LocalNexusAppearance
import com.nexus.launcher.core.design.NexusSlider
import com.nexus.launcher.core.design.NexusSwitch
import com.nexus.launcher.core.design.NexusTokens
import com.nexus.launcher.core.theme.LocalNexusThemeSpec

@Composable
fun SettingsSectionCard(
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val theme = LocalNexusThemeSpec.current
    val appearance = LocalNexusAppearance.current
    val shape = RoundedCornerShape(appearance.cornerRadiusDp.coerceIn(12, 28).dp)
    val borderWidth = appearance.borderThicknessDp.coerceIn(0f, 2f).dp
    val surfaceOpacity = appearance.surfaceOpacity.coerceIn(0.65f, 0.96f)
    val cardBrush = remember(theme, surfaceOpacity) { NexusTokens.cardSurfaceBrush(theme, surfaceOpacity) }
    val cardBorderBrush = remember(theme) { NexusTokens.glassBorderBrush(theme, accentTint = false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cardBrush)
            .then(
                if (borderWidth > 0.dp) Modifier.border(borderWidth, cardBorderBrush, shape)
                else Modifier
            )
            .padding(appearance.cardPaddingDp.coerceIn(12, 22).dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = theme.textPrimary
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.textSecondary
                )
            }
        }
        content()
    }
}

@Composable
fun SettingsSliderRow(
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
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onValueChange,
            valueRange = range,
            contentDescriptionLabel = "$label $valueText"
        )
    }
}

@Composable
fun SettingsToggleRow(
    label: String,
    description: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val theme = LocalNexusThemeSpec.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
            if (!description.isNullOrBlank()) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        NexusSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            contentDescriptionLabel = label
        )
    }
}

@Composable
fun SelectableOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val theme = LocalNexusThemeSpec.current
    val shape = RoundedCornerShape(NexusTokens.ChipCornerRadius)
    val activeBrush = remember(theme) { NexusTokens.activeTileBrush(theme) }
    val activeBorderBrush = remember(theme) { NexusTokens.glassBorderBrush(theme, accentTint = true) }
    Box(
        modifier = modifier
            .clip(shape)
            .then(
                if (selected) Modifier.background(activeBrush)
                else Modifier.background(NexusTokens.innerCardFill(theme))
            )
            .then(
                if (selected) Modifier.border(1.dp, activeBorderBrush, shape)
                else Modifier.border(1.dp, NexusTokens.borderColor(theme), shape)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) theme.primary else theme.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
