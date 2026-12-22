package com.nexus.launcher.feature.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexus.launcher.core.data.ExtractedPalette
import com.nexus.launcher.core.design.NexusPrimaryButton
import com.nexus.launcher.core.design.NexusTokens
import com.nexus.launcher.core.theme.LocalNexusThemeSpec
import com.nexus.launcher.core.theme.NexusThemeSpec
import com.nexus.launcher.core.theme.SavedCustomTheme
import com.nexus.launcher.core.theme.ThemeColorCodec
import com.nexus.launcher.core.theme.ThemeMode
import com.nexus.launcher.core.theme.ThemePresets
import kotlin.math.roundToInt

private enum class ThemeColorSlot(val label: String) {
    PRIMARY("Primary"),
    SECONDARY("Secondary"),
    ACCENT("Accent"),
    BACKGROUND("Background"),
    SURFACE("Surface"),
    ELEVATED("Elevated"),
    TEXT_PRIMARY("Primary Text"),
    TEXT_SECONDARY("Secondary Text"),
    BORDER("Border");

    fun read(spec: NexusThemeSpec): Long = when (this) {
        PRIMARY -> spec.primaryArgb
        SECONDARY -> spec.secondaryArgb
        ACCENT -> spec.accentArgb
        BACKGROUND -> spec.backgroundArgb
        SURFACE -> spec.surfaceArgb
        ELEVATED -> spec.elevatedSurfaceArgb
        TEXT_PRIMARY -> spec.textPrimaryArgb
        TEXT_SECONDARY -> spec.textSecondaryArgb
        BORDER -> spec.borderArgb
    }

    fun write(spec: NexusThemeSpec, argb: Long): NexusThemeSpec = when (this) {
        PRIMARY -> spec.copy(primaryArgb = argb)
        SECONDARY -> spec.copy(secondaryArgb = argb)
        ACCENT -> spec.copy(accentArgb = argb)
        BACKGROUND -> spec.copy(backgroundArgb = argb)
        SURFACE -> spec.copy(surfaceArgb = argb)
        ELEVATED -> spec.copy(elevatedSurfaceArgb = argb)
        TEXT_PRIMARY -> spec.copy(textPrimaryArgb = argb)
        TEXT_SECONDARY -> spec.copy(textSecondaryArgb = argb)
        BORDER -> spec.copy(borderArgb = argb)
    }
}

@Composable
fun ThemeGallerySection(
    themeMode: ThemeMode,
    manualOverride: Boolean,
    customSpec: NexusThemeSpec,
    savedThemes: List<SavedCustomTheme>,
    extractedPalette: ExtractedPalette?,
    onSelectMode: (ThemeMode) -> Unit,
    onApplyPreset: (NexusThemeSpec) -> Unit,
    onUpdateCustomSpec: (NexusThemeSpec) -> Unit,
    onSaveCustomTheme: (String, NexusThemeSpec) -> Unit,
    onDeleteSavedTheme: (String) -> Unit,
    onApplyExtractedPalette: () -> Unit,
    onImportThemeJson: () -> Unit,
    onExportThemeJson: () -> Unit
) {
    val activeTheme = LocalNexusThemeSpec.current
    var selectedSlot by remember { mutableStateOf(ThemeColorSlot.PRIMARY) }
    var hexInput by remember(selectedSlot, customSpec) {
        mutableStateOf(ThemeColorCodec.toHex(selectedSlot.read(customSpec), includeAlpha = selectedSlot == ThemeColorSlot.BORDER))
    }
    var customThemeName by remember { mutableStateOf(customSpec.name) }

    val selectedArgb = selectedSlot.read(customSpec)
    val hsv = remember(selectedArgb) { ThemeColorCodec.argbToHsv(selectedArgb) }
    var hue by remember(selectedSlot) { mutableFloatStateOf(hsv[0]) }
    var sat by remember(selectedSlot) { mutableFloatStateOf(hsv[1]) }
    var value by remember(selectedSlot) { mutableFloatStateOf(hsv[2]) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Mode Picker
        SettingsSectionCard(
            title = "Theme Mode",
            subtitle = if (manualOverride) "Manual override active — wallpaper changes won't overwrite your colors." else "Choose global Material 3 & AMOLED color source."
        ) {
            ThemeMode.entries.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { mode ->
                        SelectableOptionChip(
                            label = mode.label,
                            selected = mode == themeMode,
                            onClick = { onSelectMode(mode) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            if (manualOverride) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(NexusTokens.innerCardFill(activeTheme))
                        .border(1.dp, NexusTokens.borderColor(activeTheme), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = activeTheme.primary, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Manual color lock enabled",
                        style = MaterialTheme.typography.labelMedium,
                        color = activeTheme.textSecondary
                    )
                }
            }
        }

        // Theme Gallery Presets
        SettingsSectionCard(title = "Theme Gallery", subtitle = "Tap any preset to preview and apply immediately.") {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ThemePresets.all.forEach { preset ->
                    val selected = activeTheme.id == preset.id
                    Column(
                        modifier = Modifier
                            .width(120.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(preset.background)
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) activeTheme.primary else preset.border,
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { onApplyPreset(preset) }
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Box(Modifier.size(16.dp).clip(CircleShape).background(preset.primary))
                            Box(Modifier.size(16.dp).clip(CircleShape).background(preset.secondary))
                            Box(Modifier.size(16.dp).clip(CircleShape).background(preset.accent))
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(22.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(preset.surface)
                        )
                        Text(
                            text = preset.name,
                            style = MaterialTheme.typography.labelLarge,
                            color = preset.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Dynamic Wallpaper Palette Card
        extractedPalette?.let { pal ->
            SettingsSectionCard(
                title = "Wallpaper Dynamic Palette",
                subtitle = "Extracted from ${pal.name}. Applying does not run automatically when manual override is locked."
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf(
                        "Dominant" to pal.dominant,
                        "Primary" to pal.primaryAccent,
                        "Secondary" to pal.secondaryAccent,
                        "Surface" to pal.surface
                    ).forEach { (label, color) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(1.dp, activeTheme.border, CircleShape)
                            )
                            Text(label, style = MaterialTheme.typography.labelMedium, color = activeTheme.textSecondary)
                        }
                    }
                }
                NexusPrimaryButton(
                    text = "Apply Dynamic Wallpaper Palette",
                    onClick = onApplyExtractedPalette,
                    containerColor = pal.primaryAccent,
                    contentColor = Color(0xFF050507),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Custom Theme Editor (HEX + RGB + Color Picker + Live Preview + Save/Import/Export)
        SettingsSectionCard(
            title = "Custom Color Editor",
            subtitle = "Customize every surface role using HEX, RGB, or the hue bar."
        ) {
            // Live Preview Strip
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(customSpec.background)
                    .border(1.dp, customSpec.border, RoundedCornerShape(16.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("Live Preview · ${customSpec.name}", style = MaterialTheme.typography.titleMedium, color = customSpec.textPrimary)
                Text("Secondary metadata & typography preview", style = MaterialTheme.typography.bodyMedium, color = customSpec.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.clip(RoundedCornerShape(8.dp)).background(customSpec.primary).padding(horizontal = 10.dp, vertical = 4.dp)) {
                        Text("Primary", style = MaterialTheme.typography.labelMedium, color = customSpec.background)
                    }
                    Box(Modifier.clip(RoundedCornerShape(8.dp)).background(customSpec.secondary).padding(horizontal = 10.dp, vertical = 4.dp)) {
                        Text("Secondary", style = MaterialTheme.typography.labelMedium, color = customSpec.background)
                    }
                    Box(Modifier.clip(RoundedCornerShape(8.dp)).background(customSpec.accent).padding(horizontal = 10.dp, vertical = 4.dp)) {
                        Text("Accent", style = MaterialTheme.typography.labelMedium, color = customSpec.background)
                    }
                }
            }

            // Role selector row
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ThemeColorSlot.entries.forEach { slot ->
                    SelectableOptionChip(
                        label = slot.label,
                        selected = selectedSlot == slot,
                        onClick = { selectedSlot = slot }
                    )
                }
            }

            // Hue strip color picker
            val hueBrush = remember {
                Brush.horizontalGradient(
                    listOf(
                        Color.Red,
                        Color.Yellow,
                        Color.Green,
                        Color.Cyan,
                        Color.Blue,
                        Color.Magenta,
                        Color.Red
                    )
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .pointerInput(selectedSlot, sat, value, customSpec) {
                        detectTapGestures { offset ->
                            val frac = (offset.x / size.width.coerceAtLeast(1)).coerceIn(0f, 1f)
                            hue = frac * 360f
                            val updatedArgb = ThemeColorCodec.hsvToArgb(
                                hue, sat.coerceAtLeast(0.35f), value.coerceAtLeast(0.4f),
                                ThemeColorCodec.alphaOf(selectedSlot.read(customSpec))
                            )
                            onUpdateCustomSpec(selectedSlot.write(customSpec, updatedArgb))
                            hexInput = ThemeColorCodec.toHex(updatedArgb, selectedSlot == ThemeColorSlot.BORDER)
                        }
                    }
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawRect(brush = hueBrush)
                }
            }

            // HEX input
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(selectedArgb.toInt()))
                        .border(1.dp, activeTheme.border, RoundedCornerShape(10.dp))
                )
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = { next ->
                        hexInput = next
                        ThemeColorCodec.parseHex(next)?.let { parsed ->
                            onUpdateCustomSpec(selectedSlot.write(customSpec, parsed))
                        }
                    },
                    label = { Text("HEX (${selectedSlot.label})") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            // RGB Sliders
            val r = ThemeColorCodec.redOf(selectedArgb)
            val g = ThemeColorCodec.greenOf(selectedArgb)
            val b = ThemeColorCodec.blueOf(selectedArgb)
            val a = ThemeColorCodec.alphaOf(selectedArgb)
            SettingsSliderRow("Red (R)", "$r", r.toFloat(), 0f..255f) {
                val updated = ThemeColorCodec.fromRgb(it.roundToInt(), g, b, a)
                onUpdateCustomSpec(selectedSlot.write(customSpec, updated))
                hexInput = ThemeColorCodec.toHex(updated, selectedSlot == ThemeColorSlot.BORDER)
            }
            SettingsSliderRow("Green (G)", "$g", g.toFloat(), 0f..255f) {
                val updated = ThemeColorCodec.fromRgb(r, it.roundToInt(), b, a)
                onUpdateCustomSpec(selectedSlot.write(customSpec, updated))
                hexInput = ThemeColorCodec.toHex(updated, selectedSlot == ThemeColorSlot.BORDER)
            }
            SettingsSliderRow("Blue (B)", "$b", b.toFloat(), 0f..255f) {
                val updated = ThemeColorCodec.fromRgb(r, g, it.roundToInt(), a)
                onUpdateCustomSpec(selectedSlot.write(customSpec, updated))
                hexInput = ThemeColorCodec.toHex(updated, selectedSlot == ThemeColorSlot.BORDER)
            }

            // Save / Export / Import
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = customThemeName,
                    onValueChange = { customThemeName = it },
                    label = { Text("Theme name") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onSaveCustomTheme(customThemeName.ifBlank { "Custom" }, customSpec) }) {
                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = "Save custom theme", tint = activeTheme.primary)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SelectableOptionChip(
                    label = "Import Theme",
                    selected = false,
                    onClick = onImportThemeJson,
                    modifier = Modifier.weight(1f)
                )
                SelectableOptionChip(
                    label = "Export Theme",
                    selected = false,
                    onClick = onExportThemeJson,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Saved Custom Themes
        if (savedThemes.isNotEmpty()) {
            SettingsSectionCard(title = "Saved Custom Themes") {
                savedThemes.forEach { saved ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(NexusTokens.innerCardFill(activeTheme))
                            .border(1.dp, NexusTokens.borderColor(activeTheme), RoundedCornerShape(14.dp))
                            .clickable { onApplyPreset(saved.spec) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(Modifier.size(16.dp).clip(CircleShape).background(saved.spec.primary))
                            Box(Modifier.size(16.dp).clip(CircleShape).background(saved.spec.secondary))
                            Text(saved.spec.name, style = MaterialTheme.typography.bodyMedium, color = activeTheme.textPrimary)
                        }
                        IconButton(onClick = { onDeleteSavedTheme(saved.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete saved theme", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}
