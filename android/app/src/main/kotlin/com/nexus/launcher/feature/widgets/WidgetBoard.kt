package com.nexus.launcher.feature.widgets

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.nexus.launcher.core.data.BuiltInWidgetKind
import com.nexus.launcher.core.data.DeviceStatus
import com.nexus.launcher.core.data.LauncherWidgetConfig
import com.nexus.launcher.core.data.MediaPlaybackState
import com.nexus.launcher.core.data.UpcomingCalendarEvent
import com.nexus.launcher.core.data.WeatherLocationConfig
import com.nexus.launcher.core.data.WeatherUiState
import com.nexus.launcher.core.design.NexusTokens
import com.nexus.launcher.core.widgets.AppWidgetHostManager
import java.time.LocalDateTime
import kotlin.math.roundToInt

@Composable
fun WidgetBoard(
    now: LocalDateTime,
    widgets: List<LauncherWidgetConfig>,
    status: DeviceStatus,
    weatherState: WeatherUiState,
    weatherLocation: WeatherLocationConfig,
    hasCalendarPermission: Boolean,
    upcomingEvents: List<UpcomingCalendarEvent>,
    mediaState: MediaPlaybackState,
    appWidgetHostManager: AppWidgetHostManager,
    isEditMode: Boolean,
    onAddBuiltInWidget: (BuiltInWidgetKind) -> Unit,
    onAddAndroidAppWidget: () -> Unit,
    onUpdateWidget: (LauncherWidgetConfig) -> Unit,
    onRemoveWidget: (String) -> Unit,
    onMoveWidget: (Int, Int) -> Unit,
    onSaveWeatherLocation: (WeatherLocationConfig) -> Unit,
    onRefreshWeather: () -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onRequestMediaAccess: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaToggle: () -> Unit,
    onMediaNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editingWidget by remember { mutableStateOf<LauncherWidgetConfig?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }
    var showWeatherDialog by remember { mutableStateOf(false) }

    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(top = 12.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Desktop Widgets",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(NexusTokens.GlassSurface)
                    .border(1.dp, NexusTokens.HairlineBorder, RoundedCornerShape(14.dp))
                    .clickable { showAddDialog = true }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                Text(
                    text = "Add",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        if (widgets.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(NexusTokens.GlassSurface)
                    .border(1.dp, NexusTokens.HairlineBorder, RoundedCornerShape(22.dp))
                    .clickable { showAddDialog = true }
                    .padding(22.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("No widgets on board", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        "Tap Add to place built-in clocks, calendar, live weather, system monitor, media controls, or native Android AppWidgets.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            // Pair consecutive half-width widgets into responsive 2-column rows.
            val rows = remember(widgets) { packWidgetRows(widgets) }
            rows.forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { (index, widget) ->
                        WidgetHostCard(
                            widget = widget,
                            index = index,
                            totalCount = widgets.size,
                            isEditMode = isEditMode,
                            onMove = onMoveWidget,
                            onOpenConfig = { editingWidget = widget },
                            onRemove = { onRemoveWidget(widget.id) },
                            modifier = Modifier.weight(1f)
                        ) {
                            when (widget.kind) {
                                BuiltInWidgetKind.CLOCK_DIGITAL -> DigitalClockWidgetContent(now, widget)
                                BuiltInWidgetKind.CLOCK_ANALOG -> AnalogClockWidgetContent(now, widget)
                                BuiltInWidgetKind.CALENDAR -> CalendarWidgetContent(
                                    today = now.toLocalDate(),
                                    hasCalendarPermission = hasCalendarPermission,
                                    upcomingEvents = upcomingEvents,
                                    onRequestCalendarPermission = onRequestCalendarPermission
                                )
                                BuiltInWidgetKind.WEATHER -> WeatherWidgetContent(
                                    weatherState = weatherState,
                                    onConfigureLocation = { showWeatherDialog = true },
                                    onRefresh = onRefreshWeather
                                )
                                BuiltInWidgetKind.BATTERY -> BatteryWidgetContent(status)
                                BuiltInWidgetKind.SYSTEM_MONITOR -> SystemMonitorWidgetContent(status)
                                BuiltInWidgetKind.MUSIC -> MusicWidgetContent(
                                    media = mediaState,
                                    onRequestMediaAccess = onRequestMediaAccess,
                                    onPrevious = onMediaPrev,
                                    onTogglePlayPause = onMediaToggle,
                                    onNext = onMediaNext
                                )
                                BuiltInWidgetKind.APP_WIDGET -> {
                                    AndroidAppWidgetCard(
                                        appWidgetId = widget.appWidgetId,
                                        appWidgetHostManager = appWidgetHostManager
                                    )
                                }
                            }
                        }
                    }
                    if (rowItems.size == 1 && rowItems.first().second.spanColumns == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddWidgetDialog(
            onSelectBuiltIn = { kind ->
                showAddDialog = false
                onAddBuiltInWidget(kind)
            },
            onSelectAndroidWidget = {
                showAddDialog = false
                onAddAndroidAppWidget()
            },
            onDismiss = { showAddDialog = false }
        )
    }

    editingWidget?.let { current ->
        WidgetCustomizeDialog(
            widget = current,
            onSave = { updated ->
                onUpdateWidget(updated)
                editingWidget = null
            },
            onRemove = {
                onRemoveWidget(current.id)
                editingWidget = null
            },
            onDismiss = { editingWidget = null }
        )
    }

    if (showWeatherDialog) {
        WeatherConfigDialog(
            initial = weatherLocation,
            onSave = { loc ->
                showWeatherDialog = false
                onSaveWeatherLocation(loc)
            },
            onDismiss = { showWeatherDialog = false }
        )
    }
}

@Composable
private fun WidgetHostCard(
    widget: LauncherWidgetConfig,
    index: Int,
    totalCount: Int,
    isEditMode: Boolean,
    onMove: (Int, Int) -> Unit,
    onOpenConfig: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    var cumulativeDrag by remember { mutableFloatStateOf(0f) }
    val shape = RoundedCornerShape(widget.cornerRadiusDp.dp)

    Box(
        modifier = modifier
            .height(widget.heightDp.dp)
            .clip(shape)
            .background(NexusTokens.Surface.copy(alpha = widget.bgOpacity))
            .border(
                width = 1.dp,
                color = if (isEditMode) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f) else NexusTokens.HairlineBorder,
                shape = shape
            )
            .pointerInput(index, totalCount, isEditMode) {
                if (!isEditMode) return@pointerInput
                detectDragGesturesAfterLongPress(
                    onDragStart = { cumulativeDrag = 0f },
                    onVerticalDrag = { _, dragAmount -> cumulativeDrag += dragAmount },
                    onDragEnd = {
                        if (cumulativeDrag < -60f && index > 0) onMove(index, index - 1)
                        else if (cumulativeDrag > 60f && index < totalCount - 1) onMove(index, index + 1)
                        cumulativeDrag = 0f
                    }
                )
            }
            .padding(widget.paddingDp.dp)
    ) {
        content()

        if (isEditMode) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NexusTokens.BackgroundAmoled.copy(alpha = 0.85f))
                    .padding(horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { if (index > 0) onMove(index, index - 1) }, enabled = index > 0, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(15.dp))
                }
                IconButton(onClick = { if (index < totalCount - 1) onMove(index, index + 1) }, enabled = index < totalCount - 1, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(15.dp))
                }
                IconButton(onClick = onOpenConfig, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Configure widget", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(15.dp))
                }
                IconButton(onClick = onRemove, modifier = Modifier.size(28.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Remove widget", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(15.dp))
                }
            }
        }
    }
}

@Composable
private fun AndroidAppWidgetCard(
    appWidgetId: Int,
    appWidgetHostManager: AppWidgetHostManager
) {
    if (appWidgetId < 0 || appWidgetHostManager.getWidgetInfo(appWidgetId) == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "Android widget unavailable",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            appWidgetHostManager.createHostView(ctx, appWidgetId)
                ?: android.widget.TextView(ctx).apply { text = "Widget could not be created." }
        }
    )
}

@Composable
private fun AddWidgetDialog(
    onSelectBuiltIn: (BuiltInWidgetKind) -> Unit,
    onSelectAndroidWidget: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NexusTokens.Surface,
        title = { Text("Add Widget") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BuiltInWidgetKind.entries.filter { it != BuiltInWidgetKind.APP_WIDGET }.forEach { kind ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(NexusTokens.ElevatedSurface)
                            .clickable { onSelectBuiltIn(kind) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(kind.label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                        Text("${kind.defaultHeightDp}dp", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = onSelectAndroidWidget,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = NexusTokens.BackgroundAmoled
                    )
                ) {
                    Text("Pick Native Android Widget")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
private fun WidgetCustomizeDialog(
    widget: LauncherWidgetConfig,
    onSave: (LauncherWidgetConfig) -> Unit,
    onRemove: () -> Unit,
    onDismiss: () -> Unit
) {
    var draft by remember(widget) { mutableStateOf(widget) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NexusTokens.Surface,
        title = { Text("Customize ${widget.kind.label}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Full width (2 cols)")
                    Switch(
                        checked = draft.spanColumns == 2,
                        onCheckedChange = { draft = draft.copy(spanColumns = if (it) 2 else 1) }
                    )
                }
                if (widget.kind == BuiltInWidgetKind.CLOCK_DIGITAL) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("24-hour clock")
                        Switch(
                            checked = draft.use24Hour,
                            onCheckedChange = { draft = draft.copy(use24Hour = it) }
                        )
                    }
                }
                Text("Height: ${draft.heightDp}dp", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = draft.heightDp.toFloat(),
                    onValueChange = { draft = draft.copy(heightDp = it.roundToInt()) },
                    valueRange = 96f..300f
                )
                Text("Opacity: ${(draft.bgOpacity * 100).roundToInt()}%", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = draft.bgOpacity,
                    onValueChange = { draft = draft.copy(bgOpacity = it) },
                    valueRange = 0.25f..0.96f
                )
                Text("Corner radius: ${draft.cornerRadiusDp}dp", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = draft.cornerRadiusDp.toFloat(),
                    onValueChange = { draft = draft.copy(cornerRadiusDp = it.roundToInt()) },
                    valueRange = 10f..34f
                )
                Text("Padding: ${draft.paddingDp}dp", style = MaterialTheme.typography.labelMedium)
                Slider(
                    value = draft.paddingDp.toFloat(),
                    onValueChange = { draft = draft.copy(paddingDp = it.roundToInt()) },
                    valueRange = 8f..24f
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onRemove) {
                Text("Remove", color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            Button(onClick = { onSave(draft) }) { Text("Save") }
        }
    )
}

@Composable
private fun WeatherConfigDialog(
    initial: WeatherLocationConfig,
    onSave: (WeatherLocationConfig) -> Unit,
    onDismiss: () -> Unit
) {
    var label by remember { mutableStateOf(initial.label) }
    var latText by remember { mutableStateOf(initial.latitude?.toString().orEmpty()) }
    var lonText by remember { mutableStateOf(initial.longitude?.toString().orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = NexusTokens.Surface,
        title = { Text("Configure Live Weather") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Uses Open-Meteo HTTPS API with your chosen coordinates (no API key or location permission required).",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text("City label") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = latText,
                    onValueChange = { latText = it },
                    label = { Text("Latitude (e.g. 10.7769)") },
                    singleLine = true
                )
                OutlinedTextField(
                    value = lonText,
                    onValueChange = { lonText = it },
                    label = { Text("Longitude (e.g. 106.7009)") },
                    singleLine = true
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        confirmButton = {
            Button(
                onClick = {
                    val lat = latText.toDoubleOrNull()
                    val lon = lonText.toDoubleOrNull()
                    if (label.isNotBlank() && lat != null && lon != null) {
                        onSave(WeatherLocationConfig(label.trim(), lat, lon))
                    } else {
                        onSave(WeatherLocationConfig())
                    }
                }
            ) {
                Text("Save")
            }
        }
    )
}

private fun packWidgetRows(widgets: List<LauncherWidgetConfig>): List<List<Pair<Int, LauncherWidgetConfig>>> {
    val rows = mutableListOf<List<Pair<Int, LauncherWidgetConfig>>>()
    var i = 0
    while (i < widgets.size) {
        val current = widgets[i]
        if (current.spanColumns == 2 || i == widgets.lastIndex || widgets[i + 1].spanColumns == 2) {
            rows += listOf(i to current)
            i += 1
        } else {
            rows += listOf(i to current, (i + 1) to widgets[i + 1])
            i += 2
        }
    }
    return rows
}
