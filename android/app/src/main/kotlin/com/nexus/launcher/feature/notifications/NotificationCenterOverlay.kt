package com.nexus.launcher.feature.notifications

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexus.launcher.core.data.LauncherNotificationItem
import com.nexus.launcher.core.data.NotificationFeedState
import com.nexus.launcher.core.design.NexusCloseButton
import com.nexus.launcher.core.design.NexusTokens
import com.nexus.launcher.core.motion.LocalNexusMotion
import com.nexus.launcher.core.motion.MotionEngine
import com.nexus.launcher.core.theme.LocalNexusThemeSpec
import com.nexus.launcher.feature.settings.SettingsToggleRow
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Top-anchored floating glass Notification Center matching `demo-notifications.png`:
 * - Same `30dp` panel radius, dimmed scrim, and 220ms slide-down motion as Control Center
 * - Centered privacy consent card with solid accent CTA when Notification Access is absent
 * - Local-memory-only notification feed with grouping, redaction, and ColorOS guidance preserved
 */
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
    val borderColor = NexusTokens.borderColor(theme)
    val innerFill = NexusTokens.innerCardFill(theme)
    val panelShape = RoundedCornerShape(NexusTokens.PanelCornerRadius)

    AnimatedVisibility(
        visible = visible,
        enter = MotionEngine.panelEnter(motion.config, motion.systemScale),
        exit = MotionEngine.panelExit(motion.config, motion.systemScale),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(NexusTokens.scrimColor(theme))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClose
                ),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .padding(horizontal = NexusTokens.PanelOuterPadding, vertical = 10.dp)
                    .heightIn(max = 660.dp)
                    .clip(panelShape)
                    .background(NexusTokens.panelBackground(theme, 0.92f))
                    .border(1.dp, borderColor, panelShape)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        enabled = false
                    ) {}
                    .verticalScroll(rememberScrollState())
                    .padding(NexusTokens.PanelInnerPadding),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Notifications",
                            style = MaterialTheme.typography.titleLarge,
                            color = theme.textPrimary
                        )
                        Text(
                            text = when {
                                !feed.hasPermission -> "Permission required"
                                !feed.isEnabledByUser -> "Local view paused"
                                else -> "${feed.items.size} active · Local memory only"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.textSecondary
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (feed.items.any { it.isClearable }) {
                            IconButton(onClick = onClearAll, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    Icons.Rounded.DeleteSweep,
                                    contentDescription = "Clear dismissible notifications",
                                    tint = theme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        NexusCloseButton(onClick = onClose, contentDescription = "Close notifications")
                    }
                }

                // Consent card matching demo-notifications.png when permission is missing
                if (!feed.hasPermission) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(innerFill)
                            .border(1.dp, borderColor, RoundedCornerShape(20.dp))
                            .padding(horizontal = 18.dp, vertical = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = theme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Text(
                            text = "Notification Listener Consent",
                            style = MaterialTheme.typography.titleMedium,
                            color = theme.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "On Android, NEXUS reads notifications only after you grant explicit NotificationListenerService access. Nothing leaves your device or is saved to disk. On ColorOS devices, if notifications stop after a reboot or force-stop, re-check Notification Access and allow background activity in App Info.",
                            style = MaterialTheme.typography.labelMedium,
                            color = theme.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onOpenPermissionSettings,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = theme.primary,
                                contentColor = NexusTokens.onAccent(theme)
                            )
                        ) {
                            Text(
                                text = "Open Notification Access Settings",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                } else {
                    // Compact privacy toggles when access is granted
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(innerFill)
                            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SettingsToggleRow(
                            label = "Enable Notification Center",
                            checked = feed.isEnabledByUser,
                            onCheckedChange = onToggleEnabled
                        )
                        SettingsToggleRow(
                            label = "Redact private notifications",
                            checked = redactSensitive,
                            onCheckedChange = onToggleRedact
                        )
                        SettingsToggleRow(
                            label = "Group by application",
                            checked = groupedByApp,
                            onCheckedChange = onToggleGrouped
                        )
                    }

                    when {
                        !feed.isEnabledByUser -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(innerFill)
                                    .border(1.dp, borderColor, RoundedCornerShape(18.dp))
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text("Notification Center Paused", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                                Text(
                                    "Toggle \"Enable Notification Center\" above to show active notifications.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = theme.textSecondary
                                )
                            }
                        }
                        !feed.isConnected -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(innerFill)
                                    .border(1.dp, borderColor, RoundedCornerShape(18.dp))
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Waiting for listener connection", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                                Text(
                                    "Android may rebind the notification listener after permissions change.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = theme.textSecondary
                                )
                                OutlinedButton(onClick = onOpenPermissionSettings, modifier = Modifier.fillMaxWidth()) {
                                    Text("Review Notification Access")
                                }
                            }
                        }
                        feed.items.isEmpty() -> {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(innerFill)
                                    .border(1.dp, borderColor, RoundedCornerShape(18.dp))
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Notifications, contentDescription = null, tint = theme.textSecondary, modifier = Modifier.size(18.dp))
                                Column {
                                    Text("All clear", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                                    Text(
                                        "No active notifications right now.",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = theme.textSecondary
                                    )
                                }
                            }
                        }
                        groupedByApp -> {
                            val grouped = feed.items.groupBy { it.appLabel }
                            grouped.forEach { (appLabel, items) ->
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "$appLabel · ${items.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = theme.textSecondary
                                    )
                                    items.forEach { item ->
                                        NotificationCardRow(
                                            item = item,
                                            onOpen = { onOpenNotification(item.key) },
                                            onDismiss = { onDismissNotification(item.key) }
                                        )
                                    }
                                }
                            }
                        }
                        else -> {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                feed.items.forEach { item ->
                                    NotificationCardRow(
                                        item = item,
                                        onOpen = { onOpenNotification(item.key) },
                                        onDismiss = { onDismissNotification(item.key) }
                                    )
                                }
                            }
                        }
                    }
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
            .background(NexusTokens.innerCardFill(theme))
            .border(1.dp, NexusTokens.borderColor(theme), RoundedCornerShape(16.dp))
            .clickable(enabled = item.hasContentIntent, onClick = onOpen)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(NexusTokens.activeTileFill(theme)),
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
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.textSecondary
                )
            }
            if (item.body.isNotBlank()) {
                Text(
                    item.body,
                    style = MaterialTheme.typography.labelMedium,
                    color = theme.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                if (item.isOngoing) "${item.appLabel} · Ongoing" else item.appLabel,
                style = MaterialTheme.typography.labelSmall,
                color = theme.primary
            )
        }
        if (item.isClearable) {
            IconButton(onClick = onDismiss, modifier = Modifier.size(26.dp)) {
                Icon(
                    Icons.Rounded.Close,
                    contentDescription = "Dismiss notification",
                    tint = theme.textSecondary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}
