package com.nexus.launcher.feature.home.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.nexus.launcher.core.data.DockAdvancedConfig
import com.nexus.launcher.core.data.DockBackgroundStyle
import com.nexus.launcher.core.design.NexusTokens
import com.nexus.launcher.core.motion.LocalNexusMotion
import com.nexus.launcher.core.motion.MotionEngine
import com.nexus.launcher.core.theme.LocalNexusThemeSpec
import com.nexus.launcher.feature.home.DockAppItem
import kotlin.math.roundToInt

@Composable
fun FloatingDock(
    items: List<DockAppItem>,
    opacity: Float,
    iconSizeDp: Int,
    spacingDp: Int,
    dockHeightDp: Int,
    cornerRadiusDp: Int,
    showLabels: Boolean,
    onAppClick: (String) -> Unit,
    onReorder: (fromIndex: Int, toIndex: Int) -> Unit,
    onOpenDrawer: () -> Unit,
    modifier: Modifier = Modifier,
    advanced: DockAdvancedConfig? = null
) {
    val theme = LocalNexusThemeSpec.current
    val resolvedIconSize = advanced?.iconSizeDp ?: iconSizeDp
    val resolvedSpacing = advanced?.iconSpacingDp ?: spacingDp
    val resolvedHeight = advanced?.heightDp ?: dockHeightDp
    val resolvedRadius = advanced?.cornerRadiusDp ?: cornerRadiusDp
    val resolvedOpacity = advanced?.transparency ?: opacity
    val bgStyle = advanced?.backgroundStyle ?: DockBackgroundStyle.GLASS
    val borderEnabled = advanced?.borderEnabled ?: true
    val borderWidth = if (borderEnabled) (advanced?.borderThicknessDp ?: 1f).dp else 0.dp
    val shadowDp = ((advanced?.shadowIntensity ?: 0.35f) * 18f).dp
    val bounceEnabled = advanced?.bounceAnimation ?: true

    val bgColor = when (bgStyle) {
        DockBackgroundStyle.MINIMAL -> theme.surface.copy(alpha = 0f)
        DockBackgroundStyle.OUTLINE -> theme.surface.copy(alpha = (resolvedOpacity * 0.28f).coerceIn(0f, 0.45f))
        DockBackgroundStyle.GLASS -> NexusTokens.dockSurface(theme, resolvedOpacity)
        DockBackgroundStyle.SOLID -> theme.surface.copy(alpha = (resolvedOpacity + 0.18f).coerceIn(0.68f, 0.99f))
    }

    val shape = RoundedCornerShape(resolvedRadius.dp)
    var draggingIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetX by remember { mutableFloatStateOf(0f) }
    val slotPx = with(LocalDensity.current) { (resolvedIconSize + resolvedSpacing).dp.toPx() }
    val glassSurfaceBrush = remember(theme, resolvedOpacity, bgStyle) {
        if (bgStyle == DockBackgroundStyle.GLASS) NexusTokens.dockSurfaceBrush(theme, resolvedOpacity) else null
    }
    val glassBorderBrush = remember(theme, borderWidth, bgStyle) {
        if (borderWidth > 0.dp && bgStyle == DockBackgroundStyle.GLASS) {
            NexusTokens.glassBorderBrush(theme, accentTint = true)
        } else null
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 440.dp)
            .heightIn(min = resolvedHeight.dp)
            .then(
                if (shadowDp > 0.dp && bgStyle != DockBackgroundStyle.MINIMAL) {
                    Modifier.shadow(shadowDp, shape, ambientColor = theme.background, spotColor = theme.background)
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .then(
                if (glassSurfaceBrush != null) Modifier.background(glassSurfaceBrush)
                else Modifier.background(bgColor)
            )
            .then(
                when {
                    borderWidth <= 0.dp -> Modifier
                    glassBorderBrush != null -> Modifier.border(borderWidth, glassBorderBrush, shape)
                    else -> Modifier.border(borderWidth, NexusTokens.borderColor(theme), shape)
                }
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(resolvedSpacing.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        items.forEachIndexed { index, item ->
            key(item.app.packageName) {
                val isDragging = draggingIndex == index
                Box(
                    modifier = Modifier
                        .zIndex(if (isDragging) 1f else 0f)
                        .graphicsLayer {
                            translationX = if (isDragging) dragOffsetX else 0f
                        }
                        .pointerInput(items.size, index, slotPx) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    draggingIndex = index
                                    dragOffsetX = 0f
                                },
                                onDragEnd = {
                                    draggingIndex = -1
                                    dragOffsetX = 0f
                                },
                                onDragCancel = {
                                    draggingIndex = -1
                                    dragOffsetX = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    dragOffsetX += dragAmount.x
                                    if (slotPx > 0f) {
                                        val shift = (dragOffsetX / slotPx).roundToInt()
                                        val target = (index + shift).coerceIn(0, items.lastIndex)
                                        if (target != index) {
                                            onReorder(index, target)
                                            draggingIndex = target
                                            dragOffsetX = 0f
                                        }
                                    }
                                }
                            )
                        }
                ) {
                    DockAppTile(
                        item = item,
                        iconSizeDp = resolvedIconSize,
                        showLabel = showLabels,
                        isDragging = isDragging,
                        bounceEnabled = bounceEnabled,
                        onClick = { onAppClick(item.app.packageName) }
                    )
                }
            }
        }

        DockDrawerTrigger(
            iconSizeDp = resolvedIconSize,
            showLabel = showLabels,
            bounceEnabled = bounceEnabled,
            onClick = onOpenDrawer
        )
    }
}

@Composable
private fun DockAppTile(
    item: DockAppItem,
    iconSizeDp: Int,
    showLabel: Boolean,
    isDragging: Boolean,
    bounceEnabled: Boolean,
    onClick: () -> Unit
) {
    val theme = LocalNexusThemeSpec.current
    val motion = LocalNexusMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = when {
            !bounceEnabled -> 1f
            isDragging -> 1.12f
            pressed -> 0.89f
            else -> 1f
        },
        animationSpec = MotionEngine.tileScaleSpec(motion.config, motion.systemScale),
        label = "dock-app-scale"
    )
    val iconShape = RoundedCornerShape((iconSizeDp * 0.30f).dp)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(iconSizeDp.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    shadowElevation = if (isDragging) 12.dp.toPx() else 0f
                    shape = iconShape
                    clip = false
                }
                .clip(iconShape)
                .background(NexusTokens.innerCardFill(theme))
                .border(1.dp, NexusTokens.borderColor(theme), iconShape)
                .semantics { contentDescription = item.app.label }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            if (item.icon != null) {
                Image(
                    bitmap = item.icon,
                    contentDescription = item.app.label,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Text(
                    text = item.app.label.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = theme.textPrimary
                )
            }
        }
        if (showLabel) {
            Text(
                text = item.app.label,
                style = MaterialTheme.typography.labelSmall,
                color = theme.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DockDrawerTrigger(
    iconSizeDp: Int,
    showLabel: Boolean,
    bounceEnabled: Boolean,
    onClick: () -> Unit
) {
    val theme = LocalNexusThemeSpec.current
    val motion = LocalNexusMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && bounceEnabled) 0.89f else 1f,
        animationSpec = MotionEngine.tileScaleSpec(motion.config, motion.systemScale),
        label = "dock-drawer-scale"
    )
    val shape = RoundedCornerShape((iconSizeDp * 0.30f).dp)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Box(
            modifier = Modifier
                .size(iconSizeDp.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(shape)
                .background(theme.primary.copy(alpha = NexusTokens.DrawerTriggerBgAlpha))
                .border(1.dp, NexusTokens.glassBorderBrush(theme, accentTint = true), shape)
                .semantics { contentDescription = "Open app drawer" }
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.GridView,
                contentDescription = "Open app drawer",
                tint = theme.primary,
                modifier = Modifier.size((iconSizeDp * 0.42f).dp)
            )
        }
        if (showLabel) {
            Text(
                text = "Apps",
                style = MaterialTheme.typography.labelSmall,
                color = theme.textSecondary
            )
        }
    }
}
