package com.nexus.launcher.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nexus.launcher.core.design.NexusMonoStyle
import com.nexus.launcher.core.design.NexusPrimaryButton
import com.nexus.launcher.core.design.NexusSecondaryButton
import com.nexus.launcher.core.design.NexusTokens
import com.nexus.launcher.core.permissions.WriteSettingsPermissionState
import com.nexus.launcher.core.permissions.WriteSettingsPermissionUiState
import com.nexus.launcher.core.theme.LocalNexusThemeSpec

/**
 * Dedicated Modify System Settings (`WRITE_SETTINGS`) permission card reconstructed in the
 * original NEXUS React demo aesthetic (`SettingsSectionCard` + `innerCardFill` + `12dp` CTAs).
 */
@Composable
fun ModifySystemSettingsCard(
    permissionState: WriteSettingsPermissionUiState,
    onGrantPermission: () -> Unit,
    onRecheckStatus: () -> Unit,
    onOpenAppDetails: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val theme = LocalNexusThemeSpec.current
    val badgeBg = when (permissionState.state) {
        WriteSettingsPermissionState.GRANTED,
        WriteSettingsPermissionState.NOT_REQUIRED -> NexusTokens.activeTileFill(theme)
        WriteSettingsPermissionState.REQUESTING -> theme.secondary.copy(alpha = 0.18f)
        WriteSettingsPermissionState.UNAVAILABLE -> theme.accent.copy(alpha = 0.18f)
        WriteSettingsPermissionState.NOT_GRANTED -> NexusTokens.innerCardFill(theme)
    }
    val badgeBorder = when (permissionState.state) {
        WriteSettingsPermissionState.GRANTED,
        WriteSettingsPermissionState.NOT_REQUIRED -> NexusTokens.activeTileBorder(theme)
        WriteSettingsPermissionState.REQUESTING -> theme.secondary.copy(alpha = 0.42f)
        WriteSettingsPermissionState.UNAVAILABLE -> theme.accent.copy(alpha = 0.45f)
        WriteSettingsPermissionState.NOT_GRANTED -> NexusTokens.borderColor(theme)
    }
    val badgeText = when (permissionState.state) {
        WriteSettingsPermissionState.GRANTED,
        WriteSettingsPermissionState.NOT_REQUIRED -> theme.primary
        WriteSettingsPermissionState.REQUESTING -> theme.secondary
        WriteSettingsPermissionState.UNAVAILABLE -> theme.accent
        WriteSettingsPermissionState.NOT_GRANTED -> theme.textSecondary
    }

    SettingsSectionCard(
        title = "Modify System Settings",
        subtitle = "Optional WRITE_SETTINGS special app access · Android ${permissionState.androidRelease} (API ${permissionState.sdkInt})",
        modifier = modifier
    ) {
        // Status + active package banner
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(NexusTokens.innerCardFill(theme))
                .border(1.dp, NexusTokens.borderColor(theme), RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "System brightness access",
                    style = MaterialTheme.typography.titleSmall,
                    color = theme.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = permissionState.state.label,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = badgeText,
                    modifier = Modifier
                        .clip(RoundedCornerShape(NexusTokens.ChipCornerRadius))
                        .background(badgeBg)
                        .border(1.dp, badgeBorder, RoundedCornerShape(NexusTokens.ChipCornerRadius))
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
            Text(
                text = when (permissionState.state) {
                    WriteSettingsPermissionState.GRANTED ->
                        "Granted. Control Center's brightness slider updates system screen brightness globally."
                    WriteSettingsPermissionState.NOT_REQUIRED ->
                        "Android ${permissionState.androidRelease} does not require manual WRITE_SETTINGS confirmation."
                    WriteSettingsPermissionState.REQUESTING ->
                        "Returning from Settings refreshes this status automatically."
                    WriteSettingsPermissionState.UNAVAILABLE ->
                        permissionState.launchError
                            ?: "Direct Modify System Settings launch failed on this ROM. Use Retry or open App Info."
                    WriteSettingsPermissionState.NOT_GRANTED ->
                        "Optional. Allows Control Center to adjust system screen brightness. Without it, the slider smoothly adjusts launcher window brightness only."
                },
                style = MaterialTheme.typography.labelMedium,
                color = theme.textSecondary
            )
            if (permissionState.packageName.isNotBlank()) {
                Text(
                    text = "Package: ${permissionState.packageName}",
                    style = NexusMonoStyle,
                    color = theme.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // ColorOS / OEM manual navigation note when not granted
        if (!permissionState.isGranted && permissionState.isOppoOrColorOs) {
            val osLabel = permissionState.colorOsVersion ?: "ColorOS"
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(NexusTokens.innerCardFill(theme))
                    .border(1.dp, NexusTokens.borderColor(theme), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "$osLabel Manual Path",
                    style = MaterialTheme.typography.labelLarge,
                    color = theme.primary
                )
                Text(
                    text = "If ColorOS opens the Special App Access list instead of NEXUS directly: Settings → Apps → Special app access → Modify system settings → NEXUS Launcher → Allow.",
                    style = MaterialTheme.typography.labelMedium,
                    color = theme.textSecondary
                )
            }
        }

        // Primary & Secondary actions matching React demo 12dp CTA buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            when (permissionState.state) {
                WriteSettingsPermissionState.GRANTED -> {
                    NexusSecondaryButton(
                        text = "Manage in Settings",
                        onClick = onOpenAppDetails,
                        modifier = Modifier.weight(1f)
                    )
                    NexusSecondaryButton(
                        text = "Recheck Status",
                        onClick = onRecheckStatus,
                        accentHighlight = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                WriteSettingsPermissionState.NOT_REQUIRED -> {
                    NexusSecondaryButton(
                        text = "Recheck Status",
                        onClick = onRecheckStatus,
                        accentHighlight = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                WriteSettingsPermissionState.UNAVAILABLE -> {
                    NexusPrimaryButton(
                        text = "Retry",
                        onClick = onGrantPermission,
                        modifier = Modifier.weight(1f)
                    )
                    NexusSecondaryButton(
                        text = "Recheck Status",
                        onClick = onRecheckStatus,
                        modifier = Modifier.weight(1f)
                    )
                }
                WriteSettingsPermissionState.REQUESTING,
                WriteSettingsPermissionState.NOT_GRANTED -> {
                    NexusPrimaryButton(
                        text = if (permissionState.state == WriteSettingsPermissionState.REQUESTING) {
                            "Open Settings Again"
                        } else {
                            "Grant Permission"
                        },
                        onClick = onGrantPermission,
                        modifier = Modifier.weight(1f)
                    )
                    NexusSecondaryButton(
                        text = "Recheck Status",
                        onClick = onRecheckStatus,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
