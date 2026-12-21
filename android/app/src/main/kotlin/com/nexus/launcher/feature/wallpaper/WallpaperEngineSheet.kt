package com.nexus.launcher.feature.wallpaper

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexus.launcher.core.data.ExtractedPalette
import com.nexus.launcher.core.data.WallpaperCropMode
import com.nexus.launcher.core.data.WallpaperPresetId
import com.nexus.launcher.core.data.WallpaperTarget
import com.nexus.launcher.core.design.NexusCloseButton
import com.nexus.launcher.core.design.NexusTokens
import com.nexus.launcher.core.motion.LocalNexusMotion
import com.nexus.launcher.core.motion.MotionEngine
import com.nexus.launcher.core.theme.LocalNexusThemeSpec

@Composable
fun WallpaperEngineOverlay(
    visible: Boolean,
    activeKey: String,
    localKeys: List<String>,
    favoriteKeys: Set<String>,
    historyKeys: List<String>,
    previewPalette: ExtractedPalette?,
    appliedPalette: ExtractedPalette?,
    onLoadPreview: suspend (String) -> Bitmap?,
    onSelectKey: (String) -> Unit,
    onPickLocalPhoto: () -> Unit,
    onToggleFavorite: (String) -> Unit,
    onApplyWallpaper: (key: String, target: WallpaperTarget, crop: WallpaperCropMode) -> Unit,
    onApplyPalette: (ExtractedPalette) -> Unit,
    onResetPalette: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val motion = LocalNexusMotion.current
    val theme = LocalNexusThemeSpec.current
    val borderColor = NexusTokens.borderColor(theme)
    val innerFill = NexusTokens.innerCardFill(theme)

    AnimatedVisibility(
        visible = visible,
        enter = MotionEngine.overlayEnter(motion.config, motion.systemScale),
        exit = MotionEngine.overlayExit(motion.config, motion.systemScale),
        modifier = modifier
    ) {
        var selectedKey by remember(activeKey) { mutableStateOf(activeKey) }
        var cropMode by remember { mutableStateOf(WallpaperCropMode.CENTER_CROP) }
        var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }

        LaunchedEffect(selectedKey) {
            previewBitmap = onLoadPreview(selectedKey)
            onSelectKey(selectedKey)
        }

        val alignment = when (cropMode) {
            WallpaperCropMode.TOP_FOCUS -> Alignment.TopCenter
            WallpaperCropMode.BOTTOM_FOCUS -> Alignment.BottomCenter
            WallpaperCropMode.CENTER_CROP -> Alignment.Center
        }

        val isFav = selectedKey in favoriteKeys

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(NexusTokens.drawerBackground(theme, 0.96f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = NexusTokens.HorizontalPadding, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Wallpaper Engine", style = MaterialTheme.typography.titleLarge, color = theme.textPrimary)
                        Text("AMOLED gallery · Photo Picker · Palette extraction", style = MaterialTheme.typography.labelSmall, color = theme.textSecondary)
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onPickLocalPhoto, modifier = Modifier.size(34.dp)) {
                            Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Pick photo from gallery", tint = theme.primary, modifier = Modifier.size(19.dp))
                        }
                        NexusCloseButton(onClick = onClose, contentDescription = "Close wallpaper engine")
                    }
                }

                // Live Preview Card + Crop Framing
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .width(126.dp)
                            .aspectRatio(9f / 19f)
                            .clip(RoundedCornerShape(22.dp))
                            .background(innerFill)
                            .border(1.dp, borderColor, RoundedCornerShape(22.dp))
                    ) {
                        previewBitmap?.let { bmp ->
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Wallpaper preview",
                                contentScale = ContentScale.Crop,
                                alignment = alignment,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        IconButton(
                            onClick = { onToggleFavorite(selectedKey) },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(6.dp)
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.52f))
                        ) {
                            Icon(
                                imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Toggle favorite wallpaper",
                                tint = if (isFav) theme.primary else Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = formatWallpaperLabel(selectedKey),
                            style = MaterialTheme.typography.titleMedium,
                            color = theme.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            WallpaperCropMode.entries.forEach { mode ->
                                val active = cropMode == mode
                                val modeShape = RoundedCornerShape(NexusTokens.ChipCornerRadius)
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (active) NexusTokens.onAccent(theme) else theme.textSecondary,
                                    modifier = Modifier
                                        .clip(modeShape)
                                        .background(if (active) theme.primary else innerFill)
                                        .border(1.dp, if (active) theme.primary else borderColor, modeShape)
                                        .clickable { cropMode = mode }
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Button(
                            onClick = { onApplyWallpaper(selectedKey, WallpaperTarget.HOME, cropMode) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = theme.primary,
                                contentColor = NexusTokens.onAccent(theme)
                            )
                        ) {
                            Text("Apply Home Screen", style = MaterialTheme.typography.labelLarge)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(innerFill)
                                    .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                                    .clickable { onApplyWallpaper(selectedKey, WallpaperTarget.LOCK, cropMode) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Lock", style = MaterialTheme.typography.labelLarge, color = theme.textPrimary)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(innerFill)
                                    .border(1.dp, borderColor, RoundedCornerShape(12.dp))
                                    .clickable { onApplyWallpaper(selectedKey, WallpaperTarget.BOTH, cropMode) }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Both", style = MaterialTheme.typography.labelLarge, color = theme.textPrimary)
                            }
                        }
                    }
                }

                // Dynamic Color Extraction Preview
                previewPalette?.let { palette ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(innerFill)
                            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Palette, contentDescription = null, tint = palette.primaryAccent, modifier = Modifier.size(17.dp))
                                Text("Extracted Palette", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                            }
                            if (appliedPalette != null) {
                                Text(
                                    text = "Reset",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = theme.textSecondary,
                                    modifier = Modifier.clickable(onClick = onResetPalette)
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PaletteSwatch("Dominant", palette.dominant)
                            PaletteSwatch("Accent", palette.primaryAccent)
                            PaletteSwatch("Secondary", palette.secondaryAccent)
                            PaletteSwatch("Surface", palette.surface)
                        }
                        Button(
                            onClick = { onApplyPalette(palette) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.primaryAccent,
                                contentColor = NexusTokens.BackgroundAmoled
                            )
                        ) {
                            Text("Apply Extracted Colors", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                // AMOLED Collection
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("AMOLED Collection", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        WallpaperPresetId.entries.forEach { preset ->
                            val key = "preset:${preset.name}"
                            val selected = key == selectedKey
                            Box(
                                modifier = Modifier
                                    .width(96.dp)
                                    .height(152.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(
                                        Brush.linearGradient(
                                            listOf(
                                                Color(preset.startArgb.toInt()),
                                                Color(preset.midArgb.toInt()),
                                                Color(preset.accentArgb.toInt()).copy(alpha = 0.65f)
                                            )
                                        )
                                    )
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) theme.primary else borderColor,
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .clickable { selectedKey = key }
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = preset.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.align(Alignment.BottomStart)
                                )
                            }
                        }
                    }
                }

                if (localKeys.isNotEmpty()) {
                    WallpaperKeyStrip(
                        title = "Local Photos",
                        keys = localKeys,
                        selectedKey = selectedKey,
                        onLoadPreview = onLoadPreview,
                        onSelect = { selectedKey = it }
                    )
                }

                if (favoriteKeys.isNotEmpty()) {
                    WallpaperKeyStrip(
                        title = "Favorites",
                        keys = favoriteKeys.toList(),
                        selectedKey = selectedKey,
                        onLoadPreview = onLoadPreview,
                        onSelect = { selectedKey = it }
                    )
                }

                if (historyKeys.isNotEmpty()) {
                    WallpaperKeyStrip(
                        title = "Recent History",
                        keys = historyKeys.take(8),
                        selectedKey = selectedKey,
                        onLoadPreview = onLoadPreview,
                        onSelect = { selectedKey = it }
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun WallpaperKeyStrip(
    title: String,
    keys: List<String>,
    selectedKey: String,
    onLoadPreview: suspend (String) -> Bitmap?,
    onSelect: (String) -> Unit
) {
    val theme = LocalNexusThemeSpec.current
    val borderColor = NexusTokens.borderColor(theme)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            keys.forEach { key ->
                var bmp by remember(key) { mutableStateOf<Bitmap?>(null) }
                LaunchedEffect(key) { bmp = onLoadPreview(key) }
                val selected = key == selectedKey
                Box(
                    modifier = Modifier
                        .width(86.dp)
                        .height(132.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(NexusTokens.innerCardFill(theme))
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) theme.primary else borderColor,
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable { onSelect(key) }
                ) {
                    bmp?.let {
                        Image(
                            bitmap = it.asImageBitmap(),
                            contentDescription = formatWallpaperLabel(key),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PaletteSwatch(label: String, color: Color) {
    val theme = LocalNexusThemeSpec.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(color)
                .border(1.dp, NexusTokens.borderColor(theme), CircleShape)
        )
        Text(label, style = MaterialTheme.typography.labelSmall, color = theme.textSecondary)
    }
}

private fun formatWallpaperLabel(key: String): String = when {
    key.startsWith("preset:") -> {
        val name = key.removePrefix("preset:")
        WallpaperPresetId.entries.firstOrNull { it.name == name }?.title ?: name
    }
    key.startsWith("file:") -> key.removePrefix("file:").substringBefore(".")
    else -> key
}
