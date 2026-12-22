package com.nexus.launcher.feature.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Animation
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ColorLens
import androidx.compose.material.icons.rounded.Dock
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.nexus.launcher.core.data.AutomationEvaluation
import com.nexus.launcher.BuildConfig
import com.nexus.launcher.core.data.BackupPreview
import com.nexus.launcher.core.data.DeviceDiagnosticsReport
import com.nexus.launcher.core.data.DockAdvancedConfig
import com.nexus.launcher.core.data.ExtractedPalette
import com.nexus.launcher.core.data.FloatingUtilitiesConfig
import com.nexus.launcher.core.data.GestureConfig
import com.nexus.launcher.core.data.HomeLayoutConfig
import com.nexus.launcher.core.data.LaunchableApp
import com.nexus.launcher.core.data.Phase4Settings
import com.nexus.launcher.core.data.Phase5Settings
import com.nexus.launcher.core.data.PrivacyControlsConfig
import com.nexus.launcher.core.design.NexusCloseButton
import com.nexus.launcher.core.design.NexusTokens
import com.nexus.launcher.core.design.ResolvedAppearance
import com.nexus.launcher.core.motion.LocalNexusMotion
import com.nexus.launcher.core.motion.MotionConfig
import com.nexus.launcher.core.motion.MotionEngine
import com.nexus.launcher.core.permissions.WriteSettingsPermissionUiState
import com.nexus.launcher.core.plugins.NexusPluginSnapshot
import com.nexus.launcher.core.theme.LocalNexusThemeSpec
import com.nexus.launcher.core.theme.NexusThemeSpec
import com.nexus.launcher.core.theme.ThemeMode

enum class SettingsCategory(
    val label: String,
    val keywords: String,
    val icon: ImageVector
) {
    THEMES("Themes", "theme color palette hex rgb dark light amoled dynamic custom preset", Icons.Rounded.ColorLens),
    APPEARANCE("Appearance", "opacity blur dim corner radius border shadow elevation glass font typography", Icons.Rounded.Tune),
    HOME("Home Layout", "grid columns rows icon size spacing margin widget scale dock position", Icons.Rounded.GridView),
    DOCK("Dock", "dock preset glass minimal amoled expressive end4 transparency blur radius height bounce", Icons.Rounded.Dock),
    ANIMATION("Animation", "motion spring stiffness damping duration reduced transition minimal smooth expressive performance", Icons.Rounded.Animation),
    GESTURES("Gestures", "swipe tap long press action drawer search control center launch app", Icons.Rounded.TouchApp),
    PLUGINS("Plugins", "plugin extension module lifecycle built-in trusted", Icons.Rounded.Extension),
    AUTOMATION("Automation", "automation rule schedule night battery conflict preview", Icons.Rounded.AutoAwesome),
    UTILITIES("Utilities", "floating mini player clock overlay quick actions search shortcut", Icons.Rounded.Widgets),
    PRIVACY("Privacy", "privacy permission notifications contacts media listener security", Icons.Rounded.Security),
    DIAGNOSTICS("Diagnostics", "device info diagnostics coloros oppo sdk build version battery auto-start troubleshooting", Icons.Rounded.Smartphone),
    BACKUP("Backup", "export import json restore saf reset default schema version", Icons.Rounded.Save),
    ABOUT("About", "nexus android coloros oppo reno phase 6 version", Icons.Rounded.Info)
}

@Composable
fun SettingsCenterOverlay(
    visible: Boolean,
    phase4: Phase4Settings,
    phase5: Phase5Settings,
    plugins: List<NexusPluginSnapshot>,
    automationLiveEval: AutomationEvaluation,
    automationPreviewEval: AutomationEvaluation,
    hasNotificationAccess: Boolean,
    hasContactsPermission: Boolean,
    hasCalendarPermission: Boolean,
    showDockLabels: Boolean,
    extractedPalette: ExtractedPalette?,
    installedApps: List<LaunchableApp>,
    pendingBackup: BackupPreview?,
    initialCategory: SettingsCategory = SettingsCategory.THEMES,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onApplyThemePreset: (NexusThemeSpec) -> Unit,
    onUpdateCustomThemeSpec: (NexusThemeSpec) -> Unit,
    onSaveCustomTheme: (String, NexusThemeSpec) -> Unit,
    onDeleteSavedTheme: (String) -> Unit,
    onApplyExtractedPalette: () -> Unit,
    onImportThemeJson: () -> Unit,
    onExportThemeJson: () -> Unit,
    onUpdateAppearance: (ResolvedAppearance) -> Unit,
    onUpdateHomeLayout: (HomeLayoutConfig) -> Unit,
    onRestoreDefaultLayout: () -> Unit,
    onUpdateDockAdvanced: (DockAdvancedConfig) -> Unit,
    onToggleDockLabels: (Boolean) -> Unit,
    onUpdateMotion: (MotionConfig) -> Unit,
    onUpdateGestures: (GestureConfig) -> Unit,
    onTogglePlugin: (String, Boolean) -> Unit,
    onToggleAutomationGlobal: (Boolean) -> Unit,
    onToggleAutomationRule: (String, Boolean) -> Unit,
    onEvaluateAutomationNow: () -> Unit,
    onUpdateFloatingUtilities: (FloatingUtilitiesConfig) -> Unit,
    onUpdatePrivacyControls: (PrivacyControlsConfig) -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onRequestContactsPermission: () -> Unit,
    onRequestCalendarPermission: () -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onConfirmRestoreBackup: (BackupPreview) -> Unit,
    onDismissBackupPreview: () -> Unit,
    onResetAll: () -> Unit,
    diagnostics: DeviceDiagnosticsReport = DeviceDiagnosticsReport(),
    writeSettingsState: WriteSettingsPermissionUiState = WriteSettingsPermissionUiState(),
    onOpenWriteSettings: () -> Unit = {},
    onRecheckWriteSettings: () -> Unit = {},
    onRefreshDiagnostics: () -> Unit = {},
    onSetDefaultLauncher: () -> Unit = {},
    onOpenAppDetails: () -> Unit = {},
    onOpenBatterySettings: () -> Unit = {},
    onOpenSystemSettings: () -> Unit = {},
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
        var selectedCategory by remember(initialCategory) { mutableStateOf(initialCategory) }
        var searchQuery by remember { mutableStateOf("") }

        val matchingCategories = remember(searchQuery) {
            if (searchQuery.isBlank()) SettingsCategory.entries
            else {
                val q = searchQuery.trim().lowercase()
                SettingsCategory.entries.filter {
                    it.label.lowercase().contains(q) || it.keywords.contains(q)
                }
            }
        }
        val activeCategory = if (selectedCategory in matchingCategories) {
            selectedCategory
        } else {
            matchingCategories.firstOrNull() ?: SettingsCategory.THEMES
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(NexusTokens.drawerBackground(theme, 0.97f))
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
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Settings Center",
                            style = MaterialTheme.typography.titleLarge,
                            color = theme.textPrimary
                        )
                        Text(
                            text = "Theme Engine · Layout · Motion · Backup",
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.textSecondary
                        )
                    }
                    NexusCloseButton(
                        onClick = onClose,
                        contentDescription = "Close settings"
                    )
                }

                // Settings Search Field
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(NexusTokens.innerCardFill(theme))
                        .border(1.dp, NexusTokens.borderColor(theme), RoundedCornerShape(16.dp))
                        .padding(horizontal = 14.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = theme.textSecondary, modifier = Modifier.size(16.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search themes, blur, dock, gestures, backup...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = theme.textSecondary
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = theme.textPrimary),
                            cursorBrush = SolidColor(theme.primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (searchQuery.isNotEmpty()) {
                        Icon(
                            Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = theme.textSecondary,
                            modifier = Modifier.size(16.dp).clickable { searchQuery = "" }
                        )
                    }
                }

                // Category Navigation Strip
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    matchingCategories.forEach { cat ->
                        val active = cat == activeCategory
                        val chipShape = RoundedCornerShape(NexusTokens.ChipCornerRadius)
                        Row(
                            modifier = Modifier
                                .clip(chipShape)
                                .background(
                                    if (active) NexusTokens.activeTileFill(theme)
                                    else NexusTokens.innerCardFill(theme)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (active) NexusTokens.activeTileBorder(theme)
                                    else NexusTokens.borderColor(theme),
                                    shape = chipShape
                                )
                                .clickable { selectedCategory = cat }
                                .padding(horizontal = 11.dp, vertical = 7.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = cat.icon,
                                contentDescription = null,
                                tint = if (active) theme.primary else theme.textSecondary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = cat.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) theme.primary else theme.textSecondary
                            )
                        }
                    }
                }

                // Scrollable Category Content
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (activeCategory) {
                        SettingsCategory.THEMES -> ThemeGallerySection(
                            themeMode = phase4.themeMode,
                            manualOverride = phase4.manualColorOverride,
                            customSpec = phase4.customThemeSpec,
                            savedThemes = phase4.savedCustomThemes,
                            extractedPalette = extractedPalette,
                            onSelectMode = onSelectThemeMode,
                            onApplyPreset = onApplyThemePreset,
                            onUpdateCustomSpec = onUpdateCustomThemeSpec,
                            onSaveCustomTheme = onSaveCustomTheme,
                            onDeleteSavedTheme = onDeleteSavedTheme,
                            onApplyExtractedPalette = onApplyExtractedPalette,
                            onImportThemeJson = onImportThemeJson,
                            onExportThemeJson = onExportThemeJson
                        )
                        SettingsCategory.APPEARANCE -> AppearanceEditorSection(
                            appearance = phase4.appearance,
                            onChange = onUpdateAppearance
                        )
                        SettingsCategory.HOME -> HomeLayoutEditorSection(
                            layout = phase4.homeLayout,
                            onChange = onUpdateHomeLayout,
                            onRestoreDefaults = onRestoreDefaultLayout
                        )
                        SettingsCategory.DOCK -> DockEditorSection(
                            config = phase4.dockAdvanced,
                            showLabels = showDockLabels,
                            onChange = onUpdateDockAdvanced,
                            onToggleLabels = onToggleDockLabels
                        )
                        SettingsCategory.ANIMATION -> AnimationEditorSection(
                            motion = phase4.motion,
                            onChange = onUpdateMotion
                        )
                        SettingsCategory.GESTURES -> GestureEditorSection(
                            gestures = phase4.gestures,
                            installedApps = installedApps,
                            onChange = onUpdateGestures
                        )
                        SettingsCategory.PLUGINS -> PluginsSettingsSection(
                            plugins = plugins,
                            enabledIds = phase5.enabledPluginIds,
                            onTogglePlugin = onTogglePlugin
                        )
                        SettingsCategory.AUTOMATION -> AutomationSettingsSection(
                            automationEnabled = phase5.privacy.automationEnabled,
                            rules = phase5.automationRules,
                            liveEvaluation = automationLiveEval,
                            previewEvaluation = automationPreviewEval,
                            onToggleGlobal = onToggleAutomationGlobal,
                            onToggleRule = onToggleAutomationRule,
                            onRunNow = onEvaluateAutomationNow
                        )
                        SettingsCategory.UTILITIES -> FloatingUtilitiesSettingsSection(
                            config = phase5.floatingUtilities,
                            onChange = onUpdateFloatingUtilities
                        )
                        SettingsCategory.PRIVACY -> PrivacyPermissionsSection(
                            privacy = phase5.privacy,
                            hasNotificationAccess = hasNotificationAccess,
                            hasContactsPermission = hasContactsPermission,
                            hasCalendarPermission = hasCalendarPermission,
                            writeSettingsState = writeSettingsState,
                            onChange = onUpdatePrivacyControls,
                            onOpenNotificationAccess = onOpenNotificationAccess,
                            onRequestContactsPermission = onRequestContactsPermission,
                            onRequestCalendarPermission = onRequestCalendarPermission,
                            onOpenWriteSettings = onOpenWriteSettings,
                            onRecheckWriteSettings = onRecheckWriteSettings,
                            onOpenAppDetails = onOpenAppDetails
                        )
                        SettingsCategory.DIAGNOSTICS -> DiagnosticsSettingsSection(
                            report = diagnostics,
                            writeSettingsState = writeSettingsState,
                            onRefresh = onRefreshDiagnostics,
                            onOpenWriteSettings = onOpenWriteSettings,
                            onRecheckWriteSettings = onRecheckWriteSettings,
                            onOpenHomeSettings = onSetDefaultLauncher,
                            onOpenAppDetails = onOpenAppDetails,
                            onOpenBatterySettings = onOpenBatterySettings,
                            onOpenNotificationAccess = onOpenNotificationAccess,
                            onOpenSystemSettings = onOpenSystemSettings
                        )
                        SettingsCategory.BACKUP -> BackupAndRestoreSection(
                            pendingBackup = pendingBackup,
                            onExportBackup = onExportBackup,
                            onImportBackup = onImportBackup,
                            onConfirmRestore = onConfirmRestoreBackup,
                            onDismissPreview = onDismissBackupPreview,
                            onResetAll = onResetAll
                        )
                        SettingsCategory.ABOUT -> {
                            SettingsSectionCard(
                                title = "NEXUS Launcher",
                                subtitle = "v${BuildConfig.VERSION_NAME} (code ${BuildConfig.VERSION_CODE}) · Release"
                            ) {
                                Text(
                                    text = "Desktop-inspired native Android Home Launcher built for OPPO Reno 15 F 5G (Android 14–16+ & ColorOS 17 compatibility, ARM64). Preserves all Phases 1–5 features with Phase 6 stabilization, OEM-safe intent fallbacks, display cutout insets, runtime diagnostics, and zero hidden/privileged APIs.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = theme.textSecondary
                                )
                                Text(
                                    text = "Runtime detected: Android ${diagnostics.androidRelease} (API ${diagnostics.sdkInt}) · ColorOS: ${diagnostics.colorOsVersion}.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = theme.primary
                                )
                                Text(
                                    text = "Data stores: nexus_phase1_prefs (Phases 1–2), nexus_phase3_prefs (Phase 3), nexus_phase4_prefs (Phase 4), nexus_phase5_prefs (Phase 5 config; notification text is never saved to disk).",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = theme.textSecondary
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}
