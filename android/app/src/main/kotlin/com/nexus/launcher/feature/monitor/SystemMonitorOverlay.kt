package com.nexus.launcher.feature.monitor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.nexus.launcher.core.data.DeviceStatus
import com.nexus.launcher.core.data.MemorySample
import com.nexus.launcher.core.data.MonitorRefreshInterval
import com.nexus.launcher.core.data.TelemetrySource
import com.nexus.launcher.core.motion.LocalNexusMotion
import com.nexus.launcher.core.motion.MotionEngine
import com.nexus.launcher.core.theme.LocalNexusThemeSpec
import com.nexus.launcher.feature.settings.SelectableOptionChip
import com.nexus.launcher.feature.settings.SettingsSectionCard
import java.util.Locale

@Composable
fun SystemMonitorOverlay(
    visible: Boolean,
    status: DeviceStatus,
    memoryHistory: List<MemorySample>,
    refreshInterval: MonitorRefreshInterval,
    onSelectRefreshInterval: (MonitorRefreshInterval) -> Unit,
    onRefreshNow: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val motion = LocalNexusMotion.current
    val theme = LocalNexusThemeSpec.current

    AnimatedVisibility(
        visible = visible,
        enter = MotionEngine.overlayEnter(motion.config, motion.systemScale),
        exit = MotionEngine.overlayExit(motion.config, motion.systemScale),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(theme.background.copy(alpha = 0.98f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("System Monitor", style = MaterialTheme.typography.titleLarge, color = theme.textPrimary)
                        Text(
                            "Honest Android API telemetry · No fabricated readings",
                            style = MaterialTheme.typography.labelMedium,
                            color = theme.textSecondary
                        )
                    }
                    Row {
                        IconButton(onClick = onRefreshNow) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh telemetry", tint = theme.primary)
                        }
                        IconButton(onClick = onClose) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close monitor", tint = theme.textPrimary)
                        }
                    }
                }

                // Refresh interval selector
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MonitorRefreshInterval.entries.forEach { option ->
                        SelectableOptionChip(
                            label = "Poll: ${option.label}",
                            selected = refreshInterval == option,
                            onClick = { onSelectRefreshInterval(option) }
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Memory Monitor with historical line chart
                    SettingsSectionCard(
                        title = "Memory Monitor (RAM)",
                        subtitle = "ActivityManager.MemoryInfo · ${memoryHistory.size} samples in RAM"
                    ) {
                        val totalMb = status.totalRamMb
                        val availMb = status.availableRamMb
                        if (totalMb != null && availMb != null && totalMb > 0L) {
                            val usedMb = (totalMb - availMb).coerceAtLeast(0L)
                            val usedRatio = (usedMb.toFloat() / totalMb.toFloat()).coerceIn(0f, 1f)
                            TelemetryRow("Total RAM", formatGbFromMb(totalMb), TelemetrySource.ACTUAL)
                            TelemetryRow("Available RAM", formatGbFromMb(availMb), TelemetrySource.ACTUAL)
                            TelemetryRow(
                                "Estimated in use",
                                "${formatGbFromMb(usedMb)} (${(usedRatio * 100).toInt()}%)",
                                TelemetrySource.ESTIMATE
                            )
                            LinearProgressIndicator(
                                progress = { usedRatio },
                                color = if (status.lowMemory) theme.accent else theme.primary,
                                trackColor = theme.elevatedSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                            if (status.ramThresholdMb != null) {
                                TelemetryRow(
                                    "Low-memory threshold",
                                    "${formatGbFromMb(status.ramThresholdMb)} (${if (status.lowMemory) "LOW" else "OK"})",
                                    TelemetrySource.ACTUAL
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            MemoryHistoryChart(
                                samples = memoryHistory,
                                lineColor = theme.primary,
                                gridColor = theme.border,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(92.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(theme.elevatedSurface)
                                    .border(1.dp, theme.border, RoundedCornerShape(14.dp))
                                    .padding(10.dp)
                            )
                        } else {
                            TelemetryRow("Memory", "Unavailable", TelemetrySource.UNAVAILABLE)
                        }
                    }

                    // Storage Monitor
                    SettingsSectionCard(
                        title = "Storage Monitor",
                        subtitle = "StatFs on internal data partition"
                    ) {
                        val total = status.totalStorageGb
                        val avail = status.availableStorageGb
                        if (total != null && avail != null && total > 0f) {
                            val used = (total - avail).coerceAtLeast(0f)
                            val usedRatio = (used / total).coerceIn(0f, 1f)
                            TelemetryRow("Total storage", String.format(Locale.US, "%.1f GB", total), TelemetrySource.ACTUAL)
                            TelemetryRow("Available storage", String.format(Locale.US, "%.1f GB", avail), TelemetrySource.ACTUAL)
                            TelemetryRow(
                                "Used storage",
                                String.format(Locale.US, "%.1f GB (%d%%)", used, (usedRatio * 100).toInt()),
                                TelemetrySource.ESTIMATE
                            )
                            LinearProgressIndicator(
                                progress = { usedRatio },
                                color = theme.secondary,
                                trackColor = theme.elevatedSurface,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        } else {
                            TelemetryRow("Storage", "Unavailable", TelemetrySource.UNAVAILABLE)
                        }
                    }

                    // Battery Monitor
                    SettingsSectionCard(
                        title = "Battery Monitor",
                        subtitle = "ACTION_BATTERY_CHANGED sticky broadcast"
                    ) {
                        TelemetryRow("Charge level", "${status.batteryPercent}%", TelemetrySource.ACTUAL)
                        TelemetryRow(
                            "Charging state",
                            if (status.isCharging) "Charging (${status.batteryPluggedSource})" else "Discharging",
                            TelemetrySource.ACTUAL
                        )
                        TelemetryRow(
                            "Temperature",
                            status.batteryTempCelsius?.let { String.format(Locale.US, "%.1f °C", it) } ?: "Not exposed",
                            if (status.batteryTempCelsius != null) TelemetrySource.ACTUAL else TelemetrySource.UNAVAILABLE
                        )
                        TelemetryRow("Health", status.batteryHealth, TelemetrySource.ACTUAL)
                        TelemetryRow(
                            "Voltage",
                            status.batteryVoltageMv?.let { "${it} mV" } ?: "Not exposed",
                            if (status.batteryVoltageMv != null) TelemetrySource.ACTUAL else TelemetrySource.UNAVAILABLE
                        )
                        TelemetryRow(
                            "Technology",
                            status.batteryTechnology ?: "Not exposed",
                            if (status.batteryTechnology != null) TelemetrySource.ACTUAL else TelemetrySource.UNAVAILABLE
                        )
                        TelemetryRow("Power draw (watts)", "Restricted by Android", TelemetrySource.UNAVAILABLE)
                    }

                    // CPU & Device Info
                    SettingsSectionCard(
                        title = "Device & CPU Information",
                        subtitle = "Public Build & Runtime APIs"
                    ) {
                        TelemetryRow("Model", "${status.manufacturer.replaceFirstChar { it.uppercase() }} ${status.deviceModel}", TelemetrySource.ACTUAL)
                        TelemetryRow("Android version", "Android ${status.androidVersion} (API ${status.sdkInt})", TelemetrySource.ACTUAL)
                        TelemetryRow(
                            "Kernel version",
                            status.kernelVersion ?: "Restricted",
                            if (status.kernelVersion != null) TelemetrySource.ACTUAL else TelemetrySource.UNAVAILABLE
                        )
                        TelemetryRow("Primary CPU ABI", status.cpuAbi, TelemetrySource.ACTUAL)
                        TelemetryRow("Supported ABIs", status.supportedAbis.joinToString(", "), TelemetrySource.ACTUAL)
                        TelemetryRow("Logical processors", "${status.availableProcessors} cores", TelemetrySource.ACTUAL)
                        TelemetryRow("Hardware / Board", "${status.hardware} · ${status.board}", TelemetrySource.ACTUAL)
                        TelemetryRow("CPU frequency", "Not exposed to standard apps", TelemetrySource.UNAVAILABLE)
                        TelemetryRow("GPU frequency / temp / load", "Not exposed to standard apps", TelemetrySource.UNAVAILABLE)
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }
    }
}

@Composable
private fun TelemetryRow(
    label: String,
    value: String,
    source: TelemetrySource
) {
    val theme = LocalNexusThemeSpec.current
    val badgeColor = when (source) {
        TelemetrySource.ACTUAL -> theme.primary
        TelemetrySource.ESTIMATE -> theme.secondary
        TelemetrySource.UNAVAILABLE -> theme.textSecondary
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = theme.textSecondary)
            Text(value, style = MaterialTheme.typography.labelLarge, color = theme.textPrimary)
        }
        Text(
            text = source.badge,
            style = MaterialTheme.typography.labelMedium,
            color = badgeColor,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(badgeColor.copy(alpha = 0.14f))
                .padding(horizontal = 7.dp, vertical = 3.dp)
        )
    }
}

@Composable
private fun MemoryHistoryChart(
    samples: List<MemorySample>,
    lineColor: androidx.compose.ui.graphics.Color,
    gridColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    if (samples.size < 2) {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                "Collecting RAM history samples...",
                style = MaterialTheme.typography.labelMedium,
                color = LocalNexusThemeSpec.current.textSecondary
            )
        }
        return
    }
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Subtle 25 / 50 / 75% reference lines
        listOf(0.25f, 0.5f, 0.75f).forEach { f ->
            val y = h * f
            drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
        }
        val path = Path()
        val stepX = w / (samples.size - 1).coerceAtLeast(1)
        samples.forEachIndexed { idx, s ->
            val x = idx * stepX
            val y = h - (s.usedPercent.coerceIn(0f, 100f) / 100f) * h
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, color = lineColor, style = Stroke(width = 4f, cap = StrokeCap.Round))
    }
}

private fun formatGbFromMb(mb: Long): String =
    String.format(Locale.US, "%.2f GB", mb / 1024f)
