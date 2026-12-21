package com.nexus.launcher.core.design

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
 * Thin rounded progress bar matching the Battery, Music, and System cards in the original demo.
 */
@Composable
fun NexusProgressBar(
    progress: Float,
    modifier: Modifier = Modifier,
    height: Dp = NexusTokens.ProgressTrackHeight,
    fillColor: androidx.compose.ui.graphics.Color? = null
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
