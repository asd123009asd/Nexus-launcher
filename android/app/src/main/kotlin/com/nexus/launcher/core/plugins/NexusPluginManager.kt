package com.nexus.launcher.core.plugins

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Safe lifecycle manager for trusted built-in NEXUS plugins.
 * Isolates failures per module so a plugin error never crashes the launcher.
 */
class NexusPluginManager {
    private val plugins = linkedMapOf<String, NexusPlugin>()
    private val states = linkedMapOf<String, NexusPluginState>()
    private val errors = linkedMapOf<String, String?>()

    private val _snapshots = MutableStateFlow<List<NexusPluginSnapshot>>(emptyList())
    val snapshots: StateFlow<List<NexusPluginSnapshot>> = _snapshots.asStateFlow()

    init {
        registerBuiltIns()
    }

    private fun registerBuiltIns() {
        val builtIns = listOf(
            BuiltInPlugin(
                NexusPluginMetadata(
                    id = "nexus.plugin.monitor",
                    name = "System Monitor",
                    version = "1.0.0",
                    author = "NEXUS Core",
                    description = "RAM history chart, storage, battery health, and honest CPU/hardware readings."
                )
            ),
            BuiltInPlugin(
                NexusPluginMetadata(
                    id = "nexus.plugin.notifications",
                    name = "Notification Center",
                    version = "1.0.0",
                    author = "NEXUS Core",
                    description = "Grouped local notification cards with redaction and dismiss controls.",
                    requiresPermissionHint = "Notification Access (optional, user consent required)"
                )
            ),
            BuiltInPlugin(
                NexusPluginMetadata(
                    id = "nexus.plugin.media",
                    name = "Media Center",
                    version = "1.0.0",
                    author = "NEXUS Core",
                    description = "Active MediaSession dashboard, progress bar, LRU art cache, and mini-player.",
                    requiresPermissionHint = "Notification Access (optional)"
                )
            ),
            BuiltInPlugin(
                NexusPluginMetadata(
                    id = "nexus.plugin.desktop",
                    name = "Desktop Mode",
                    version = "1.0.0",
                    author = "NEXUS Core",
                    description = "External display detection and Presentation-based desktop shell with keyboard/mouse nav."
                )
            ),
            BuiltInPlugin(
                NexusPluginMetadata(
                    id = "nexus.plugin.search",
                    name = "Smart Search",
                    version = "1.0.0",
                    author = "NEXUS Core",
                    description = "Unified local search for apps, settings, shortcuts, recent queries, and opt-in contacts.",
                    requiresPermissionHint = "READ_CONTACTS (optional, only if enabled)"
                )
            ),
            BuiltInPlugin(
                NexusPluginMetadata(
                    id = "nexus.plugin.automation",
                    name = "Automation Engine",
                    version = "1.0.0",
                    author = "NEXUS Core",
                    description = "Schedule and battery-threshold rules with preview and priority conflict resolution."
                )
            )
        )
        builtIns.forEach { register(it) }
    }

    fun register(plugin: NexusPlugin) {
        if (!plugin.metadata.trustedBuiltIn) {
            states[plugin.metadata.id] = NexusPluginState.FAILED
            errors[plugin.metadata.id] = "Untrusted external code execution is blocked."
            plugins[plugin.metadata.id] = plugin
            emitSnapshots()
            return
        }
        plugins[plugin.metadata.id] = plugin
        val initResult = plugin.onInit()
        if (initResult.isSuccess) {
            states[plugin.metadata.id] = NexusPluginState.REGISTERED
            errors[plugin.metadata.id] = null
        } else {
            states[plugin.metadata.id] = NexusPluginState.FAILED
            errors[plugin.metadata.id] = initResult.exceptionOrNull()?.message ?: "Initialization failed"
        }
        emitSnapshots()
    }

    fun applyEnabledIds(enabledIds: Set<String>) {
        plugins.forEach { (id, plugin) ->
            val shouldEnable = id in enabledIds
            val current = states[id]
            if (!shouldEnable) {
                if (current == NexusPluginState.ACTIVE) {
                    runCatching { plugin.onStop() }
                }
                states[id] = NexusPluginState.DISABLED
                errors[id] = null
            } else {
                val cfgCheck = plugin.validateConfig(NexusPluginConfig(enabled = true))
                if (cfgCheck.isFailure) {
                    states[id] = NexusPluginState.FAILED
                    errors[id] = cfgCheck.exceptionOrNull()?.message ?: "Invalid configuration"
                } else {
                    val startRes = plugin.onStart()
                    if (startRes.isSuccess) {
                        states[id] = NexusPluginState.ACTIVE
                        errors[id] = null
                    } else {
                        states[id] = NexusPluginState.FAILED
                        errors[id] = startRes.exceptionOrNull()?.message ?: "Start failed"
                    }
                }
            }
        }
        emitSnapshots()
    }

    fun isActive(pluginId: String): Boolean = states[pluginId] == NexusPluginState.ACTIVE

    private fun emitSnapshots() {
        _snapshots.value = plugins.values.map { p ->
            NexusPluginSnapshot(
                metadata = p.metadata,
                state = states[p.metadata.id] ?: NexusPluginState.REGISTERED,
                errorMessage = errors[p.metadata.id]
            )
        }
    }

    private class BuiltInPlugin(override val metadata: NexusPluginMetadata) : NexusPlugin
}
