package com.nexus.launcher.feature.settings

import android.os.Build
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.dp
import com.nexus.launcher.core.design.ResolvedAppearance
import com.nexus.launcher.core.theme.LocalNexusThemeSpec
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun AppearanceEditorSection(
    appearance: ResolvedAppearance,
    onChange: (ResolvedAppearance) -> Unit
) {
    val theme = LocalNexusThemeSpec.current
    val previewShape = RoundedCornerShape(appearance.cornerRadiusDp.dp)
    val borderWidth = appearance.borderThicknessDp.dp

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Live Appearance Preview
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = (appearance.elevationDp * appearance.shadowIntensity).dp,
                    shape = previewShape
                )
                .clip(previewShape)
                .background(
                    theme.surface.copy(
                        alpha = if (appearance.glassEnabled) appearance.surfaceOpacity else 0.98f
                    )
                )
                .then(
                    if (borderWidth > 0.dp) Modifier.border(borderWidth, theme.border, previewShape)
                    else Modifier
                )
                .padding(appearance.cardPaddingDp.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Glass & Surface Preview",
                style = MaterialTheme.typography.titleMedium,
                color = theme.textPrimary
            )
            Text(
                text = "Radius ${appearance.cornerRadiusDp}dp · Border ${String.format(Locale.US, "%.1f", appearance.borderThicknessDp)}dp · Font ${String.format(Locale.US, "%.2fx", appearance.fontScale)}",
                style = MaterialTheme.typography.bodyMedium,
                color = theme.textSecondary
            )
            Text(
                text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    "Runtime blur supported (Android 12+ RenderEffect)."
                } else {
                    "Graceful translucent fallback active (Android < 12)."
                },
                style = MaterialTheme.typography.labelMedium,
                color = theme.primary
            )
        }

        SettingsSectionCard(title = "Background & Glass") {
            SettingsToggleRow(
                label = "Glass translucency",
                description = "Falls back cleanly on older devices or when disabled.",
                checked = appearance.glassEnabled,
                onCheckedChange = { onChange(appearance.copy(glassEnabled = it)) }
            )
            SettingsSliderRow("Background opacity", "${(appearance.backgroundOpacity * 100).roundToInt()}%", appearance.backgroundOpacity, 0.35f..1f) {
                onChange(appearance.copy(backgroundOpacity = it))
            }
            SettingsSliderRow("Surface opacity", "${(appearance.surfaceOpacity * 100).roundToInt()}%", appearance.surfaceOpacity, 0.3f..1f) {
                onChange(appearance.copy(surfaceOpacity = it))
            }
            SettingsSliderRow("Blur intensity", "${appearance.blurIntensityDp}dp", appearance.blurIntensityDp.toFloat(), 0f..32f) {
                onChange(appearance.copy(blurIntensityDp = it.roundToInt()))
            }
            SettingsSliderRow("Wallpaper dim", "${(appearance.backgroundDim * 100).roundToInt()}%", appearance.backgroundDim, 0f..0.75f) {
                onChange(appearance.copy(backgroundDim = it))
            }
        }

        SettingsSectionCard(title = "Shapes & Dimensions") {
            SettingsSliderRow("Corner radius", "${appearance.cornerRadiusDp}dp", appearance.cornerRadiusDp.toFloat(), 8f..34f) {
                onChange(appearance.copy(cornerRadiusDp = it.roundToInt(), borderRadiusDp = it.roundToInt()))
            }
            SettingsSliderRow("Border thickness", String.format(Locale.US, "%.1fdp", appearance.borderThicknessDp), appearance.borderThicknessDp, 0f..2.5f) {
                onChange(appearance.copy(borderThicknessDp = it))
            }
            SettingsSliderRow("Card padding", "${appearance.cardPaddingDp}dp", appearance.cardPaddingDp.toFloat(), 10f..26f) {
                onChange(appearance.copy(cardPaddingDp = it.roundToInt()))
            }
        }

        SettingsSectionCard(title = "Effects") {
            SettingsSliderRow("Shadow intensity", "${(appearance.shadowIntensity * 100).roundToInt()}%", appearance.shadowIntensity, 0f..1f) {
                onChange(appearance.copy(shadowIntensity = it))
            }
            SettingsSliderRow("Elevation", "${appearance.elevationDp}dp", appearance.elevationDp.toFloat(), 0f..14f) {
                onChange(appearance.copy(elevationDp = it.roundToInt()))
            }
        }

        SettingsSectionCard(title = "Typography") {
            SettingsSliderRow("Font scale", String.format(Locale.US, "%.2fx", appearance.fontScale), appearance.fontScale, 0.85f..1.25f) {
                onChange(appearance.copy(fontScale = it))
            }
            SettingsSliderRow("Text spacing", String.format(Locale.US, "%.2fsp", appearance.letterSpacingDelta), appearance.letterSpacingDelta, -0.3f..1.0f) {
                onChange(appearance.copy(letterSpacingDelta = it))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(-1 to "Light", 0 to "Regular", 1 to "Bold").forEach { (bias, label) ->
                    SelectableOptionChip(
                        label = label,
                        selected = appearance.fontWeightBias == bias,
                        onClick = { onChange(appearance.copy(fontWeightBias = bias)) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
