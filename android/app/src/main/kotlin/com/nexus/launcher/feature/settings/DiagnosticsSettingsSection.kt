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
import androidx.compose.ui.unit.dp
import com.nexus.launcher.core.data.DeviceDiagnosticsReport
import com.nexus.launcher.core.data.DiagnosticStatus
import com.nexus.launcher.core.design.NexusPrimaryButton
import com.nexus.launcher.core.design.NexusSecondaryButton
import com.nexus.launcher.core.design.NexusTokens
import com.nexus.launcher.core.permissions.WriteSettingsPermissionUiState
import com.nexus.launcher.core.theme.LocalNexusThemeSpec
import java.util.Locale

@Composable
fun DiagnosticsSettingsSection(
    report: DeviceDiagnosticsReport,
    writeSettingsState: WriteSettingsPermissionUiState = WriteSettingsPermissionUiState(),
    onRefresh: () -> Unit,
    onOpenWriteSettings: () -> Unit = {},
    onRecheckWriteSettings: () -> Unit = {},
    onOpenHomeSettings: () -> Unit,
    onOpenAppDetails: () -> Unit,
    onOpenBatterySettings: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenSystemSettings: () -> Unit
) {
    val theme = LocalNexusThemeSpec.current

    ModifySystemSettingsCard(
        permissionState = writeSettingsState,
        onGrantPermission = onOpenWriteSettings,
        onRecheckStatus = onRecheckWriteSettings,
        onOpenAppDetails = onOpenAppDetails
    )

    // 1. Device & OS Runtime Identity (zero private identifiers)
    SettingsSectionCard(
        title = "Device Information & Diagnostics",
        subtitle = "Detected at runtime · No IMEI, serial, Android ID, or MAC is read"
    ) {
        DiagnosticKeyValueRow("Manufacturer", report.manufacturer)
        DiagnosticKeyValueRow("Device Model", report.deviceModel)
        DiagnosticKeyValueRow("Android Release", report.androidRelease)
        DiagnosticKeyValueRow("SDK Version", "API ${report.sdkInt}")
        DiagnosticKeyValueRow("OS Build ID", report.buildDisplay)
        DiagnosticKeyValueRow("Security Patch", report.securityPatch)
        DiagnosticKeyValueRow(
            label = "ColorOS Version",
            value = report.colorOsVersion,
            valueAccent = report.colorOsVersion != "Unknown"
        )
        DiagnosticKeyValueRow(
            label = "App Version",
            value = "v${report.appVersionName} (code ${report.appVersionCode})"
        )
        DiagnosticKeyValueRow(
            label = "Display & Scale",
            value = "${report.orientationLabel} · ${report.densityDpi} dpi · ${String.format(Locale.US, "%.2fx", report.fontScale)}"
        )
        DiagnosticKeyValueRow("Navigation Mode", report.navigationMode)

        Text(
            text = "NEXUS detects actual Android SDK and build info at runtime and never assumes ColorOS 17 maps to a fixed API level.",
            style = MaterialTheme.typography.labelMedium,
            color = theme.textSecondary
        )

        NexusPrimaryButton(
            text = "Refresh Diagnostics",
            onClick = onRefresh,
            modifier = Modifier.fillMaxWidth()
        )
    }

    // 2. Supported Optional Integrations & Permission Status
    SettingsSectionCard(
        title = "Integrations & Permissions",
        subtitle = "Documented Android API checks only · Unavailable features degrade gracefully"
    ) {
        report.integrations.forEach { item ->
            val statusColor = when (item.status) {
                DiagnosticStatus.GRANTED, DiagnosticStatus.SUPPORTED -> theme.primary
                DiagnosticStatus.NOT_GRANTED, DiagnosticStatus.UNKNOWN -> theme.accent
                DiagnosticStatus.UNSUPPORTED -> theme.textSecondary
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(NexusTokens.innerCardFill(theme))
                    .border(1.dp, NexusTokens.borderColor(theme), RoundedCornerShape(14.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = theme.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = item.status.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = statusColor
                    )
                }
                Text(
                    text = item.detail,
                    style = MaterialTheme.typography.labelMedium,
                    color = theme.textSecondary
                )
            }
        }
    }

    // 3. User-Controlled ColorOS Battery, Auto-Start & Launcher Guide
    SettingsSectionCard(
        title = if (report.isOppoOrOplus) "ColorOS Troubleshooting Guide" else "OEM Battery & Launcher Guide",
        subtitle = "Optional user-controlled settings · NEXUS never bypasses OS restrictions"
    ) {
        TroubleshootingStep(
            step = "1. Default Home & Switching Back",
            body = "Use Default Home Settings below to select NEXUS or return to the stock OPPO launcher anytime. NEXUS never disables or replaces the stock launcher."
        )
        TroubleshootingStep(
            step = "2. Battery & Background Activity",
            body = "If widgets or notifications pause after screen-off, open App Info → Battery usage → allow background activity (user-controlled). NEXUS runs no wake locks or background daemons."
        )
        TroubleshootingStep(
            step = "3. Auto-Launch (ColorOS)",
            body = "On ColorOS devices, Settings → Apps → Auto launch lets you permit NEXUS to restore its optional notification listener after reboot."
        )
        TroubleshootingStep(
            step = "4. Notification Access Reset",
            body = "If Media Center or Notification Center disconnects after a force-stop or system update, toggle NEXUS off and back on inside Notification Access. Notification text stays in memory only."
        )
        TroubleshootingStep(
            step = "5. Home Gesture Transition",
            body = "Some ColorOS builds apply a short transition delay for third-party home apps. Keep System Animations enabled and avoid force-stopping the stock launcher."
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NexusSecondaryButton(
                    text = "Default Home",
                    onClick = onOpenHomeSettings,
                    modifier = Modifier.weight(1f)
                )
                NexusSecondaryButton(
                    text = "App & Battery",
                    onClick = onOpenBatterySettings,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NexusSecondaryButton(
                    text = "Notification Access",
                    onClick = onOpenNotificationAccess,
                    modifier = Modifier.weight(1f)
                )
                NexusSecondaryButton(
                    text = "App Info",
                    onClick = onOpenAppDetails,
                    modifier = Modifier.weight(1f)
                )
            }
            NexusSecondaryButton(
                text = "Open System Settings",
                onClick = onOpenSystemSettings,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun DiagnosticKeyValueRow(
    label: String,
    value: String,
    valueAccent: Boolean = false
) {
    val theme = LocalNexusThemeSpec.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = theme.textSecondary,
            modifier = Modifier.padding(end = 12.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            color = if (valueAccent) theme.primary else theme.textPrimary
        )
    }
}

@Composable
private fun TroubleshootingStep(step: String, body: String) {
    val theme = LocalNexusThemeSpec.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(NexusTokens.innerCardFill(theme))
            .border(1.dp, NexusTokens.borderColor(theme), RoundedCornerShape(12.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(text = step, style = MaterialTheme.typography.labelLarge, color = theme.textPrimary)
        Text(text = body, style = MaterialTheme.typography.labelMedium, color = theme.textSecondary)
    }
}
