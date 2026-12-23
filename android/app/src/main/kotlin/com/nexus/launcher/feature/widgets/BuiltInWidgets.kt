package com.nexus.launcher.feature.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nexus.launcher.core.data.DeviceStatus
import com.nexus.launcher.core.data.LauncherWidgetConfig
import com.nexus.launcher.core.data.MediaPlaybackState
import com.nexus.launcher.core.data.UpcomingCalendarEvent
import com.nexus.launcher.core.data.WeatherUiState
import com.nexus.launcher.core.design.NexusProgressBar
import com.nexus.launcher.core.design.NexusTokens
import com.nexus.launcher.core.theme.LocalNexusThemeSpec
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val WIDGET_TIME_24H: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val WIDGET_TIME_12H: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm")
private val WIDGET_PERIOD_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("a")
private val WIDGET_FULL_DAY_DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE, MMM d")
private val WIDGET_WEEKDAY_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEEE")
private val WIDGET_MONTH_DAY_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM d")
private val WIDGET_YEAR_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy")
private val WIDGET_MONTH_YEAR_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("MMMM yyyy")
private val WIDGET_EVENT_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("EEE HH:mm")
private val CALENDAR_WEEK_HEADERS = listOf("M", "T", "W", "T", "F", "S", "S")
private val ANALOG_TICK_COS = FloatArray(12) { i -> cos((i * 30.0 - 90.0) * (PI / 180.0)).toFloat() }
private val ANALOG_TICK_SIN = FloatArray(12) { i -> sin((i * 30.0 - 90.0) * (PI / 180.0)).toFloat() }

@Composable
fun DigitalClockWidgetContent(
    now: LocalDateTime,
    config: LauncherWidgetConfig
) {
    val theme = LocalNexusThemeSpec.current
    val timeText = remember(now, config.use24Hour) {
        now.format(if (config.use24Hour) WIDGET_TIME_24H else WIDGET_TIME_12H)
    }
    val period = remember(now, config.use24Hour) {
        if (config.use24Hour) "" else now.format(WIDGET_PERIOD_FMT)
    }
    val dateText = remember(now) { now.format(WIDGET_FULL_DAY_DATE_FMT) }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = timeText,
                style = MaterialTheme.typography.displayMedium,
                color = theme.textPrimary
            )
            if (period.isNotEmpty()) {
                Text(
                    text = period,
                    style = MaterialTheme.typography.titleMedium,
                    color = theme.textSecondary,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }
        }
        if (config.showSecondsOrSubtitle) {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = dateText,
                style = MaterialTheme.typography.bodyMedium,
                color = theme.textSecondary
            )
        }
    }
}

@Composable
fun AnalogClockWidgetContent(
    now: LocalDateTime,
    config: LauncherWidgetConfig
) {
    val theme = LocalNexusThemeSpec.current
    val primary = theme.primary
    val onSurface = theme.textPrimary
    val muted = theme.textSecondary

    Row(
        modifier = Modifier.fillMaxSize(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Canvas(modifier = Modifier.size(100.dp)) {
            val radius = size.minDimension / 2f
            val center = Offset(size.width / 2f, size.height / 2f)

            drawCircle(
                color = muted.copy(alpha = 0.25f),
                radius = radius - 2f,
                center = center,
                style = Stroke(width = 2.2f)
            )
            for (i in 0 until 12) {
                val c = ANALOG_TICK_COS[i]
                val s = ANALOG_TICK_SIN[i]
                val inner = radius - if (i % 3 == 0) 14f else 9f
                val outer = radius - 5f
                drawLine(
                    color = if (i % 3 == 0) onSurface else muted.copy(alpha = 0.50f),
                    start = Offset(center.x + inner * c, center.y + inner * s),
                    end = Offset(center.x + outer * c, center.y + outer * s),
                    strokeWidth = if (i % 3 == 0) 2.8f else 1.6f,
                    cap = StrokeCap.Round
                )
            }

            val hourAngle = (((now.hour % 12) + now.minute / 60f) * 30.0 - 90.0) * (PI / 180.0)
            val minuteAngle = (now.minute * 6.0 - 90.0) * (PI / 180.0)

            drawLine(
                color = onSurface,
                start = center,
                end = Offset(
                    center.x + (radius * 0.48f * cos(hourAngle)).toFloat(),
                    center.y + (radius * 0.48f * sin(hourAngle)).toFloat()
                ),
                strokeWidth = 4.6f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = primary,
                start = center,
                end = Offset(
                    center.x + (radius * 0.72f * cos(minuteAngle)).toFloat(),
                    center.y + (radius * 0.72f * sin(minuteAngle)).toFloat()
                ),
                strokeWidth = 3.2f,
                cap = StrokeCap.Round
            )
            drawCircle(color = primary, radius = 4.2f, center = center)
        }

        val weekdayLabel = remember(now) { now.format(WIDGET_WEEKDAY_FMT) }
        val monthDayLabel = remember(now) { now.format(WIDGET_MONTH_DAY_FMT) }
        val yearLabel = remember(now) { now.format(WIDGET_YEAR_FMT) }
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                text = weekdayLabel,
                style = MaterialTheme.typography.titleMedium,
                color = onSurface
            )
            Text(
                text = monthDayLabel,
                style = MaterialTheme.typography.bodyMedium,
                color = primary
            )
            if (config.showSecondsOrSubtitle) {
                Text(
                    text = yearLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = muted
                )
            }
        }
    }
}

@Composable
fun CalendarWidgetContent(
    today: LocalDate,
    hasCalendarPermission: Boolean,
    upcomingEvents: List<UpcomingCalendarEvent>,
    onRequestCalendarPermission: () -> Unit
) {
    val theme = LocalNexusThemeSpec.current
    val month = remember(today) { YearMonth.from(today) }
    val monthLabel = remember(month) { month.format(WIDGET_MONTH_YEAR_FMT) }
    val firstDayOffset = remember(month) { month.atDay(1).dayOfWeek.value - 1 } // Mon = 0
    val daysInMonth = month.lengthOfMonth()

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = monthLabel,
                style = MaterialTheme.typography.titleMedium,
                color = theme.textPrimary
            )
            if (!hasCalendarPermission) {
                Text(
                    text = "Allow events",
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.primary,
                    modifier = Modifier.clickable(onClick = onRequestCalendarPermission)
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                CALENDAR_WEEK_HEADERS.forEach { d ->
                    Text(
                        text = d,
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.textSecondary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            val totalCells = ((firstDayOffset + daysInMonth + 6) / 7) * 7
            for (row in 0 until totalCells / 7) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (col in 0 until 7) {
                        val dayNum = row * 7 + col - firstDayOffset + 1
                        val valid = dayNum in 1..daysInMonth
                        val isToday = valid && dayNum == today.dayOfMonth
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(20.dp)
                                .clip(CircleShape)
                                .background(if (isToday) theme.primary else Color.Transparent),
                            contentAlignment = Alignment.Center
                        ) {
                            if (valid) {
                                Text(
                                    text = "$dayNum",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 11.sp
                                    ),
                                    color = if (isToday) NexusTokens.onAccent(theme) else theme.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        if (hasCalendarPermission && upcomingEvents.isNotEmpty()) {
            val next = upcomingEvents.first()
            val eventTime = remember(next.allDay, next.start) {
                if (next.allDay) "All day" else next.start.format(WIDGET_EVENT_FMT)
            }
            Text(
                text = "Next: ${next.title} · $eventTime",
                style = MaterialTheme.typography.labelSmall,
                color = theme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        } else if (hasCalendarPermission) {
            Text(
                text = "No upcoming events in the next 7 days",
                style = MaterialTheme.typography.labelSmall,
                color = theme.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun WeatherWidgetContent(
    weatherState: WeatherUiState,
    onConfigureLocation: () -> Unit,
    onRefresh: () -> Unit
) {
    val theme = LocalNexusThemeSpec.current
    when (weatherState) {
        WeatherUiState.Unconfigured -> {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(onClick = onConfigureLocation),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = theme.primary, modifier = Modifier.size(18.dp))
                    Text(
                        text = "Weather unavailable",
                        style = MaterialTheme.typography.titleMedium,
                        color = theme.textPrimary
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Tap to configure coordinates for live Open-Meteo forecasts.",
                    style = MaterialTheme.typography.labelMedium,
                    color = theme.textSecondary
                )
            }
        }
        WeatherUiState.Loading -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center
            ) {
                Text("Loading live weather...", style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
                Spacer(modifier = Modifier.height(8.dp))
                NexusProgressBar(progress = 0.45f)
            }
        }
        is WeatherUiState.Error -> {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Weather offline",
                        style = MaterialTheme.typography.titleMedium,
                        color = theme.textPrimary
                    )
                    IconButton(onClick = onRefresh, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Retry weather", tint = theme.primary, modifier = Modifier.size(16.dp))
                    }
                }
                Text(
                    text = weatherState.message,
                    style = MaterialTheme.typography.labelMedium,
                    color = theme.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        is WeatherUiState.Ready -> {
            val snap = weatherState.snapshot
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = snap.locationLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = theme.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${snap.temperatureC.toInt()}° · ${snap.conditionLabel}",
                            style = MaterialTheme.typography.titleLarge,
                            color = theme.textPrimary
                        )
                    }
                    IconButton(onClick = onRefresh, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh weather", tint = theme.primary, modifier = Modifier.size(16.dp))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Feels ${snap.apparentTempC.toInt()}° · ${snap.humidityPercent}% RH",
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.textSecondary
                    )
                    Text(
                        text = "Wind ${snap.windKmh.toInt()} km/h",
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun BatteryWidgetContent(status: DeviceStatus) {
    val theme = LocalNexusThemeSpec.current
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (status.isCharging) "Charging" else "On battery",
                style = MaterialTheme.typography.labelSmall,
                color = theme.textSecondary
            )
            Icon(
                imageVector = if (status.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryFull,
                contentDescription = null,
                tint = theme.primary,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = "${status.batteryPercent}%",
            style = MaterialTheme.typography.headlineMedium,
            color = theme.textPrimary
        )
        NexusProgressBar(
            progress = (status.batteryPercent / 100f).coerceIn(0f, 1f),
            height = 5.dp
        )
    }
}

@Composable
fun SystemMonitorWidgetContent(status: DeviceStatus) {
    val theme = LocalNexusThemeSpec.current
    val usedRamRatio = if (status.availableRamMb != null && status.totalRamMb != null && status.totalRamMb > 0L) {
        ((status.totalRamMb - status.availableRamMb).toFloat() / status.totalRamMb.toFloat()).coerceIn(0f, 1f)
    } else null

    val storageFree = status.availableStorageGb?.let { String.format(Locale.US, "%.0f GB free", it) } ?: "N/A"

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "System",
            style = MaterialTheme.typography.labelSmall,
            color = theme.textSecondary
        )
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = status.availableRamMb?.let { String.format(Locale.US, "%.1f GB RAM free", it / 1024f) }
                    ?: "RAM unavailable",
                style = MaterialTheme.typography.labelLarge,
                color = theme.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (usedRamRatio != null) {
                NexusProgressBar(progress = usedRamRatio, height = 5.dp)
            }
        }
        Text(
            text = "$storageFree · ${status.cpuAbi}",
            style = MaterialTheme.typography.labelSmall,
            color = theme.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun MusicWidgetContent(
    media: MediaPlaybackState,
    onRequestMediaAccess: () -> Unit,
    onPrevious: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit
) {
    val theme = LocalNexusThemeSpec.current

    if (!media.hasPermission) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .clickable(onClick = onRequestMediaAccess),
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = theme.primary, modifier = Modifier.size(18.dp))
                Text(
                    text = "Enable Media Access",
                    style = MaterialTheme.typography.titleMedium,
                    color = theme.textPrimary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Tap to allow Notification Listener access so active tracks and controls appear here.",
                style = MaterialTheme.typography.labelMedium,
                color = theme.textSecondary
            )
        }
        return
    }

    if (!media.hasActiveSession) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Nothing playing",
                style = MaterialTheme.typography.titleMedium,
                color = theme.textPrimary
            )
            Text(
                text = "Start playback in your music app to display live controls.",
                style = MaterialTheme.typography.labelMedium,
                color = theme.textSecondary
            )
        }
        return
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NexusTokens.innerCardFill(theme))
                    .border(1.dp, NexusTokens.borderColor(theme), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                val artBitmap = remember(media.albumArt) { media.albumArt?.asImageBitmap() }
                if (artBitmap != null) {
                    Image(
                        bitmap = artBitmap,
                        contentDescription = media.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = theme.primary, modifier = Modifier.size(20.dp))
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = media.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = theme.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = media.artist,
                    style = MaterialTheme.typography.labelMedium,
                    color = theme.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPrevious, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = theme.textSecondary, modifier = Modifier.size(18.dp))
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(theme.primary)
                        .clickable(onClick = onTogglePlayPause),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (media.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (media.isPlaying) "Pause" else "Play",
                        tint = NexusTokens.onAccent(theme),
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onNext, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = theme.textSecondary, modifier = Modifier.size(18.dp))
                }
            }
        }
        if (media.durationMs > 0L) {
            val progress = (media.positionMs.toFloat() / media.durationMs.toFloat()).coerceIn(0f, 1f)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(formatWidgetMs(media.positionMs), style = MaterialTheme.typography.labelSmall, color = theme.textSecondary)
                NexusProgressBar(progress = progress, height = 4.dp, modifier = Modifier.weight(1f))
                Text(formatWidgetMs(media.durationMs), style = MaterialTheme.typography.labelSmall, color = theme.textSecondary)
            }
        }
    }
}

private fun formatWidgetMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    return String.format(Locale.US, "%d:%02d", totalSec / 60L, totalSec % 60L)
}
