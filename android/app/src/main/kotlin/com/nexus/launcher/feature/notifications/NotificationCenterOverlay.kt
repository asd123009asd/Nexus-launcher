package com.nexus.launcher.feature.notifications

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexus.launcher.core.data.LauncherNotificationItem
import com.nexus.launcher.core.data.NotificationFeedState
import com.nexus.launcher.core.motion.LocalNexusMotion
import com.nexus.launcher.core.motion.MotionEngine
import com.nexus.launcher.core.theme.LocalNexusThemeSpec
import com.nexus.launcher.feature.settings.SettingsSectionCard
import com.nexus.launcher.feature.settings.SettingsToggleRow
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun NotificationCenterOverlay(
    visible: Boolean,
    feed: NotificationFeedState,
    groupedByApp: Boolean,
    redactSensitive: Boolean,
    onToggleGrouped: (Boolean) -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleRedact: (Boolean) -> Unit,
    onOpenPermissionSettings: () -> Unit,
    onOpenNotification: (String) -> Unit,
    onDismissNotification: (String) -> Unit,
    onClearAll: () -> Unit,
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
                        Text("Notification Center", style = MaterialTheme.typography.titleLarge, color = theme.textPrimary)
                        Text(
                            "${feed.items.size} active · Local memory only",
                            style = MaterialTheme.typography.labelMedium,
                            color = theme.textSecondary
                        )
                    }
                    Row {
                        if (feed.items.any { it.isClearable }) {
                            IconButton(onClick = onClearAll) {
                                Icon(Icons.Rounded.DeleteSweep, contentDescription = "Clear dismissible notifications", tint = theme.primary)
                            }
                        }
                        IconButton(onClick = onClose) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close notifications", tint = theme.textPrimary)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Explicit consent & privacy controls
                    SettingsSectionCard(
                        title = "Privacy & Access",
                        subtitle = "Zero cloud upload · Notification text is never saved to disk"
                    ) {
                        SettingsToggleRow(
                            label = "Enable Notification Center",
                            description = "Optional local view powered by NotificationListenerService",
                            checked = feed.isEnabledByUser,
                            onCheckedChange = onToggleEnabled
                        )
                        SettingsToggleRow(
                            label = "Redact private notifications",
                            description = "Hide body text for private/secret system notifications",
                            checked = redactSensitive,
                            onCheckedChange = onToggleRedact
                        )
                        SettingsToggleRow(
                            label = "Group by application",
                            checked = groupedByApp,
                            onCheckedChange = onToggleGrouped
                        )
                    }

                    if (!feed.hasPermission) {
                        SettingsSectionCard(
                            title = "Notification Access Required",
                            subtitle = "Explicit user consent required by Android"
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Rounded.Security, contentDescription = null, tint = theme.primary, modifier = Modifier.size(20.dp))
                                Text(
                                    "To show notification cards or dismiss alerts, Android requires granting Notification Access to NEXUS Launcher. Notifications stay in device memory only and are cleared immediately if access is revoked or disabled. On ColorOS devices, if notifications stop after a reboot or force-stop, re-check Notification Access and allow background activity in App Info.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = theme.textSecondary
                                )
                            }
                            Button(onClick = onOpenPermissionSettings, modifier = Modifier.fillMaxWidth()) {
                                Text("Open Notification Access Settings")
                            }
                        }
                    } else if (!feed.isEnabledByUser) {
                        SettingsSectionCard(
                            title = "Notification Center Paused",
                            subtitle = "Access is granted, but local display is turned off."
                        ) {
                            Text(
                                "Toggle \"Enable Notification Center\" above to show active notifications.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = theme.textSecondary
                            )
                        }
                    } else if (!feed.isConnected) {
                        SettingsSectionCard(
                            title = "Waiting for listener connection",
                            subtitle = "Android may rebind the notification listener after permissions change."
                        ) {
                            OutlinedButton(onClick = onOpenPermissionSettings, modifier = Modifier.fillMaxWidth()) {
                                Text("Review Notification Access")
                            }
                        }
                    } else if (feed.items.isEmpty()) {
                        SettingsSectionCard(title = "All clear", subtitle = "No active notifications right now.") {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Notifications, contentDescription = null, tint = theme.textSecondary)
                                Text(
                                    "Incoming notifications will appear here in local memory while NEXUS is running.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = theme.textSecondary
                                )
                            }
                        }
                    } else {
                        if (groupedByApp) {
                            val grouped = feed.items.groupBy { it.appLabel }
                            grouped.forEach { (appLabel, items) ->
                                SettingsSectionCard(
                                    title = appLabel,
                                    subtitle = "${items.size} notification(s)"
                                ) {
                                    items.forEach { item ->
                                        NotificationCardRow(
                                            item = item,
                                            onOpen = { onOpenNotification(item.key) },
                                            onDismiss = { onDismissNotification(item.key) }
                                        )
                                    }
                                }
                            }
                        } else {
                            feed.items.forEach { item ->
                                NotificationCardRow(
                                    item = item,
                                    onOpen = { onOpenNotification(item.key) },
                                    onDismiss = { onDismissNotification(item.key) }
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                }
            }
        }
    }
}

@Composable
private fun NotificationCardRow(
    item: LauncherNotificationItem,
    onOpen: () -> Unit,
    onDismiss: () -> Unit
) {
    val theme = LocalNexusThemeSpec.current
    val timeText = Instant.ofEpochMilli(item.postTimeMillis)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("HH:mm"))

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(theme.elevatedSurface)
            .border(1.dp, theme.border, RoundedCornerShape(16.dp))
            .clickable(enabled = item.hasContentIntent, onClick = onOpen)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(theme.primary.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                item.appLabel.take(1).uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = theme.primary
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.labelLarge,
                    color = theme.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    timeText,
                    style = MaterialTheme.typography.labelMedium,
                    color = theme.textSecondary
                )
            }
            if (item.body.isNotBlank()) {
                Text(
                    item.body,
                    style = MaterialTheme.typography.bodyMedium,
                    color = theme.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                if (item.isOngoing) "${item.appLabel} · Ongoing" else item.appLabel,
                style = MaterialTheme.typography.labelMedium,
                color = theme.primary
            )
        }
        if (item.isClearable) {
            IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Dismiss notification",
                    tint = theme.textSecondary,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}
