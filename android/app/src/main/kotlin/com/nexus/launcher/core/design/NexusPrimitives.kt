package com.nexus.launcher.core.design

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.nexus.launcher.core.motion.LocalNexusMotion
import com.nexus.launcher.core.motion.MotionEngine
import com.nexus.launcher.core.theme.LocalNexusThemeSpec

/**
 * Crisp 4dp track / 16dp thumb slider matching `.nexus-range` from the original demo (`src/index.css`).
 * Preserves full accessibility semantics and smooth drag/tap response without Material 3's bulky track.
 */
@Composable
fun NexusSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
    enabled: Boolean = true,
    contentDescriptionLabel: String? = null,
    modifier: Modifier = Modifier
) {
    val theme = LocalNexusThemeSpec.current
    val span = (valueRange.endInclusive - valueRange.start).coerceAtLeast(0.0001f)
    val fraction = ((value - valueRange.start) / span).coerceIn(0f, 1f)
    val trackColor = NexusTokens.progressTrack(theme)
    val activeColor = if (enabled) theme.primary else theme.textSecondary.copy(alpha = 0.45f)
    var widthPx by remember { mutableIntStateOf(0) }

    fun updateFromX(x: Float) {
        if (!enabled || widthPx <= 0) return
        val nextFrac = (x / widthPx.toFloat()).coerceIn(0f, 1f)
        onValueChange(valueRange.start + nextFrac * span)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .onSizeChanged { widthPx = it.width }
            .semantics {
                if (contentDescriptionLabel != null) {
                    contentDescription = contentDescriptionLabel
                }
                progressBarRangeInfo = ProgressBarRangeInfo(value.coerceIn(valueRange.start, valueRange.endInclusive), valueRange)
                if (enabled) {
                    setProgress { targetValue ->
                        onValueChange(targetValue.coerceIn(valueRange.start, valueRange.endInclusive))
                        true
                    }
                }
            }
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectTapGestures { offset -> updateFromX(offset.x) }
            }
            .pointerInput(enabled, valueRange) {
                if (!enabled) return@pointerInput
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    updateFromX(change.position.x)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxWidth().height(20.dp)) {
            val trackH = NexusTokens.SliderTrackHeight.toPx()
            val thumbR = (NexusTokens.SliderThumbSize.toPx() / 2f).coerceAtMost(size.height / 2f)
            val usableW = (size.width - thumbR * 2f).coerceAtLeast(1f)
            val thumbCx = thumbR + usableW * fraction
            val cy = size.height / 2f

            // Background track
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(thumbR, cy - trackH / 2f),
                size = Size(usableW, trackH),
                cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
            )
            // Filled track
            val filledW = (thumbCx - thumbR).coerceAtLeast(0f)
            if (filledW > 0f) {
                drawRoundRect(
                    color = activeColor,
                    topLeft = Offset(thumbR, cy - trackH / 2f),
                    size = Size(filledW, trackH),
                    cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                )
            }
            // Crisp accent thumb
            drawCircle(
                color = activeColor,
                radius = thumbR,
                center = Offset(thumbCx, cy)
            )
        }
    }
}

/**
 * Slim 40x24dp pill toggle switch matching `ToggleRow` in `src/components/WorkspaceSettings.tsx`.
 */
@Composable
fun NexusSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    enabled: Boolean = true,
    contentDescriptionLabel: String? = null,
    modifier: Modifier = Modifier
) {
    val theme = LocalNexusThemeSpec.current
    val motion = LocalNexusMotion.current
    val durMs = (MotionEngine.effectiveDurationMs(motion.config, motion.systemScale) * 0.65f)
        .toInt()
        .coerceIn(0, 180)
    val offTrack = if (theme.isDark) Color(0xFFA3A5B3).copy(alpha = 0.28f) else Color(0xFF5C6170).copy(alpha = 0.26f)
    val trackColor by animateColorAsState(
        targetValue = when {
            !enabled -> offTrack.copy(alpha = 0.16f)
            checked -> theme.primary
            else -> offTrack
        },
        animationSpec = tween(durationMillis = durMs, easing = MotionEngine.HyprlandEasing),
        label = "nexusSwitchTrack"
    )
    val thumbProgress by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = MotionEngine.switchSpec(motion.config, motion.systemScale),
        label = "nexusSwitchThumb"
    )

    Box(
        modifier = modifier
            .width(40.dp)
            .height(24.dp)
            .clip(CircleShape)
            .background(trackColor)
            .semantics {
                if (contentDescriptionLabel != null) {
                    contentDescription = contentDescriptionLabel
                }
            }
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) },
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    val startPx = 4.dp.toPx()
                    val endPx = 20.dp.toPx()
                    translationX = startPx + (endPx - startPx) * thumbProgress
                    shadowElevation = 2.dp.toPx()
                    shape = CircleShape
                    clip = true
                }
                .size(16.dp)
                .background(if (checked && theme.primary == Color.White) Color(0xFF050507) else Color.White)
        )
    }
}

/**
 * Primary 12dp-rounded CTA button matching the React demo's solid accent action controls.
 */
@Composable
fun NexusPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color? = null,
    contentColor: Color? = null
) {
    val theme = LocalNexusThemeSpec.current
    val bg = containerColor ?: theme.primary
    val fg = contentColor ?: NexusTokens.onAccent(theme)
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = bg,
            contentColor = fg,
            disabledContainerColor = NexusTokens.innerCardFill(theme),
            disabledContentColor = theme.textSecondary
        ),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Subtle hairline-bordered 12dp secondary action button matching React demo inner cards & chips.
 */
@Composable
fun NexusSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    accentHighlight: Boolean = false
) {
    val theme = LocalNexusThemeSpec.current
    val shape = RoundedCornerShape(12.dp)
    val bg = if (accentHighlight) NexusTokens.activeTileFill(theme) else NexusTokens.innerCardFill(theme)
    val fg = when {
        !enabled -> theme.textSecondary.copy(alpha = 0.5f)
        accentHighlight -> theme.primary
        else -> theme.textPrimary
    }
    Row(
        modifier = modifier
            .clip(shape)
            .background(bg)
            .then(
                if (accentHighlight) {
                    Modifier.border(1.dp, NexusTokens.glassBorderBrush(theme, accentTint = true), shape)
                } else {
                    Modifier.border(1.dp, NexusTokens.borderColor(theme), shape)
                }
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Thin rounded progress bar matching the Battery, Music, and System cards in the original demo.
 */
@Composable
fun NexusProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = NexusTokens.ProgressTrackHeight,
    fillColor: Color? = null
) {
    val theme = LocalNexusThemeSpec.current
    val clamped = progress.coerceIn(0f, 1f)
    val track = NexusTokens.progressTrack(theme)
    val fill = fillColor ?: theme.primary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(CircleShape)
            .background(track)
    ) {
        if (clamped > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(clamped)
                    .height(height)
                    .clip(CircleShape)
                    .background(fill)
            )
        }
    }
}

/**
 * Subtle circular close button matching the top-right dismiss affordance in demo panels.
 */
@Composable
fun NexusCloseButton(
    onClick: () -> Unit,
    contentDescription: String = "Close",
    modifier: Modifier = Modifier
) {
    val theme = LocalNexusThemeSpec.current
    Box(
        modifier = modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(NexusTokens.innerCardFill(theme))
            .border(1.dp, theme.border, CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = contentDescription,
            tint = theme.textSecondary,
            modifier = Modifier.size(16.dp)
        )
    }
}

